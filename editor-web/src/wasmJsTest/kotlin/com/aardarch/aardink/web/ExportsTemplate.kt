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
@file:OptIn(ExperimentalJsExport::class, ExperimentalWasmJsInterop::class, InternalAardinkApi::class)

package com.aardarch.aardink.web

// ─────────────────────────────────────────────────────────────────────────────────────────────
// THE @JsExport TEMPLATE (docs/KMP_MIGRATION_PLAN.md §6.3).
//
// Copy this file into the wasmJs module that builds your executable (the one declaring
// binaries.executable()), change the package, and fill in the three marked places. It lives in
// :editor-web's test sources so that every build proves it still compiles against AardinkWeb,
// and ExportsTemplateTest exercises it; :sample-web holds the running copy.
//
// Handles cross the JS boundary as integer ids, not JsReference: simpler for the JS side, and
// no reliance on JsReference semantics. Every export is prefixed `aardink` so it cannot collide
// with your module's own exports.
// ─────────────────────────────────────────────────────────────────────────────────────────────

import com.aardarch.aardink.InternalAardinkApi
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.await
import org.khronos.webgl.Int8Array
import org.khronos.webgl.get
import org.w3c.dom.HTMLElement
import kotlin.js.Promise

private val handles = mutableMapOf<Int, AardinkEditorHandle>()
private var nextHandleId = 1

private val languageServers = mutableMapOf<Int, DisposableHandle>()
private var nextLanguageServerId = 1

private val inlineCompletionsProviders = mutableMapOf<Int, DisposableHandle>()
private var nextInlineCompletionsProviderId = 1

private val stringRegistrations = mutableMapOf<Int, DisposableHandle>()
private var nextStringRegistrationId = 1

private fun handle(id: Int): AardinkEditorHandle =
    handles[id] ?: error("No Aardink editor with id $id; it was never created or is already disposed")

/**
 * Where the bundled JetBrains Mono is served from, if not `./composeResources/...` relative to
 * the page. Call before the first [aardinkCreate]. The npm package's index.js does this for you.
 */
@JsExport fun aardinkSetBundledFontUrl(url: String) = AardinkWeb.setResourceUrl(AardinkWeb.BUNDLED_FONT_PATH, url)

/** Starts fetching the bundled font, so the first editor shows in it at once. */
@JsExport fun aardinkPreloadFont() = AardinkWeb.preloadFont()

@JsExport
fun aardinkCreate(containerId: String, initialText: String, optionsJson: String): Int {
    val handle = AardinkWeb.mount(
        containerId = containerId,
        initialText = initialText,
        options = AardinkWeb.parseOptions(optionsJson),
        // (1) Your languages: the built-in ones and those registerLanguage adds are there by default.
        //     For languages written in Kotlin, pass a registry of your own, e.g.
        //     registry = LanguageRegistry.withBuiltIns().register(MyLanguage) (then it holds only those).
        // (2) Your themes: likewise, e.g. themes = AardinkWeb.builtInThemes + ("my-dark" to MyDarkTheme).
    )
    val id = nextHandleId++
    handles[id] = handle
    return id
}

@JsExport fun aardinkGetValue(id: Int): String = AardinkWeb.getValue(handle(id))

@JsExport fun aardinkSetValue(id: Int, text: String) = AardinkWeb.setValue(handle(id), text)

/** Replaces the whole text as one undo step, keeping the history; returns whether it changed. */
@JsExport fun aardinkReplaceValue(id: Int, text: String): Boolean = AardinkWeb.replaceValue(handle(id), text)

/**
 * Applies a JSON array of Monaco edits (`{ range, text }`) as one undo step, then places a JSON
 * array of selections, or keeps the carets for `null`. Returns "" when applied, "read-only" when
 * the editor is read-only, else what was wrong with the edits.
 */
@JsExport
fun aardinkExecuteEdits(id: Int, editsJson: String, endSelectionsJson: String): String = try {
    if (AardinkWeb.executeEditsJson(handle(id), editsJson, endSelectionsJson)) "" else "read-only"
} catch (e: IllegalArgumentException) {
    e.message ?: "not a list of edits"
}

/** [patchJson] holds only the options to change, like Monaco's `updateOptions`. */
@JsExport fun aardinkUpdateOptions(id: Int, patchJson: String) = AardinkWeb.patchOptions(handle(id), patchJson)

