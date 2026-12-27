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
@file:OptIn(ExperimentalWasmJsInterop::class)

package com.aardarch.aardink.web

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Typeface
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ComposeViewport
import com.aardarch.aardink.InternalAardinkApi
import com.aardarch.aardink.core.CodeDescription
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.CodeLens
import com.aardarch.aardink.core.ColorInfo
import com.aardarch.aardink.core.ContentChange
import com.aardarch.aardink.core.Decoration
import com.aardarch.aardink.core.DecorationStyle
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.DiagnosticRelatedInformation
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.DiagnosticTag
import com.aardarch.aardink.core.DiffEditorState
import com.aardarch.aardink.core.DocumentSymbol
import com.aardarch.aardink.core.EditChangeKind
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.EditorTheme
import com.aardarch.aardink.core.FindEngine
import com.aardarch.aardink.core.FindReplaceState
import com.aardarch.aardink.core.FoldState
import com.aardarch.aardink.core.FoldingProvider
import com.aardarch.aardink.core.FormattingOptions
import com.aardarch.aardink.core.GutterGlyph
import com.aardarch.aardink.core.IncrementalTokenizer
import com.aardarch.aardink.core.InlayHint
import com.aardarch.aardink.core.LanguageService
import com.aardarch.aardink.core.Location
import com.aardarch.aardink.core.NamedTokenType
import com.aardarch.aardink.core.SelectionChangeReason
import com.aardarch.aardink.core.SymbolKind
import com.aardarch.aardink.core.TextDiffResult
import com.aardarch.aardink.core.TextEdit
import com.aardarch.aardink.core.TokenType
import com.aardarch.aardink.languages.DeclarativeGrammar
import com.aardarch.aardink.languages.LanguageDefinition
import com.aardarch.aardink.languages.LanguageRegistry
import com.aardarch.aardink.languages.lsp.LspTransport
import com.aardarch.aardink.languages.lsp.WebSocketLspTransport
import com.aardarch.aardink.ui.AccessibilitySupport
import com.aardarch.aardink.ui.CodeEditorLayout
import com.aardarch.aardink.ui.CursorBlinking
import com.aardarch.aardink.ui.CursorStyle
import com.aardarch.aardink.ui.EditorKeyBindings
import com.aardarch.aardink.ui.EditorMenuItem
import com.aardarch.aardink.ui.EditorOptions
import com.aardarch.aardink.ui.EditorStrings
import com.aardarch.aardink.ui.EditorThemes
import com.aardarch.aardink.ui.EditorTypography
import com.aardarch.aardink.ui.GoToLineDialog
import com.aardarch.aardink.ui.KeyChord
import com.aardarch.aardink.ui.KeyboardToolbarPlacement
import com.aardarch.aardink.ui.LineNumberStyle
import com.aardarch.aardink.ui.LocalCodeFenceTokenizers
import com.aardarch.aardink.ui.LocalEditorStrings
import com.aardarch.aardink.ui.LocalEditorTheme
import com.aardarch.aardink.ui.LocalEditorTypography
import com.aardarch.aardink.ui.PasteEvent
import com.aardarch.aardink.ui.RenderWhitespace
import com.aardarch.aardink.ui.WrappingIndent
import com.aardarch.aardink.web.res.Res
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.configureWebResources
import org.jetbrains.skia.Data
import org.jetbrains.skia.FontMgr
import org.jetbrains.skiko.InternalSkikoApi
import org.jetbrains.skiko.wasm.awaitSkiko
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.KeyboardEvent

/**
 * One editor mounted by [AardinkWeb.mount]. Opaque to hosts: every operation goes through
 * [AardinkWeb], which keeps the JavaScript-facing surface a flat list of functions. It shows one
 * [AardinkModelHandle] at a time; what belongs to the document (its text, language, undo history,
 * markers and decorations) is the model's, and what belongs to the view (options, find, the diff
 * lane's baseline, listeners and actions) is the editor's.
 */
@InternalAardinkApi
public class AardinkEditorHandle internal constructor(
    internal val registry: LanguageRegistry,
    internal val themes: Map<String, EditorTheme>,
    internal val scope: CoroutineScope,
    initialModel: AardinkModelHandle,
    initialOptions: WebEditorOptions,
) {
    internal val findReplaceState = FindReplaceState()
    internal val foldState = FoldState()

    /** The model shown, or the editor's empty placeholder while [hasModel] is false. */
    internal val model: MutableState<AardinkModelHandle> = mutableStateOf(initialModel)

    /** False after `setModel(null)`: the editor shows an empty, read-only placeholder. */
    internal val hasModel: MutableState<Boolean> = mutableStateOf(true)

    /** The empty model shown while there is none, made the first time it is needed. */
    internal var placeholder: AardinkModelHandle? = null

    private val view: MutableState<CodeEditorState> = mutableStateOf(initialModel.openView(this))

    /**
     * The shown model's state, or a view of it when another editor shows that; a language change sets its
     * tokenizer, which keeps the text, the selection and the undo history.
     */
    internal val state: State<CodeEditorState> get() = view

    /** The shown model's language. */
    internal val language: State<LanguageDefinition> = object : State<LanguageDefinition> {
        override val value: LanguageDefinition get() = model.value.language.value
    }
    internal val options: MutableState<WebEditorOptions> = mutableStateOf(initialOptions)

    /** Set for the original side of a diff editor that is not `originalEditable`: edits through the API are refused as in a read-only editor. */
    internal var readOnlyOverride: Boolean = false

    /** The diff editor this is a side of, whose diff follows the model this side shows; null for an editor of its own. */
    internal var diff: AardinkDiffHandle? = null

    /** The language servers following the shown model, oldest first; see [AardinkWeb.connectLanguageServer]. */
    internal val languageServers get() = model.value.languageServers

    /** The language's service with those servers', which is what answers in this editor. */
    internal val languageService: LanguageService? get() = model.value.languageService

    /** The language's folding, or a server's where one folds. */
    internal val foldingProvider: FoldingProvider get() = model.value.foldingProvider

    /** The host's diagnostics, or null while the language's own are shown. */
    internal val diagnostics: MutableState<List<Diagnostic>?> get() = model.value.diagnostics

    /** The host's diagnostics by owner, as Monaco's `setModelMarkers` keeps them; shown with the language's own. */
    internal val ownerDiagnostics get() = model.value.ownerDiagnostics

    /** The language's own diagnostics, collected while owners' are shown (the layout then shows a list it is given). */
    internal val languageDiagnostics: MutableState<List<Diagnostic>> get() = model.value.languageDiagnostics

    internal var onScrollChange: ((String) -> Unit)? = null
    internal var onOpenLink: ((String) -> Unit)? = null
    internal var onDidChangeModel: ((String) -> Unit)? = null

    /** The host's workspace search, as state: whether there is one decides whether the command can run. */
    internal val onSearchWorkspace: MutableState<((String) -> Unit)?> = mutableStateOf(null)
    internal val disposed: MutableState<Boolean> = mutableStateOf(false)

    /**
     * The [CodeEditorState.textVersion] last reported to [onChange]. Set when a model is shown, not
     * when the composition first observes it: an edit made between [AardinkWeb.mount] and the first
     * frame must still be reported, and showing another model is not a change of its text.
     */
    internal var reportedTextVersion: Int = initialModel.state.textVersion

    internal var onChange: ((String) -> Unit)? = null
    internal var onContentChange: ((String, Int, String, String) -> Unit)? = null
    internal var onCursorChange: ((Int, Int) -> Unit)? = null
    internal var onDiagnosticsChange: ((String) -> Unit)? = null
    internal var onSelectionChange: ((String) -> Unit)? = null
    internal var onFocusChange: ((Boolean) -> Unit)? = null

    /** The changes since the last report to [onContentChange], in order. */
    internal val pendingChanges = ArrayList<ContentChange>()

    /** The focus last reported to [onFocusChange]. */
    internal var reportedFocus = false

    /** Counts [AardinkWeb.revalidate] calls, for what collects the language's diagnostics beside the layout. */
    internal val revalidations = mutableIntStateOf(0)

    /** The first key of one of the host's chords, while the second is awaited. */
    internal var pendingHostChord: KeyChord? = null

    /** The commands and actions the host added, keys and context-menu entries included. */
    internal val hostActions = mutableStateListOf<WebAction>()
    internal var nextCommandId = 1

    /** The page's own nodes in the text and the gutter. */
    internal val webWidgets = WebWidgets(this)
    internal var onPaste: ((String) -> Unit)? = null

    /** Whether the "go to line" dialog is open, which has the keys then. */
    internal var goToLineShown = false

    private val contentListener: (List<ContentChange>) -> Unit = {
        pendingChanges += it
        if (state.value.lastChangeKind == EditChangeKind.Flush) webWidgets.textReplaced()
    }
    private val selectionListener: (List<TextRange>, SelectionChangeReason) -> Unit = { _, reason ->
        onSelectionChange?.invoke(AardinkWeb.selectionEventJson(this, reason))
    }

    init {
        listen(initialModel)
    }

    /** Shows [shown], and hears of its edits and selections for the editor's listeners. */
    internal fun show(shown: AardinkModelHandle) {
        model.value = shown
        view.value = shown.openView(this)
        listen(shown)
    }

    private fun listen(shown: AardinkModelHandle) {
        view.value.addContentListener(contentListener)
        view.value.addSelectionListener(selectionListener)
        reportedTextVersion = shown.state.textVersion
        pendingChanges.clear()
    }

    /** Lets go of [shown], which this editor no longer shows. */
    internal fun stopShowing(shown: AardinkModelHandle) {
        webWidgets.modelGone()
        view.value.removeContentListener(contentListener)
        view.value.removeSelectionListener(selectionListener)
        shown.closeView(this, view.value)
        pendingChanges.clear()
    }

    /** What the diff lane compares the text with; "" for no diff lane. */
    internal val baseline: MutableState<String> = mutableStateOf("")

    /** Counts [AardinkWeb.focus] calls, for the composition to act on, and how many it has. */
    internal val focusRequests = mutableIntStateOf(0)
    internal var focusesDone = 0

    /** The element the viewport lives in, inside the host's container, for [AardinkWeb.dispose] to take out. */
    internal var viewportElement: HTMLElement? = null

    /** Stops [followSize] for this editor's viewport; called by [AardinkWeb.dispose]. */
    internal var stopFollowingSize: JsAny? = null

    /**
     * Disposes the viewport's Compose window, once Compose has started it; called once, by
     * [AardinkWeb.dispose] or, for an editor disposed before then, as soon as it starts.
     */
    internal var disposeWindow: (() -> Unit)? = null
}

/**
 * Mounts the Aardink editor into a web page and drives it from outside Compose.
 *
 * Every function here is plain Kotlin taking and returning simple values, so a product's own
 * wasmJs module can wrap each one in an `@JsExport` function (see
 * `docs/WEB_INTEGRATION.md`); `:sample-web` holds the reference copy of those wrappers.
 * Call everything from the browser's main thread.
 */
@InternalAardinkApi
public object AardinkWeb {

    /** Keys for [WebEditorOptions.theme]; pass a map of your own to [mount] to add or replace themes. */
    public val builtInThemes: Map<String, EditorTheme> = mapOf(
        "vscode-dark" to EditorThemes.VsCodeDark,
        "vscode-light" to EditorThemes.VsCodeLight,
        "material-dark" to EditorThemes.MaterialDark,
        "material-light" to EditorThemes.MaterialLight,
        "midnight-ocean" to EditorThemes.MidnightOcean,
        "solarized-dark" to EditorThemes.SolarizedDark,
        "hc-black" to EditorThemes.HighContrastDark,
        "hc-light" to EditorThemes.HighContrastLight,
    )

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    // ── What pages register: every editor mounted with the defaults sees it ─────

    /** The built-in languages and every one [registerLanguage] added. */
    internal val registry: LanguageRegistry = LanguageRegistry.withBuiltIns()

    /**
     * The grammar of every language [registerLanguage] added, by id, for `nextEmbedded`. The built-in
     * languages are code, not grammars, so they are not here.
     */
    internal val registeredGrammars: MutableMap<String, DeclarativeGrammar> = HashMap()

    /** The fonts [registerFont] added, by name. */
    internal val registeredFonts: MutableMap<String, SharedFont> = HashMap()

    /** The built-in themes and every one [registerTheme] added. */
    internal val registeredThemes: MutableMap<String, EditorTheme> = builtInThemes.toMutableMap()

    /** Counts registrations, so editors on screen pick up a theme or language registered again. */
    internal val registrations = mutableIntStateOf(0)

    /** Every editor from [mount] not yet disposed, for [languageServers] to find. */
    internal val mountedEditors = ArrayList<AardinkEditorHandle>()

    /** The connections from [connectLanguageServer] that have not ended. */
    internal val languageServers = ArrayList<WebLanguageServer>()

    /** What [registerInlineCompletionsProvider] holds, by language, oldest first. */
    private val inlineCompletionProviders = mutableStateMapOf<String, List<suspend (String, Int, Int) -> String?>>()

    /** What [registerInlineCompletionsProvider] holds for [languageId], or null for nothing. Snapshot state. */
    internal fun inlineCompletionSources(languageId: String) = inlineCompletionProviders[languageId]

    /**
     * Adds a language highlighted by a grammar, for [mount] and [updateOptions] to use by its id.
     * [definitionJson] is `{ "id", "grammar", "extends"?, "displayName"?, "extensions"?,
     * "triggerCharacters"?, "inheritCompletions"?, "schema"?, "configuration"? }` (`schema`: an
     * [com.aardarch.aardink.languages.XmlSchema] as JSON, whose completions, hover and checks come
     * before the extended language's, or built-in XML's when it extends none; `configuration`: a
     * [com.aardarch.aardink.languages.LanguageConfiguration] as JSON, or its text as a string, for
     * closing pairs, surrounding a selection, Enter, comments and fold markers): `grammar` is a [DeclarativeGrammar] (a subset
     * of Monaco's Monarch, with `comments` as in Monaco's language configuration), and `extends`
     * names a language whose language service and folding this one takes (`"xml"`), besides what
     * [providers] answer. `inheritCompletions: false` leaves out that language's completions,
     * keeping the rest of its service (see [WebLanguageProviders]). `triggerCharacters`
     * (one-character strings, as Monaco's completion provider has them) open the completion list
     * when typed: besides those of the language it extends, or in place of them with
     * `inheritCompletions: false`; without them, the extended language's apply. Registering an id
     * again replaces it. Returns the id; throws [IllegalArgumentException] for a definition it
     * cannot use, saying where, such as a grammar with a lookbehind.
     *
     * A grammar's `nextEmbedded` names another language registered here, by its id, in either order:
     * the id is looked up when text is tokenized, not now. Until there is such a language, the text
     * stays on the grammar's own rules. A built-in language has no grammar, so it cannot be embedded.
     * An editor already showing the text keeps its colours until it next reads those lines: `setValue`
     * reads them all, and an edit only as far as it changes the state.
     */
    public fun registerLanguage(definitionJson: String, providers: WebLanguageProviders = WebLanguageProviders()): String {
        val definition = languageFrom(definitionJson, providers, registry, registeredGrammars)
        registry.register(definition)
        registrations.intValue++
        return definition.id
    }

    /**
     * [registerLanguage] with one function answering for every provider, as the `@JsExport` template
     * has it: [dispatcher] gets a member of [WebLanguageProviders] by name (`"completions"`,
     * `"hover"`, ...), the document's text and that provider's other arguments as a JSON array
     * (`[line, column]`, 1-based, where it asks about a place, else `[]`), and answers as that
     * provider does. A name it does not know should get null, which is what no provider answers, so
     * that a template written for this version still works when a later one asks for more.
     */
    public fun registerLanguage(
        definitionJson: String,
        dispatcher: suspend (method: String, text: String, argsJson: String) -> String?,
    ): String = registerLanguage(definitionJson, dispatchedProviders(dispatcher, providedIn(definitionJson)))

