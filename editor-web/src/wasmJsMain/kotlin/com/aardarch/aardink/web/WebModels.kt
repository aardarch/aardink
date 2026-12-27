/*
 * Copyright 2026 Aardarch
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.aardarch.aardink.web

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import com.aardarch.aardink.InternalAardinkApi
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.ContentChange
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.FoldingProvider
import com.aardarch.aardink.core.LanguageService
import com.aardarch.aardink.core.TextEdit
import com.aardarch.aardink.languages.LanguageDefinition
import com.aardarch.aardink.languages.LanguageRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * A document, as Monaco's `ITextModel`: its text, language, undo history, markers and decorations,
 * apart from any editor. [AardinkWeb.createModel] makes one that lives until
 * [AardinkWeb.disposeModel]; an editor mounted with a text makes one of its own, which goes with it.
 * An editor shows one model at a time ([AardinkWeb.setEditorModel]); a model shows in any number of
 * editors, each with selections, a scroll position and folds of its own.
 *
 * Every function on the [AardinkWeb] object that takes an editor works on the model that editor
 * shows; those that take a model work on it whether or not an editor shows it.
 *
 * @property uri The model's URI, unique among the live models: the one it was created with, or
 *   `inmemory://model/N`, as Monaco names one created without.
 * @property id Monaco's `model.id`, `$model1` and on, never used again.
 */
@InternalAardinkApi
public class AardinkModelHandle internal constructor(
    public val uri: String,
    public val id: String,
    internal val registry: LanguageRegistry,
    initialText: String,
    initialLanguageId: String,
    initialLanguage: LanguageDefinition,
    /** The editor that made this model for itself, and disposes it when it lets go of it; null for one from [AardinkWeb.createModel]. */
    internal var owner: AardinkEditorHandle?,
    /** The empty model an editor shows while it has none: never listed, never followed by a server. */
    internal val placeholder: Boolean = false,
) {
    // The model's background work (highlighting) runs here, so disposing it can stop that.
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    internal val state = CodeEditorState(initialText, tokenizer = initialLanguage.tokenizer, scope = scope, uri = uri)

    /** The language as it was asked for, which a server follows even when this page does not know it. */
    internal val languageId: MutableState<String> = mutableStateOf(initialLanguageId)

    /** The language it shows in: [languageId]'s, or plain text for one this page does not know. */
    internal val language: MutableState<LanguageDefinition> = mutableStateOf(initialLanguage)

    /** The language servers following this model, oldest first; see [AardinkWeb.connectLanguageServer]. */
    internal val languageServers = mutableStateListOf<ServerDocument>()

    /** The language's service for this model: a registered language's providers learn which model they are asked about. */
    private val ownService: LanguageService? by derivedStateOf {
        val service = language.value.languageService
        (service as? WebLanguageService)?.forModel(uri) ?: service
    }

    /** The language's service with those servers', which is what answers in an editor showing this model. */
    internal val languageService: LanguageService? by derivedStateOf { servedLanguage(ownService, languageServers.toList()) }

    /** The language's folding, or a server's where one folds. */
    internal val foldingProvider: FoldingProvider by derivedStateOf {
        servedFolding(language.value.foldingProvider.forModel(uri), languageServers.toList())
    }

    /** The host's diagnostics, or null while the language's own are shown. */
    internal val diagnostics: MutableState<List<Diagnostic>?> = mutableStateOf(null)

    /** The host's diagnostics by owner, as Monaco's `setModelMarkers` keeps them; shown with the language's own. */
    internal val ownerDiagnostics = mutableStateMapOf<String, List<Diagnostic>>()

    /** The language's own diagnostics, collected while owners' are shown (the layout then shows a list it is given). */
    internal val languageDiagnostics: MutableState<List<Diagnostic>> = mutableStateOf(emptyList())

    /** The editors showing this model. */
    internal val shownIn = ArrayList<AardinkEditorHandle>()

    /** The one of [shownIn] that shows [state] itself; the others show views of it. */
    private var shownItself: AardinkEditorHandle? = null

    /** What [editor] is to show this model through, until [closeView]. */
    internal fun openView(editor: AardinkEditorHandle): CodeEditorState {
        shownIn += editor
        if (shownItself != null) return state.createView()
        shownItself = editor
        return state
    }

    /** [editor] no longer shows this model, which it did through [view]. */
    internal fun closeView(editor: AardinkEditorHandle, view: CodeEditorState) {
        if (!shownIn.remove(editor)) return
        if (shownItself === editor) shownItself = null else view.closeView()
    }

    /** The owners of decorations with a glyph in the gutter that is the page's own ([WebGlyph]). */
    internal val glyphOwners = LinkedHashSet<String>()

    internal val disposed: MutableState<Boolean> = mutableStateOf(false)

    internal var onDidChangeContent: ((String) -> Unit)? = null
    internal var onWillDispose: (() -> Unit)? = null

    init {
        // As Monaco's `onDidChangeContent`, at once for each edit, whether an editor shows the model or not.
        state.addContentListener { changes -> onDidChangeContent?.let { listener -> listener(contentEventJson(changes)) } }
    }

    private fun contentEventJson(changes: List<ContentChange>): String {
        val kind = state.lastChangeKind.name.lowercase()
        return """{"versionId":${state.textVersion},"isUndoing":${kind == "undo"},"isRedoing":${kind == "redo"},""" +
            """"isFlush":${kind == "flush"},"changes":${AardinkWeb.contentChangesJson(changes)}}"""
    }

    /** Stops the model's background work; the caller has taken it out of every list. */
    internal fun release() {
        scope.cancel()
    }
}

/**
 * [edits] applied to their models, every model one undo step, only if each model is live and every
 * edit can be read: a workspace edit is never half applied. Returns whether it was.
 */
internal fun applyToModels(edits: Map<AardinkModelHandle, List<TextEdit>>): Boolean {
    if (edits.keys.any { it.disposed.value }) return false
    for ((model, list) in edits) if (list.isNotEmpty()) model.state.applyTextEdits(list)
    return true
}