@JsExport fun aardinkOnChange(id: Int, callback: (String) -> Unit) = AardinkWeb.onChange(handle(id), callback)

@JsExport fun aardinkOnCursorChange(id: Int, callback: (Int, Int) -> Unit) = AardinkWeb.onCursorChange(handle(id), callback)

/**
 * A JSON array of `{line, startColumn, endColumn, message, severity}`, 1-based, end-exclusive; or
 * `null` to show the language's own diagnostics again.
 */
@JsExport fun aardinkSetDiagnostics(id: Int, diagnosticsJson: String) = AardinkWeb.setDiagnosticsJson(handle(id), diagnosticsJson)

/** Called with the language's own diagnostics, as a JSON array in the same shape, each time they change. */
@JsExport
fun aardinkOnDiagnosticsChange(id: Int, callback: (String) -> Unit) = AardinkWeb.onDiagnosticsChange(handle(id), callback)

/** Monaco's `setModelMarkers`: a JSON array of diagnostics as [owner]'s, shown with every other owner's and the language's own. */
@JsExport
fun aardinkSetModelMarkers(id: Int, owner: String, diagnosticsJson: String) =
    AardinkWeb.setDiagnosticsForOwnerJson(handle(id), owner, diagnosticsJson)

/** The lines on screen, a JSON array of one Monaco `IRange`. */
@JsExport fun aardinkGetVisibleRanges(id: Int): String = AardinkWeb.getVisibleRangesJson(handle(id))

/** How far the text is scrolled down, in CSS pixels. */
@JsExport fun aardinkGetScrollTop(id: Int): Double = AardinkWeb.getScrollTop(handle(id))

@JsExport fun aardinkSetScrollTop(id: Int, top: Double) = AardinkWeb.setScrollTop(handle(id), top)

/** The height of all the text, in CSS pixels. */
@JsExport fun aardinkGetScrollHeight(id: Int): Double = AardinkWeb.getScrollHeight(handle(id))

/** JSON `{ scrollTop, scrollLeft, scrollHeight }` as the text scrolls. */
@JsExport fun aardinkOnScrollChange(id: Int, callback: (String) -> Unit) = AardinkWeb.onScrollChange(handle(id), callback)

/**
 * Called with the target of every link opened in the editor, or `null` to go back to opening `http`
 * and `https` links in a new tab; see `AardinkWeb.onOpenLink`.
 */
@JsExport fun aardinkOnOpenLink(id: Int, callback: ((String) -> Unit)?) = AardinkWeb.onOpenLink(handle(id), callback)

/**
 * Called with VS Code's Find in Files arguments as JSON when the editor hands a search to the page,
 * or `null` to stop; see `AardinkWeb.onSearchWorkspace`.
 */
@JsExport fun aardinkOnSearchWorkspace(id: Int, callback: ((String) -> Unit)?) = AardinkWeb.onSearchWorkspace(handle(id), callback)

/** Measures the container again now. */
@JsExport fun aardinkLayout(id: Int) = AardinkWeb.layout(handle(id))

/** Shows a JSON array of Monaco-shaped `{ range, options }` as [owner]'s decorations, replacing that owner's. */
@JsExport
fun aardinkSetDecorations(id: Int, owner: String, decorationsJson: String) =
    AardinkWeb.setDecorationsJson(handle(id), owner, decorationsJson)

/** [owner]'s decorations' ranges now, as a JSON array of Monaco `IRange`s in the order they were set. */
@JsExport
fun aardinkGetDecorationRanges(id: Int, owner: String): String = AardinkWeb.getDecorationRangesJson(handle(id), owner)

/** The document's symbols as a JSON array of Monaco-shaped `DocumentSymbol`s, a tree. */
@JsExport fun aardinkGetDocumentSymbols(id: Int): String = AardinkWeb.getDocumentSymbolsJson(handle(id))

/** The symbols holding a 1-based position, outermost first, as the same JSON. */
@JsExport
fun aardinkGetSymbolPathAt(id: Int, line: Int, column: Int): String = AardinkWeb.getSymbolPathAtJson(handle(id), line, column)

/** Collects the language's own diagnostics again at once, without an edit; they reach [aardinkOnDiagnosticsChange]. */
@JsExport fun aardinkRevalidate(id: Int) = AardinkWeb.revalidate(handle(id))