    /**
     * Connects to the language server at the WebSocket [url], which carries one JSON-RPC message per
     * frame, and has it follow every model of [languageId], whether an editor shows it or not: those
     * there are now, those created later, and those switched to that language. Each is a document of
     * its own to the server, under its model's URI, or a generated `file:///aardink/` one for a model
     * created without, kept up to date edit by edit, and closed when the model is disposed or changes
     * language. [languageId] is the language's id here and the one the server is told, and it need not
     * be one this page knows: a model asked for an unknown language shows plain text, but the server
     * still follows it.
     *
     * What the server knows joins what the language has rather than replacing it. A language from
     * [registerLanguage] keeps the first word, so the host's providers answer first, the server
     * fills in, and the language it extends comes last; a built-in one's answers come after the
     * server's, though it keeps Enter and closing pairs. Completions, diagnostics, code actions, references, links and colours come from both.
     * Folding is the server's if it folds. Connecting a second server to a language adds to the
     * first, which answers first.
     *
     * A rename, a code action or a `workspace/applyEdit` reaching other files is applied when every
     * file is a live model, each model one undo step, and refused otherwise; creating, renaming and
     * deleting files are refused. A definition or reference in another file goes to the page's opener
     * ([onOpenEditor]).
     *
     * Never fails. A connection that cannot be made, or that drops later, is said on the console and
     * the editors go on as they were, with their language's own service. Nothing reconnects by itself:
     * call this again for that.
     *
     * Returns the handle to end it with: `dispose()` closes each document and shuts the server down.
     */
    public fun connectLanguageServer(url: String, languageId: String): DisposableHandle =
        connectLanguageServer(url, languageId) { WebSocketLspTransport.connect(it) }

    /** [connectLanguageServer] over whatever [connect] opens. */
    internal fun connectLanguageServer(url: String, languageId: String, connect: suspend (url: String) -> LspTransport): DisposableHandle {
        val server =
            WebLanguageServer(url, languageId, connect, models = { liveModels.values.toList() }, onEnded = { languageServers -= it })
        languageServers += server
        server.start()
        return server
    }

    /**
     * Has [provider] offer ghost text in every editor of [languageId], those open now and those to
     * come, as Monaco's `registerInlineCompletionsProvider`. It takes the text and a 1-based line and
     * column, and answers Monaco's `InlineCompletions` as JSON, `{ "items": [{ "insertText", "range"? }] }`,
     * or null for nothing. [languageId] need not be one this page knows yet, and a language can have
     * several, whose answers are shown one after the other, oldest first.
     *
     * Without `range`, the word at the caret and the rest of the line are what the item replaces,
     * as in Monaco, or the rest of the line, or nothing, whichever its text can hold: see
     * [com.aardarch.aardink.core.InlineCompletion]. An `insertText` of `{ "snippet" }` is a snippet:
     * the ghost text shows what it expands to, and accepting it goes in with its tab stops.
     *
     * Returns the handle to end it with.
     */
    public fun registerInlineCompletionsProvider(
        languageId: String,
        provider: suspend (text: String, line: Int, column: Int) -> String?,
    ): DisposableHandle {
        inlineCompletionProviders[languageId] = inlineCompletionProviders[languageId].orEmpty() + provider
        return DisposableHandle {
            val rest = inlineCompletionProviders[languageId].orEmpty() - provider
            if (rest.isEmpty()) inlineCompletionProviders.remove(languageId) else inlineCompletionProviders[languageId] = rest
        }
    }

    /**
     * Adds (or replaces) a theme, for [WebEditorOptions.theme] to name: VS Code theme JSON, whose
     * `tokenColors` scopes also colour grammars' token names by dotted prefix (`tag.mylang`, then
     * `tag`). What it does not set comes from `base` (a theme key) if given, else `vscode-light`
     * for a `"type": "light"` theme and `vscode-dark` otherwise. Throws [IllegalArgumentException]
     * for JSON it cannot read.
     */
    public fun registerTheme(name: String, themeJson: String) {
        registeredThemes[name] = themeFrom(themeJson, registeredThemes)
        registrations.intValue++
    }

    /** Strings registered by [registerStrings], by tag as [registeredStringsFor] looks it up; the newest of a tag last. */
    private val registeredStrings = mutableMapOf<String, List<RegisteredStrings>>()

    /**
     * Adds strings for [WebEditorOptions.locale] to find, in the JSON form of
     * [EditorStrings.fromJson], for the BCP 47 [tag]. An editor whose locale is [tag], or a tag
     * below it (`pt` serves `pt-BR` too), shows them, over the editor's own language for its
     * locale: a key they leave out is that language's, or US English. [tag] also chooses the plural
     * rules their categories are picked by. Strings registered again for a tag win until disposed;
     * editors open now change at once. [WebEditorOptions.ariaLabel] still names the editor.
     *
     * Keys the JSON has that the editor does not take are left out, as [EditorStrings.fromJson]
     * leaves them. Throws [IllegalArgumentException] when [json] is not a JSON object. Returns
     * the handle that takes them away again.
     */
    public fun registerStrings(tag: String, json: String): DisposableHandle {
        EditorStrings.fromJson(json, tag)
        val key = languageTagKey(tag)
        val entry = RegisteredStrings(tag, json)
        registeredStrings[key] = registeredStrings[key].orEmpty() + entry
        registrations.intValue++
        return DisposableHandle {
            val before = registeredStrings[key].orEmpty()
            if (entry !in before) return@DisposableHandle
            val rest = before - entry
            if (rest.isEmpty()) registeredStrings.remove(key) else registeredStrings[key] = rest
            registrations.intValue++
        }
    }

    /** The newest strings registered for [locale], or for the tag without its last subtag, and so on; null when none are. */
    internal fun registeredStringsFor(locale: String): RegisteredStrings? {
        var key = languageTagKey(locale)
        while (key.isNotEmpty()) {
            registeredStrings[key]?.lastOrNull()?.let { return it }
            key = key.substringBeforeLast('-', missingDelimiterValue = "")
        }
        return null
    }

    /**
     * Adds (or replaces) a font, a TrueType or OpenType file's [bytes], for [WebEditorOptions.fontFamily]
     * to name. Editors naming it change to it at once. The editor draws on a canvas, so a font the
     * page loads in CSS is not one it can use: this is how it gets one. A monospaced font is meant;
     * any other draws, with columns that do not line up. Throws [IllegalArgumentException] for bytes
     * that are not a TrueType or OpenType file (or collection) by their first four, as a page served
     * in place of a missing file is not.
     */
    public fun registerFont(name: String, bytes: ByteArray) {
        require(isFontFile(bytes)) { "$name: not a TrueType or OpenType font" }
        registeredFonts[name] = SharedFont(name, bytes)
        registrations.intValue++
    }

    /**
     * Renders an editor into the element with id [containerId], which must already be in the
     * document; the editor fills it. [registry] and [themes] let a product supply its own
     * [LanguageDefinition]s and [EditorTheme]s — this is how a grammar stays in the product that
     * owns it rather than in Aardink.
     *
     * The editor shows a model of its own with [initialText] in [WebEditorOptions.language], as
     * Monaco's `create` with a `value`: listed by [models], and disposed with the editor, or when the
     * editor is given another model.
     *
     * The editor follows the container's size, also when only the container changes (a splitter
     * dragged, a container mounted into while hidden and shown later): each such change sends the
     * window a `resize` event, which is what Compose measures on.
     *
     * Returns immediately; the first frame renders on the next animation frame.
     */
    public fun mount(
        containerId: String,
        initialText: String,
        options: WebEditorOptions = WebEditorOptions(),
        registry: LanguageRegistry = this.registry,
        themes: Map<String, EditorTheme> = registeredThemes,
    ): AardinkEditorHandle {
        val container = containerOf(containerId)
        val model = newModel(initialText, options.language, uri = null, registry)
        val handle = mountWith(container, model, options, registry, themes)
        model.owner = handle
        return handle
    }

    /**
     * Renders an editor showing [model] into the element with id [containerId], as Monaco's `create`
     * with a `model`; with null it shows no model until [setEditorModel] gives it one. The model stays
     * when the editor is disposed. [WebEditorOptions.language] is ignored: the model has its language.
     *
     * @throws IllegalStateException if [model] is disposed.
     */
    public fun mount(
        containerId: String,
        model: AardinkModelHandle?,
        options: WebEditorOptions = WebEditorOptions(),
        themes: Map<String, EditorTheme> = registeredThemes,
    ): AardinkEditorHandle {
        val container = containerOf(containerId)
        model?.let(::checkLive)
        val shown = model ?: newModel("", options.language, uri = null, registry, placeholder = true)
        val handle = mountWith(container, shown, options.copy(language = shown.languageId.value), shown.registry, themes)
        if (model == null) {
            handle.placeholder = shown
            handle.hasModel.value = false
        }
        return handle
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun mountWith(
        container: Element,
        model: AardinkModelHandle,
        options: WebEditorOptions,
        registry: LanguageRegistry,
        themes: Map<String, EditorTheme>,
    ): AardinkEditorHandle {
        // The editor's own work runs here, so dispose() can stop it; the model's runs in the model's scope.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val handle =
            AardinkEditorHandle(registry = registry, themes = themes, scope = scope, initialModel = model, initialOptions = options)
        startViewport(handle, container, { event -> altCharacterKey(handle, event) }) { EditorContent(handle) }
        mountedEditors += handle
        return handle
    }

    private fun containerOf(containerId: String): Element = requireNotNull(document.getElementById(containerId)) {
        "No element with id '$containerId' in the document"
    }

    /**
     * Mounts a diff editor, as Monaco's `createDiffEditor`, with the two texts as `original` and
     * `modified`, each in a model of the diff editor's own; [diffSetModels] shows two other models. The
     * original is shown on the left, or above the modified text when the container is narrower than
     * `renderSideBySideInlineBreakpoint`.
     *
     * [optionsJson] is a JSON object of [WebEditorOptions] fields, which both sides share, and of the
     * diff editor's own, in Monaco's names: `renderSideBySide`, `renderSideBySideInlineBreakpoint` (CSS
     * pixels), `ignoreTrimWhitespace`, `maxComputationTime` (milliseconds, 0 for no limit),
     * `originalEditable`, `hideUnchangedRegions` (`{ enabled, contextLineCount }`), `renderIndicators` and
     * `enableSplitViewResizing`. The two editors are [AardinkDiffHandle.original] and
     * [AardinkDiffHandle.modified]; every per-editor function takes either, though what only a whole
     * editor can show (the host's diagnostics, the diff lane's baseline, a find panel's state, a
     * workspace search and links) is not shown on a side.
     */
    public fun mountDiff(
        containerId: String,
        original: String,
        modified: String,
        optionsJson: String = "{}",
        registry: LanguageRegistry = this.registry,
        themes: Map<String, EditorTheme> = registeredThemes,
    ): AardinkDiffHandle {
        val container = containerOf(containerId)
        val options = parseOptions(optionsJson)
        val diffOptions = json.decodeFromString(WebDiffOptions.serializer(), optionsJson)
        fun side(text: String): AardinkEditorHandle {
            val model = newModel(text, options.language, uri = null, registry)
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
            return AardinkEditorHandle(registry = registry, themes = themes, scope = scope, initialModel = model, initialOptions = options)
                .also { model.owner = it }
        }
        val originalSide = side(original)
        val modifiedSide = side(modified)
        originalSide.readOnlyOverride = !diffOptions.originalEditable
        val diff =
            AardinkDiffHandle(originalSide, modifiedSide, DiffEditorState(originalSide.state.value, modifiedSide.state.value), diffOptions)
        originalSide.diff = diff
        modifiedSide.diff = diff
        listenToDiff(diff)
        // The modified side owns the viewport; the keys that are Alt and a character go to the side with the focus.
        startViewport(modifiedSide, container, { event -> altCharacterKey(diff.focusedSide(), event) }) { DiffContent(diff) }
        mountedEditors += originalSide
        mountedEditors += modifiedSide
        return diff
    }

    /** Has [diff]'s listener hear of each new diff of its current state. */
    private fun listenToDiff(diff: AardinkDiffHandle) {
        val state = diff.state
        val listener: (TextDiffResult) -> Unit = { result ->
            diff.lineChangesJson = lineChangesJson(state.original.document, state.modified.document, result.changes)
            diff.onDidUpdateDiff?.invoke()
        }
        diff.diffListener = listener
        state.addDiffListener(listener)
    }

    /**
     * Shows [original] and [modified] in the diff editor, as Monaco's `diffEditor.setModel({ original,
     * modified })`: each side shows its model as [setEditorModel] would, the models the diff editor made
     * for itself are disposed, and the diff is worked out anew.
     *
     * @throws IllegalStateException if either model is disposed.
     */
    public fun diffSetModels(diff: AardinkDiffHandle, original: AardinkModelHandle, modified: AardinkModelHandle) {
        require(original !== modified) { "The diff editor's two sides need two models" }
        checkLive(original)
        checkLive(modified)
        // Each side's switch has the diff follow it.
        setEditorModel(diff.original, original)
        setEditorModel(diff.modified, modified)
    }

    /**
     * Has [diff] compare what its two sides show now: after a side's [setEditorModel], through the
     * diff editor or a side's own editor, and after a model a side shows is disposed (the side then
     * shows its empty placeholder).
     */
    private fun followSides(diff: AardinkDiffHandle) {
        if (diff.disposed) return
        val original = diff.original.state.value
        val modified = diff.modified.state.value
        if (diff.state.original === original && diff.state.modified === modified) return
        diff.diffListener?.let(diff.state::removeDiffListener)
        diff.diffListener = null
        diff.lineChangesJson = "[]"
        diff.stateHolder.value = DiffEditorState(original, modified)
        listenToDiff(diff)
    }

    /** The two models [diff] shows, original first. */
    public fun diffModels(diff: AardinkDiffHandle): Pair<AardinkModelHandle, AardinkModelHandle> =
        diff.original.model.value to diff.modified.model.value

    // ── Models ───────────────────────────────────────────────────────────────

    /** Every live model by its URI, in the order they were made. */
    private val liveModels = LinkedHashMap<String, AardinkModelHandle>()
    private var nextModel = 1
    private var onDidCreateModel: ((AardinkModelHandle) -> Unit)? = null

    /** What `registerEditorOpener`'s openers are called through, once. */
    private var onOpenEditor: ((AardinkEditorHandle, String, String) -> Unit)? = null

    /**
     * Makes a model, as Monaco's `createModel(value, language, uri)`: a document that lives until
     * [disposeModel], shown in an editor by [mount] or [setEditorModel]. Without [languageId] the
     * language is the one [uri]'s file name or extension names ([LanguageRegistry.byFileName]), else
     * plain text. Without [uri] it is `inmemory://model/N`. A server connected for its language opens
     * it at once, whether an editor shows it or not.
     *
     * @throws IllegalArgumentException if a live model has [uri] already.
     */
    public fun createModel(text: String, languageId: String? = null, uri: String? = null): AardinkModelHandle {
        require(uri == null || uri !in liveModels) { "A model with the uri '$uri' exists already" }
        val language = languageId ?: uri?.let { registry.byFileName(it.substringBefore('?').substringBefore('#'))?.id } ?: "plaintext"
        return newModel(text, language, uri, registry)
    }

    private fun newModel(
        text: String,
        languageId: String,
        uri: String?,
        registry: LanguageRegistry,
        placeholder: Boolean = false,
    ): AardinkModelHandle {
        var number = nextModel++
        // A model named by its creator may have taken a name this would give.
        while (uri == null && "inmemory://model/$number" in liveModels) number = nextModel++
        val model = AardinkModelHandle(
            uri = uri ?: "inmemory://model/$number",
            id = "\$model$number",
            registry = registry,
            initialText = text,
            initialLanguageId = languageId,
            initialLanguage = resolveLanguage(registry, languageId),
            owner = null,
            placeholder = placeholder,
        )
        if (!placeholder) {
            liveModels[model.uri] = model
            followedByServers(model)
            onDidCreateModel?.invoke(model)
        }
        return model
    }

    /** The live model with [uri], as Monaco's `getModel(uri)`, or null. */
    public fun modelByUri(uri: String): AardinkModelHandle? = liveModels[uri]

    /** Every live model, as Monaco's `getModels()`, in the order they were made. */
    public fun models(): List<AardinkModelHandle> = liveModels.values.toList()

    /**
     * Disposes [model], as Monaco's `model.dispose()`: [onWillDisposeModel] hears of it first, an
     * editor showing it then shows no model, a server following it closes it, and its background work
     * stops. Safe to call more than once.
     */
    public fun disposeModel(model: AardinkModelHandle) {
        if (model.disposed.value) return
        model.onWillDispose?.invoke()
        model.onWillDispose = null
        model.shownIn.toList().forEach { editor -> setEditorModel(editor, null) }
        model.disposed.value = true
        if (!model.placeholder) liveModels.remove(model.uri)
        followedByServers(model)
        model.onDidChangeContent = null
        model.release()
    }

    /** Whether [disposeModel] has run for [model]. */
    public fun isModelDisposed(model: AardinkModelHandle): Boolean = model.disposed.value

    /** [model]'s text. */
    public fun getModelValue(model: AardinkModelHandle): String = model.state.document.text

    /** Replaces [model]'s text and clears its undo history, as Monaco's `model.setValue`. */
    public fun setModelValue(model: AardinkModelHandle, text: String) {
        model.state.loadText(text)
    }

    /** The 1-based [line]'s text in [model], without its line break; "" for a line it does not have. */
    public fun getModelLineContent(model: AardinkModelHandle, line: Int): String {
        val document = model.state.document
        return if (line in 1..document.lineCount) document.lineText(line - 1) else ""
    }

    /**
     * What [model] is, as JSON: `{ uri, id, languageId, lineCount, versionId, alternativeVersionId,
     * disposed }`, Monaco's getters in one call.
     */
    public fun modelInfoJson(model: AardinkModelHandle): String = buildJsonObject {
        put("uri", model.uri)
        put("id", model.id)
        put("languageId", model.languageId.value)
        put("lineCount", model.state.document.lineCount)
        put("versionId", model.state.textVersion)
        put("alternativeVersionId", model.state.alternativeVersionId)
        put("disposed", model.disposed.value)
    }.toString()

    /**
     * Sets [model]'s language, as Monaco's `setModelLanguage`: the text, selections and undo history
     * stay, the editors showing it unfold, and servers take it up or let it go as the new language
     * says. An id this page does not know shows as plain text, though a server for it still follows it.
     */
    public fun setModelLanguage(model: AardinkModelHandle, languageId: String) {
        if (model.disposed.value || languageId == model.languageId.value) return
        model.languageId.value = languageId
        val language = resolveLanguage(model.registry, languageId)
        if (language.id != model.language.value.id) {
            // The same state with a new tokenizer: text, selection and undo history survive.
            model.state.tokenizer = language.tokenizer
            model.language.value = language
            model.shownIn.forEach { it.foldState.unfoldAll() }
        }
        model.shownIn.forEach { editor -> editor.options.value = editor.options.value.copy(language = languageId) }
        followedByServers(model)
    }

    /**
     * Monaco's `setModelMarkers(model, owner, markers)`: [diagnosticsJson], a JSON array of
     * [WebDiagnostic], as [owner]'s in [model], whether an editor shows it or not; see
     * [setDiagnosticsForOwner].
     */
    public fun setModelMarkersJson(model: AardinkModelHandle, owner: String, diagnosticsJson: String) {
        val list = toDiagnostics(model.state.document, parseDiagnostics(diagnosticsJson))
        if (list.isEmpty()) model.ownerDiagnostics.remove(owner) else model.ownerDiagnostics[owner] = list
    }

    /**
     * Registers [model]'s one content listener, replacing any previous one; `null` removes it. Called
     * at once for each edit, as Monaco's `onDidChangeContent`, with `{ versionId, isUndoing, isRedoing,
     * isFlush, changes }` as JSON, the changes as [onContentChange] reports them.
     */
    public fun onDidChangeModelContent(model: AardinkModelHandle, callback: ((eventJson: String) -> Unit)?) {
        model.onDidChangeContent = callback
    }

    /** Registers [model]'s one listener for [disposeModel], called before it is disposed; `null` removes it. */
    public fun onWillDisposeModel(model: AardinkModelHandle, callback: (() -> Unit)?) {
        model.onWillDispose = callback
    }

    /** Registers the one listener for each new model, editors' own included, as Monaco's `onDidCreateModel`; `null` removes it. */
    public fun onDidCreateModel(callback: ((AardinkModelHandle) -> Unit)?) {
        onDidCreateModel = callback
    }

    /** The model [handle] shows, as Monaco's `editor.getModel()`; null while it shows none. */
    public fun editorModel(handle: AardinkEditorHandle): AardinkModelHandle? = handle.model.value.takeIf { handle.hasModel.value }

    /**
     * Shows [model] in [handle], as Monaco's `editor.setModel`: the editor closes its popups and
     * unfolds, keeps its options and listeners, and calls [onDidChangeModel]. A model the editor made
     * for itself is disposed when it lets go of it. With null the editor shows no model: it is empty
     * and read-only. Save the view state first ([saveViewStateJson]) to come back to it. A model that
     * another editor shows is shown in both, as a split editor.
     *
     * @throws IllegalStateException if [model] is disposed.
     */
    public fun setEditorModel(handle: AardinkEditorHandle, model: AardinkModelHandle?) {
        if (handle.disposed.value) return
        val old = handle.model.value
        val hadModel = handle.hasModel.value
        if (model === old && hadModel) return
        if (model == null && !hadModel) return
        model?.let(::checkLive)
        val shown = model ?: handle.placeholder ?: newModel("", "plaintext", uri = null, handle.registry, placeholder = true).also {
            handle.placeholder = it
        }
        handle.stopShowing(old)
        handle.show(shown)
        handle.hasModel.value = model != null
        handle.options.value = handle.options.value.copy(language = shown.languageId.value)
        if (hadModel && old.owner === handle) {
            old.owner = null
            disposeModel(old)
        }
        handle.diff?.let(::followSides)
        handle.onDidChangeModel?.invoke(
            buildJsonObject {
                put("oldModelUrl", if (hadModel) JsonPrimitive(old.uri) else JsonNull)
                put("newModelUrl", if (model != null) JsonPrimitive(model.uri) else JsonNull)
            }.toString(),
        )
    }

    /** Refuses a model that is disposed. */
    private fun checkLive(model: AardinkModelHandle) {
        check(!model.disposed.value) { "The model ${model.uri} is disposed" }
    }

    /** Registers [handle]'s one listener for [setEditorModel], called with `{ oldModelUrl, newModelUrl }` as JSON; `null` removes it. */
    public fun onDidChangeModel(handle: AardinkEditorHandle, callback: ((eventJson: String) -> Unit)?) {
        handle.onDidChangeModel = callback
    }

    /**
     * Where [handle] is looking at its model, as Monaco's `saveViewState()`: the selections (Monaco's,
     * 1-based), the line at the top and how far into it, the horizontal scroll and the folds, as JSON,
     * or `"null"` while it shows no model. Give it to [restoreViewStateJson] after showing the model again.
     */
    public fun saveViewStateJson(handle: AardinkEditorHandle): String {
        if (!handle.hasModel.value) return "null"
        val saved = handle.state.value.saveViewState()
        return buildJsonObject {
            put("cursorState", json.encodeToJsonElement(selectionsJsonSerializer, getSelections(handle)))
            put(
                "viewState",
                buildJsonObject {
                    put("firstLine", saved.firstVisibleLine + 1)
                    put("firstLineOffset", saved.firstLineOffset)
                    put("scrollLeft", saved.scrollLeft)
                },
            )
            put("folded", buildJsonArray { saved.foldedLines.forEach { add(JsonPrimitive(it + 1)) } })
        }.toString()
    }

    /** Puts back what [saveViewStateJson] returned, as Monaco's `restoreViewState`; `"null"` or what it cannot read does nothing. */
    public fun restoreViewStateJson(handle: AardinkEditorHandle, viewStateJson: String) {
        if (!handle.hasModel.value) return
        val root = runCatching { json.parseToJsonElement(viewStateJson) }.getOrNull() as? JsonObject ?: return
        val state = handle.state.value
        val document = state.document
        val selections = (root["cursorState"] as? JsonArray)?.let {
            runCatching { json.decodeFromJsonElement(selectionsJsonSerializer, it) }.getOrNull()
        }.orEmpty().map { selection ->
            fun offset(line: Int, column: Int) =
                document.lineColToOffset((line - 1).coerceIn(0, document.lineCount - 1), (column - 1).coerceAtLeast(0))
            TextRange(
                offset(selection.selectionStartLineNumber, selection.selectionStartColumn),
                offset(selection.positionLineNumber, selection.positionColumn),
            )
        }
        val view = root["viewState"] as? JsonObject
        fun number(name: String) = (view?.get(name) as? JsonPrimitive)?.content?.toFloatOrNull()
        state.restoreViewState(
            com.aardarch.aardink.core.EditorViewState(
                selections = selections,
                firstVisibleLine = ((number("firstLine") ?: 1f).toInt() - 1).coerceAtLeast(0),
                firstLineOffset = number("firstLineOffset") ?: 0f,
                scrollLeft = number("scrollLeft") ?: 0f,
                foldedLines = (root["folded"] as? JsonArray).orEmpty().mapNotNull {
                    (it as? JsonPrimitive)?.content?.toIntOrNull()?.minus(1)
                },
            ),
        )
    }

    /**
     * Registers the one function that opens another file, for `registerEditorOpener`'s openers: called
     * with the editor a definition, a reference or a link was followed in, the target's URI (a model's,
     * where one has that name for a language server) and where in it, Monaco's `IRange` as JSON
     * (1-based, an empty range for a place); `null` removes it, and nothing opens another file then.
     */
    public fun onOpenEditor(callback: ((source: AardinkEditorHandle, uri: String, rangeJson: String) -> Unit)?) {
        onOpenEditor = callback
    }

    /** [location], in another file, to the page's opener. */
    internal fun openEditor(source: AardinkEditorHandle, location: Location) {
        val open = onOpenEditor ?: return
        val uri = modelUriForServerName(location.uri) ?: location.uri
        val line = (location.line ?: 0) + 1
        val column = (location.column ?: 0) + 1
        open(source, uri, """{"startLineNumber":$line,"startColumn":$column,"endLineNumber":$line,"endColumn":$column}""")
    }

    /** The URI of the model a language server knows as [name], for a model created without one. */
    internal fun modelUriForServerName(name: String): String? {
        if (name in liveModels) return name
        return languageServers.firstNotNullOfOrNull { it.modelNamed(name) }?.uri
    }

    /**
     * Applies [edits], Monaco's `IWorkspaceTextEdit`s (`{ resource, textEdit: { range, text } }`) grouped
     * by URI, to the live models of those URIs, each one undo step, or to none of them: false when a
     * URI is no live model's, or an edit cannot be read.
     */
    internal fun applyMonacoEdits(edits: Map<String, List<JsonObject>>): Boolean {
        val byModel = edits.entries.associate { (uri, list) ->
            val model = modelByUri(modelUriForServerName(uri) ?: uri) ?: return false
            model to list.map { textEdit ->
                TextEdit(
                    rangeIn(model.state.document, textEdit["range"]) ?: return false,
                    (textEdit["text"] as? JsonPrimitive)?.content.orEmpty(),
                )
            }
        }
        return applyToModels(byModel)
    }

    /** Replaces the original text, the modified text, or both, clearing each one's undo history, as [setValue] does. `null` leaves a side as it is. */
    public fun diffSetValues(diff: AardinkDiffHandle, original: String?, modified: String?) {
        original?.let { setValue(diff.original, it) }
        modified?.let { setValue(diff.modified, it) }
    }

    /** The changes of the last diff as a JSON array of Monaco's `ILineChange`, 1-based; empty until the first diff lands. */
    public fun diffLineChangesJson(diff: AardinkDiffHandle): String = diff.lineChangesJson

    /**
     * Moves the caret of the modified editor to the next change, or the previous, and shows it in the
     * middle, going round at either end. Returns false when there is no change.
     */
    public fun diffGoTo(diff: AardinkDiffHandle, next: Boolean): Boolean =
        diff.state.modified.execute(if (next) EditorCommand.NextChange else EditorCommand.PreviousChange)

    /**
     * Puts the original's lines of the [index]th change of [diffLineChangesJson] back in the modified
     * text, as one undo step. Returns whether the text changed: false for an index there is no change
     * at, a read-only editor, or text edited since the diff.
     */
    public fun diffRevert(diff: AardinkDiffHandle, index: Int): Boolean {
        val change = diff.state.changes.getOrNull(index) ?: return false
        val before = diff.state.modified.textVersion
        diff.state.revert(change)
        return diff.state.modified.textVersion != before
    }

    /**
     * Applies only the options in [patchJson] on top of the current ones, as [patchOptions] does for
     * one editor: the editor options to both sides, and the diff editor's own, `hideUnchangedRegions`
     * key by key.
     */
    public fun diffUpdateOptions(diff: AardinkDiffHandle, patchJson: String) {
        val patch = json.parseToJsonElement(patchJson).jsonObject
        patchOptions(diff.original, patchJson)
        patchOptions(diff.modified, patchJson)
        val current = json.encodeToJsonElement(WebDiffOptions.serializer(), diff.options.value).jsonObject
        val hidden = (current["hideUnchangedRegions"] as? JsonObject).orEmpty() + (patch["hideUnchangedRegions"] as? JsonObject).orEmpty()
        diff.options.value = json.decodeFromJsonElement(
            WebDiffOptions.serializer(),
            JsonObject(current + patch + ("hideUnchangedRegions" to JsonObject(hidden))),
        )
        diff.original.readOnlyOverride = !diff.options.value.originalEditable
    }

    /** Registers the single listener for a finished diff, replacing any previous one; `null` removes it. */
    public fun onDidUpdateDiff(diff: AardinkDiffHandle, callback: (() -> Unit)?) {
        diff.onDidUpdateDiff = callback
    }

    /** Stops the diff editor and both its editors, as [dispose] does one. Safe to call more than once. */
    public fun diffDispose(diff: AardinkDiffHandle) {
        if (diff.disposed) return
        diff.disposed = true
        diff.diffListener?.let(diff.state::removeDiffListener)
        diff.diffListener = null
        diff.onDidUpdateDiff = null
        dispose(diff.modified)
        dispose(diff.original)
    }

    /**
     * Puts an element of the editor's own in [container], filling it, so dispose() can take out all
     * Compose put in it (sometimes only after this returns) and nothing of the host's, and has Compose
     * show [content] in it once Skiko has loaded. [owner] holds the window, and is the handle whose
     * disposal ends it. [altKeys] gets the keys Compose never sees.
     */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun startViewport(
        owner: AardinkEditorHandle,
        container: Element,
        altKeys: (KeyboardEvent) -> Unit,
        content: @Composable () -> Unit,
    ) {
        val viewport = (document.createElement("div") as HTMLElement).apply {
            style.width = "100%"
            style.height = "100%"
            // The page's own nodes are placed in it.
            style.position = "relative"
            setAttribute("data-aardink-editor", "")
        }
        container.appendChild(viewport)
        // On the way down, ahead of the input element Compose has inside.
        viewport.addEventListener("keydown", { event -> if (!owner.webWidgets.holds(event.target)) altKeys(event as KeyboardEvent) }, true)
        // Compose builds the viewport once Skiko has loaded, on the same promise, which can be after
        // dispose(): an editor disposed by then is never started, so Skia does not set up WebGL on
        // a canvas that has left the page, which can fail and throw where nothing catches it.
        @OptIn(InternalSkikoApi::class)
        val _ = awaitSkiko.then {
            if (!owner.disposed.value) {
                ComposeViewport(viewport) {
                    val disposeWindow = composeWindowDisposal()
                    val keyboard = LocalSoftwareKeyboardController.current
                    val focusManager = LocalFocusManager.current
                    val contentFocus = remember { FocusRequester() }
                    if (owner.disposeWindow == null) {
                        owner.disposeWindow = disposeWindow
                        // Disposed between being started and composed: not from inside the
                        // composition, which disposing the window would close under itself.
                        if (owner.disposed.value) afterThisTask { disposeEditorWindow(owner, viewport) }
                        followPageFocus(owner, viewport, focusManager, contentFocus, keyboard)
                    }
                    if (!owner.disposed.value) Box(Modifier.fillMaxSize().focusRequester(contentFocus).focusGroup()) { content() }
                }
            }
            null
        }
        owner.viewportElement = viewport
        owner.stopFollowingSize = followSize(viewport)
    }

    /** The editor's current text. */
    public fun getValue(handle: AardinkEditorHandle): String = handle.state.value.document.text

    /**
     * Replaces the whole text and clears undo history, like Monaco's `setValue`. Fires `onChange`.
     * For a replacement the user can undo, use [replaceValue]. With no model shown, nothing happens.
     */
    public fun setValue(handle: AardinkEditorHandle, text: String) {
        if (handle.hasModel.value) handle.state.value.loadText(text)
    }

    /**
     * Replaces the whole text with [text] as one undo step, keeping the history, unlike [setValue]:
     * for a rewrite the user should be able to undo, such as an assistant's. Only what differs
     * changes, so carets, folds and diagnostics in unchanged text stay where they are. Reported to
     * [onContentChange] as an `"edit"` with a new version; [undo] brings the old text back, and
     * [getAlternativeVersionId] to its value then. Works in a read-only editor, as [setValue] does.
     * Returns whether the text changed.
     */
    public fun replaceValue(handle: AardinkEditorHandle, text: String): Boolean =
        handle.hasModel.value && handle.state.value.replaceText(text)

    /**
     * Applies [edits] as one undo step, keeping the history, as Monaco's `executeEdits`: each is
     * reduced to the characters it really changes, so carets, folds and diagnostics elsewhere stay
     * put (see [CodeEditorState.executeEdits]). Afterwards the selections are [endSelections] when
     * given (positions in the text after the edits, as Monaco's `endCursorState`), else carried
     * through the edits. Reported to [onContentChange] as an `"edit"`.
     *
     * Returns false, changing nothing, in a read-only editor (as Monaco's does); true otherwise,
     * also when the edits left the text as it was.
     *
     * @throws IllegalArgumentException if two edits overlap.
     */
    public fun executeEdits(handle: AardinkEditorHandle, edits: List<WebEdit>, endSelections: List<WebSelection>? = null): Boolean {
        if (handle.options.value.readOnly || handle.readOnlyOverride || !handle.hasModel.value) return false
        val state = handle.state.value
        val document = state.document
        val textEdits = edits.map { edit ->
            val range = edit.range
            val a = offsetOf(document, range.startLineNumber, range.startColumn)
            val b = offsetOf(document, range.endLineNumber, range.endColumn)
            TextEdit(minOf(a, b) until maxOf(a, b), edit.text.orEmpty())
        }
        // As in Monaco, the end selections are positions in the text after the edits. Edits that
        // overlap have no such text; executeEdits below refuses them.
        val selections = endSelections?.takeIf { it.isNotEmpty() }?.let { wanted ->
            textAfter(document, textEdits)?.let(::CodeDocument)?.let { after ->
                wanted.map {
                    TextRange(
                        offsetOf(after, it.selectionStartLineNumber, it.selectionStartColumn),
                        offsetOf(after, it.positionLineNumber, it.positionColumn),
                    )
                }
            }
        }
        state.executeEdits(textEdits, selections)
        return true
    }

    /**
     * The text of [document] after [edits], applied as [CodeEditorState.executeEdits] applies them
     * (inserts at one offset in their order, before a replacement starting there); null when two
     * of them overlap.
     */
    private fun textAfter(document: CodeDocument, edits: List<TextEdit>): String? {
        val changes = edits.map { edit ->
            val start = edit.range.first.coerceIn(0, document.length)
            Triple(start, (edit.range.last + 1).coerceIn(start, document.length), edit.newText)
        }.sortedWith(compareBy({ it.first }, { it.second }))
        val text = StringBuilder()
        var at = 0
        for ((start, end, newText) in changes) {
            if (start < at) return null
            text.appendRange(document, at, start).append(newText)
            at = end
        }
        return text.appendRange(document, at, document.length).toString()
    }

    /**
     * [executeEdits] from a JSON array of [WebEdit] and a JSON array of [WebSelection] or `null`.
     *
     * @throws IllegalArgumentException for JSON that is not that, or edits that overlap.
     */
    public fun executeEditsJson(handle: AardinkEditorHandle, editsJson: String, endSelectionsJson: String = "null"): Boolean = executeEdits(
        handle,
        json.decodeFromString(editsJsonSerializer, editsJson),
        json.decodeFromString(selectionsJsonSerializer.nullable, endSelectionsJson),
    )

    /**
     * The offset of a 1-based [line] and [column] in [document], as Monaco validates a position: a
     * line before the first is the start of the document, one after the last its end, and a column
     * past the end of its line that line's end.
     */
    private fun offsetOf(document: CodeDocument, line: Int, column: Int): Int = when {
        line < 1 -> 0
        line > document.lineCount -> document.length
        else -> document.lineColToOffset(line - 1, (column - 1).coerceAtLeast(0))
    }

    /** The options currently in effect. */
    public fun currentOptions(handle: AardinkEditorHandle): WebEditorOptions = handle.options.value

    /**
     * Replaces every option. Changing [WebEditorOptions.language] sets the shown model's language,
     * as [setModelLanguage] does: the text, the selection and the undo history stay.
     */
    public fun updateOptions(handle: AardinkEditorHandle, options: WebEditorOptions) {
        val languageChanged = options.language != handle.options.value.language
        handle.options.value = options
        if (languageChanged && handle.hasModel.value) setModelLanguage(handle.model.value, options.language)
    }

    /** Every connection takes up or lets go of [model], as its language and life now say. */
    private fun followedByServers(model: AardinkModelHandle) {
        if (model.placeholder) return
        languageServers.toList().forEach { it.follow(model) }
    }

    /**
     * Applies only the options present in [patchJson] (a JSON object of [WebEditorOptions]
     * fields) on top of the current ones — the shape of Monaco's `updateOptions(partial)`.
     * Unknown keys are ignored.
     */
    public fun patchOptions(handle: AardinkEditorHandle, patchJson: String) {
        val current = json.encodeToJsonElement(handle.options.value).jsonObject
        val patch = json.parseToJsonElement(patchJson).jsonObject
        updateOptions(handle, json.decodeFromJsonElement(WebEditorOptions.serializer(), JsonObject(current + patch)))
    }

    /** Parses a JSON object of [WebEditorOptions] fields; missing fields take their defaults. */
    public fun parseOptions(optionsJson: String): WebEditorOptions = json.decodeFromString(WebEditorOptions.serializer(), optionsJson)

    /**
     * Registers the single content listener, replacing any previous one; `null` removes it.
     * Called with the full text after every change, typed or programmatic, once per frame at most.
     */
    public fun onChange(handle: AardinkEditorHandle, callback: ((String) -> Unit)?) {
        handle.onChange = callback
    }

    /**
     * Registers the single detailed content listener, replacing any previous one; `null` removes it.
     * Called with the full text after every change, as [onChange] is, with the text's version
     * (Monaco's `versionId`: it goes up with every change), what the change was (`"edit"`,
     * `"undo"`, `"redo"` or `"flush"`, the whole text replaced, as by [setValue]) and a JSON array
     * of the changes since the last call, in Monaco's `IModelContentChange` shape:
     * `{ range, rangeOffset, rangeLength, text }`, `range` 1-based with an exclusive end, in the
     * text as it was just before that change. Apply them in order to the previous text and you
     * have this one. Several edits within one frame are reported together.
     */
    public fun onContentChange(
        handle: AardinkEditorHandle,
        callback: ((text: String, versionId: Int, kind: String, changesJson: String) -> Unit)?,
    ) {
        handle.onContentChange = callback
    }

    /**
     * Registers the single selection listener, replacing any previous one; `null` removes it.
     * Called whenever the selections change, with JSON `{ selections, reason, source }`:
     * `selections` as [getSelections] gives them, the primary first; `reason` one of `"keyboard"`,
     * `"pointer"`, `"edit"`, `"undo"`, `"redo"`, `"flush"` and `"api"`; `source` Monaco's
     * `"keyboard"`, `"mouse"`, `"api"` or `"model"` (an edit moved them).
     */
    public fun onSelectionChange(handle: AardinkEditorHandle, callback: ((eventJson: String) -> Unit)?) {
        handle.onSelectionChange = callback
    }

    /** Registers the single focus listener, replacing any previous one: true when the text gains the keyboard focus, false when it loses it. */
    public fun onFocusChange(handle: AardinkEditorHandle, callback: ((focused: Boolean) -> Unit)?) {
        handle.onFocusChange = callback
    }

    /** The primary caret, 1-based, as Monaco's `getPosition`. */
    public fun getPosition(handle: AardinkEditorHandle): WebPosition {
        val document = handle.state.value.document
        val (line, column) = document.offsetToLineCol(handle.state.value.selection.end)
        return WebPosition(line + 1, column + 1)
    }

    /** [getPosition] as JSON. */
    public fun getPositionJson(handle: AardinkEditorHandle): String = json.encodeToString(WebPosition.serializer(), getPosition(handle))

    /**
     * Places a single caret at a 1-based [line] and [column], clamped to the document, as Monaco's
     * `setPosition`; it does not scroll (see [navigateTo] for that).
     */
    public fun setPosition(handle: AardinkEditorHandle, line: Int, column: Int) {
        val state = handle.state.value
        state.selection = TextRange(offsetOf(state.document, line, column))
    }

    // ── Commands and actions, as Monaco's trigger, addCommand, addAction and getAction ─────

    /**
     * Runs an action by its id, as Monaco's `trigger(source, handlerId, payload)`: one the host
     * added with [addAction] or [addCommand], or one of the editor's own by Monaco's id
     * (`editor.action.formatDocument`, `editor.action.marker.next`, `editor.foldLevel2`, ...).
     * `editor.action.insertSnippet` takes [payloadJson] `{ "snippet": "..." }`. Returns whether it
     * ran.
     */
    public fun trigger(handle: AardinkEditorHandle, actionId: String, payloadJson: String? = null): Boolean {
        handle.hostActions.lastOrNull { it.id == actionId }?.let {
            it.run()
            return true
        }
        // Monaco's ids for its diff viewer open the viewer in the screen-reader mode, and move to the
        // next or previous change otherwise, as in 0.12.
        if (actionId in DIFF_VIEWER_ACTIONS && handle.options.value.accessibilitySupport.lowercase() == "on") {
            val state = handle.state.value
            val step = if (actionId.endsWith("next")) EditorCommand.NextChange else EditorCommand.PreviousChange
            if (!state.canExecute(EditorCommand.ShowAccessibleDiffViewer)) return false
            state.execute(step)
            return state.execute(EditorCommand.ShowAccessibleDiffViewer)
        }
        val command = if (actionId == "editor.action.insertSnippet") {
            val payload = payloadJson?.let { runCatching { json.parseToJsonElement(it) }.getOrNull() } as? JsonObject
            val snippet = (payload?.get("snippet") as? kotlinx.serialization.json.JsonPrimitive)?.content ?: return false
            EditorCommand.InsertSnippet(snippet)
        } else {
            MonacoActions.command(actionId) ?: return false
        }
        return handle.state.value.execute(command)
    }

    /** Whether [trigger] would run [actionId] now: Monaco's `IEditorAction.isSupported`. */
    public fun canTrigger(handle: AardinkEditorHandle, actionId: String): Boolean = handle.hostActions.any { it.id == actionId } ||
        (MonacoActions.command(actionId)?.let { handle.state.value.canExecute(it) } ?: false)

    /** The label of an action by its id, the host's or the editor's own; null for an id neither has. */
    public fun actionLabel(handle: AardinkEditorHandle, actionId: String): String? =
        handle.hostActions.lastOrNull { it.id == actionId }?.label
            ?: MonacoActions.label(actionId, webStrings(handle.options.value.locale, null))

    /**
     * Adds an action, as Monaco's `addAction`: [run] is called by [trigger], by any of
     * [keybindings] while the editor has the focus (see [addCommand] for their form; ones it
     * cannot read are skipped), from the command palette, and from the right-click menu when
     * [inContextMenu]. Adding an id again replaces it.
     */
    public fun addAction(
        handle: AardinkEditorHandle,
        id: String,
        label: String,
        keybindings: List<String>,
        inContextMenu: Boolean,
        run: () -> Unit,
    ) {
        handle.hostActions.removeAll { it.id == id }
        handle.hostActions += WebAction(id, label, keybindings.mapNotNull(::parseKeybinding), inContextMenu, inPalette = true, run = run)
    }

    /** Removes an action [addAction] or [addCommand] added. */
    public fun removeAction(handle: AardinkEditorHandle, id: String) {
        handle.hostActions.removeAll { it.id == id }
    }

    /**
     * Binds a key to [run] while the editor has the focus, ahead of the editor's own binding for
     * it, as Monaco's `addCommand`. [keybinding] is text, `"CtrlCmd+S"`, `"Shift+Alt+F"`, `"F8"`
     * (`CtrlCmd` is Cmd on macOS and Ctrl elsewhere, `Ctrl` is Ctrl everywhere), or Monaco's
     * `KeyMod | KeyCode` number for a letter, digit, function, navigation or punctuation key. A
     * chord of two keys is `"CtrlCmd+K CtrlCmd+S"`, or Monaco's `KeyMod.chord(...)`; its first key
     * then starts the host's chords only, not the editor's own with the same first key.
     * Returns the command's id, for [trigger] and [removeAction]; null for a key it cannot read.
     */
    public fun addCommand(handle: AardinkEditorHandle, keybinding: String, run: () -> Unit): String? {
        val chord = parseKeybinding(keybinding) ?: return null
        val id = "aardink.command.${handle.nextCommandId++}"
        handle.hostActions += WebAction(id, id, listOf(chord), inContextMenu = false, inPalette = false, run = run)
        return id
    }

    /** Scrolls a 1-based [line] into view, to the middle when [center], without moving the caret: Monaco's `revealLine` and `revealLineInCenter`. */
    public fun revealLine(handle: AardinkEditorHandle, line: Int, center: Boolean = false) {
        val state = handle.state.value
        val document = state.document
        state.execute(EditorCommand.Reveal(document.lineStart((line - 1).coerceIn(0, document.lineCount - 1)), center))
    }

    /** Scrolls a 1-based position into view, to the middle when [center], without moving the caret: Monaco's `revealRange` by its start. */
    public fun revealPosition(handle: AardinkEditorHandle, line: Int, column: Int, center: Boolean = false) {
        val state = handle.state.value
        state.execute(EditorCommand.Reveal(offsetOf(state.document, line, column), center))
    }

    /** The changes reported to [onContentChange], as JSON in Monaco's shape. */
    internal fun contentChangesJson(changes: List<ContentChange>): String = buildJsonArray {
        for (change in changes) {
            addJsonObject {
                put(
                    "range",
                    buildJsonObject {
                        put("startLineNumber", change.startLine + 1)
                        put("startColumn", change.startColumn + 1)
                        put("endLineNumber", change.oldEndLine + 1)
                        put("endColumn", change.oldEndColumn + 1)
                    },
                )
                put("rangeOffset", change.offset)
                put("rangeLength", change.deletedLength)
                put("text", change.insertedText)
            }
        }
    }.toString()

    /** What [onSelectionChange] is called with. */
    internal fun selectionEventJson(handle: AardinkEditorHandle, reason: SelectionChangeReason): String = buildJsonObject {
        put("selections", json.encodeToJsonElement(selectionsJsonSerializer, getSelections(handle)))
        put("reason", reason.name.lowercase())
        put(
            "source",
            when (reason) {
                SelectionChangeReason.Keyboard -> "keyboard"
                SelectionChangeReason.Pointer -> "mouse"
                SelectionChangeReason.Api -> "api"
                else -> "model"
            },
        )
    }.toString()

    /** Registers the single caret listener (1-based line and column), replacing any previous one. */
    public fun onCursorChange(handle: AardinkEditorHandle, callback: ((line: Int, column: Int) -> Unit)?) {
        handle.onCursorChange = callback
    }

    /**
     * Shows the host's [diagnostics] as squiggles and gutter markers in place of the language's
     * own; `null` goes back to the language's own. Either way they move along with the text as
     * it is edited, until the next list.
     */
    public fun setDiagnostics(handle: AardinkEditorHandle, diagnostics: List<WebDiagnostic>?) {
        handle.diagnostics.value = diagnostics?.let { toDiagnostics(handle.state.value.document, it) }
    }

    /** [diagnostics] addressed to [document]; ones starting on lines it does not have are dropped. */
    internal fun toDiagnostics(document: CodeDocument, diagnostics: List<WebDiagnostic>): List<Diagnostic> = diagnostics.mapNotNull { web ->
        if (web.line < 1 || web.line > document.lineCount) return@mapNotNull null
        val line = web.line - 1
        val endLine = ((web.endLineNumber ?: web.line) - 1).coerceIn(line, document.lineCount - 1)
        val start = document.lineColToOffset(line, web.startColumn - 1)
        val endExclusive = document.lineColToOffset(endLine, web.endColumn - 1)
        Diagnostic(
            // Diagnostic.range is inclusive of its last character; a zero-width marker still
            // gets one character so it stays visible.
            range = start..maxOf(start, endExclusive - 1),
            message = web.message,
            severity = when (web.severity.lowercase()) {
                "error" -> DiagnosticSeverity.Error
                "warning" -> DiagnosticSeverity.Warning
                "hint" -> DiagnosticSeverity.Hint
                else -> DiagnosticSeverity.Info
            },
            source = web.source,
            code = web.code,
            codeDescription = web.codeHref?.let { CodeDescription(it) },
            tags = web.tags.orEmpty().mapNotNullTo(mutableSetOf()) {
                when (it) {
                    1 -> DiagnosticTag.Unnecessary
                    2 -> DiagnosticTag.Deprecated
                    else -> null
                }
            },
            relatedInformation = web.relatedInformation.orEmpty().map {
                DiagnosticRelatedInformation(Location(it.resource, IntRange.EMPTY, it.startLineNumber - 1, it.startColumn - 1), it.message)
            },
        )
    }

    /** A JSON array of [WebDiagnostic]; empty when it is not one. */
    internal fun parseDiagnostics(diagnosticsJson: String): List<WebDiagnostic> =
        runCatching { json.decodeFromString(diagnosticsJsonSerializer, diagnosticsJson) }.getOrDefault(emptyList())

    /** Parses a JSON array of [WebDiagnostic], or `null`, and shows it; see [setDiagnostics]. */
    public fun setDiagnosticsJson(handle: AardinkEditorHandle, diagnosticsJson: String) {
        setDiagnostics(handle, json.decodeFromString(diagnosticsJsonSerializer.nullable, diagnosticsJson))
    }

    /**
     * Monaco's `setModelMarkers(model, owner, markers)`: [diagnostics] as [owner]'s, in place of what
     * that owner had, shown together with every other owner's and the language's own. An empty list
     * removes the owner. The owner `"language"` stands for the language's own: setting it replaces
     * them. Separate from [setDiagnostics], which replaces everything.
     */
    public fun setDiagnosticsForOwner(handle: AardinkEditorHandle, owner: String, diagnostics: List<WebDiagnostic>) {
        val list = toDiagnostics(handle.state.value.document, diagnostics)
        if (list.isEmpty()) handle.ownerDiagnostics.remove(owner) else handle.ownerDiagnostics[owner] = list
    }

    /** [setDiagnosticsForOwner] from a JSON array of [WebDiagnostic]. */
    public fun setDiagnosticsForOwnerJson(handle: AardinkEditorHandle, owner: String, diagnosticsJson: String) {
        setDiagnosticsForOwner(handle, owner, parseDiagnostics(diagnosticsJson))
    }

    // ── The view ─────────────────────────────────────────────────────────────

    /** The lines on screen, Monaco's `getVisibleRanges`: a JSON array of one [WebRange], 1-based. */
    public fun getVisibleRangesJson(handle: AardinkEditorHandle): String {
        val state = handle.state.value
        val viewport = state.viewport
        val document = state.document
        val last = viewport.lastVisibleLine.coerceIn(0, document.lineCount - 1)
        val range = WebRange(viewport.firstVisibleLine + 1, 1, last + 1, document.lineEnd(last) - document.lineStart(last) + 1)
        return json.encodeToString(rangesJsonSerializer, listOf(range))
    }

    /** How far the text is scrolled down, in CSS pixels: Monaco's `getScrollTop`. */
    public fun getScrollTop(handle: AardinkEditorHandle): Double = handle.state.value.viewport.scrollTop.toDouble()

    /** Scrolls the text so [top] (CSS pixels) is at the top of the view: Monaco's `setScrollTop`. */
    public fun setScrollTop(handle: AardinkEditorHandle, top: Double) {
        handle.state.value.execute(EditorCommand.ScrollTo(top.toFloat()))
    }

    /** The height of all the text, in CSS pixels: Monaco's `getScrollHeight`. */
    public fun getScrollHeight(handle: AardinkEditorHandle): Double = handle.state.value.viewport.contentHeight.toDouble()

    /**
     * Registers the single scroll listener, replacing any previous one: called with JSON
     * `{ scrollTop, scrollLeft, scrollHeight }` (CSS pixels) as the text scrolls, as Monaco's
     * `onDidScrollChange`.
     */
    public fun onScrollChange(handle: AardinkEditorHandle, callback: ((String) -> Unit)?) {
        handle.onScrollChange = callback
    }

    /**
     * Registers the single link listener, replacing any previous one; `null` removes it. Called with
     * the target of every link opened in the editor, by Ctrl/Cmd+click in the text or a click in a
     * hover, signature help or completion card, and whatever its scheme: a target can come from a
     * language server, so a listener decides for itself what is safe to follow. With no listener,
     * `http` and `https` links open in a new tab with `noopener`, and anything else does nothing.
     */
    public fun onOpenLink(handle: AardinkEditorHandle, callback: ((target: String) -> Unit)?) {
        handle.onOpenLink = callback
    }

    /**
     * Registers the single workspace search listener, replacing any previous one; `null` removes
     * it. Called by Ctrl/Cmd+Shift+F, the find panel's "Search all files" button and
     * `trigger('workbench.action.findInFiles')`, with JSON as VS Code's Find in Files takes it:
     * `{ query, isRegex, isCaseSensitive, matchWholeWord }`, the query being the selection on one
     * line, else the find panel's. With no listener the key is left to the page.
     */
    public fun onSearchWorkspace(handle: AardinkEditorHandle, callback: ((json: String) -> Unit)?) {
        handle.onSearchWorkspace.value = callback
    }

    /** What the editor does with a link: see [onOpenLink]. */
    internal fun openLink(handle: AardinkEditorHandle, target: String) {
        val listener = handle.onOpenLink
        when {
            listener != null -> listener(target)
            opensInNewTab(target) -> openNewTab(target)
        }
    }

    /**
     * Monaco's `layout()`: the editor measures its container again now. It follows the container's
     * size by itself, so this is only needed when something it cannot see moved it.
     */
    public fun layout(handle: AardinkEditorHandle) {
        if (!handle.disposed.value) dispatchResize()
    }

    /**
     * Registers the single diagnostics listener, replacing any previous one; `null` removes it.
     * Called with a JSON array of [WebDiagnostic] each time the language's own diagnostics are
     * collected: 500 ms after the editor appears, and after each pause in typing. Not called while
     * the host's list from [setDiagnostics] is shown.
     */
    public fun onDiagnosticsChange(handle: AardinkEditorHandle, callback: ((String) -> Unit)?) {
        handle.onDiagnosticsChange = callback
    }

    /**
     * Collects the language's own diagnostics again at once, without waiting for an edit: for when
     * what a registered language's diagnostics provider depends on outside the text has changed
     * (another file, a setting). They reach [onDiagnosticsChange] as usual. Does nothing while the
     * host's list from [setDiagnostics] is shown.
     */
    public fun revalidate(handle: AardinkEditorHandle) {
        handle.revalidations.intValue++
        handle.state.value.revalidate()
    }

    // ── Decorations ──────────────────────────────────────────────────────────

    /**
     * Shows [decorationsJson], a JSON array of Monaco's `IModelDeltaDecoration` (`{ range, options }`),
     * as [owner]'s decorations, in place of what that owner had; other owners' stay. The options
     * read are Monaco's `isWholeLine`, `hoverMessage` (a string, `{ value }` or an array of them),
     * `overviewRuler.color`, `minimap.color`, and `before` and `after` (`{ content }`, of which only
     * `content` is read), and, where Monaco takes a CSS class instead, `backgroundColor`,
     * `borderColor`, `underlineColor`, `gutterColor` and `inlineColor` as CSS hex colours (`#rgb`,
     * `#rgba`, `#rrggbb`, `#rrggbbaa`). `glyphMarginClassName` is a class: an element with it is kept in
     * the gutter's lane for glyphs, on each line of the range. The ranges follow the edits made after, and the text with
     * them. The npm package's `deltaDecorations` and `createDecorationsCollection` are built on this.
     */
    public fun setDecorationsJson(handle: AardinkEditorHandle, owner: String, decorationsJson: String) {
        val state = handle.state.value
        val list = (parsedJson(decorationsJson) as? JsonArray).orEmpty().mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val range =
                (item["range"] as? JsonObject)?.let { runCatching { json.decodeFromJsonElement(WebRange.serializer(), it) }.getOrNull() }
                    ?: return@mapNotNull null
            val options = item["options"] as? JsonObject ?: JsonObject(emptyMap())
            val exclusive = rangeOf(state.document, range)
            Decoration(exclusive, decorationStyle(options))
        }
        state.setDecorations(owner, list)
        val model = handle.model.value
        val glyphs = if (list.any { it.style.gutterGlyph != null }) model.glyphOwners.add(owner) else model.glyphOwners.remove(owner)
        if (glyphs || owner in model.glyphOwners) model.shownIn.forEach { it.webWidgets.placeGlyphs() }
    }