/**
 * Adds a language highlighted by a grammar; see `AardinkWeb.registerLanguage`. [dispatcher] answers
 * for all its providers: it gets a provider's name, the document's text and the provider's other
 * arguments as a JSON array, and answers with JSON through a Promise, or null for nothing, as it
 * should for a name it does not know: a later version asks for more by name, with no change here.
 * Returns "" when it worked, else what was wrong with the definition.
 */
@JsExport
fun aardinkRegisterLanguage(definitionJson: String, dispatcher: (String, String, String) -> Promise<JsString?>): String = try {
    AardinkWeb.registerLanguage(definitionJson) { method, text, argsJson ->
        dispatcher(method, text, argsJson).await<JsString?>()?.toString()
    }
    ""
} catch (e: IllegalArgumentException) {
    e.message ?: "not a language definition"
}

/** Connects a language server over a WebSocket; see `AardinkWeb.connectLanguageServer`. Returns its id for [aardinkDisconnectLanguageServer]. */
@JsExport
fun aardinkConnectLanguageServer(url: String, languageId: String): Int {
    val id = nextLanguageServerId++
    languageServers[id] = AardinkWeb.connectLanguageServer(url, languageId)
    return id
}

/** Closes each document and shuts the server down. Safe to call twice; the second call is a no-op. */
@JsExport
fun aardinkDisconnectLanguageServer(id: Int) {
    languageServers.remove(id)?.dispose()
}

/**
 * Has [provider] offer ghost text in every editor of [languageId]; see
 * `AardinkWeb.registerInlineCompletionsProvider`. It takes the text and a 1-based line and column.
 * Returns its id for [aardinkDisposeInlineCompletionsProvider].
 */
@JsExport
fun aardinkRegisterInlineCompletionsProvider(languageId: String, provider: (String, Int, Int) -> Promise<JsString?>): Int {
    val id = nextInlineCompletionsProviderId++
    inlineCompletionsProviders[id] = AardinkWeb.registerInlineCompletionsProvider(languageId) { text, line, column ->
        provider(text, line, column).await<JsString?>()?.toString()
    }
    return id
}

/** Ends what [aardinkRegisterInlineCompletionsProvider] started. Safe to call twice; the second call is a no-op. */
@JsExport
fun aardinkDisposeInlineCompletionsProvider(id: Int) {
    inlineCompletionsProviders.remove(id)?.dispose()
}

/** Adds a theme from VS Code theme JSON; see `AardinkWeb.registerTheme`. Returns "" when it worked, else what was wrong. */
@JsExport
fun aardinkRegisterTheme(name: String, themeJson: String): String = try {
    AardinkWeb.registerTheme(name, themeJson)
    ""
} catch (e: IllegalArgumentException) {
    e.message ?: "not a theme"
}

/**
 * Adds strings for the `locale` option, in the JSON form, for [tag]; see `AardinkWeb.registerStrings`.
 * Returns their id for [aardinkDisposeStrings], or 0 when [json] is not a JSON object.
 */
@JsExport
fun aardinkRegisterStrings(tag: String, json: String): Int = try {
    val registration = AardinkWeb.registerStrings(tag, json)
    val id = nextStringRegistrationId++
    stringRegistrations[id] = registration
    id
} catch (_: IllegalArgumentException) {
    0
}

/** Takes away what [aardinkRegisterStrings] added. Safe to call twice; the second call is a no-op. */
@JsExport
fun aardinkDisposeStrings(id: Int) {
    stringRegistrations.remove(id)?.dispose()
}

/**
 * Adds a font from a TrueType or OpenType file's bytes, for the `fontFamily` option to name; see
 * `AardinkWeb.registerFont`. Returns "" when it worked, else what was wrong.
 */
@JsExport
fun aardinkRegisterFont(name: String, bytes: Int8Array): String = try {
    AardinkWeb.registerFont(name, ByteArray(bytes.length) { bytes[it] })
    ""
} catch (e: IllegalArgumentException) {
    e.message ?: "not a font"
}

/**
 * Full text, the text's version, what the change was ("edit", "undo", "redo", "flush") and a JSON
 * array of Monaco-shaped changes since the last call, after each change.
 */
@JsExport
fun aardinkOnContentChange(id: Int, callback: (String, Int, String, String) -> Unit) = AardinkWeb.onContentChange(handle(id), callback)

/** JSON `{ selections, reason, source }` whenever the selections change. */
@JsExport
fun aardinkOnSelectionChange(id: Int, callback: (String) -> Unit) = AardinkWeb.onSelectionChange(handle(id), callback)

/** True when the text gains the keyboard focus, false when it loses it. */
@JsExport fun aardinkOnFocusChange(id: Int, callback: (Boolean) -> Unit) = AardinkWeb.onFocusChange(handle(id), callback)

/** The primary caret as JSON `{ lineNumber, column }`, 1-based. */
@JsExport fun aardinkGetPosition(id: Int): String = AardinkWeb.getPositionJson(handle(id))

/** One caret at a 1-based position, without scrolling. */
@JsExport fun aardinkSetPosition(id: Int, line: Int, column: Int) = AardinkWeb.setPosition(handle(id), line, column)

/** Monaco's trigger: an action by its id, the host's or the editor's own; [payloadJson] is JSON or "null". */
@JsExport
fun aardinkTrigger(id: Int, actionId: String, payloadJson: String): Boolean = AardinkWeb.trigger(handle(id), actionId, payloadJson)

@JsExport fun aardinkCanTrigger(id: Int, actionId: String): Boolean = AardinkWeb.canTrigger(handle(id), actionId)

/** An action's label; "" for an id with none. */
@JsExport fun aardinkActionLabel(id: Int, actionId: String): String = AardinkWeb.actionLabel(handle(id), actionId).orEmpty()

/** Monaco's addAction: [keybindings] is the action's keybindings, one per line. */
@JsExport
fun aardinkAddAction(id: Int, actionId: String, label: String, keybindings: String, inContextMenu: Boolean, run: () -> Unit) =
    AardinkWeb.addAction(handle(id), actionId, label, keybindings.lines().filter { it.isNotBlank() }, inContextMenu, run)

@JsExport fun aardinkRemoveAction(id: Int, actionId: String) = AardinkWeb.removeAction(handle(id), actionId)

/** Monaco's addCommand: the command's id, or "" for a keybinding it cannot read. */
@JsExport
fun aardinkAddCommand(id: Int, keybinding: String, run: () -> Unit): String = AardinkWeb.addCommand(handle(id), keybinding, run).orEmpty()

/** Scrolls a 1-based line into view without moving the caret; in the middle with [center]. */
@JsExport fun aardinkRevealLine(id: Int, line: Int, center: Boolean) = AardinkWeb.revealLine(handle(id), line, center)

/** Scrolls a 1-based position into view without moving the caret; in the middle with [center]. */
@JsExport
fun aardinkRevealRange(id: Int, line: Int, column: Int, center: Boolean) = AardinkWeb.revealPosition(handle(id), line, column, center)

/** The text the diff lane compares with; "" turns it off. */
@JsExport fun aardinkSetBaseline(id: Int, text: String) = AardinkWeb.setBaseline(handle(id), text)

/** Formats the document; [done] gets whether anything changed. */
@JsExport fun aardinkFormat(id: Int, done: (Boolean) -> Unit) = AardinkWeb.format(handle(id), done)

@JsExport fun aardinkFocus(id: Int) = AardinkWeb.focus(handle(id))

/** A JSON array of Monaco-shaped selections, the primary one first. */
@JsExport fun aardinkGetSelections(id: Int): String = AardinkWeb.getSelectionsJson(handle(id))

@JsExport fun aardinkSetSelections(id: Int, selectionsJson: String) = AardinkWeb.setSelectionsJson(handle(id), selectionsJson)

@JsExport fun aardinkCanUndo(id: Int): Boolean = AardinkWeb.canUndo(handle(id))

@JsExport fun aardinkCanRedo(id: Int): Boolean = AardinkWeb.canRedo(handle(id))

@JsExport fun aardinkPushUndoStop(id: Int) = AardinkWeb.pushUndoStop(handle(id))

@JsExport fun aardinkGetAlternativeVersionId(id: Int): Double = AardinkWeb.getAlternativeVersionId(handle(id)).toDouble()

/** For debugging a grammar: Monaco's tokenize shape, as JSON. */
@JsExport fun aardinkTokenize(languageId: String, text: String): String = AardinkWeb.tokenize(languageId, text)

@JsExport fun aardinkRevealPosition(id: Int, line: Int, column: Int) = AardinkWeb.navigateTo(handle(id), line, column)

@JsExport fun aardinkShowFind(id: Int) = AardinkWeb.showFind(handle(id))

@JsExport fun aardinkUndo(id: Int): Boolean = AardinkWeb.undo(handle(id))