    // ── The page's own nodes ─────────────────────────────────────────────────

    /**
     * Shows [node] in rows of its own under the 1-based line [afterLine], or over the first line for 0, as
     * a view zone of Monaco's `changeViewZones`. It is as high as [height] says, in CSS pixels, or without
     * it in [lines] of text, and as wide as the text area. It follows its line through edits, stays when
     * the text is replaced as a whole, and goes when the editor shows another model. Returns its id, for
     * [layoutViewZone] and [removeViewZone].
     *
     * The node lies over the editor's canvas, so what the editor draws over its text, such as the
     * completion list, is under it. On a side of a diff editor nothing is shown.
     */
    public fun addViewZone(handle: AardinkEditorHandle, node: HTMLElement, afterLine: Int, height: Double?, lines: Double): String =
        handle.webWidgets.addZone(node, afterLine, height, lines)

    /** Gives the zone [id] another line or height, as Monaco's `layoutZone`. */
    public fun layoutViewZone(handle: AardinkEditorHandle, id: String, afterLine: Int, height: Double?, lines: Double) {
        handle.webWidgets.layoutZone(id, afterLine, height, lines)
    }

    /** Takes the zone [id] out, as Monaco's `removeZone`. */
    public fun removeViewZone(handle: AardinkEditorHandle, id: String) {
        handle.webWidgets.remove(WebWidgets.ZONE + id)
    }

    /**
     * Shows [node] over the text at a 1-based position, as Monaco's `addContentWidget`, or moves the one
     * that has [id]. [placement] is `"above"`, `"below"`, `"exact"`, or `""` to hide it.
     */
    public fun setContentWidget(handle: AardinkEditorHandle, id: String, node: HTMLElement, line: Int, column: Int, placement: String) {
        handle.webWidgets.setContentWidget(id, node, line, column, placement)
    }

    /** Takes the content widget [id] out. */
    public fun removeContentWidget(handle: AardinkEditorHandle, id: String) {
        handle.webWidgets.remove(WebWidgets.CONTENT + id)
    }

    /**
     * Shows [node] over the editor, as Monaco's `addOverlayWidget`: in a [corner], `"topRight"`,
     * `"bottomRight"` or `"topCenter"`, or for `""` where its own style puts it.
     */
    public fun setOverlayWidget(handle: AardinkEditorHandle, id: String, node: HTMLElement, corner: String) {
        handle.webWidgets.setOverlayWidget(id, node, corner)
    }

    /** Takes the overlay widget [id] out. */
    public fun removeOverlayWidget(handle: AardinkEditorHandle, id: String) {
        handle.webWidgets.remove(WebWidgets.OVERLAY + id)
    }

    /** Shows [node] in the gutter's lane for glyphs, on the 1-based [line], as Monaco's `addGlyphMarginWidget`. */
    public fun setGlyphMarginWidget(handle: AardinkEditorHandle, id: String, node: HTMLElement, line: Int) {
        handle.webWidgets.setGlyphWidget(id, node, line)
    }

    /** Takes the glyph margin widget [id] out. */
    public fun removeGlyphMarginWidget(handle: AardinkEditorHandle, id: String) {
        handle.webWidgets.removeGlyphWidget(id)
    }

    /**
     * What is at a point of the editor, in CSS pixels from its top left corner, as Monaco's `IMouseTarget`
     * in JSON: `{ type, position, range, detail }`, `type` one of Monaco's `MouseTargetType` numbers.
     * `"null"` outside the editor, and on a side of a diff editor.
     */
    public fun targetAtJson(handle: AardinkEditorHandle, x: Double, y: Double): String = handle.webWidgets.targetJson(x, y)

    /** Whether a key pressed now goes to the text of [handle]'s editor, and not to a menu, a dialog or the find panel. */
    public fun textHasKeys(handle: AardinkEditorHandle): Boolean =
        if (handle.diff == null) handle.webWidgets.widgets.textHasKeys && !handle.goToLineShown else handle.state.value.isFocused

    /** The element [handle]'s editor is in, for the page's own event listeners; a diff editor's two sides share one. */
    public fun elementOf(handle: AardinkEditorHandle): HTMLElement? = (handle.diff?.modified ?: handle).viewportElement

    /**
     * Registers the single paste listener, replacing any previous one; `null` removes it. Called after a
     * paste with JSON `{ text, ranges }`, the ranges it went to, one for each caret.
     */
    public fun onDidPaste(handle: AardinkEditorHandle, callback: ((eventJson: String) -> Unit)?) {
        handle.onPaste = callback
    }

    internal fun pasteJson(handle: AardinkEditorHandle, event: PasteEvent): String = buildJsonObject {
        val document = handle.state.value.document
        put("text", event.text)
        put("ranges", json.encodeToJsonElement(rangesJsonSerializer, event.ranges.map { webRange(document, it) }))
    }.toString()

    /** [owner]'s decorations' ranges as they are now, a JSON array of [WebRange] in the order they were set. */
    public fun getDecorationRangesJson(handle: AardinkEditorHandle, owner: String): String {
        val state = handle.state.value
        val ranges = state.decorations(owner).map { webRange(state.document, it.range) }
        return json.encodeToString(rangesJsonSerializer, ranges)
    }