@JsExport fun aardinkRedo(id: Int): Boolean = AardinkWeb.redo(handle(id))

/** Safe to call twice; the second call is a no-op. */
@JsExport
fun aardinkDispose(id: Int) {
    handles.remove(id)?.let(AardinkWeb::dispose)
}

private val diffs = mutableMapOf<Int, DiffEntry>()
private var nextDiffId = 1

/** A diff editor with the ids its two sides are in [handles] by. */
private class DiffEntry(val diff: AardinkDiffHandle, val originalId: Int, val modifiedId: Int)

private fun diff(id: Int): AardinkDiffHandle =
    diffs[id]?.diff ?: error("No Aardink diff editor with id $id; it was never created or is already disposed")

/**
 * Mounts a diff editor; see `AardinkWeb.mountDiff`. [optionsJson] holds the editor options and the diff
 * editor's own. Returns a JSON array of three ids: the diff editor's, for the `aardinkDiff...` functions,
 * and those of its original and modified editors, for every per-editor export such as [aardinkGetValue].
 */
@JsExport
fun aardinkCreateDiff(containerId: String, original: String, modified: String, optionsJson: String): String {
    val diff = AardinkWeb.mountDiff(containerId, original, modified, optionsJson)
    val originalId = nextHandleId++
    val modifiedId = nextHandleId++
    handles[originalId] = diff.original
    handles[modifiedId] = diff.modified
    val id = nextDiffId++
    diffs[id] = DiffEntry(diff, originalId, modifiedId)
    return "[$id,$originalId,$modifiedId]"
}

/** Replaces the original text, the modified text or both, as [aardinkSetValue] does; `null` leaves a side as it is. */
@JsExport fun aardinkDiffSetValues(id: Int, original: String?, modified: String?) = AardinkWeb.diffSetValues(diff(id), original, modified)

/** The changes of the last diff as a JSON array of Monaco's `ILineChange`, 1-based. */
@JsExport fun aardinkDiffLineChanges(id: Int): String = AardinkWeb.diffLineChangesJson(diff(id))

/** Moves the caret to the next change, or the previous one; returns false when there is none. */
@JsExport fun aardinkDiffGoTo(id: Int, next: Boolean): Boolean = AardinkWeb.diffGoTo(diff(id), next)

/** Puts the original's lines of the change at [index] of [aardinkDiffLineChanges] back in the modified text; returns whether the text changed. */
@JsExport fun aardinkDiffRevert(id: Int, index: Int): Boolean = AardinkWeb.diffRevert(diff(id), index)

/** [patchJson] holds only the options to change, the editor's and the diff editor's, like Monaco's `updateOptions`. */
@JsExport fun aardinkDiffUpdateOptions(id: Int, patchJson: String) = AardinkWeb.diffUpdateOptions(diff(id), patchJson)

/** Called each time a diff has been worked out, or `null` to stop. */
@JsExport fun aardinkOnDidUpdateDiff(id: Int, callback: (() -> Unit)?) = AardinkWeb.onDidUpdateDiff(diff(id), callback)

/** Stops the diff editor and both its editors. Safe to call twice; the second call is a no-op. */
@JsExport
fun aardinkDiffDispose(id: Int) {
    val entry = diffs.remove(id) ?: return
    handles.remove(entry.originalId)
    handles.remove(entry.modifiedId)
    AardinkWeb.diffDispose(entry.diff)
}

// ── Models: Monaco's createModel, getModel and setModel. A model is named by its URI. ──

private fun model(uri: String): AardinkModelHandle =
    AardinkWeb.modelByUri(uri) ?: error("No Aardink model with the uri '$uri'; it was never created or is already disposed")

/** [text] as a JSON string. */
private fun jsonString(text: String): String = buildString {
    append('"')
    for (c in text) {
        when {
            c == '"' || c == '\\' -> append('\\').append(c)
            c < ' ' -> append("\\u").append(c.code.toString(16).padStart(4, '0'))
            else -> append(c)
        }
    }
    append('"')
}

/** The id [handles] has [editor] under, or 0. */
private fun idOf(editor: AardinkEditorHandle): Int = handles.entries.firstOrNull { it.value === editor }?.key ?: 0

/**
 * Makes a model; see `AardinkWeb.createModel`. [language] and [uri] may be null. Returns its info as
 * [aardinkModelInfo] does, or `{ "error" }` with what was wrong.
 */
@JsExport
fun aardinkCreateModel(text: String, language: String?, uri: String?): String = try {
    AardinkWeb.modelInfoJson(AardinkWeb.createModel(text, language, uri))
} catch (e: IllegalArgumentException) {
    """{"error":${jsonString(e.message ?: "not a model")}}"""
}

/** The URIs of every live model, as a JSON array, in the order they were made. */
@JsExport fun aardinkModels(): String = AardinkWeb.models().joinToString(",", "[", "]") { jsonString(it.uri) }

/** Disposes a model. Safe to call twice; the second call is a no-op. */
@JsExport
fun aardinkModelDispose(uri: String) {
    AardinkWeb.modelByUri(uri)?.let(AardinkWeb::disposeModel)
}

@JsExport fun aardinkModelGetValue(uri: String): String = AardinkWeb.getModelValue(model(uri))

@JsExport fun aardinkModelSetValue(uri: String, text: String) = AardinkWeb.setModelValue(model(uri), text)

/** A 1-based line's text, "" for a line the model does not have. */
@JsExport fun aardinkModelGetLineContent(uri: String, line: Int): String = AardinkWeb.getModelLineContent(model(uri), line)

/** JSON `{ uri, id, languageId, lineCount, versionId, alternativeVersionId, disposed }`; for a model gone, `{ uri, disposed: true }`. */
@JsExport
fun aardinkModelInfo(uri: String): String =
    AardinkWeb.modelByUri(uri)?.let(AardinkWeb::modelInfoJson) ?: """{"uri":${jsonString(uri)},"disposed":true}"""

@JsExport fun aardinkModelSetLanguage(uri: String, languageId: String) = AardinkWeb.setModelLanguage(model(uri), languageId)

/** Monaco's module-level `setModelMarkers(model, owner, markers)`, with the markers as a JSON array. */
@JsExport
fun aardinkModelSetMarkers(uri: String, owner: String, diagnosticsJson: String) =
    AardinkWeb.setModelMarkersJson(model(uri), owner, diagnosticsJson)

/** JSON `{ versionId, isUndoing, isRedoing, isFlush, changes }` at each edit of the model, or `null` to stop. */
@JsExport
fun aardinkOnDidChangeModelContent(uri: String, callback: ((String) -> Unit)?) = AardinkWeb.onDidChangeModelContent(model(uri), callback)

/** Called before the model is disposed, or `null` to stop. */
@JsExport fun aardinkOnWillDisposeModel(uri: String, callback: (() -> Unit)?) = AardinkWeb.onWillDisposeModel(model(uri), callback)

/** Called with each new model's info, as [aardinkModelInfo] gives it, or `null` to stop. */
@JsExport
fun aardinkOnDidCreateModel(callback: ((String) -> Unit)?) =
    AardinkWeb.onDidCreateModel(callback?.let { listener -> { created -> listener(AardinkWeb.modelInfoJson(created)) } })

/**
 * Mounts an editor showing the model [uri], or none for "", as Monaco's `create` with a `model`.
 * Returns its id, or 0 when the model is disposed or shown in another editor.
 */
@JsExport
fun aardinkCreateWithModel(containerId: String, uri: String, optionsJson: String): Int = try {
    val handle = AardinkWeb.mount(containerId, if (uri.isEmpty()) null else model(uri), AardinkWeb.parseOptions(optionsJson))
    val id = nextHandleId++
    handles[id] = handle
    id
} catch (e: IllegalStateException) {
    0
}

/** The URI of the model the editor shows, or "" for none. */
@JsExport fun aardinkGetModel(id: Int): String = AardinkWeb.editorModel(handle(id))?.uri.orEmpty()

/** Shows the model [uri] in the editor, or none for "". Returns "" when it worked, else what was wrong. */
@JsExport
fun aardinkSetModel(id: Int, uri: String): String = try {
    AardinkWeb.setEditorModel(handle(id), if (uri.isEmpty()) null else model(uri))
    ""
} catch (e: IllegalStateException) {
    e.message ?: "the model cannot be shown"
}

/** JSON `{ oldModelUrl, newModelUrl }` each time the editor shows another model, or `null` to stop. */
@JsExport fun aardinkOnDidChangeModel(id: Int, callback: ((String) -> Unit)?) = AardinkWeb.onDidChangeModel(handle(id), callback)

/** Where the editor is looking at its model, as JSON, or "null" without one. */
@JsExport fun aardinkSaveViewState(id: Int): String = AardinkWeb.saveViewStateJson(handle(id))