    private fun decorationStyle(options: JsonObject): DecorationStyle {
        fun color(key: String): Color = (options[key] as? JsonPrimitive)?.contentOrNull?.let(::cssHexColor) ?: Color.Unspecified
        fun nestedColor(key: String): Color =
            ((options[key] as? JsonObject)?.get("color") as? JsonPrimitive)?.contentOrNull?.let(::cssHexColor) ?: Color.Unspecified
        fun content(key: String): String? = ((options[key] as? JsonObject)?.get("content") as? JsonPrimitive)?.contentOrNull
        val hover = options["hoverMessage"]
        val message = when (hover) {
            is JsonPrimitive -> hover.contentOrNull

            is JsonObject -> (hover["value"] as? JsonPrimitive)?.contentOrNull

            is JsonArray ->
                hover
                    .mapNotNull {
                        (it as? JsonPrimitive)?.contentOrNull
                            ?: ((it as? JsonObject)?.get("value") as? JsonPrimitive)?.contentOrNull
                    }
                    .joinToString("\n")
                    .takeIf { it.isNotEmpty() }

            else -> null
        }
        return DecorationStyle(
            background = color("backgroundColor"),
            underline = color("underlineColor"),
            border = color("borderColor"),
            wholeLine = (options["isWholeLine"] as? JsonPrimitive)?.booleanOrNull == true,
            gutterColor = color("gutterColor"),
            minimapColor = nestedColor("minimap"),
            overviewRulerColor = nestedColor("overviewRuler"),
            hoverMessage = message,
            before = content("before"),
            after = content("after"),
            inlineColor = color("inlineColor"),
            gutterGlyph = (options["glyphMarginClassName"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                ?.let { GutterGlyph(WebGlyph(className = it)) },
        )
    }

    private val rangesJsonSerializer = kotlinx.serialization.builtins.ListSerializer(WebRange.serializer())

    private fun parsedJson(text: String): JsonElement? = runCatching { json.parseToJsonElement(text) }.getOrNull()

    // ── Document symbols ─────────────────────────────────────────────────────

    /**
     * The document's symbols as the language's service last described them (its built-in one, or a
     * registered language's `provideDocumentSymbols`), as a JSON array of [WebDocumentSymbol]: a
     * tree in document order, its ranges moved along with the edits since. Empty until the first
     * answer, about 300 ms after the editor appears and after each pause in typing.
     */
    public fun getDocumentSymbolsJson(handle: AardinkEditorHandle): String {
        val state = handle.state.value
        return json.encodeToString(symbolsJsonSerializer, toWebSymbols(state.document, state.symbols))
    }

    /**
     * The symbols that hold the 1-based [line] and [column], outermost first, as a JSON array of
     * [WebDocumentSymbol] (each with its children): the element the caret is in, its parent and up.
     * How a host maps the caret to what the text describes.
     */
    public fun getSymbolPathAtJson(handle: AardinkEditorHandle, line: Int, column: Int): String {
        val state = handle.state.value
        val path = state.symbolPathAt(offsetOf(state.document, line, column))
        return json.encodeToString(symbolsJsonSerializer, toWebSymbols(state.document, path))
    }

    /**
     * A JSON array of Monaco's `IColorInformation` (`{ range, color: { red, green, blue, alpha } }`,
     * channels 0 to 1) as colours in [document]; those it cannot read are left out.
     */
    internal fun parseColors(document: CodeDocument, colorsJson: String): List<ColorInfo> =
        (parsedJson(colorsJson) as? JsonArray).orEmpty().mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val range =
                (item["range"] as? JsonObject)?.let { runCatching { json.decodeFromJsonElement(WebRange.serializer(), it) }.getOrNull() }
                    ?: return@mapNotNull null
            val color = item["color"] as? JsonObject ?: return@mapNotNull null
            fun channel(key: String, default: Float? = null): Float? =
                ((color[key] as? JsonPrimitive)?.contentOrNull?.toFloatOrNull() ?: default)?.coerceIn(0f, 1f)
            val red = channel("red") ?: return@mapNotNull null
            val green = channel("green") ?: return@mapNotNull null
            val blue = channel("blue") ?: return@mapNotNull null
            val alpha = channel("alpha", 1f)!!
            val offsets = rangeOf(document, range)
            if (offsets.isEmpty()) return@mapNotNull null
            ColorInfo(offsets, Color(red, green, blue, alpha))
        }

    /**
     * A JSON array of Monaco's `TextEdit`, `{ range, text }` (`text` null or absent deletes), as
     * edits of [document]; those it cannot read are left out.
     */
    internal fun parseTextEdits(document: CodeDocument, editsJson: String): List<TextEdit> =
        (parsedJson(editsJson) as? JsonArray).orEmpty().mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val range = item["range"]?.let { runCatching { json.decodeFromJsonElement(WebRange.serializer(), it) }.getOrNull() }
                ?: return@mapNotNull null
            val text = (item["text"] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
            TextEdit(rangeOf(document, range), text)
        }

    /** [diagnostics] as a JSON array, for a code action provider's `markers`. */
    internal fun diagnosticsJson(diagnostics: List<WebDiagnostic>): String = json.encodeToString(diagnosticsJsonSerializer, diagnostics)

    /** An inclusive [range] of [document] as a [WebRange] in JSON, for a provider asked about one. */
    internal fun rangeJson(document: CodeDocument, range: IntRange): String =
        json.encodeToString(WebRange.serializer(), webRange(document, range))

    /**
     * A JSON array of `{ position: { lineNumber, column }, label, tooltip? }` (Monaco's position, 1-based) as
     * hints in [document]; those it cannot read are left out.
     */
    internal fun parseInlayHints(document: CodeDocument, hintsJson: String): List<InlayHint> =
        (parsedJson(hintsJson) as? JsonArray).orEmpty().mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val position = item["position"]?.let { runCatching { json.decodeFromJsonElement(WebPosition.serializer(), it) }.getOrNull() }
                ?: return@mapNotNull null
            val label = (item["label"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
            // Monaco's `string | IMarkdownString`: a string is plain text there, but read as Markdown here, as hover is.
            val tooltip = when (val given = item["tooltip"]) {
                is JsonPrimitive -> given.takeIf { it.isString }?.content
                is JsonObject -> (given["value"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                else -> null
            }
            InlayHint(offsetOf(document, position.lineNumber, position.column), label, tooltip)
        }

    /**
     * A JSON array of Monaco's `CodeLens`, `{ range, command: { id, title, arguments? } }`, as lenses
     * in [document], each at the start of its range; those it cannot read, or with nothing to show,
     * are left out. A click calls [run] with the command's `id` and its `arguments` in JSON, `[]` when
     * it has none.
     */
    internal fun parseCodeLenses(document: CodeDocument, lensesJson: String, run: (id: String, argsJson: String) -> Unit): List<CodeLens> =
        (parsedJson(lensesJson) as? JsonArray).orEmpty().mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val range = item["range"]?.let { runCatching { json.decodeFromJsonElement(WebRange.serializer(), it) }.getOrNull() }
                ?: return@mapNotNull null
            val command = item["command"] as? JsonObject ?: return@mapNotNull null
            val title = (command["title"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val id = (command["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
            val arguments = (command["arguments"] as? JsonArray)?.toString() ?: "[]"
            CodeLens(offsetOf(document, range.startLineNumber, range.startColumn), title) { run(id, arguments) }
        }

    /** A JSON array of [WebDocumentSymbol] as symbols of [document]; empty when it is not one. */
    internal fun parseSymbols(document: CodeDocument, symbolsJson: String): List<DocumentSymbol> = runCatching {
        json.decodeFromString(symbolsJsonSerializer, symbolsJson)
    }.getOrDefault(emptyList()).let { toDocumentSymbols(document, it) }

    internal fun toDocumentSymbols(document: CodeDocument, symbols: List<WebDocumentSymbol>): List<DocumentSymbol> = symbols.map { web ->
        val range = rangeOf(document, web.range)
        DocumentSymbol(
            name = web.name,
            kind = SymbolKind.entries.getOrElse(web.kind) { SymbolKind.Object },
            range = range,
            selectionRange = web.selectionRange?.let { rangeOf(document, it) } ?: range,
            detail = web.detail,
            children = toDocumentSymbols(document, web.children.orEmpty()),
        )
    }

    internal fun toWebSymbols(document: CodeDocument, symbols: List<DocumentSymbol>): List<WebDocumentSymbol> = symbols.map { symbol ->
        WebDocumentSymbol(
            name = symbol.name,
            kind = symbol.kind.ordinal,
            range = webRange(document, symbol.range),
            selectionRange = webRange(document, symbol.selectionRange),
            detail = symbol.detail,
            children = toWebSymbols(document, symbol.children),
        )
    }

    /** [range] (end-exclusive, 1-based) as an inclusive range of [document]; empty for an empty one. */
    internal fun rangeOf(document: CodeDocument, range: WebRange): IntRange {
        val start = offsetOf(document, range.startLineNumber, range.startColumn)
        val end = offsetOf(document, range.endLineNumber, range.endColumn)
        return minOf(start, end) until maxOf(start, end)
    }

    /** An inclusive (possibly empty) [range] of [document] as an end-exclusive [WebRange]. */
    internal fun webRange(document: CodeDocument, range: IntRange): WebRange {
        val length = document.length
        val (startLine, startColumn) = document.offsetToLineCol(range.first.coerceIn(0, length))
        val (endLine, endColumn) = document.offsetToLineCol((range.last + 1).coerceIn(range.first.coerceIn(0, length), length))
        return WebRange(startLine + 1, startColumn + 1, endLine + 1, endColumn + 1)
    }

    private val symbolsJsonSerializer = kotlinx.serialization.builtins.ListSerializer(WebDocumentSymbol.serializer())

    /** [diagnostics] in the host's shape, over as many lines as they run. */
    internal fun toWebDiagnostics(document: CodeDocument, diagnostics: List<Diagnostic>): List<WebDiagnostic> =
        diagnostics.map { diagnostic ->
            val (line, startColumn) = document.offsetToLineCol(diagnostic.range.first)
            val (endLine, endColumn) = document.offsetToLineCol(diagnostic.range.last + 1)
            WebDiagnostic(
                line = line + 1,
                startColumn = startColumn + 1,
                endColumn = endColumn + 1,
                message = diagnostic.message,
                severity = diagnostic.severity.name.lowercase(),
                endLineNumber = endLine + 1,
                source = diagnostic.source,
                code = diagnostic.code,
                codeHref = diagnostic.codeDescription?.href,
                tags = diagnostic.tags.map { if (it == DiagnosticTag.Unnecessary) 1 else 2 }.takeIf { it.isNotEmpty() },
                relatedInformation = diagnostic.relatedInformation.map { related ->
                    val location = related.location
                    val (startLine, startCol) = if (location.range != IntRange.EMPTY) {
                        document.offsetToLineCol(location.range.first)
                    } else {
                        (location.line ?: 0) to (location.column ?: 0)
                    }
                    val (endL, endC) = if (location.range != IntRange.EMPTY) {
                        document.offsetToLineCol(location.range.last + 1)
                    } else {
                        startLine to startCol
                    }
                    WebRelatedInformation(location.uri, related.message, startLine + 1, startCol + 1, endL + 1, endC + 1)
                }.takeIf { it.isNotEmpty() },
            )
        }

    internal fun reportDiagnostics(handle: AardinkEditorHandle, diagnostics: List<Diagnostic>) {
        val callback = handle.onDiagnosticsChange ?: return
        callback(json.encodeToString(diagnosticsJsonSerializer, toWebDiagnostics(handle.state.value.document, diagnostics)))
    }

    /** Scrolls to and places the caret at a 1-based [line] and [column], clamped to the document. */
    public fun navigateTo(handle: AardinkEditorHandle, line: Int, column: Int) {
        val state = handle.state.value
        val document = state.document
        val offset = document.lineColToOffset((line - 1).coerceIn(0, document.lineCount - 1), maxOf(0, column - 1))
        state.navigateTo(offset, TextRange(offset))
    }

    /**
     * Opens the find/replace panel and moves the keyboard focus to its find field, also from
     * outside the editor; Escape there closes it and gives the focus back to the text.
     */
    public fun showFind(handle: AardinkEditorHandle) {
        handle.findReplaceState.show()
    }

    /** The text the diff lane compares with (typically what was last saved); "" turns the lane off. */
    public fun setBaseline(handle: AardinkEditorHandle, text: String) {
        handle.baseline.value = text
    }

    /**
     * Formats the document with its language's formatter, as one undo step that changes only what
     * differs, so carets elsewhere stay where they are; then calls [then] with whether anything
     * changed. Nothing changes in a read-only editor, for a language with no formatter, or when
     * the text changed while the formatter worked.
     */
    public fun format(handle: AardinkEditorHandle, then: (Boolean) -> Unit = {}) {
        val state = handle.state.value
        val service = handle.languageService
        if (service == null || handle.options.value.readOnly) return then(false)
        val options = handle.options.value
        val formatting = FormattingOptions(options.tabSize, options.insertSpaces)
        handle.scope.launch {
            val version = state.textVersion
            val text = state.document.text
            val formatted = withContext(state.computeDispatcher) { service.format(CodeDocument(text), formatting) }
            val edit = changeBetween(text, formatted)
            if (state.textVersion != version || edit == null) return@launch then(false)
            state.applyTextEdits(listOf(edit))
            then(true)
        }
    }

    /** The one edit that turns [old] into [new]: what lies between the parts they share at either end. */
    internal fun changeBetween(old: String, new: String): TextEdit? {
        if (old == new) return null
        val limit = minOf(old.length, new.length)
        var prefix = 0
        while (prefix < limit && old[prefix] == new[prefix]) prefix++
        var suffix = 0
        while (suffix < limit - prefix && old[old.length - 1 - suffix] == new[new.length - 1 - suffix]) suffix++
        return TextEdit(prefix until old.length - suffix, new.substring(prefix, new.length - suffix))
    }

    /** Moves the keyboard focus to the editor. */
    public fun focus(handle: AardinkEditorHandle) {
        handle.focusRequests.intValue++
    }

    /** Every selection, the primary one first, as Monaco's `getSelections`. */
    public fun getSelections(handle: AardinkEditorHandle): List<WebSelection> {
        val state = handle.state.value
        val document = state.document
        return state.selections.map { range ->
            val (anchorLine, anchorColumn) = document.offsetToLineCol(range.start)
            val (line, column) = document.offsetToLineCol(range.end)
            WebSelection(anchorLine + 1, anchorColumn + 1, line + 1, column + 1)
        }
    }

    /** Replaces the selections, the first becoming the primary one, clamped to the document; none is ignored. */
    public fun setSelections(handle: AardinkEditorHandle, selections: List<WebSelection>) {
        if (selections.isEmpty()) return
        val state = handle.state.value
        val document = state.document
        fun offset(line: Int, column: Int) =
            document.lineColToOffset((line - 1).coerceIn(0, document.lineCount - 1), (column - 1).coerceAtLeast(0))
        state.setSelections(
            selections.map {
                TextRange(offset(it.selectionStartLineNumber, it.selectionStartColumn), offset(it.positionLineNumber, it.positionColumn))
            },
        )
    }

    /** [getSelections] as a JSON array. */
    public fun getSelectionsJson(handle: AardinkEditorHandle): String = json.encodeToString(selectionsJsonSerializer, getSelections(handle))

    /** [setSelections] from a JSON array. */
    public fun setSelectionsJson(handle: AardinkEditorHandle, selectionsJson: String) {
        setSelections(handle, json.decodeFromString(selectionsJsonSerializer, selectionsJson))
    }

    /** Whether there is an edit to undo. */
    public fun canUndo(handle: AardinkEditorHandle): Boolean = handle.state.value.canUndo

    /** Whether there is an undone edit to redo. */
    public fun canRedo(handle: AardinkEditorHandle): Boolean = handle.state.value.canRedo

    /** Ends the current undo step, so the next edit starts a new one, as Monaco's `pushUndoStop`. */
    public fun pushUndoStop(handle: AardinkEditorHandle) {
        handle.state.value.pushUndoStop()
    }

    /**
     * A number that comes back when undo returns the text to an earlier state, as Monaco's
     * `getAlternativeVersionId`: keep it when saving, and the text is unsaved while it differs.
     */
    public fun getAlternativeVersionId(handle: AardinkEditorHandle): Long = handle.state.value.alternativeVersionId

    /**
     * For debugging a grammar: the tokens [languageId]'s tokenizer gives [text], as JSON in the shape
     * of Monaco's `tokenize`: an array per line of `{ offset, type }`, where `type` is the token's
     * name (`""` for text no token covers): a grammar's own names (`comment.doc.toy`), and
     * Monaco's standard names for the built-in languages' tokens (`keyword`, `keyword.flow`,
     * `delimiter`, `string.escape`, ...).
     */
    public fun tokenize(languageId: String, text: String): String {
        val language = resolveLanguage(registry, languageId)
        val tokens = language.tokenizer.tokenizeFull(text).filter { it.end > it.start }
        val lines = JsonArrayBuilderLines(text)
        for (token in tokens) lines.add(token.start, token.end, nameOf(token.type))
        return lines.build()
    }

    /** A token type's Monaco name: its scope; a host's own type without one by its class name. */
    private fun nameOf(type: TokenType): String = when {
        type == TokenType.Default -> ""
        type.scope.isNotEmpty() -> type.scope
        else -> type.toString().replaceFirstChar { it.lowercase() }
    }

    /** Undoes the last edit; false when there was nothing to undo. */
    public fun undo(handle: AardinkEditorHandle): Boolean = handle.state.value.undo() != null

    /** Redoes the last undone edit; false when there was nothing to redo. */
    public fun redo(handle: AardinkEditorHandle): Boolean = handle.state.value.redo() != null

    /**
     * Stops the editor: removes its composition, cancels its background work and drops the
     * listeners. Safe to call more than once. The container element itself is left in place for
     * the host to remove or reuse. A model the editor made for itself is disposed with it; one from
     * [createModel] stays, for another editor to show.
     */
    public fun dispose(handle: AardinkEditorHandle) {
        if (handle.disposed.value) return
        handle.disposed.value = true
        mountedEditors -= handle
        val shown = handle.model.value
        handle.stopShowing(shown)
        handle.webWidgets.dispose()
        if (shown.owner === handle) disposeModel(shown)
        handle.placeholder?.let(::disposeModel)
        handle.onDidChangeModel = null
        // The window first, then its canvas's WebGL context, then the element: out of the page,
        // Compose Multiplatform 1.13 would dispose the window too, but only after it is out.
        handle.stopFollowingSize?.let(::callStop)
        handle.stopFollowingSize = null
        handle.viewportElement?.let { disposeEditorWindow(handle, it) }
        handle.viewportElement?.remove()
        handle.viewportElement = null
        handle.onChange = null
        handle.onContentChange = null
        handle.onCursorChange = null
        handle.onDiagnosticsChange = null
        handle.onSelectionChange = null
        handle.onFocusChange = null
        handle.onOpenLink = null
        handle.onPaste = null
        handle.onSearchWorkspace.value = null
        handle.hostActions.clear()
        handle.pendingChanges.clear()
        handle.scope.cancel()
    }

    /**
     * Starts fetching the bundled JetBrains Mono, so the first editor mounted shows in it straight
     * away (W-9). Safe to call more than once. The npm package's `preloadAardink()` calls it.
     */
    public fun preloadFont() {
        bundledFontLoad()
    }

    /**
     * The path under which the bundled JetBrains Mono is requested, for [setResourceUrl].
     */
    public const val BUNDLED_FONT_PATH: String =
        "composeResources/com.aardarch.aardink.web.res/font/jetbrains_mono_regular.ttf"

    /**
     * Fetches the resource at [path] (e.g. [BUNDLED_FONT_PATH]) from [url] instead of from
     * `./path` relative to the *page*, which is where Compose looks by default.
     *
     * A bundler that packages Aardink as a dependency puts its files somewhere else — Vite, for
     * one, emits them as hashed assets — so the page-relative default misses them. Call this
     * before [mount]. Other paths, including your own app's resources, keep the default.
     */
    @OptIn(ExperimentalResourceApi::class)
    public fun setResourceUrl(path: String, url: String) {
        resourceUrls[path] = url
        if (!resourceMappingInstalled) {
            resourceMappingInstalled = true
            configureWebResources {
                resourcePathMapping { requested -> resourceUrls[requested] ?: "./$requested" }
            }
        }
    }

    private val resourceUrls = mutableMapOf<String, String>()
    private var resourceMappingInstalled = false

    /** True once [dispose] has run. */
    public fun isDisposed(handle: AardinkEditorHandle): Boolean = handle.disposed.value

    private val diagnosticsJsonSerializer = kotlinx.serialization.builtins.ListSerializer(WebDiagnostic.serializer())
    private val selectionsJsonSerializer = kotlinx.serialization.builtins.ListSerializer(WebSelection.serializer())
    private val editsJsonSerializer = kotlinx.serialization.builtins.ListSerializer(WebEdit.serializer())

    private fun resolveLanguage(registry: LanguageRegistry, id: String): LanguageDefinition =
        registry.byId(id) ?: registry.byId("plaintext") ?: registry.all.first()
}

@Composable
private fun EditorContent(handle: AardinkEditorHandle) {
    val state = handle.state.value
    val service = handle.languageService
    val options = handle.options.value
    // By the language asked for, as a server follows it: an unknown one shows as plain text.
    val inlineSources =
        AardinkWeb.inlineCompletionSources(handle.model.value.languageId.value)
            ?: AardinkWeb.inlineCompletionSources(handle.language.value.id)
    val inlineCompletions = remember(inlineSources) { inlineSources?.let(::WebInlineCompletions) }
    var showGoToLine by remember { mutableStateOf(false) }
    EditorEffects(handle, state, service)
    val owners = handle.ownerDiagnostics.toMap()
    val look = rememberEditorLook(handle, options)
    val fontFamily = look.fontFamily
    val typography = look.typography
    val theme = look.theme

    // A focus() made before the editor is on screen (it waits for its font) is kept until it is.
    val focusRequester = remember { FocusRequester() }
    val focusRequests = handle.focusRequests.intValue
    val shown = fontFamily != null
    LaunchedEffect(focusRequests, shown) {
        if (!shown || focusRequests <= handle.focusesDone) return@LaunchedEffect
        withFrameNanos { }
        if (runCatching { focusRequester.requestFocus() }.isSuccess) {
            handle.focusesDone = focusRequests
            focusEditorElement(handle)
        }
    }

    val density = LocalDensity.current.density
    LaunchedEffect(state, shown, density) { if (shown) handle.webWidgets.shown(state, density) }
    SideEffect { handle.webWidgets.widgets.keepsGlyphLane = options.glyphMargin }

    if (fontFamily != null) {
        CompositionLocalProvider(
            LocalEditorTheme provides theme,
            LocalEditorTypography provides typography,
            LocalEditorStrings provides remember(options.locale, options.ariaLabel, AardinkWeb.registrations.intValue) {
                webStrings(options.locale, options.ariaLabel)
            },
            LocalCodeFenceTokenizers provides remember(handle.registry) { codeFenceTokenizers(handle.registry) },
        ) {
            CodeEditorLayout(
                state = state,
                // The host's keys come first, as Monaco's addCommand ones do.
                modifier = Modifier.fillMaxSize().focusRequester(focusRequester).onPreviewKeyEvent { event ->
                    hostKey(handle, event)
                },
                contextMenuItems = handle.hostActions.filter {
                    it.inContextMenu
                }.map { action -> EditorMenuItem(action.label, onClick = action.run) },
                commandPaletteItems = handle.hostActions.filter { it.inPalette }.map { EditorMenuItem(it.label, onClick = it.run) },
                widgets = handle.webWidgets.widgets,
                onPaste = remember(handle) { { event -> handle.onPaste?.invoke(AardinkWeb.pasteJson(handle, event)) } },
                languageService = service,
                findReplaceState = handle.findReplaceState,
                foldState = handle.foldState,
                foldingProvider = handle.foldingProvider,
                diagnostics = handle.diagnostics.value ?: if (owners.isEmpty()) {
                    null
                } else {
                    owners.values.flatten() + if ("language" in owners) emptyList() else handle.languageDiagnostics.value
                },
                savedText = handle.baseline.value,
                onCursorChange = { line, column -> handle.onCursorChange?.invoke(line, column) },
                onDiagnosticsChange = { diagnostics -> AardinkWeb.reportDiagnostics(handle, diagnostics) },
                keyboardToolbarPlacement = KeyboardToolbarPlacement.platformDefault,
                options = editorOptionsOf(options).let { if (handle.hasModel.value) it else it.copy(readOnly = true) },
                onRequestGoToLine = { showGoToLine = true },
                onOpenLink = remember(handle) { { target -> AardinkWeb.openLink(handle, target) } },
                onNavigateToLocation = remember(handle) { { location -> AardinkWeb.openEditor(handle, location) } },
                inlineCompletionProvider = inlineCompletions,
                onSearchWorkspace = handle.onSearchWorkspace.value?.let { listener ->
                    { query, find -> listener(searchWorkspaceJson(query, find)) }
                },
            )
        }
    }

    SideEffect { handle.goToLineShown = showGoToLine }
    if (showGoToLine) {
        // Under the editor's theme, so the dialog's colours follow it.
        CompositionLocalProvider(LocalEditorTheme provides theme) {
            GoToLineDialog(
                totalLines = state.document.lineCount,
                onConfirm = { line ->
                    showGoToLine = false
                    state.navigateTo(state.document.lineStart(line - 1))
                },
                onDismiss = { showGoToLine = false },
            )
        }
    }
}

/** A code fence's tokenizer from [registry], as it stands when the fence shows: a language registered later counts. */
internal fun codeFenceTokenizers(registry: LanguageRegistry): (String) -> IncrementalTokenizer? = { registry.byId(it)?.tokenizer }

/**
 * Compose sizes its canvas from its element on the window's `resize` event only, so an editor
 * whose container changes size on its own (a splitter dragged, a pane shown that was mounted while
 * `display: none`) would keep its old size, and clicks would land in the wrong place. This watches
 * [element] and, when its size has changed, sends the window a `resize`, at most once a frame.
 * Returns the function that stops watching.
 */
private fun followSize(element: Element): JsAny = js(
    """{
    let last = element.clientWidth + 'x' + element.clientHeight;
    let frame = 0;
    const observer = new ResizeObserver(() => {
        const size = element.clientWidth + 'x' + element.clientHeight;
        if (size === last) return;
        last = size;
        cancelAnimationFrame(frame);
        frame = requestAnimationFrame(() => window.dispatchEvent(new Event('resize')));
    });
    observer.observe(element);
    return () => {
        cancelAnimationFrame(frame);
        observer.disconnect();
    };
}""",
)

/**
 * Whether a link opens in a new tab when the host has no listener: only `http` and `https`, as the
 * target can come from a language server and a `javascript:` URL would run in the page. The scheme
 * is read as a browser reads it, past the leading spaces and control characters it drops and in
 * any case. A tab or newline inside the scheme, which a browser also drops, is simply not `http`.
 */
internal fun opensInNewTab(target: String): Boolean {
    val scheme = target.trimStart { it <= ' ' }.substringBefore(':', "").lowercase()
    return scheme == "http" || scheme == "https"
}

/** A new tab that cannot reach this page, or nothing for a URL the browser refuses: `http://` alone throws. */
private fun openNewTab(url: String): Unit = js(
    """{
    try {
        window.open(url, '_blank', 'noopener');
    } catch (e) {
        console.warn('Aardink: could not open ' + url, e);
    }
}""",
)

/** Sends the window a `resize`, which makes Compose measure the editor again. */
private fun dispatchResize(): Unit = js("window.dispatchEvent(new Event('resize'))")

/** Calls the function [followSize] returned. */
private fun callStop(stop: JsAny): Unit = js("stop()")

/**
 * Disposes [handle]'s Compose window, then gives back its canvas's WebGL context, in that order:
 * a window still running would set Skia up again on the lost context at the page's next `resize`,
 * and throw. Nothing to do until Compose has started the window; the editor does it then.
 */
private fun disposeEditorWindow(handle: AardinkEditorHandle, viewport: Element) {
    val disposeWindow = handle.disposeWindow ?: return
    handle.disposeWindow = {}
    val _ = runCatching(disposeWindow)
    releaseWebGlContexts(viewport)
}

/** Runs [block] once the current task is done, outside whatever is running now. */
internal fun afterThisTask(block: () -> Unit) {
    window.setTimeout({
        block()
        null
    }, 0)
}

/** JetBrains Mono's loading, started once and shared by every editor on the page. */
private var bundledFont: Deferred<SharedFont?>? = null

/** Whether anything has asked for the bundled font yet. */
internal val bundledFontAsked: Boolean get() = bundledFont != null

/** Forgets the bundled font's loading, for a test that starts from a page that has not asked for it. */
internal fun forgetBundledFont() {
    bundledFont = null
}

/**
 * The bundled JetBrains Mono, loading; null when it cannot be had.
 *
 * Not `org.jetbrains.compose.resources.Font(Res.font...)`: that throws inside composition when
 * the resource cannot be fetched -- a host whose bundler does not serve `composeResources/`,
 * or Karma -- and takes the whole editor down with it. A missing font should cost the typeface,
 * not the editor.
 */
private fun bundledFontLoad(): Deferred<SharedFont?> = bundledFont ?: fontScope.async {
    try {
        SharedFont("JetBrainsMono-Regular", Res.readBytes("font/jetbrains_mono_regular.ttf"))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        println("Aardink: could not load the bundled JetBrains Mono (${e.message}); using the default monospace font.")
        null
    }
}.also { bundledFont = it }

/** Monaco's ids for its accessible diff viewer, which open it in the screen-reader mode. */
private val DIFF_VIEWER_ACTIONS = setOf("editor.action.accessibleDiffViewer.next", "editor.action.accessibleDiffViewer.prev")

private val fontScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

/**
 * The editor's font: the bundled JetBrains Mono, waited for up to [FONT_WAIT_MS] so the editor does
 * not appear in one font and then jump to another (W-9); the platform's monospace font if it takes
 * longer, swapped for JetBrains Mono when it comes. Null while waiting.
 */
@OptIn(ExperimentalCoroutinesApi::class) // Deferred.getCompleted
@Composable
private fun rememberBundledMonoFont(): FontFamily? {
    val load = remember { bundledFontLoad() }
    val ready = if (load.isCompleted) load.getCompleted()?.family ?: FontFamily.Monospace else null
    var family by remember { mutableStateOf(ready) }
    LaunchedEffect(load) {
        if (family != null && load.isCompleted) return@LaunchedEffect
        family = withTimeoutOrNull(FONT_WAIT_MS) { load.await() }?.family ?: FontFamily.Monospace
        load.await()?.let { family = it.family }
    }
    return family
}

/**
 * A font file's [bytes], and the one Skia typeface every editor on the page draws it with. Not
 * `Font(name, bytes)`: each Compose window makes a typeface of its own from that, in Skia's memory,
 * and never frees it, so each editor disposed would leave about a font file behind (W-1).
 *
 * The typeface is made when an editor first asks for [family], which is from inside a composition
 * and so after Skia has loaded. Bytes Skia cannot read give the platform's monospace font.
 */
internal class SharedFont(private val name: String, private val bytes: ByteArray) {
    val family: FontFamily by lazy {
        val typeface = FontMgr.default.makeFromData(Data.makeFromBytes(bytes))
        if (typeface == null) {
            println("Aardink: could not read the font $name; using the default monospace font.")
            FontFamily.Monospace
        } else {
            FontFamily(Typeface(typeface, alias = name))
        }
    }
}

/** Whether [bytes] start as a TrueType or OpenType file, or a collection of them, does. */
internal fun isFontFile(bytes: ByteArray): Boolean {
    if (bytes.size < 12) return false
    val tag = bytes.copyOfRange(0, 4)
    return tag.contentEquals(byteArrayOf(0, 1, 0, 0)) || tag.decodeToString() in setOf("OTTO", "true", "ttcf")
}

/**
 * The first font in [fontFamily], a CSS font list (`"'Fira Code', monospace"`), that
 * [AardinkWeb.registerFont] registered; null for none.
 */
internal fun registeredFontIn(fontFamily: String?): SharedFont? = fontFamily?.split(',')
    ?.map { it.trim().removeSurrounding("'").removeSurrounding("\"") }
    ?.firstNotNullOfOrNull { AardinkWeb.registeredFonts[it] }

/** How long a new editor waits for its font before showing in the fallback. */
private const val FONT_WAIT_MS = 500L

/** Builds [AardinkWeb.tokenize]'s JSON: tokens by line, with the gaps between them as `""`. */
private class JsonArrayBuilderLines(private val text: String) {
    private val lineStarts: IntArray = run {
        val starts = ArrayList<Int>().apply { add(0) }
        for (i in text.indices) if (text[i] == '\n') starts += i + 1
        starts.toIntArray()
    }
    private val lines = Array(lineStarts.size) { mutableListOf<Pair<Int, String>>() }
    private val covered = IntArray(lineStarts.size)

    private fun lineEnd(line: Int) = if (line + 1 < lineStarts.size) lineStarts[line + 1] - 1 else text.length

    fun add(start: Int, end: Int, type: String) {
        var line = lineStarts.indexOfLast { it <= start }
        var from = start
        while (line in lines.indices && from < end) {
            val column = from - lineStarts[line]
            if (column > covered[line]) lines[line] += covered[line] to ""
            lines[line] += column to type
            covered[line] = minOf(end, lineEnd(line)) - lineStarts[line]
            line++
            from = if (line < lineStarts.size) lineStarts[line] else end
        }
    }

    fun build(): String = buildJsonArray {
        for (line in lines.indices) {
            addJsonArray {
                val tokens = lines[line]
                for ((offset, type) in tokens) {
                    addJsonObject {
                        put("offset", offset)
                        put("type", type)
                    }
                }
                if (tokens.isEmpty() || covered[line] < lineEnd(line) - lineStarts[line]) {
                    addJsonObject {
                        put("offset", covered[line])
                        put("type", "")
                    }
                }
            }
        }
    }.toString()
}

/** Monaco's `renderWhitespace` value as the editor's; an unknown one is Monaco's default. */
internal fun renderWhitespaceOf(value: String): RenderWhitespace = when (value) {
    "none" -> RenderWhitespace.None
    "boundary" -> RenderWhitespace.Boundary
    "trailing" -> RenderWhitespace.Trailing
    "all" -> RenderWhitespace.All
    else -> RenderWhitespace.Selection
}

/**
 * Runs the host's action bound to [event], as Monaco's `addCommand` keys come first: a key of its
 * own, or the second of a chord whose first the host's bindings started. Returns whether the key
 * was the host's.
 */
internal fun hostKey(handle: AardinkEditorHandle, event: KeyEvent): Boolean {
    val pending = handle.pendingHostChord
    if (pending != null) {
        if (event.key in CHORD_MODIFIER_KEYS) return false
        if (event.type != KeyEventType.KeyDown) return true
        handle.pendingHostChord = null
        val action = handle.hostActions.lastOrNull { action ->
            action.keybindings.any { binding ->
                binding.size == 2 && binding[0] == pending &&
                    (binding[1].matches(event) || binding[1].copy(ctrlCmd = !binding[1].ctrlCmd).matches(event))
            }
        }
        action?.run?.invoke()
        // A pair that means nothing is swallowed, as Monaco does.
        return true
    }
    val action = handle.hostActions.lastOrNull { action -> action.keybindings.any { it.size == 1 && it[0].matches(event) } }
    if (action != null) {
        action.run()
        return true
    }
    val chord = handle.hostActions.asReversed().firstNotNullOfOrNull { action ->
        action.keybindings.firstOrNull { it.size == 2 && it[0].matches(event) }
    }
    if (chord != null) {
        handle.pendingHostChord = chord[0]
        return true
    }
    return false
}

/**
 * Alt with a character key (Alt+], Shift+Alt+A), which Compose never hands over as keys: to its web
 * input, a key that makes a character and has neither Ctrl nor Cmd held is typing, and Alt is not
 * looked at. So they are read here from the page, by the key's place on the keyboard ([KeyboardEvent.code],
 * as Monaco reads them), by the same bindings every other key goes by, the host's first. Left
 * alone when nothing runs, a key goes on to type what it types: Option on a Mac, or AltGr (which
 * holds Ctrl too) elsewhere, still types its characters.
 */
internal fun altCharacterKey(handle: AardinkEditorHandle, event: KeyboardEvent) {
    if (!event.altKey || event.ctrlKey || event.metaKey) return
    val chord = KeyChord(key = characterKeyAt(event.code) ?: return, shift = event.shiftKey, alt = true)
    val action = handle.hostActions.lastOrNull { action -> action.keybindings.any { it == listOf(chord) } }
    val command = EditorKeyBindings.Default.firstOrNull { it.chord == listOf(chord) }?.command
    when {
        action != null -> action.run()
        command == null || !handle.state.value.execute(command) -> return
    }
    event.preventDefault()
    event.stopPropagation()
}

/** The key at a [KeyboardEvent.code] that makes a character: a letter, a digit or punctuation. */
internal fun characterKeyAt(code: String): Key? = when {
    code.length == 4 && code.startsWith("Key") && code[3] in 'A'..'Z' -> LETTER_KEYS[code[3] - 'A']
    code.length == 6 && code.startsWith("Digit") && code[5] in '0'..'9' -> DIGIT_KEYS[code[5] - '0']
    else -> PUNCTUATION_KEYS[code]
}

private val LETTER_KEYS = listOf(
    Key.A, Key.B, Key.C, Key.D, Key.E, Key.F, Key.G, Key.H, Key.I, Key.J, Key.K, Key.L, Key.M,
    Key.N, Key.O, Key.P, Key.Q, Key.R, Key.S, Key.T, Key.U, Key.V, Key.W, Key.X, Key.Y, Key.Z,
)

private val DIGIT_KEYS = listOf(
    Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine,
)

private val PUNCTUATION_KEYS = mapOf(
    "BracketLeft" to Key.LeftBracket,
    "BracketRight" to Key.RightBracket,
    "Backslash" to Key.Backslash,
    "Semicolon" to Key.Semicolon,
    "Quote" to Key.Apostrophe,
    "Backquote" to Key.Grave,
    "Comma" to Key.Comma,
    "Period" to Key.Period,
    "Slash" to Key.Slash,
    "Minus" to Key.Minus,
    "Equal" to Key.Equals,
)

/** What a workspace search hands the page: VS Code's Find in Files arguments. */
internal fun searchWorkspaceJson(query: String, options: FindEngine.Options): String = buildJsonObject {
    put("query", query)
    put("isRegex", options.useRegex)
    put("isCaseSensitive", options.caseSensitive)
    put("matchWholeWord", options.wholeWord)
}.toString()

/** Monaco's `lineNumbers`. */
private fun lineNumberStyleOf(name: String): LineNumberStyle = when (name) {
    "relative" -> LineNumberStyle.Relative
    "interval" -> LineNumberStyle.Interval
    else -> LineNumberStyle.Absolute
}

/** Monaco's `cursorStyle`. */
private fun cursorStyleOf(name: String): CursorStyle = when (name) {
    "block" -> CursorStyle.Block
    "underline" -> CursorStyle.Underline
    "line-thin" -> CursorStyle.LineThin
    "block-outline" -> CursorStyle.BlockOutline
    "underline-thin" -> CursorStyle.UnderlineThin
    else -> CursorStyle.Line
}

/** Monaco's `cursorBlinking`; `phase` and `expand` fade, as `smooth` does. */
private fun cursorBlinkingOf(name: String): CursorBlinking = when (name) {
    "smooth", "phase", "expand" -> CursorBlinking.Smooth
    "solid" -> CursorBlinking.Solid
    else -> CursorBlinking.Blink
}

/** Monaco's `wrappingIndent`. */
private fun wrappingIndentOf(name: String): WrappingIndent = when (name) {
    "same" -> WrappingIndent.Same
    "indent" -> WrappingIndent.Indent
    "deepIndent" -> WrappingIndent.DeepIndent
    else -> WrappingIndent.None
}

/** Keys that are only modifiers, which do not complete a chord. */
private val CHORD_MODIFIER_KEYS = setOf(
    Key.CtrlLeft,
    Key.CtrlRight,
    Key.ShiftLeft,
    Key.ShiftRight,
    Key.AltLeft,
    Key.AltRight,
    Key.MetaLeft,
    Key.MetaRight,
)

/** A CSS hex colour (`#rgb`, `#rgba`, `#rrggbb` or `#rrggbbaa`); null for anything else. */
internal fun cssHexColor(text: String): Color? {
    val hex = text.trim().removePrefix("#")
    if (hex.any { it.digitToIntOrNull(16) == null }) return null
    val full = when (hex.length) {
        3, 4 -> hex.map { "$it$it" }.joinToString("")
        6, 8 -> hex
        else -> return null
    }
    val rgb = full.substring(0, 6).toLong(16)
    val alpha = if (full.length == 8) full.substring(6, 8).toLong(16) else 0xFF
    return Color((alpha shl 24 or rgb).toInt())
}

/**
 * What an editor reports to its host as its text, scroll, language diagnostics and focus change: the
 * listeners that come with a handle, whether its editor is shown alone or as a side of a diff.
 */
@Composable
internal fun EditorEffects(handle: AardinkEditorHandle, state: CodeEditorState, service: LanguageService?) {
    // Keyed on the state: a language change swaps it, and the new one's versions start over.
    LaunchedEffect(state) {
        snapshotFlow { state.textVersion }.collect { version ->
            if (version != handle.reportedTextVersion) {
                handle.reportedTextVersion = version
                val text = state.document.text
                val changes = AardinkWeb.contentChangesJson(handle.pendingChanges)
                handle.pendingChanges.clear()
                handle.onChange?.invoke(text)
                handle.onContentChange?.invoke(text, version, state.lastChangeKind.name.lowercase(), changes)
            }
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.viewport }.collect { viewport ->
            handle.onScrollChange?.invoke(
                """{"scrollTop":${viewport.scrollTop},"scrollLeft":${viewport.scrollLeft},"scrollHeight":${viewport.contentHeight}}""",
            )
        }
    }
    // While owners' diagnostics are shown, the layout shows the list it is given; the language's
    // own are collected here, on the layout's schedule, to go with them.
    val owners = handle.ownerDiagnostics.toMap()
    val collectLanguage = owners.isNotEmpty() && "language" !in owners && handle.diagnostics.value == null
    LaunchedEffect(state, service, collectLanguage) {
        if (!collectLanguage) return@LaunchedEffect
        if (service == null) {
            // A language server gone, or a language with no service: nothing here will ask again.
            if (handle.languageDiagnostics.value.isNotEmpty()) {
                handle.languageDiagnostics.value = emptyList()
                AardinkWeb.reportDiagnostics(handle, emptyList())
            }
            return@LaunchedEffect
        }
        snapshotFlow { state.textVersion to handle.revalidations.intValue }.collectLatest { (asked, _) ->
            delay(500)
            val document = state.document.snapshot()
            val list = service.diagnostics(document)
            if (state.textVersion == asked) {
                handle.languageDiagnostics.value = list
                AardinkWeb.reportDiagnostics(handle, list)
            }
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.isFocused }.collect { focused ->
            if (focused != handle.reportedFocus) {
                handle.reportedFocus = focused
                handle.onFocusChange?.invoke(focused)
            }
        }
    }
}

/** The font, size and theme an editor shows in, from its options and what the page has registered. */
internal class EditorLook(val fontFamily: FontFamily?, val typography: EditorTypography, val theme: EditorTheme)

@Composable
internal fun rememberEditorLook(handle: AardinkEditorHandle, options: WebEditorOptions): EditorLook {
    // Registering a theme, language or font again changes what this editor shows.
    val registrations = AardinkWeb.registrations.intValue
    // A registered font named by the options, at once; else the bundled one. Nothing until that is
    // there (or has had its time): no flash of another font. An editor in a registered font never
    // asks for the bundled one, so a page that brings its own font does not fetch it.
    val registeredFont = remember(options.fontFamily, registrations) { registeredFontIn(options.fontFamily)?.family }
    val fontFamily = registeredFont ?: rememberBundledMonoFont()
    val typography = EditorTypography(
        fontFamily = fontFamily ?: FontFamily.Monospace,
        fontSize = options.fontSize.sp,
        lineHeight = (options.fontSize * 20f / 14f).sp,
    )

    val theme = remember(options.theme, registrations) { handle.themes[options.theme] ?: EditorThemes.VsCodeDark }
    return EditorLook(fontFamily, typography, theme)
}

/** Monaco's `accessibilitySupport` values; anything else is `"auto"`. */
internal fun accessibilitySupportOf(value: String): AccessibilitySupport = when (value.lowercase()) {
    "on" -> AccessibilitySupport.On
    "off" -> AccessibilitySupport.Off
    else -> AccessibilitySupport.Auto
}

/** Strings a page registered for [tag], in the JSON form, as [AardinkWeb.registerStrings] took them. */
internal class RegisteredStrings(val tag: String, val json: String)

/** A tag as registered strings are found by: trimmed, `_` read as `-`, in lower case. */
internal fun languageTagKey(tag: String): String = tag.trim().replace('_', '-').lowercase()

/**
 * The editor's strings for a page's [locale] (US English without one): strings the page registered
 * for it, over the editor's own language for it, with [ariaLabel] as the editor's name when the
 * page gives one.
 */
internal fun webStrings(locale: String?, ariaLabel: String?): EditorStrings {
    val language = if (locale.isNullOrBlank()) EditorStrings.Default else EditorStrings.forLanguageTag(locale)
    val registered = if (locale.isNullOrBlank()) null else AardinkWeb.registeredStringsFor(locale)
    val strings = registered?.let { EditorStrings.fromJson(it.json, it.tag, base = language) } ?: language
    if (ariaLabel.isNullOrBlank()) return strings
    val named = buildJsonObject { put("editorName", ariaLabel) }.toString()
    return EditorStrings.fromJson(named, locale.orEmpty(), base = strings)
}

/** The editor's switches for a handle's [options]. */
internal fun editorOptionsOf(options: WebEditorOptions): EditorOptions = EditorOptions(
    readOnly = options.readOnly,
    softWrap = options.wordWrap,
    wordWrapColumn = options.wordWrapColumn?.takeIf { it > 0 },
    showGutter = options.showGutter,
    showLineNumbers = options.showLineNumbers && options.lineNumbers != "off",
    lineNumbers = lineNumberStyleOf(options.lineNumbers),
    rulers = options.rulers.filter { it > 0 },
    indentGuides = options.indentGuides,
    bracketPairGuides = options.bracketPairGuides,
    cursorStyle = cursorStyleOf(options.cursorStyle),
    cursorBlinking = cursorBlinkingOf(options.cursorBlinking),
    smoothScrolling = options.smoothScrolling,
    scrollBeyondLastLine = options.scrollBeyondLastLine,
    wrappingIndent = wrappingIndentOf(options.wrappingIndent),
    cursorSurroundingLines = options.cursorSurroundingLines.coerceAtLeast(0),
    dragAndDrop = options.dragAndDrop,
    hoverDelayMs = options.hoverDelay.coerceAtLeast(0).toLong(),
    hoverHidingDelayMs = options.hoverHidingDelay.coerceAtLeast(0).toLong(),
    accessibilitySupport = accessibilitySupportOf(options.accessibilitySupport),
    tabFocusMode = options.tabFocusMode,
    showFoldMarkers = options.showFoldMarkers,
    showMinimap = options.minimap,
    stickyScroll = options.stickyScroll,
    bracketPairColorization = options.bracketPairColorization,
    highlightCurrentLine = options.highlightCurrentLine,
    tabSize = options.tabSize.coerceIn(1, 16),
    insertSpaces = options.insertSpaces,
    renderWhitespace = renderWhitespaceOf(options.renderWhitespace),
    quickSuggestions = options.quickSuggestions,
    overviewRuler = options.overviewRuler,
    occurrencesHighlight = options.occurrencesHighlight,
    linkedEditing = options.linkedEditing,
    colorDecorators = options.colorDecorators,
    breadcrumbs = options.breadcrumbs,
    fontLigatures = options.fontLigatures,
    semanticHighlighting = options.semanticHighlighting,
    inlayHints = options.inlayHints,
    codeLens = options.codeLens,
    formatOnType = options.formatOnType,
    placeholder = options.placeholder?.takeIf { it.isNotEmpty() },
    readOnlyMessage = options.readOnlyMessage,
)