@JsExport fun aardinkRestoreViewState(id: Int, viewStateJson: String) = AardinkWeb.restoreViewStateJson(handle(id), viewStateJson)

/** Shows two models in the diff editor. Returns "" when it worked, else what was wrong. */
@JsExport
fun aardinkDiffSetModel(id: Int, originalUri: String, modifiedUri: String): String = try {
    AardinkWeb.diffSetModels(diff(id), model(originalUri), model(modifiedUri))
    ""
} catch (e: IllegalStateException) {
    e.message ?: "the models cannot be shown"
} catch (e: IllegalArgumentException) {
    e.message ?: "the models cannot be shown"
}

/**
 * Called with the editor's id, a URI and a Monaco `IRange` as JSON when a definition, a reference or
 * a link leads to another file, for the page's openers; `null` to stop. See `AardinkWeb.onOpenEditor`.
 */
@JsExport
fun aardinkOnOpenEditor(callback: ((Int, String, String) -> Unit)?) =
    AardinkWeb.onOpenEditor(callback?.let { open -> { source, uri, rangeJson -> open(idOf(source), uri, rangeJson) } })

// ── The page's own nodes, and what is at a point ───────────────────────────────────────────────

/** A view zone: [height] in CSS pixels, or below 0 for [lines] of text. Returns its id. */
@JsExport
fun aardinkAddViewZone(id: Int, node: HTMLElement, afterLine: Int, height: Double, lines: Double): String =
    AardinkWeb.addViewZone(handle(id), node, afterLine, height.takeIf { it >= 0 }, lines)

@JsExport
fun aardinkLayoutViewZone(id: Int, zoneId: String, afterLine: Int, height: Double, lines: Double) =
    AardinkWeb.layoutViewZone(handle(id), zoneId, afterLine, height.takeIf { it >= 0 }, lines)

@JsExport fun aardinkRemoveViewZone(id: Int, zoneId: String) = AardinkWeb.removeViewZone(handle(id), zoneId)

/** Adds or moves a content widget; [placement] is `above`, `below`, `exact` or `""` to hide it. */
@JsExport
fun aardinkSetContentWidget(id: Int, widgetId: String, node: HTMLElement, line: Int, column: Int, placement: String) =
    AardinkWeb.setContentWidget(handle(id), widgetId, node, line, column, placement)

@JsExport fun aardinkRemoveContentWidget(id: Int, widgetId: String) = AardinkWeb.removeContentWidget(handle(id), widgetId)

/** An overlay widget in a [corner], `topRight`, `bottomRight` or `topCenter`, or `""` where its style puts it. */
@JsExport
fun aardinkSetOverlayWidget(id: Int, widgetId: String, node: HTMLElement, corner: String) =
    AardinkWeb.setOverlayWidget(handle(id), widgetId, node, corner)

@JsExport fun aardinkRemoveOverlayWidget(id: Int, widgetId: String) = AardinkWeb.removeOverlayWidget(handle(id), widgetId)

@JsExport
fun aardinkSetGlyphMarginWidget(id: Int, widgetId: String, node: HTMLElement, line: Int) =
    AardinkWeb.setGlyphMarginWidget(handle(id), widgetId, node, line)

@JsExport
fun aardinkRemoveGlyphMarginWidget(id: Int, widgetId: String) = AardinkWeb.removeGlyphMarginWidget(handle(id), widgetId)

/** Monaco's `IMouseTarget` as JSON for a point in CSS pixels from the editor's corner; `null` outside it. */
@JsExport fun aardinkTargetAt(id: Int, x: Double, y: Double): String = AardinkWeb.targetAtJson(handle(id), x, y)

/** The element the editor is in, for the page's own event listeners. */
@JsExport fun aardinkElement(id: Int): HTMLElement? = AardinkWeb.elementOf(handle(id))

/** Whether a key pressed now goes to the text. */
@JsExport fun aardinkTextHasKeys(id: Int): Boolean = AardinkWeb.textHasKeys(handle(id))

/** Calls [callback] after each paste with `{ text, ranges }` as JSON; `null` stops. */
@JsExport fun aardinkOnDidPaste(id: Int, callback: ((String) -> Unit)?) = AardinkWeb.onDidPaste(handle(id), callback)

// (3) Your published version, e.g. generated from Gradle.
@JsExport fun aardinkVersion(): String = "0.0.0-template"
