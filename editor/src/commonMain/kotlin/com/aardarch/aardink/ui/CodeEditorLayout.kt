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
package com.aardarch.aardink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import com.aardarch.aardink.core.CodeAction
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.CodeLens
import com.aardarch.aardink.core.ColorInfo
import com.aardarch.aardink.core.CompletionFilter
import com.aardarch.aardink.core.CompletionItem
import com.aardarch.aardink.core.CompletionKind
import com.aardarch.aardink.core.Decoration
import com.aardarch.aardink.core.DecorationStyle
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.DiffProvider
import com.aardarch.aardink.core.DocumentLink
import com.aardarch.aardink.core.DocumentSymbol
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.EditorLimits
import com.aardarch.aardink.core.FindEngine
import com.aardarch.aardink.core.FindReplaceState
import com.aardarch.aardink.core.FoldRange
import com.aardarch.aardink.core.FoldState
import com.aardarch.aardink.core.FoldingProvider
import com.aardarch.aardink.core.FormattingOptions
import com.aardarch.aardink.core.HoverDoc
import com.aardarch.aardink.core.InlayHint
import com.aardarch.aardink.core.InlineCompletion
import com.aardarch.aardink.core.InlineCompletionProvider
import com.aardarch.aardink.core.LanguageService
import com.aardarch.aardink.core.LineDiffKind
import com.aardarch.aardink.core.Location
import com.aardarch.aardink.core.NoOpFoldingProvider
import com.aardarch.aardink.core.SelectionChangeReason
import com.aardarch.aardink.core.SharedAsks
import com.aardarch.aardink.core.SignatureHelp
import com.aardarch.aardink.core.SimpleDiffProvider
import com.aardarch.aardink.core.TextEdit
import com.aardarch.aardink.core.TokenType
import com.aardarch.aardink.core.TrackedRanges
import com.aardarch.aardink.core.UrlDetector
import com.aardarch.aardink.core.ViewPosition
import com.aardarch.aardink.core.ViewPositionHost
import com.aardarch.aardink.core.ViewportInfo
import com.aardarch.aardink.core.completionReplaceRange
import com.aardarch.aardink.core.edit.MinimalEdits
import com.aardarch.aardink.core.edit.TextNavigator
import com.aardarch.aardink.core.flattenSymbols
import com.aardarch.aardink.core.glyphMarks
import com.aardarch.aardink.core.isComment
import com.aardarch.aardink.core.isCommentOrString
import com.aardarch.aardink.core.lineMarks
import com.aardarch.aardink.platform.PlatformInfo
import com.aardarch.aardink.ui.view.EditorController
import com.aardarch.aardink.ui.view.EditorHostActions
import com.aardarch.aardink.ui.view.EditorView
import com.aardarch.aardink.ui.view.GutterContent
import com.aardarch.aardink.ui.view.HintWindow
import com.aardarch.aardink.ui.view.HoldsKeys
import com.aardarch.aardink.ui.view.InlineContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * The code editor.
 *
 * Only the lines on screen are laid out and drawn, so typing, scrolling and highlighting cost the
 * same in a 50-line file and a 100,000-line one. The editor takes its own text input (keys, input
 * methods, the clipboard) on Android, desktop and the web.
 *
 * Layout (top → bottom):
 *   - [FindReplacePanel], while [findReplaceState] is visible
 *   - [AnnotationTooltip], after a tap on a gutter dot
 *   - the gutter and the text
 *   - [CompletionDropdown] strip, on touch devices (elsewhere completions, signature help, hover
 *     documentation and code actions pop up next to the caret or the symbol)
 *   - [KeyboardToolbarRow]
 *
 * @param options How the editor looks and behaves; see [EditorOptions].
 * @param diagnostics Diagnostics to show as gutter dots and squiggles, or null for the editor to
 *   ask [languageService] for them, 500 ms after it appears, after each pause in typing and at
 *   once on [CodeEditorState.revalidate], dropping any answer for text that has changed since it
 *   was asked. Either way their ranges
 *   move along with each edit until the next list arrives.
 * @param savedText Baseline text for the diff lane (typically the last-saved version).
 * @param onDiagnosticsChange Called with each list the editor collects from [languageService] while
 *   [diagnostics] is null; not called for a list the host passes.
 * @param onNavigateToLocation Called when go to definition (F12, Ctrl/Cmd+click) or the references
 *   list leads to another file: a [Location] in this document is shown here, and one elsewhere
 *   (its range [IntRange.EMPTY], with [Location.uri], [Location.line] and [Location.column]) is
 *   the host's to open.
 * @param onRequestGoToLine Invoked on Cmd/Ctrl+G. Hosts wire it to [GoToLineDialog]; the default
 *   does nothing, so the shortcut is inert until a host opts in.
 * @param onOpenLink Called with the target of a link opened by Ctrl/Cmd+click in the text, or by a
 *   click in hover, signature help or a completion's detail pane. Nothing else opens one. Left
 *   out, a link in any of those shows as its text.
 * @param inlineCompletionProvider What offers ghost text at the caret, once typing pauses: Tab accepts
 *   it, Alt+] and Alt+[ go through what is on offer, Escape dismisses it, and typing what it says
 *   keeps it. Nothing shows in a read-only editor, with a selection or several carets, in a snippet,
 *   or while an input method composes. An open completion list at the caret hides it, as in Monaco,
 *   and takes Tab; the touch strip does not, as a phone would otherwise never show any. A new
 *   instance needs no [remember]: it answers from the next ask, and what shows stays until then. Only
 *   null ends what is on offer.
 * @param commandPaletteItems The host's entries in the command palette ([EditorCommand.ShowCommandPalette],
 *   F1), listed among the editor's own by label. One that cannot be chosen now is left out.
 * @param widgets The host's composables in the text: view zones between lines, widgets at a place in it
 *   or in a corner of the view. Null, the default, shows none and costs nothing.
 * @param onGutterClick Called with a click or a tap in the gutter, the line counted from 0 and the part
 *   that was hit, whether or not it shows anything there. True takes it; false leaves the editor to
 *   select the line, fold it or show its problem, as without this.
 * @param onPointerEvent Called with what the pointer does over the gutter, the text and the widgets,
 *   before the editor acts on it, and with a press in the gutter before [onGutterClick]. True takes a
 *   press or a context menu from the editor, which then does nothing with it; for a move or a leave what
 *   it returns means nothing.
 * @param onEditorKeyEvent Called with each key that goes down or up while the text has the focus, before a
 *   chord, a popup or a binding of the editor's or the host's sees it. True takes the key, and what it
 *   would type. Text from an input method or a soft keyboard is not a key and does not come here.
 * @param onPaste Called after each paste, with the text and where it went.
 */
@Composable
public fun CodeEditorLayout(
    state: CodeEditorState,
    modifier: Modifier = Modifier,
    options: EditorOptions = EditorOptions(),
    languageService: LanguageService? = null,
    findReplaceState: FindReplaceState? = null,
    foldState: FoldState? = null,
    foldingProvider: FoldingProvider = NoOpFoldingProvider,
    diagnostics: List<Diagnostic>? = null,
    savedText: String = "",
    onCursorChange: (line: Int, column: Int) -> Unit = { _, _ -> },
    onDiagnosticsChange: (List<Diagnostic>) -> Unit = {},
    onNavigateToLocation: (Location) -> Unit = {},
    toolbarStyle: KeyboardToolbarStyle = KeyboardToolbarDefaults.style(),
    keyboardToolbarPlacement: KeyboardToolbarPlacement = KeyboardToolbarPlacement.BottomHover,
    onRequestGoToLine: () -> Unit = {},
    keyboardToolbarItems: List<KeyboardToolbarItem> = emptyList(),
    touchMenuItems: List<EditorMenuItem> = emptyList(),
    contextMenuItems: List<EditorMenuItem> = emptyList(),
    onOpenLink: (target: String) -> Unit = NoOpenLink,
    onFontSizeChange: ((TextUnit) -> Unit)? = null,
    inlineCompletionProvider: InlineCompletionProvider? = null,
    onSearchWorkspace: ((query: String, options: FindEngine.Options) -> Unit)? = null,
    diffProvider: DiffProvider = SimpleDiffProvider,
    commandPaletteItems: List<EditorMenuItem> = emptyList(),
    widgets: EditorWidgets? = null,
    onGutterClick: ((line: Int, part: GutterPart) -> Boolean)? = null,
    onPointerEvent: ((EditorPointerEvent) -> Boolean)? = null,
    onEditorKeyEvent: ((KeyEvent) -> Boolean)? = null,
    onPaste: ((PasteEvent) -> Unit)? = null,
) {
    // The typography with the options' size, and the size the editor zoomed to itself when it
    // owns the size (pinchToZoom without onFontSizeChange).
    val baseTypography = LocalEditorTypography.current
    var ownFontSize by remember { mutableStateOf(TextUnit.Unspecified) }
    val zoomable = options.pinchToZoom || onFontSizeChange != null
    val fontSize = when {
        onFontSizeChange == null && options.pinchToZoom && ownFontSize.isSpecified -> ownFontSize
        options.fontSize.isSpecified -> options.fontSize
        else -> baseTypography.fontSize
    }
    val typography = remember(baseTypography, fontSize, options.lineHeight) {
        val lineHeight = options.lineHeight.takeOrElse {
            if (fontSize == baseTypography.fontSize) {
                baseTypography.lineHeight
            } else {
                (baseTypography.lineHeight.value * fontSize.value / baseTypography.fontSize.value).sp
            }
        }
        baseTypography.copy(fontSize = fontSize, lineHeight = lineHeight)
    }
    val currentFontSize = rememberUpdatedState(fontSize)
    val currentOnFontSizeChange = rememberUpdatedState(onFontSizeChange)
    val zoomTo: (TextUnit) -> Unit = { wanted ->
        val size = (kotlin.math.round(wanted.value.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE) * 2f) / 2f).sp
        if (size != currentFontSize.value) {
            val callback = currentOnFontSizeChange.value
            if (callback != null) callback(size) else ownFontSize = size
        }
    }
    // Another document: everything the layout holds about the last one (popups, the view, its
    // scroll) starts afresh, and the focus stays in the editor if it was there.
    val handOver = remember { FocusHandOver() }
    if (handOver.state !== state) {
        handOver.focus = handOver.state?.isFocused == true
        handOver.state = state
    }
    CompositionLocalProvider(LocalEditorTypography provides typography) {
        key(state) {
            CodeEditorLayoutContent(
                state = state,
                modifier = modifier,
                options = options,
                languageService = languageService,
                findReplaceState = findReplaceState,
                foldState = foldState,
                foldingProvider = foldingProvider,
                diagnostics = diagnostics,
                savedText = savedText,
                onCursorChange = onCursorChange,
                onDiagnosticsChange = onDiagnosticsChange,
                onNavigateToLocation = onNavigateToLocation,
                toolbarStyle = toolbarStyle,
                keyboardToolbarPlacement = keyboardToolbarPlacement,
                onRequestGoToLine = onRequestGoToLine,
                keyboardToolbarItems = keyboardToolbarItems,
                touchMenuItems = touchMenuItems,
                contextMenuItems = contextMenuItems,
                onOpenLink = onOpenLink,
                inlineCompletionProvider = inlineCompletionProvider,
                onSearchWorkspace = onSearchWorkspace,
                diffProvider = diffProvider,
                commandPaletteItems = commandPaletteItems,
                widgets = widgets,
                onGutterClick = onGutterClick,
                onPointerEvent = onPointerEvent,
                onEditorKeyEvent = onEditorKeyEvent,
                onPaste = onPaste,
                zoom = if (zoomable) {
                    ZoomControl(
                        zoomBy = { factor -> zoomTo(currentFontSize.value * factor) },
                        step = { steps -> zoomTo((currentFontSize.value.value + steps).sp) },
                        reset = { zoomTo(if (options.fontSize.isSpecified) options.fontSize else baseTypography.fontSize) },
                    )
                } else {
                    null
                },
                handOver = handOver,
            )
        }
    }
}

/** What zooming does, for the commands and the gestures; null when the editor does not zoom. */
private class ZoomControl(val zoomBy: (Float) -> Unit, val step: (Int) -> Unit, val reset: () -> Unit)

/** Whether the line [offset] is on is among those on screen. */
private fun EditorView.isOnScreen(offset: Int): Boolean =
    frame.find(state.document.offsetToLineCol(offset.coerceIn(0, state.document.length)).first) != null

/** What a read-only editor says beside the caret when it refuses an edit. */
@Composable
private fun RefusalCard(message: String) {
    EditorChromeTheme {
        Surface(
            modifier = Modifier.testTag(EditorTestTags.READ_ONLY_MESSAGE),
            shape = RoundedCornerShape(6.dp),
            shadowElevation = 4.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            border = editorWidgetBorder(),
        ) {
            Text(
                text = message,
                modifier = Modifier.widthIn(max = 360.dp).padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** The lines on screen with a code lens still to be worked out. */
private fun EditorView.linesWaiting(): List<Int> = frame.lines.mapNotNull { shown -> shown.line.takeIf { inline.isWaiting(it) } }

/** The state a layout last showed, and whether the focus is to pass to the next one it shows. */
private class FocusHandOver {
    var state: CodeEditorState? = null
    var focus = false
}

@Composable
private fun CodeEditorLayoutContent(
    state: CodeEditorState,
    modifier: Modifier,
    options: EditorOptions,
    languageService: LanguageService?,
    findReplaceState: FindReplaceState?,
    foldState: FoldState?,
    foldingProvider: FoldingProvider,
    diagnostics: List<Diagnostic>?,
    savedText: String,
    onCursorChange: (line: Int, column: Int) -> Unit,
    onDiagnosticsChange: (List<Diagnostic>) -> Unit,
    onNavigateToLocation: (Location) -> Unit,
    toolbarStyle: KeyboardToolbarStyle,
    keyboardToolbarPlacement: KeyboardToolbarPlacement,
    onRequestGoToLine: () -> Unit,
    keyboardToolbarItems: List<KeyboardToolbarItem>,
    touchMenuItems: List<EditorMenuItem>,
    contextMenuItems: List<EditorMenuItem>,
    onOpenLink: (target: String) -> Unit,
    inlineCompletionProvider: InlineCompletionProvider?,
    onSearchWorkspace: ((query: String, options: FindEngine.Options) -> Unit)?,
    diffProvider: DiffProvider,
    commandPaletteItems: List<EditorMenuItem>,
    widgets: EditorWidgets?,
    onGutterClick: ((line: Int, part: GutterPart) -> Boolean)?,
    onPointerEvent: ((EditorPointerEvent) -> Boolean)?,
    onEditorKeyEvent: ((KeyEvent) -> Boolean)?,
    onPaste: ((PasteEvent) -> Unit)?,
    zoom: ZoomControl?,
    handOver: FocusHandOver,
) {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val theme = LocalEditorTheme.current
    val strings = LocalEditorStrings.current
    // ── Accessibility: the screen-reader mode, its live region, tab focus mode ──
    val screenReader = rememberScreenReaderMode(options.accessibilitySupport)
    val announcer = remember { EditorAnnouncer() }
    // Where the host's option sets it, and switched by Ctrl+M until the host gives another value.
    var tabFocus by remember(options.tabFocusMode) { mutableStateOf(options.tabFocusMode) }
    val diffColors = remember(theme) { DiffColors.of(theme) }
    // A theme without a default token colour falls back to the chrome's text colour, not the host's.
    val textColor = theme.tokenColors[TokenType.Default] ?: remember(theme) { EditorChromeColors(theme).foreground }

    val view = remember(state) { EditorView(state) }
    DisposableEffect(view) {
        view.attach()
        onDispose { view.detach() }
    }
    val diffSide = LocalDiffSide.current
    if (diffSide != null) {
        DisposableEffect(view, diffSide.onView) {
            diffSide.onView(view)
            onDispose { diffSide.onView(null) }
        }
    }
    val controller = remember(view) { EditorController(state, view) }
    // A request from the state (the accessible diff viewer closing) hands the focus to the text. Only one
    // made while this layout shows the state: one answered before, by an earlier layout, is not replayed.
    LaunchedEffect(controller) {
        snapshotFlow { state.focusRequests }.drop(1).collect { controller.requestFocus() }
    }

    if (onPointerEvent != null) {
        LaunchedEffect(controller) { controller.pointerEvents.tellMoves() }
    }

    // ── View state: the scroll and folds that only the layout holds, lent to the state ──
    val positionHost = remember(view, foldState) {
        object : ViewPositionHost {
            override fun position() = ViewPosition(
                firstVisibleLine = view.topLine,
                firstLineOffset = view.topLineOffset,
                scrollLeft = view.scroll.scrollX,
                foldedLines = foldState?.foldedRanges()?.map { it.startLine }.orEmpty(),
            )

            override fun restore(position: ViewPosition) {
                view.restoreTop(position.firstVisibleLine, position.firstLineOffset, position.scrollLeft)
                foldState?.restoreFolded(position.foldedLines)
            }
        }
    }
    DisposableEffect(positionHost) {
        // The host's fold state follows the document shown: the last one's folds are not this one's.
        // Effects run before the first layout pass, so they never show.
        if (foldState != null && foldState.owner !== state) {
            if (foldState.owner != null) foldState.reset(state) else foldState.owner = state
        }
        state.showIn(positionHost)
        onDispose { state.hiddenFrom(positionHost) }
    }
    LaunchedEffect(controller) {
        if (!handOver.focus) return@LaunchedEffect
        handOver.focus = false
        // The text field takes focus once it is composed.
        withFrameNanos { }
        controller.requestFocus()
    }

    val textVersion = state.textVersion

    // ── Diagnostics: the host's list, or the language service's ──────────────
    // Either way the tracker moves their ranges along with each edit until the next list.
    // It is the document's: with a second view of it, one of them asks and both hear.
    val diagnosticsTracker = state.shared.diagnosticsTracker
    val asks = state.shared.asks
    val currentOnDiagnosticsChange = rememberUpdatedState(onDiagnosticsChange)
    val collectDiagnostics = diagnostics == null
    DisposableEffect(state, collectDiagnostics) {
        val listener: (List<Diagnostic>) -> Unit = { currentOnDiagnosticsChange.value(it) }
        if (collectDiagnostics) {
            state.shared.diagnosticsListeners += listener
            // A view opened after the other's answer: there may be no other for a while.
            if (asks.isAsked(SharedAsks.DIAGNOSTICS)) listener(diagnosticsTracker.diagnostics)
        }
        onDispose { state.shared.diagnosticsListeners -= listener }
    }
    LaunchedEffect(state, languageService, collectDiagnostics) {
        if (!collectDiagnostics) return@LaunchedEffect
        val publish: (List<Diagnostic>) -> Unit = { list ->
            diagnosticsTracker.replace(list)
            state.shared.diagnosticsListeners.forEach { it(list) }
        }
        asks.ask(
            SharedAsks.DIAGNOSTICS,
            languageService,
            clear = { if (diagnosticsTracker.diagnostics.isNotEmpty()) publish(emptyList()) },
        ) { service ->
            var askedVersion: Int? = null
            snapshotFlow { state.textVersion to state.revalidations }.collectLatest { (textVersion, _) ->
                // Asked once typing pauses, as Monaco's validation is; collectLatest drops a pass
                // still running when the next edit comes. The first pass waits too, so that it runs
                // after the editor's first frames rather than among them: on the web it shares their
                // thread, and in among the first highlighting pass it could hold up a frame. Only a
                // revalidate() of text already asked about goes at once.
                val edited = textVersion != askedVersion
                askedVersion = textVersion
                if (edited) delay(DIAGNOSTICS_DEBOUNCE_MS)
                val document = state.document.snapshot()
                val list = if (state.exceedsAnalysisLimit) {
                    emptyList()
                } else {
                    withContext(state.computeDispatcher) { service.diagnostics(document) }
                }
                // An edit made straight through the document bumps no text version, and cancels
                // nothing: the answer is for text that no longer exists.
                if (state.document.version != document.version) return@collectLatest
                publish(list)
            }
        }
    }
    // A list the host has just passed is shown as it is, and handed to the tracker after this
    // composition; from then on the tracker's copy, moved along with the edits, is shown.
    // Each layout hands a list over once: two that pass one each must not take turns for ever.
    var handedOver by remember(state) { mutableStateOf<List<Diagnostic>?>(null) }
    val shownDiagnostics = if (diagnostics != null && handedOver !== diagnostics) diagnostics else diagnosticsTracker.diagnostics
    SideEffect {
        if (handedOver !== diagnostics) {
            handedOver = diagnostics
            if (diagnostics != null) diagnosticsTracker.replace(diagnostics)
        }
    }
    val currentShownDiagnostics = rememberUpdatedState(shownDiagnostics)
    // The same problems, found by line: the screen-reader mode looks up the caret's line on each move.
    val currentDiagnosticLines = rememberUpdatedState(remember(shownDiagnostics) { DiagnosticLines(shownDiagnostics) })

    // ── Document symbols: asked after each pause in typing, moved with edits between ─
    LaunchedEffect(state, languageService) {
        asks.ask(SharedAsks.SYMBOLS, languageService, clear = { state.publishSymbols(emptyList()) }) { service ->
            snapshotFlow { state.textVersion to state.languageRefreshes }.collectLatest {
                delay(SYMBOLS_DEBOUNCE_MS)
                val document = state.document.snapshot()
                val list = if (state.exceedsAnalysisLimit) {
                    emptyList()
                } else {
                    withContext(state.computeDispatcher) { service.documentSymbols(document) }
                }
                if (state.document.version != document.version) return@collectLatest
                state.publishSymbols(list)
            }
        }
    }
    var showSymbolPicker by remember { mutableStateOf(false) }
    // What the command palette lists, while it is up: what could run as it opened.
    var palette by remember { mutableStateOf<List<PaletteRow>?>(null) }

    // Shift+Alt+Right: the language service's next larger range, else the editor's own.
    val expandSelection: suspend () -> Unit = expand@{
        val service = languageService
        val selection = state.selection
        val version = state.textVersion
        if (service != null) {
            val document = state.document.snapshot()
            val chain = withContext(state.computeDispatcher) { service.selectionRanges(document, listOf(selection.min)) }.firstOrNull()
            if (state.textVersion != version) return@expand
            var range = chain
            while (range != null) {
                val r = range.range
                val holds = r.first <= selection.min && r.last + 1 >= selection.max
                if (holds && (r.first < selection.min || r.last + 1 > selection.max)) {
                    state.growSelection(r)
                    return@expand
                }
                range = range.parent
            }
        }
        state.expandSelectionByText()
    }
    val goToSymbol: (DocumentSymbol) -> Unit = { symbol ->
        showSymbolPicker = false
        val name = symbol.selectionRange
        val end = if (name.isEmpty()) name.first else name.last + 1
        state.navigateTo(name.first, TextRange(name.first, end))
        controller.requestFocus()
    }

    // Completion state. With a hardware keyboard the list sits at the caret and the arrows move
    // its selection; on a touch device it is a strip above the keyboard.
    var completionItems by remember { mutableStateOf<List<CompletionItem>>(emptyList()) }
    // What the service answered, before the editor sorted (and perhaps filtered) it into completionItems.
    var allCompletionItems by remember { mutableStateOf<List<CompletionItem>>(emptyList()) }
    var showCompletion by remember { mutableStateOf(false) }
    var completionJob by remember { mutableStateOf<Job?>(null) }
    var completionSelected by remember { mutableIntStateOf(0) }
    val completionAtCaret = !PlatformInfo.hasSoftKeyboard
    LaunchedEffect(completionItems) { completionSelected = 0 }

    // Hover documentation: after the mouse rests on a symbol, or from the touch menu's "Info".
    var hover by remember { mutableStateOf<HoverShown?>(null) }
    var hoverJob by remember { mutableStateOf<Job?>(null) }
    // What a card says, or is about to, came from the service that wrote it.
    LaunchedEffect(languageService) {
        hoverJob?.cancel()
        hover = null
    }

    // The references list (Shift+F12), at the caret it was asked for.
    var references by remember { mutableStateOf<ReferencesShown?>(null) }
    var referenceSelected by remember { mutableIntStateOf(0) }

    // Code actions, Signature help & Rename state
    var showCodeActionsMenu by remember { mutableStateOf(false) }
    // What the code-action menu offers, and the offset it opens at: set by whatever opened it.
    var menuActions by remember { mutableStateOf<List<CodeAction>>(emptyList()) }
    var menuAnchor by remember { mutableIntStateOf(-1) }
    var currentSignatureHelp by remember { mutableStateOf<SignatureHelp?>(null) }
    var showSignatureHelp by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameTargetName by remember { mutableStateOf("") }
    var renameTargetRange by remember { mutableStateOf(IntRange.EMPTY) }
    var renameTargetVersion by remember { mutableIntStateOf(0) }

    // ── Rename: resolve the symbol the host asked to rename, then open the dialog ─
    // A null `prepareRename` means "this symbol cannot be renamed" — including the default
    // implementation of a service that has no rename at all. Opening the dialog anyway produced a
    // prompt whose confirmation silently did nothing, so the request just ends here instead.
    LaunchedEffect(state, languageService) {
        snapshotFlow { state.pendingRename }.collect { request ->
            if (request == null) return@collect
            state.clearRename()
            val text = state.document.text
            // Taken here, on the main thread: the service runs on the compute dispatcher and must
            // not see the document change under it.
            val document = state.document.snapshot()
            // Same guard the rename itself has: the server answers later, and a range measured
            // against the older text would be sliced from a document that has since changed.
            val requestedVersion = state.textVersion
            val range = withContext(state.computeDispatcher) {
                languageService?.prepareRename(document, request.offset)
            } ?: return@collect
            if (range.isEmpty() || state.textVersion != requestedVersion) return@collect
            if (range.first < 0 || range.last >= text.length) return@collect
            renameTargetRange = range
            renameTargetName = text.substring(range.first, range.last + 1)
            renameTargetVersion = requestedVersion
            showRenameDialog = true
        }
    }

    // Unconditional, unlike the find and fold effects whose visible state lives in their nullable
    // holders: the popup's state is remembered here, so the effect must still run when the host
    // detaches the service in order to take the popup down with it.
    LaunchedEffect(languageService, state.selection, textVersion) {
        if (languageService == null) {
            showSignatureHelp = false
            currentSignatureHelp = null
            return@LaunchedEffect
        }
        val offset = state.selection.start
        if (offset < 0 || offset > state.document.length) return@LaunchedEffect
        // Keep asking while the cursor sits inside the argument list, not just right after
        // '(' or ',' — otherwise the popup vanishes on the first character of an argument.
        // The service decides when the context has stopped being valid by returning null.
        if (!isInsideCallArguments(state.document, offset)) {
            showSignatureHelp = false
            currentSignatureHelp = null
            return@LaunchedEffect
        }
        // Debounced like the find and folding passes: a language server should not field a
        // request per keystroke.
        delay(SIGNATURE_HELP_DEBOUNCE_MS)
        val document = state.document.snapshot()
        val sig = withContext(state.computeDispatcher) {
            languageService.signatureHelp(document, offset)
        }
        currentSignatureHelp = sig
        showSignatureHelp = sig != null && sig.signatures.isNotEmpty()
    }

    // Annotation tooltip: shown when user taps a gutter dot or a squiggle, or reaches a problem with F8
    var tooltipDiagnostic by remember { mutableStateOf<Diagnostic?>(null) }
    // With F8: which problem of how many the tooltip shows.
    var problemCounter by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    // Quick fixes for the tapped diagnostic — the only way the action menu is opened. Tapping a
    // gutter dot doesn't move the cursor, so actions are fetched for the diagnostic's own range,
    // lazily, rather than for every cursor position the user passes through.
    // Not keyed on the text version: the tooltip is dismissed by any edit (see the sync effect
    // below), because its diagnostic's range describes text that no longer exists.
    var tooltipCodeActions by remember { mutableStateOf<List<CodeAction>>(emptyList()) }
    LaunchedEffect(languageService, tooltipDiagnostic) {
        tooltipCodeActions = emptyList()
        val tooltip = tooltipDiagnostic ?: return@LaunchedEffect
        if (languageService == null) return@LaunchedEffect
        val document = state.document.snapshot()
        tooltipCodeActions = withContext(state.computeDispatcher) {
            languageService.codeActions(document, tooltip.range)
        }
    }

    // Diff lane: compute line diffs when savedText or document changes
    var diffLane by remember { mutableStateOf(DiffLane.None) }
    LaunchedEffect(savedText, textVersion, diffProvider, diffSide != null) {
        if (savedText.isEmpty() || diffSide != null) {
            diffLane = DiffLane.None
            return@LaunchedEffect
        }
        // Debounced like find and folding: the lane can lag typing by a moment, and a burst of
        // keystrokes costs one diff rather than one each.
        delay(DIFF_DEBOUNCE_MS)
        val current = state.document.text
        if (current == savedText) {
            diffLane = DiffLane.None
            return@LaunchedEffect
        }
        diffLane = withContext(state.computeDispatcher) { DiffLane.of(diffProvider.diff(savedText.lines(), current.lines())) }
    }
    val shownDiffLane = diffSide?.lane ?: diffLane
    val diffAnnotations = shownDiffLane.marks

    // Gutter annotations: the most severe diagnostic starting on each line; hints get none.
    val gutterAnnotations = remember(shownDiagnostics) {
        val document = state.document
        shownDiagnostics
            .filter { it.severity != DiagnosticSeverity.Hint }
            .groupBy { it.lineIn(document) }
            .mapValues { (_, diags) ->
                when (diags.minOf { it.severity }) {
                    DiagnosticSeverity.Error -> GutterAnnotationKind.Error
                    DiagnosticSeverity.Warning -> GutterAnnotationKind.Warning
                    else -> GutterAnnotationKind.Info
                }
            }
    }

    val triggerChars = remember(languageService) {
        languageService?.triggerCharacters ?: emptySet()
    }

    // Any edit — typed, applied from a quick fix, or made by the host — leaves the tapped
    // diagnostic's range and the code-action menu pointing at text that has moved.
    LaunchedEffect(state) {
        snapshotFlow { state.textVersion }.collect {
            tooltipDiagnostic = null
            showCodeActionsMenu = false
        }
    }

    // The completion dropdown manages its own visibility while the user is typing (see
    // handleSingleCharacterInsert below); every OTHER kind of edit — undo/redo, a quick fix, a
    // rename, a key command, a host-driven loadText — closes it, because its items were addressed
    // to text that just changed under it in a way typing's own re-addressing doesn't cover.
    // A snippet's choice stop (`${1|one,two|}`) offers its choices in the same list, as Monaco's.
    // Only on reaching the stop: once one is taken, the list stays closed.
    LaunchedEffect(state) {
        var offeredAt: Pair<Any?, Int>? = null
        snapshotFlow { Triple(state.externalEditVersion, state.snippet, state.snippet?.version) }.collect { (_, snippet, version) ->
            val choices = snippet?.currentChoices
            val stop = snippet to (version ?: 0)
            if (choices != null && stop != offeredAt) {
                offeredAt = stop
                val range = snippet.currentRanges().first()
                completionJob?.cancel()
                completionItems = choices.map { CompletionItem(it, CompletionKind.Value, it, replaceRange = range.min until range.max) }
                allCompletionItems = completionItems
                showCompletion = true
            } else {
                showCompletion = false
            }
        }
    }

    // Report cursor position changes upward
    LaunchedEffect(state) {
        snapshotFlow { state.selection }.collect { sel ->
            val (line, col) = state.document.offsetToLineCol(sel.start)
            onCursorChange(line + 1, col + 1)
        }
    }

    // ── Find/Replace: re-run search on query/option/text changes (debounced) ──
    if (findReplaceState != null) {
        // Find in selection: the place searched follows the text, and is taken from the selection
        // when the option goes on, and on each opening of the panel with text selected.
        DisposableEffect(findReplaceState, state) {
            val document = state.document
            document.addChangeListener(findReplaceState.scopeTracker)
            onDispose { document.removeChangeListener(findReplaceState.scopeTracker) }
        }
        LaunchedEffect(findReplaceState, state) {
            snapshotFlow { findReplaceState.inSelection to findReplaceState.showRequests }.collect { (on, _) ->
                if (!on) {
                    findReplaceState.scopeTracker.replace(emptyList())
                    return@collect
                }
                val selection = state.selection
                val selected = selection.min until selection.max
                val isAMatch = findReplaceState.matches.getOrNull(findReplaceState.currentMatchIndex) == selected
                when {
                    !selection.collapsed && !isAMatch -> findReplaceState.scopeTracker.replace(listOf(selected))

                    findReplaceState.scopeTracker.items.isEmpty() -> {
                        val document = state.document
                        val line = document.offsetToLineCol(selection.end.coerceIn(0, document.length)).first
                        findReplaceState.scopeTracker.replace(listOf(document.lineStart(line) until document.lineEnd(line)))
                    }
                }
            }
        }
        LaunchedEffect(findReplaceState, state) {
            snapshotFlow {
                listOf(
                    findReplaceState.visible,
                    findReplaceState.query,
                    findReplaceState.caseSensitive,
                    findReplaceState.wholeWord,
                    findReplaceState.useRegex,
                    findReplaceState.scope,
                    findReplaceState.scopeLost,
                    state.textVersion,
                )
            }.collectLatest { _ ->
                // collectLatest: a newer query or edit cancels a search still running.
                if (!findReplaceState.visible || findReplaceState.query.isEmpty() || findReplaceState.scopeLost) {
                    findReplaceState.matches = emptyList()
                    findReplaceState.matchesCapped = false
                    findReplaceState.currentMatchIndex = -1
                    return@collectLatest
                }
                delay(200)
                val text = state.document.text
                val opts = findReplaceState.toOptions()
                val scope = findReplaceState.scope
                val found = withContext(state.computeDispatcher) {
                    FindEngine.findAllCooperatively(text, findReplaceState.query, opts, EditorLimits.maxFindMatches, scope)
                }
                findReplaceState.matches = found.matches
                findReplaceState.matchesCapped = found.capped
                findReplaceState.currentMatchIndex = if (found.matches.isEmpty()) -1 else 0
            }
        }
    }

    // ── Folding: recompute foldable ranges when text changes ─────────────────
    if (foldState != null) {
        LaunchedEffect(foldState, state, foldingProvider) {
            snapshotFlow { state.textVersion to state.languageRefreshes }.collectLatest {
                delay(200)
                currentFoldableRanges(state, foldingProvider)?.let(foldState::updateFoldableRanges)
            }
        }
    }

    // ── Sticky scroll: the first lines of the ranges the top of the view is inside ─
    // The host's foldable ranges; without a fold state, ranges asked of the folding provider for
    // sticky scroll alone, on the same schedule as folding.
    var ownStickyRanges by remember { mutableStateOf<List<FoldRange>>(emptyList()) }
    if (options.stickyScroll && foldState == null) {
        LaunchedEffect(state, foldingProvider) {
            snapshotFlow { state.textVersion to state.languageRefreshes }.collectLatest {
                delay(200)
                currentFoldableRanges(state, foldingProvider)?.let { ownStickyRanges = it }
            }
        }
    }
    // Symbols that span lines, when the language service has any, as VS Code's sticky scroll
    // prefers its outline; the fold ranges otherwise.
    val symbolStickyRanges = if (options.stickyScroll) {
        val symbols = state.symbols
        remember(symbols) { symbolStickyRanges(symbols, state.document) }
    } else {
        emptyList()
    }
    val stickySource = when {
        !options.stickyScroll -> emptyList()
        symbolStickyRanges.isNotEmpty() -> symbolStickyRanges
        else -> foldState?.foldableRanges ?: ownStickyRanges
    }
    val stickyRanges = remember(stickySource) { stickySource.sortedWith(compareBy<FoldRange>({ it.startLine }, { -it.endLine })) }

    // ── The view's place, for the host ───────────────────────────────────────
    LaunchedEffect(state, view, density) {
        snapshotFlow {
            val frame = view.frame
            val scroll = view.scroll
            with(density) {
                ViewportInfo(
                    scrollTop = scroll.scrollY.toDp().value,
                    scrollLeft = scroll.scrollX.toDp().value,
                    firstVisibleLine = frame.lines.firstOrNull()?.line ?: 0,
                    lastVisibleLine = frame.lines.lastOrNull()?.line ?: 0,
                    height = scroll.viewportHeight.toFloat().toDp().value,
                    contentHeight = scroll.contentHeight.toDp().value,
                )
            }
        }.collect { state.viewport = it }
    }

    // ── Occurrences of the symbol at a resting caret ─────────────────────────
    val occurrenceStyle =
        remember(theme) { DecorationStyle(background = theme.selectionColor.copy(alpha = theme.selectionColor.alpha * 0.5f)) }
    LaunchedEffect(state, languageService, options.occurrencesHighlight, occurrenceStyle) {
        if (!options.occurrencesHighlight) {
            state.showOccurrences(emptyList())
            return@LaunchedEffect
        }
        val service = languageService
        snapshotFlow { state.selection to state.textVersion }.collectLatest { (selection, _) ->
            state.showOccurrences(emptyList())
            if (!selection.collapsed || state.exceedsAnalysisLimit) return@collectLatest
            delay(OCCURRENCES_DELAY_MS)
            val caret = selection.end
            val document = state.document.snapshot()
            val given = if (service != null) {
                withContext(state.computeDispatcher) { service.documentHighlights(document, caret) }.map { it.range }
            } else {
                emptyList()
            }
            val ranges = given.ifEmpty {
                // The word at the caret, as a whole word, as VS Code highlights without a service.
                val word = TextNavigator.wordAt(document, caret)
                if (word.isEmpty()) {
                    emptyList()
                } else {
                    val query = document.subSequence(word.first, word.last + 1).toString()
                    val options = FindEngine.Options(caseSensitive = true, wholeWord = true)
                    withContext(state.computeDispatcher) {
                        FindEngine.findAllCooperatively(document.text, query, options, EditorLimits.maxFindMatches).matches
                    }
                }
            }
            if (state.document.version != document.version) return@collectLatest
            state.showOccurrences(ranges.map { Decoration(it, occurrenceStyle) })
        }
    }

    // ── Linked editing: the ranges linked to the one at the caret ────────────
    LaunchedEffect(state, languageService, options.linkedEditing) {
        val service = languageService
        if (!options.linkedEditing || service == null) {
            state.setLinkedRanges(emptyList(), state.document.version)
            return@LaunchedEffect
        }
        snapshotFlow { state.selection to state.textVersion }.collectLatest { (selection, _) ->
            delay(LINKED_EDITING_DELAY_MS)
            val document = state.document.snapshot()
            val linked = withContext(state.computeDispatcher) { service.linkedEditingRanges(document, selection.end) }
            state.setLinkedRanges(linked?.ranges.orEmpty().map { it.first until it.last + 1 }, document.version)
        }
    }

    // ── Semantic tokens: a layer of colours over the syntax's, moved with edits between answers ─
    LaunchedEffect(state, languageService, options.semanticHighlighting) {
        // Another service's colours mean nothing in this one's language, and it may be long in
        // answering, or never answer. The same service coming back still stands by its own.
        val clear = { state.clearSemanticTokens() }
        asks.ask(SharedAsks.SEMANTIC_TOKENS, languageService.takeIf { options.semanticHighlighting }, clear, clear) { service ->
            snapshotFlow { state.textVersion to state.languageRefreshes }.collectLatest {
                delay(SEMANTIC_TOKENS_DEBOUNCE_MS)
                if (state.exceedsAnalysisLimit) {
                    state.clearSemanticTokens()
                    return@collectLatest
                }
                val document = state.document.snapshot()
                // The lines on screen are asked about on their own while the whole answer is on its way,
                // so that they are coloured first. A service that cannot answer a range says null, and
                // then nothing is shown before the whole answer.
                val frame = view.frame
                val runs = if (frame.lines.isEmpty()) {
                    emptyList()
                } else {
                    val shown = frame.lines
                    InlineContent.hintWindow(null, shown.first().line..shown.last().line, shown.size, view.foldLayout, frame.lineCount).runs
                }
                coroutineScope {
                    val early = runs.map { lines ->
                        launch {
                            val part = withContext(state.computeDispatcher) {
                                service.semanticTokens(document, InlineContent.hintRange(document, lines))
                            }
                            if (part != null) state.applySemanticTokensToLines(part, document, lines)
                        }
                    }
                    val tokens = withContext(state.computeDispatcher) { service.semanticTokens(document) }
                    // The whole answer replaces any part of it, and a part must not land after it.
                    early.forEach { it.cancelAndJoin() }
                    state.applySemanticTokens(tokens, document)
                }
            }
        }
    }

    // ── Inlay hints: asked for around the view after a pause, moved with edits between answers ─
    LaunchedEffect(state, view, languageService, options.inlayHints) {
        // What is here came from a service, and a change of either the service or the switch ends that.
        state.publishInlayHints(emptyList())
        val service = languageService.takeIf { options.inlayHints } ?: return@LaunchedEffect
        var asked: HintWindow? = null
        snapshotFlow {
            val frame = view.frame
            val shown = frame.lines
            if (shown.isEmpty()) return@snapshotFlow null
            val window = InlineContent.hintWindow(
                asked,
                shown.first().line..shown.last().line,
                shown.size,
                view.foldLayout,
                frame.lineCount,
            )
            asked = window
            Triple(state.textVersion, state.languageRefreshes, window)
        }.filterNotNull().collectLatest { (_, _, window) ->
            delay(INLAY_HINTS_DEBOUNCE_MS)
            if (state.exceedsAnalysisLimit) {
                state.publishInlayHints(emptyList())
                return@collectLatest
            }
            val document = state.document.snapshot()
            val show: (List<InlayHint>) -> Unit = { hints ->
                if (state.document.version == document.version) state.publishInlayHints(InlineContent.usableHints(hints, document, window))
            }
            show(InlineContent.askForHints(service, document, window, state.computeDispatcher, showEarly = show))
        }
    }

    // ── Code lenses: asked for after a pause, and again when one still to be worked out comes on screen ─
    LaunchedEffect(state, view, languageService, options.codeLens) {
        // As with hints: what is here came from a service, and a change of either ends that.
        val clear = { state.publishCodeLenses(emptyList()) }
        asks.ask(SharedAsks.CODE_LENSES, languageService.takeIf { options.codeLens }, clear, clear) { service ->
            var answered: Pair<Int, Int>? = null
            // A first answer may leave the same lines waiting as before it, which alone asks nothing.
            var firstAnswers by mutableIntStateOf(0)
            snapshotFlow {
                state.codeLenses
                val waiting = view.linesWaiting() + state.shared.lensesWaiting.filterKeys { it !== state }.values.flatten()
                Triple(state.textVersion to state.languageRefreshes, waiting, firstAnswers)
            }.collectLatest { (version, waiting) ->
                if (version == answered && waiting.isEmpty()) return@collectLatest
                delay(CODE_LENSES_DEBOUNCE_MS)
                if (state.exceedsAnalysisLimit) {
                    state.publishCodeLenses(emptyList())
                    return@collectLatest
                }
                val document = state.document.snapshot()
                val show: (List<CodeLens>) -> Unit = { lenses ->
                    if (state.document.version == document.version) {
                        state.publishCodeLenses(lenses.filter { it.offset in 0..document.length })
                    }
                }
                // Asked again about the same text, all its rows are up, and part of an answer would
                // take off those of whoever is slow: this may go on until something more is known.
                val first = version != answered
                show(InlineContent.askForLenses(service, document, state.computeDispatcher, showEarly = if (first) show else { _ -> }))
                answered = version
                if (first) firstAnswers++
            }
        }
    }
    // The other view may be the one that asks: it hears what waits on this one's screen.
    LaunchedEffect(state, view, languageService, options.codeLens) {
        if (languageService == null || !options.codeLens) return@LaunchedEffect
        try {
            snapshotFlow {
                state.codeLenses
                view.linesWaiting()
            }.collect { if (state.shared.views.size > 1) state.shared.lensesWaiting += state to it }
        } finally {
            state.shared.lensesWaiting -= state
        }
    }

    // ── Inline completions: what the provider offers at the caret, once typing pauses ─
    // Not keyed on the provider: a host may well build one in composition, and each recomposition
    // would then end what shows, and what ghost text showing recomposes is a host's accept button.
    val currentInlineProvider = rememberUpdatedState(inlineCompletionProvider)
    val offersInlineCompletions = inlineCompletionProvider != null && !options.readOnly
    LaunchedEffect(state, offersInlineCompletions) {
        val completions = state.inlineCompletions
        // What is on offer came from a provider, and losing it, or being read-only, ends it.
        completions.clear()
        completions.provided = offersInlineCompletions
        if (!offersInlineCompletions) return@LaunchedEffect
        // Latest: a newer ask, or none, calls off the pause and a provider still at work.
        snapshotFlow { completions.ask }.collectLatest { ask ->
            if (ask == null) return@collectLatest
            if (!ask.now) delay(INLINE_COMPLETIONS_DEBOUNCE_MS)
            if (state.exceedsAnalysisLimit) return@collectLatest
            val provider = currentInlineProvider.value ?: return@collectLatest
            val document = state.document.snapshot()
            completions.answer(ask, document.version, askForInlineCompletions(provider, document, ask.caret, state))
        }
    }
    DisposableEffect(state) {
        onDispose {
            state.inlineCompletions.provided = false
            state.inlineCompletions.clear()
        }
    }

    // ── Colours: a swatch before each colour the language service finds, and their picker ─
    LaunchedEffect(state, languageService, options.colorDecorators) {
        val service = languageService.takeIf { options.colorDecorators }
        asks.ask(SharedAsks.COLORS, service, clear = { state.publishDocumentColors(emptyList()) }) { service ->
            snapshotFlow { state.textVersion to state.languageRefreshes }.collectLatest {
                delay(COLORS_DEBOUNCE_MS)
                val document = state.document.snapshot()
                val found = if (state.exceedsAnalysisLimit) {
                    emptyList()
                } else {
                    withContext(state.computeDispatcher) {
                        service.documentColors(document)
                    }
                }
                if (state.document.version == document.version) state.publishDocumentColors(found)
            }
        }
    }
    val colorAt: (Int) -> ColorInfo? = { offset ->
        state.documentColors.firstOrNull { !it.range.isEmpty() && offset >= it.range.first && offset <= it.range.last + 1 }
    }
    // The colour the picker is open for, while it is.
    var pickingColor by remember { mutableStateOf<ColorInfo?>(null) }
    // A click on a swatch opens the picker for its colour, as a hover on VS Code's does.
    SideEffect { view.inline.onSwatchClick = { offset -> colorAt(offset)?.let { pickingColor = it } } }
    val applyColor: (ColorInfo, Color) -> Unit = { info, color ->
        pickingColor = null
        val service = languageService
        val version = state.textVersion
        coroutineScope.launch {
            val document = state.document.snapshot()
            val presentation = service?.let {
                withContext(state.computeDispatcher) { it.colorPresentations(document, info, color) }
            }?.firstOrNull()
            if (state.textVersion != version) return@launch
            val edit = presentation?.textEdit ?: TextEdit(info.range, presentation?.label ?: cssHex(color))
            state.applyTextEdits(listOf(edit))
        }
        controller.requestFocus()
    }

    // ── Host decorations: their gutter bars ──────────────────────────────────
    val gutterDecorationMarks by remember(state) {
        derivedStateOf { lineMarks(state.shownDecorations, state.document) { it.gutterColor } }
    }
    val gutterGlyphs by remember(state) { derivedStateOf { glyphMarks(state.shownDecorations, state.document) } }

    // ── Hover: the decorations' messages, diagnostics and documentation under a resting mouse ─
    val currentHoverDelay = rememberUpdatedState(options.hoverDelayMs)
    val currentHoverHidingDelay = rememberUpdatedState(options.hoverHidingDelayMs)
    val showHover: suspend (Int, Offset?) -> Unit = hover@{ offset, restedAt ->
        val service = languageService
        val here = currentShownDiagnostics.value
            .filter { offset in it.range.first..it.range.last + 1 }
            .sortedBy { it.severity }
        val decorated = state.shownDecorations.filter { decoration ->
            decoration.style.hoverMessage != null && !decoration.range.isEmpty() &&
                offset in decoration.range.first..decoration.range.last + 1
        }
        val messages = decorated.mapNotNull { it.style.hoverMessage }
        val word = TextNavigator.wordAt(state.document, offset)
        val colorHere = if (options.colorDecorators && !options.readOnly) colorAt(offset) else null
        if (here.isEmpty() && messages.isEmpty() && colorHere == null && (service == null || word.isEmpty())) return@hover
        val version = state.textVersion
        val document = state.document.snapshot()
        val doc = if (service != null && !word.isEmpty()) {
            withContext(state.computeDispatcher) { service.hoverDoc(document, offset) }
        } else {
            null
        }
        val actions = if (service != null && here.isNotEmpty()) {
            withContext(state.computeDispatcher) { service.codeActions(document, here.first().range) }
        } else {
            emptyList()
        }
        if (state.textVersion != version || (doc == null && here.isEmpty() && messages.isEmpty() && colorHere == null)) return@hover
        val starts = here.map { it.range.first } + decorated.map { it.range.first } + listOfNotNull(colorHere?.range?.first) +
            listOfNotNull(word.first.takeUnless { word.isEmpty() })
        val ends = here.map { it.range.last + 1 } + decorated.map { it.range.last + 1 } + listOfNotNull(colorHere?.range?.last?.plus(1)) +
            listOfNotNull((word.last + 1).takeUnless { word.isEmpty() })
        hover = HoverShown(doc, starts.min(), ends.max(), here, actions, messages, restedAt)
    }
    LaunchedEffect(controller, languageService) {
        snapshotFlow { controller.hoverAt }.collectLatest { at ->
            if (at == null) return@collectLatest
            delay(currentHoverDelay.value)
            val hit = view.offsetAt(at)
            if (hover?.holding == true) return@collectLatest
            // An inlay hint with a tooltip is about itself, not the text it stands in front of.
            val tooltip = hit.injection?.tooltip
            if (tooltip != null) {
                hover = HoverShown(HoverDoc(hit.injection.text.trim(), tooltip), hit.offset, hit.offset, restedAt = at)
                return@collectLatest
            }
            // What a click does something on says it itself, and is not the text of the line under it.
            if (hit.injection?.id == null) showHover(hit.offset, at)
        }
    }
    // A mouse that moves on takes the card down, but not at once: it has to be able to cross to
    // the card, for a link or Quick Fix. Over the card it stays, and goes when the mouse leaves.
    LaunchedEffect(controller) {
        snapshotFlow { hover?.takeIf { !it.holding && controller.hoverAt != it.restedAt } }.collectLatest { leaving ->
            if (leaving == null) return@collectLatest
            delay(currentHoverHidingDelay.value)
            hover = null
        }
    }
    // Typing or scrolling takes it down: it describes where the mouse was.
    LaunchedEffect(state, view) {
        snapshotFlow { state.textVersion to view.scroll.scrollY }.collect { hover = null }
    }

    // ── Go to definition, references, format ─────────────────────────────────
    val currentOnNavigateToLocation = rememberUpdatedState(onNavigateToLocation)
    // A place in this document is shown here; one in another file is the host's to open.
    val openLocation: (Location) -> Unit = { found ->
        val location = found.resolvedIn(state.document, state.uri)
        if (location.isIn(state.document)) {
            val start = location.range.first
            val end = (location.range.last + 1).coerceIn(start, state.document.length)
            state.navigateTo(start, TextRange(start, end))
        } else {
            currentOnNavigateToLocation.value(location)
        }
    }
    val goToDefinition: () -> Boolean = definition@{
        val service = languageService ?: return@definition false
        val offset = state.selection.end
        coroutineScope.launch {
            val version = state.textVersion
            val document = state.document.snapshot()
            val location = withContext(state.computeDispatcher) { service.definition(document, offset) } ?: return@launch
            if (state.textVersion == version) openLocation(location)
        }
        true
    }
    val findReferences: () -> Boolean = find@{
        val service = languageService ?: return@find false
        val offset = state.selection.end
        coroutineScope.launch {
            val version = state.textVersion
            val document = state.document.snapshot()
            val found = withContext(state.computeDispatcher) { service.references(document, offset) }
            if (state.textVersion != version || found.isEmpty()) return@launch
            referenceSelected = 0
            references = ReferencesShown(offset, found.map { ReferenceItem.of(it.resolvedIn(document, state.uri), document) })
        }
        true
    }
    // Shift+Alt+F: the selection through formatRange, else the whole document through format,
    // whose result is reduced to the lines that change, so carets and folds elsewhere stay put.
    // Either way one undo step.
    val formatWith: (selectionOnly: Boolean) -> Boolean = format@{ selectionOnly ->
        val service = languageService ?: return@format false
        val selection = state.selection
        if (selectionOnly && selection.collapsed) return@format false
        val formatting = state.formattingOptions
        coroutineScope.launch {
            val version = state.textVersion
            val document = state.document.snapshot()
            val edits = withContext(state.computeDispatcher) {
                if (!selectionOnly) {
                    MinimalEdits.between(document.text, service.format(document, formatting))
                } else {
                    service.formatRange(document, selection.min until selection.max, formatting)
                }
            }
            if (state.textVersion == version && edits.isNotEmpty()) state.applyTextEdits(edits)
        }
        true
    }
    val format: () -> Boolean = { formatWith(!state.selection.collapsed) }
    // Ctrl+.: the quick fixes for the most severe diagnostic at the caret, else for the selection.
    val showCodeActions: () -> Boolean = actions@{
        val service = languageService ?: return@actions false
        val caret = state.selection
        val target = currentShownDiagnostics.value
            .filter { caret.min in it.range.first..it.range.last + 1 }
            .minByOrNull { it.severity }
        val range = target?.range ?: (caret.min until caret.max)
        coroutineScope.launch {
            val version = state.textVersion
            val document = state.document.snapshot()
            val actions = withContext(state.computeDispatcher) { service.codeActions(document, range) }
            if (state.textVersion != version || actions.isEmpty()) return@launch
            menuActions = actions
            menuAnchor = if (range.isEmpty()) caret.min else range.first
            showCodeActionsMenu = true
        }
        true
    }
    // VS Code's "Fold Level N": the ranges nested N deep, 1 the outermost.
    val foldLevel: (Int) -> Boolean = { level -> foldState?.foldLevel(level) ?: false }
    // F8 / Shift+F8: the next or previous problem after the caret, wrapping, selected and shown in
    // the tooltip with its place in the list; hints are not problems.
    val goToProblem: (Boolean) -> Boolean = problem@{ forward ->
        val problems = currentShownDiagnostics.value
            .filter { it.severity != DiagnosticSeverity.Hint }
            .sortedWith(compareBy({ it.range.first }, { it.severity }))
        if (problems.isEmpty()) return@problem false
        val caret = state.selection.min
        val index = if (forward) {
            problems.indexOfFirst { it.range.first > caret }.takeIf { it >= 0 } ?: 0
        } else {
            problems.indexOfLast { it.range.first < caret }.takeIf { it >= 0 } ?: problems.lastIndex
        }
        val target = problems[index]
        state.navigateTo(target.range.first, TextRange(target.range.first, target.range.last + 1))
        problemCounter = index + 1 to problems.size
        tooltipDiagnostic = target
        true
    }

    // The references list goes when the text changes under it.
    LaunchedEffect(state) {
        snapshotFlow { state.textVersion }.collect { references = null }
    }
    // ── Document links: the language service's, kept on their text; plain URLs found as needed ─
    val linkTracker = remember(state) {
        TrackedRanges<DocumentLink>({ it.range }, { link, range -> link.copy(range = range) }, keepsOneCharacter = false)
    }
    DisposableEffect(linkTracker) {
        state.document.addChangeListener(linkTracker)
        onDispose { state.document.removeChangeListener(linkTracker) }
    }
    LaunchedEffect(linkTracker, languageService) {
        val service = languageService
        if (service == null) {
            linkTracker.replace(emptyList())
            return@LaunchedEffect
        }
        snapshotFlow { state.textVersion to state.languageRefreshes }.collectLatest {
            delay(LINKS_DEBOUNCE_MS)
            val document = state.document.snapshot()
            val links = if (state.exceedsAnalysisLimit) {
                emptyList()
            } else {
                withContext(state.computeDispatcher) {
                    service.documentLinks(document)
                }
            }
            if (state.document.version == document.version) linkTracker.replace(links)
        }
    }
    // The link at an offset: the service's, else a URL on its line.
    val linkAt: (Int) -> DocumentLink? = link@{ offset ->
        linkTracker.items.firstOrNull { !it.range.isEmpty() && offset in it.range.first..it.range.last + 1 }?.let { return@link it }
        val document = state.document
        val line = document.offsetToLineCol(offset.coerceIn(0, document.length)).first
        val lineStart = document.lineStart(line)
        val text = document.lineText(line)
        val url = UrlDetector.urlAt(text, offset - lineStart) ?: return@link null
        DocumentLink((lineStart + url.first) until (lineStart + url.last + 1), text.substring(url.first, url.last + 1))
    }
    val currentOnOpenLink = rememberUpdatedState(onOpenLink)
    // A host that takes no links gets none in its cards, rather than ones that only look live.
    val openCardLink = onOpenLink.takeUnless { it === NoOpenLink }
    val openLinkAt: (Int) -> Boolean = { offset ->
        val link = linkAt(offset)
        if (link != null) currentOnOpenLink.value(link.target)
        link != null
    }

    // Ctrl (Cmd) over a link, or over a symbol with a definition: it becomes a link. Asked once per
    // word the mouse is over, not per pixel it moves.
    LaunchedEffect(controller, languageService) {
        snapshotFlow {
            val at = controller.hoverAt?.takeIf { controller.linkModifier }
            at?.let { view.offsetAt(it).offset }?.let { offset ->
                val link = linkAt(offset)
                if (link != null) {
                    offset to link.range
                } else {
                    TextNavigator.wordAt(state.document, offset).takeUnless { it.isEmpty() || languageService == null }?.let { word ->
                        offset to
                            word
                    }
                }
            }
        }.distinctUntilChangedBy { it?.second }.collectLatest { found ->
            controller.link = null
            val (offset, word) = found ?: return@collectLatest
            if (linkAt(offset) != null) {
                controller.link = TextRange(word.first, word.last + 1)
                return@collectLatest
            }
            val service = languageService ?: return@collectLatest
            val version = state.textVersion
            val document = state.document.snapshot()
            withContext(state.computeDispatcher) { service.definition(document, offset) } ?: return@collectLatest
            if (state.textVersion == version) controller.link = TextRange(word.first, word.last + 1)
        }
    }

    // ── Pending navigation: select the target and scroll it to the middle of the view ─
    LaunchedEffect(state, view) {
        snapshotFlow { state.pendingNavigation }.collect { nav ->
            if (nav == null) return@collect
            state.selection = nav.select ?: TextRange(nav.targetOffset)
            view.requestReveal(nav.targetOffset, center = true)
            state.clearNavigation()
        }
    }

    // ── Completion trigger, on every ordinary (single-character) keystroke ───
    // Needs composition-scoped state (completionItems/showCompletion/completionJob/
    // coroutineScope), so it lives here; the editor's input reaches it through the controller.
    val currentLanguageService = rememberUpdatedState(languageService)
    val currentTriggerChars = rememberUpdatedState(triggerChars)

    val currentQuickSuggestions = rememberUpdatedState(options.quickSuggestions)
    // What the list shows of a service's answer: sorted, and filtered by what was typed when the
    // service is asked once per word rather than per keystroke.
    val arrangeCompletions: (List<CompletionItem>, LanguageService) -> List<CompletionItem> = { all, service ->
        val cursor = state.selection.start
        CompletionFilter.arrange(all, filter = !service.completionsAreIncomplete) { item ->
            CompletionFilter.typedFor(state.document, cursor, item)
        }
    }

    val handleSingleCharacterInsert: (Int, Char, Int) -> Unit = handler@{ insertedAt, typedChar, autoCloseLength ->
        val service = currentLanguageService.value
        if (service == null) {
            showCompletion = false
            return@handler
        }
        // A commit character of the selected item accepts it, in front of the character just typed.
        val committed = completionItems.getOrNull(completionSelected)
            ?.takeIf { completionAtCaret && showCompletion && !it.isSnippet && typedChar in it.commitCharacters }
        if (committed != null) {
            var item = committed.shiftedForInsert(insertedAt, 1, absorbing = false)
            if (autoCloseLength > 0) item = item.shiftedForInsert(insertedAt + 1, autoCloseLength, absorbing = false)
            acceptCompletion(state, service, coroutineScope, item, cursor = insertedAt)
            state.withSelectionReason(SelectionChangeReason.Edit) {
                state.selection = TextRange((state.selection.end + 1).coerceAtMost(state.document.length))
            }
            showCompletion = false
            completionItems = emptyList()
            allCompletionItems = emptyList()
            if (typedChar in currentTriggerChars.value) {
                val at = state.selection.start
                completionJob?.cancel()
                completionJob = coroutineScope.launch {
                    val items = service.completions(state.document.snapshot(), at)
                    allCompletionItems = items
                    completionItems = arrangeCompletions(items, service)
                    showCompletion = completionItems.isNotEmpty()
                }
            }
            return@handler
        }
        val cursor = state.selection.start

        // The list stays up while a fresh request is in flight, so an item accepted in between
        // comes from a list addressed to the text before this keystroke. Re-address the ranges a
        // provider gave: the typed character joins the token being completed, and any auto-closed
        // character inserted right after the cursor must not be swallowed by it.
        fun carry(items: List<CompletionItem>): List<CompletionItem> {
            var carried = items.map { it.shiftedForInsert(insertedAt, 1, absorbing = true) }
            if (autoCloseLength > 0) {
                carried = carried.map { it.shiftedForInsert(insertedAt + 1, autoCloseLength, absorbing = false) }
            }
            return carried
        }
        val carried = carry(completionItems)
        when {
            typedChar in currentTriggerChars.value -> {
                completionItems = carried
                completionJob?.cancel()
                completionJob = coroutineScope.launch {
                    // A space in a comment is between two words of prose, whatever the service asks
                    // for. Another character may mean something there, such as a doc comment's `@`.
                    if (typedChar == ' ' && state.typedTokenType(insertedAt)?.isComment == true) {
                        showCompletion = false
                        return@launch
                    }
                    val items = service.completions(state.document.snapshot(), cursor)
                    allCompletionItems = items
                    completionItems = arrangeCompletions(items, service)
                    showCompletion = completionItems.isNotEmpty()
                }
            }

            // The list asked once for this word: narrowed as the word grows, without asking again.
            (typedChar.isLetterOrDigit() || typedChar == '_') && !service.completionsAreIncomplete && showCompletion &&
                allCompletionItems.isNotEmpty() -> {
                allCompletionItems = carry(allCompletionItems)
                completionItems = arrangeCompletions(allCompletionItems, service)
                if (completionItems.isEmpty()) showCompletion = false
            }

            typedChar.isLetterOrDigit() || typedChar == '_' -> {
                completionItems = carried
                completionJob?.cancel()
                // Quick suggestions open the list on a letter in code; otherwise letters refresh it.
                val quick = currentQuickSuggestions.value && !showCompletion
                completionJob = coroutineScope.launch {
                    val open = quick && state.typedTokenType(insertedAt)?.isCommentOrString != true
                    val items = service.completions(state.document.snapshot(), cursor)
                    allCompletionItems = items
                    completionItems = arrangeCompletions(items, service)
                    if (completionItems.isEmpty()) {
                        showCompletion = false
                    } else if (open) {
                        showCompletion = true
                    }
                }
            }

            // An answer still on its way was to the text before this character: it must not open the list.
            else -> {
                completionJob?.cancel()
                showCompletion = false
            }
        }
    }
    val currentHandleSingleCharacterInsert = rememberUpdatedState(handleSingleCharacterInsert)
    // Format on type: asked off the typing path with a single caret, and dropped by the next
    // keystroke, which cancels it, or by any edit made while it was being worked out.
    val currentFormatOnType = rememberUpdatedState(options.formatOnType)
    var formatOnTypeJob by remember { mutableStateOf<Job?>(null) }
    val askFormatOnType: (CodeEditorState.TypedInput) -> Unit = ask@{ typed ->
        formatOnTypeJob?.cancel()
        val service = currentLanguageService.value ?: return@ask
        if (!currentFormatOnType.value || typed.composing || typed.char !in service.formatOnTypeCharacters) return@ask
        val caret = state.selections.singleOrNull()?.takeIf { it.collapsed } ?: return@ask
        val document = state.document.snapshot()
        formatOnTypeJob = coroutineScope.launch { formatAfterTyping(state, service, document, caret.start, typed.char) }
    }
    val onInput: (CodeEditorState.TypedInput?) -> Unit = { typed ->
        if (typed != null) {
            currentHandleSingleCharacterInsert.value(typed.offset, typed.char, typed.autoCloseLength)
            askFormatOnType(typed)
        } else {
            formatOnTypeJob?.cancel()
            completionJob?.cancel()
            showCompletion = false
        }
    }

    // ── A read-only editor's word on a refused edit ──────────────────────────
    val refusal = options.readOnlyMessage ?: strings.readOnlyMessage
    // Each refusal starts its time again; 0 for none showing.
    var refusals by remember { mutableIntStateOf(0) }
    LaunchedEffect(refusals) {
        if (refusals == 0) return@LaunchedEffect
        delay(REFUSAL_SHOWN_MS)
        refusals = 0
    }
    LaunchedEffect(state, view, options.readOnly) {
        // Where it stood is no longer the caret's place, or it is no longer so.
        refusals = 0
        snapshotFlow { Triple(state.selection, state.textVersion, view.scroll.scrollY) }.drop(1).collect { refusals = 0 }
    }

    // ── What the editor's keys and input do beyond the text ──────────────────
    val requestCompletions: () -> Unit = {
        val service = currentLanguageService.value
        if (service != null) {
            val cursor = state.selection.start
            completionJob?.cancel()
            completionJob = coroutineScope.launch {
                val items = service.completions(state.document.snapshot(), cursor)
                allCompletionItems = items
                completionItems = arrangeCompletions(items, service)
                showCompletion = completionItems.isNotEmpty()
            }
        }
    }
    // The references list takes the arrows, Enter and Escape while it is up.
    val referencesKey: (KeyEvent) -> Boolean = key@{ event ->
        val shown = references ?: return@key false
        if (event.type != KeyEventType.KeyDown || event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return@key false
        when (event.key) {
            Key.DirectionDown -> referenceSelected = (referenceSelected + 1) % shown.items.size

            Key.DirectionUp -> referenceSelected = (referenceSelected - 1).mod(shown.items.size)

            Key.Enter, Key.NumPadEnter -> {
                references = null
                shown.items.getOrNull(referenceSelected)?.let { openLocation(it.location) }
            }

            Key.Escape -> references = null

            else -> return@key false
        }
        true
    }
    // The completion list takes the arrows, Enter, Tab and Escape while it is up at the caret.
    val completionKey: (KeyEvent) -> Boolean = key@{ event ->
        if (!completionAtCaret || !showCompletion || completionItems.isEmpty() || event.type != KeyEventType.KeyDown) return@key false
        if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return@key false
        when (event.key) {
            Key.DirectionDown -> completionSelected = (completionSelected + 1) % completionItems.size

            Key.DirectionUp -> completionSelected = (completionSelected - 1).mod(completionItems.size)

            Key.Enter, Key.NumPadEnter, Key.Tab -> {
                completionItems.getOrNull(completionSelected)?.let { acceptCompletion(state, languageService, coroutineScope, it) }
                showCompletion = false
                completionItems = emptyList()
            }

            Key.Escape -> showCompletion = false

            else -> return@key false
        }
        true
    }
    val closeList: () -> Boolean = { showCompletion.also { showCompletion = false } }
    // Ctrl+F / Ctrl+H: a selection on one line becomes the query, as in VS Code.
    val seedFind: (FindReplaceState) -> Unit = { find ->
        val selection = state.selection
        if (!selection.collapsed && selection.length <= FIND_SEED_LIMIT) {
            val selected = state.document.subSequence(selection.min, selection.max).toString()
            if ('\n' !in selected) find.query = selected
        }
    }
    // EditorCommand.SearchWorkspace (Ctrl+Shift+F), and the find panel's button: the host's search
    // of its workspace, for the selection on one line, else what the find panel has.
    val currentOnSearchWorkspace = rememberUpdatedState(onSearchWorkspace)
    val searchWorkspace: (() -> Unit)? = if (onSearchWorkspace == null) {
        null
    } else {
        {
            val selection = state.selection
            val selected = if (!selection.collapsed && selection.length <= FIND_SEED_LIMIT) {
                state.document.subSequence(selection.min, selection.max).toString().takeIf { '\n' !in it }
            } else {
                null
            }
            val find = findReplaceState
            find?.remember()
            currentOnSearchWorkspace.value?.invoke(selected ?: find?.query.orEmpty(), find?.toOptions() ?: FindEngine.Options())
        }
    }
    // F3 / Shift+F3: the next or previous match; with none to go to, the find panel.
    val findNext: (Boolean) -> Boolean = next@{ forward ->
        val find = findReplaceState ?: return@next false
        val match = if (find.matches.isEmpty()) {
            null
        } else if (forward) {
            find.nextMatch()
        } else {
            find.prevMatch()
        }
        if (match == null) {
            seedFind(find)
            find.show()
        } else {
            state.navigateTo(match.first, TextRange(match.first, match.last + 1))
        }
        true
    }
    // Alt+Enter: a selection at every match the find panel has found.
    val selectAllMatches: () -> Boolean = all@{
        val find = findReplaceState?.takeIf { it.visible } ?: return@all false
        val matches = find.matches.takeIf { it.isNotEmpty() } ?: return@all false
        state.withSelectionReason(SelectionChangeReason.Keyboard) {
            state.setSelections(matches.map { TextRange(it.first, it.last + 1) })
        }
        true
    }

    // What CodeEditorState.execute hands the layout: the commands that need the view, the language
    // service, the find panel or the folds.
    val runUiCommand: (EditorCommand) -> Boolean = { command ->
        when (command) {
            EditorCommand.Format -> formatWith(false)

            EditorCommand.FormatSelection -> formatWith(true)

            EditorCommand.TriggerSuggest -> true.also { requestCompletions() }

            EditorCommand.ShowHover -> true.also {
                hoverJob?.cancel()
                val at = state.selection.end
                val mouse = controller.hoverAt
                hoverJob = coroutineScope.launch { showHover(at, mouse) }
            }

            EditorCommand.ShowCodeActions -> showCodeActions()

            EditorCommand.Rename -> true.also { state.requestRename() }

            EditorCommand.GoToDefinition -> goToDefinition()

            EditorCommand.FindReferences -> findReferences()

            EditorCommand.NextProblem -> goToProblem(true)

            EditorCommand.PreviousProblem -> goToProblem(false)

            EditorCommand.ShowFind -> findReplaceState?.let {
                seedFind(it)
                it.show()
            } != null

            EditorCommand.SearchWorkspace -> searchWorkspace?.invoke() != null

            EditorCommand.NextChange, EditorCommand.PreviousChange, EditorCommand.RevertChange, EditorCommand.ShowAccessibleDiffViewer,
            -> state.diffCommands?.invoke(command) ==
                true

            EditorCommand.ShowReplace -> findReplaceState?.let {
                seedFind(it)
                it.show(replace = true)
            } != null

            EditorCommand.GoToLine -> true.also { onRequestGoToLine() }

            EditorCommand.FoldAll -> foldState?.foldAll() != null

            EditorCommand.UnfoldAll -> foldState?.unfoldAll() != null

            is EditorCommand.FoldLevel -> foldLevel(command.level)

            EditorCommand.Fold -> foldState?.foldAt(state.document.offsetToLineCol(state.selection.end).first) ?: false

            EditorCommand.Unfold -> foldState?.unfoldAt(state.document.offsetToLineCol(state.selection.end).first) ?: false

            EditorCommand.GoToSymbol -> true.also { showSymbolPicker = true }

            EditorCommand.FindNext -> findNext(true)

            EditorCommand.FindPrevious -> findNext(false)

            is EditorCommand.AddCursor -> controller.addCursor(if (command.below) 1 else -1)

            EditorCommand.ShowCommandPalette -> true.also {
                palette = paletteRows(strings, commandPaletteItems, controller::canRun) {
                    shortcutLabel(it, options.keyBindings, PlatformInfo.isMacOs)
                }
            }

            EditorCommand.ZoomIn -> zoom?.step?.invoke(1) != null

            EditorCommand.ZoomOut -> zoom?.step?.invoke(-1) != null

            EditorCommand.ZoomReset -> zoom?.reset?.invoke() != null

            is EditorCommand.ScrollTo -> true.also { view.scroll.scrollToY(with(density) { command.top.dp.toPx() }) }

            is EditorCommand.ScrollLines -> true.also {
                val lineHeight = view.style?.metrics?.lineHeight ?: 0f
                view.scroll.scrollToY(view.scroll.scrollY + command.delta * lineHeight)
            }

            EditorCommand.ShowColorPicker -> colorAt(state.selection.end)?.let { pickingColor = it } != null

            EditorCommand.ExpandSelection -> true.also { coroutineScope.launch { expandSelection() } }

            is EditorCommand.Reveal -> true.also { view.requestReveal(command.offset.coerceIn(0, state.document.length), command.center) }

            is EditorCommand.CycleInlineCompletion -> state.inlineCompletions.cycle(command.forward)

            EditorCommand.ToggleTabFocusMode -> true.also {
                tabFocus = !tabFocus
                announcer.announce(if (tabFocus) strings.tabFocusModeOn else strings.tabFocusModeOff)
            }

            EditorCommand.AnnounceLineStatus -> true.also {
                announcer.announce(caretStatus(strings, state, foldState, currentDiagnosticLines.value))
            }

            else -> false
        }
    }
    val uiCommands = buildSet {
        val editable = !options.readOnly
        if (languageService != null) {
            if (editable) {
                addAll(listOf(EditorCommand.Format, EditorCommand.FormatSelection))
                addAll(listOf(EditorCommand.TriggerSuggest, EditorCommand.ShowCodeActions))
            }
            addAll(listOf(EditorCommand.ShowHover, EditorCommand.GoToDefinition, EditorCommand.FindReferences))
            if (editable && languageService.supportsRename) add(EditorCommand.Rename)
            add(EditorCommand.GoToSymbol)
        }
        addAll(listOf(EditorCommand.NextProblem, EditorCommand.PreviousProblem, EditorCommand.GoToLine))
        if (findReplaceState != null) {
            addAll(listOf(EditorCommand.ShowFind, EditorCommand.ShowReplace, EditorCommand.FindNext, EditorCommand.FindPrevious))
        }
        if (onSearchWorkspace != null) add(EditorCommand.SearchWorkspace)
        state.diffCommands?.let {
            addAll(
                listOf(
                    EditorCommand.NextChange,
                    EditorCommand.PreviousChange,
                    EditorCommand.RevertChange,
                    EditorCommand.ShowAccessibleDiffViewer,
                ),
            )
        }
        if (!options.readOnly && options.colorDecorators && colorAt(state.selection.end) != null) add(EditorCommand.ShowColorPicker)
        if (foldState != null) addAll(listOf(EditorCommand.FoldAll, EditorCommand.UnfoldAll, EditorCommand.Fold, EditorCommand.Unfold))
        if (zoom != null) addAll(listOf(EditorCommand.ZoomIn, EditorCommand.ZoomOut, EditorCommand.ZoomReset))
        addAll(listOf(EditorCommand.ToggleTabFocusMode, EditorCommand.AnnounceLineStatus, EditorCommand.ShowCommandPalette))
    }
    DisposableEffect(state) {
        onDispose {
            state.uiCommandHandler = null
            state.tabLeaveHandler = null
            state.uiCommandsAvailable = emptySet()
        }
    }
    // Ghost text gives way to the list at the caret. Derived, and read here and not in the side
    // effect: this scope has to run when the list comes and goes, and for nothing else about it.
    val listAtCaret = remember { derivedStateOf { completionAtCaret && showCompletion && completionItems.isNotEmpty() } }.value
    ScreenReaderAnnouncements(
        enabled = screenReader,
        announcer = announcer,
        strings = strings,
        state = state,
        foldState = foldState,
        diagnostics = currentShownDiagnostics,
        diagnosticLines = currentDiagnosticLines,
        completion = {
            if (showCompletion && completionItems.isNotEmpty()) {
                completionItems.getOrNull(completionSelected)?.let { it to ((completionSelected + 1) to completionItems.size) }
            } else {
                null
            }
        },
    )
    // The text says the gutter's status of the caret's line in the screen-reader mode.
    // Read here, not in the side effect: a switch must recompose to reach the controller.
    val tabFocusMode = tabFocus
    val lineStatusOf: (Int) -> List<String> = remember(strings, foldState) {
        { line -> lineStatus(strings, state, foldState, currentDiagnosticLines.value, line) }
    }
    SideEffect {
        state.readOnly = options.readOnly
        state.inlineCompletions.hideForList(listAtCaret)
        state.uiCommandHandler = runUiCommand
        state.tabLeaveHandler = {
            tabFocus.also {
                if (it) {
                    val _ = closeList()
                }
            }
        }
        if (state.uiCommandsAvailable != uiCommands) state.uiCommandsAvailable = uiCommands
        state.formattingOptions = FormattingOptions(options.tabSize, options.insertSpaces)
        state.lineEndingOverride = options.eol
        controller.readOnly = options.readOnly
        controller.strings = strings
        controller.tabFocusMode = tabFocusMode
        controller.screenReaderMode = screenReader
        controller.lineStatus = lineStatusOf
        controller.scope = coroutineScope
        controller.languageService = { currentLanguageService.value }
        controller.touchMenuItems = touchMenuItems
        controller.keyBindings = options.keyBindings
        controller.contextMenuItems = contextMenuItems
        controller.onHostKey = onEditorKeyEvent
        controller.onPaste = onPaste
        controller.onRefused = {
            if (refusal.isNotEmpty()) {
                refusals++
                if (screenReader) announcer.announce(refusal)
            }
        }
        controller.pointerEvents.listener = onPointerEvent
        controller.actions = EditorHostActions(
            onFind = {
                findReplaceState?.let {
                    seedFind(it)
                    it.show()
                }
            },
            onReplace = {
                findReplaceState?.let {
                    seedFind(it)
                    it.show(replace = true)
                }
            },
            onGoToLine = onRequestGoToLine,
            onEscape = {
                // Consume Escape only when it actually dismissed something, so a host's own
                // dialog still sees the key when the editor had nothing open.
                when {
                    closeList() -> true

                    findReplaceState?.visible == true -> {
                        findReplaceState.hide()
                        true
                    }

                    hover != null -> {
                        hover = null
                        true
                    }

                    tooltipDiagnostic != null -> {
                        tooltipDiagnostic = null
                        true
                    }

                    else -> false
                }
            },
            onCloseList = closeList,
            onGoToProblem = goToProblem,
            onOpenLink = openLinkAt,
            onQuickFix = showCodeActions,
            onRename = { (languageService?.supportsRename == true).also { if (it) state.requestRename() } },
            onSelectAllMatches = selectAllMatches,
            onTapText = { offset ->
                val tapped = currentShownDiagnostics.value
                    .filter { it.severity != DiagnosticSeverity.Hint && offset in it.range.first..it.range.last + 1 }
                    .minByOrNull { it.severity }
                if (tapped != null) {
                    problemCounter = null
                    tooltipDiagnostic = tapped
                }
            },
            onTriggerSuggest = requestCompletions,
            onInput = onInput,
            onGoToDefinition = goToDefinition,
            onFindReferences = findReferences,
            onFormat = format,
            onPopupKey = { event -> referencesKey(event) || completionKey(event) },
            onShowInfo = if (languageService != null) {
                { offset ->
                    hoverJob?.cancel()
                    val mouse = controller.hoverAt
                    hoverJob = coroutineScope.launch { showHover(offset, mouse) }
                }
            } else {
                null
            },
        )
    }

    val foldableLines = foldState?.foldableRanges?.map { it.startLine }?.toSet() ?: emptySet()

    val toolbar: @Composable () -> Unit = {
        if (keyboardToolbarPlacement != KeyboardToolbarPlacement.Hidden) {
            KeyboardToolbarRow(
                quickChars = remember(state.tokenizer) { state.tokenizer.keyboardToolbarChars() },
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                onInsertChar = { char ->
                    // Through the typing rules, as a key would: a toolbar "(" gets its ")" too.
                    if (!options.readOnly) {
                        val selection = state.selection
                        onInput(state.applyInput(selection.min, selection.max, char.toString(), service = currentLanguageService.value))
                    }
                },
                onMoveCursorLeft = {
                    val newPos = (state.selection.start - 1).coerceAtLeast(0)
                    state.withSelectionReason(SelectionChangeReason.Keyboard) { state.selection = TextRange(newPos) }
                    showCompletion = false
                },
                onMoveCursorRight = {
                    val newPos = (state.selection.start + 1).coerceAtMost(state.document.length)
                    state.withSelectionReason(SelectionChangeReason.Keyboard) { state.selection = TextRange(newPos) }
                    showCompletion = false
                },
                onUndo = { state.undo() },
                onRedo = { state.redo() },
                items = keyboardToolbarItems,
                onAction = { action ->
                    val command = action.command
                    if (command != null) state.execute(command) else action.onClick()
                },
                modifier = Modifier.fillMaxWidth(),
                style = toolbarStyle,
                alwaysVisible = keyboardToolbarPlacement != KeyboardToolbarPlacement.BottomHover,
            )
        }
    }

    // How far the layout's bottom edge sits above the bottom of the window. A host that puts its
    // own bars below the editor already has that much of the window under the keyboard, so only
    // the rest of the IME inset may push the content up: plain imePadding() would lift the
    // keyboard toolbar by the whole keyboard height and leave a gap the size of the host's bars.
    var bottomGapPx by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(theme.background)
            // Before what is in it is placed, which asks where it is in here.
            .onPlaced { controller.pointerEvents.root = it }
            .onGloballyPositioned { coordinates ->
                val rootHeight = coordinates.findRootCoordinates().size.height
                val bottom = coordinates.positionInRoot().y + coordinates.size.height
                bottomGapPx = (rootHeight - bottom).roundToInt().coerceAtLeast(0)
            }
            .consumeWindowInsets(PaddingValues(bottom = with(density) { bottomGapPx.toDp() }))
            .imePadding(),
    ) {
        // ── Find/Replace panel (slides down from the top) ────────────────────
        if (findReplaceState != null) {
            val previewColors = remember(theme) { EditorChromeColors(theme) }
            val replacePreview by remember(findReplaceState, state, previewColors.error, previewColors.accent) {
                derivedStateOf {
                    replacePreviewOf(findReplaceState, state.document.also { state.textVersion }, previewColors.error, previewColors.accent)
                }
            }
            FindReplacePanel(
                state = findReplaceState,
                onNext = {
                    findReplaceState.remember()
                    val match = findReplaceState.nextMatch() ?: return@FindReplacePanel
                    state.navigateTo(match.first, TextRange(match.first, match.last + 1))
                },
                onPrev = {
                    findReplaceState.remember()
                    val match = findReplaceState.prevMatch() ?: return@FindReplacePanel
                    state.navigateTo(match.first, TextRange(match.first, match.last + 1))
                },
                onReplace = {
                    findReplaceState.remember(replaced = true)
                    val idx = findReplaceState.currentMatchIndex
                    val match = findReplaceState.matches.getOrNull(idx) ?: return@FindReplacePanel
                    val edit = findReplaceState.replaceEdits(state.text, listOf(match)).firstOrNull()
                        ?: return@FindReplacePanel
                    val newSel = TextRange(match.first + edit.newText.length)
                    state.applyEdit(match.first, match.last - match.first + 1, edit.newText, newSel)
                },
                onReplaceAll = {
                    findReplaceState.remember(replaced = true)
                    val all = findReplaceState.matches
                    if (all.isEmpty()) return@FindReplacePanel
                    // One batch: one undo step for the whole replacement.
                    state.applyTextEdits(findReplaceState.replaceEdits(state.text, all))
                },
                onClose = {
                    findReplaceState.hide()
                    // The panel had the focus; give it back to the text rather than lose it.
                    controller.requestFocus()
                },
                modifier = Modifier.fillMaxWidth(),
                onSearchWorkspace = searchWorkspace,
                replacePreview = replacePreview,
            )
        }

        // ── Annotation tooltip (shown when gutter dot is tapped) ─────────────
        val tooltip = tooltipDiagnostic
        if (tooltip != null) {
            val counter = problemCounter
            AnnotationTooltip(
                message = if (counter !=
                    null
                ) {
                    strings.diagnosticCounter(tooltip.message, counter.first, counter.second)
                } else {
                    tooltip.message
                },
                severity = tooltip.severity,
                onDismiss = { tooltipDiagnostic = null },
                onQuickFix = if (tooltipCodeActions.isNotEmpty()) {
                    {
                        menuActions = tooltipCodeActions
                        menuAnchor = tooltip.range.first
                        showCodeActionsMenu = true
                    }
                } else {
                    null
                },
            )
        }

        // ── Rename Dialog ────────────────────────────────────────────────────
        if (showRenameDialog && renameTargetName.isNotEmpty()) {
            HoldsKeys(controller)
            RenameDialog(
                currentName = renameTargetName,
                onConfirm = { newName ->
                    val target = renameTargetRange.first
                    // The target offset was measured when the dialog opened, and the server's
                    // edits are offsets into the text as it is when we ask. The host may have
                    // replaced the document while the dialog was up, and the user can type while
                    // the server works; in either case the offsets point at whatever happens to
                    // sit there now, so the rename is dropped rather than applied to the wrong
                    // characters.
                    val requestedVersion = renameTargetVersion
                    showRenameDialog = false
                    if (state.textVersion != requestedVersion) return@RenameDialog
                    coroutineScope.launch {
                        val document = state.document.snapshot()
                        val edits = withContext(state.computeDispatcher) {
                            languageService?.rename(document, target, newName)
                        } ?: emptyList()
                        if (edits.isNotEmpty() && state.textVersion == requestedVersion) {
                            state.applyTextEdits(edits)
                        }
                    }
                },
                onDismiss = { showRenameDialog = false },
            )
        }

        if (keyboardToolbarPlacement == KeyboardToolbarPlacement.Top) {
            toolbar()
        }

        if (options.breadcrumbs) {
            EditorBreadcrumbs(
                path = state.symbolPathAt(state.selection.end),
                onPick = goToSymbol,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // ── Editor body: gutter + text area ──────────────────────────────────
        // The code is left to right in every locale; its popups and menus follow the host (§20).
        CodeDirection {
            VirtualizedEditorBody(
                state = state,
                controller = controller,
                foldState = foldState,
                diagnostics = shownDiagnostics,
                findReplaceState = findReplaceState,
                gutter = if (options.showGutter) {
                    GutterContent(
                        annotations = if (options.showDiagnosticAnnotations) gutterAnnotations else emptyMap(),
                        foldableLines = if (options.showFoldMarkers) foldableLines else emptySet(),
                        reserveFoldLane = options.showFoldMarkers && foldState != null && foldingProvider !== NoOpFoldingProvider,
                        diffAnnotations = if (options.showDiffMarkers) diffAnnotations else emptyMap(),
                        deletedAbove = if (options.showDiffMarkers) shownDiffLane.deletedAbove else emptySet(),
                        diffColors = diffSide?.colors ?: diffColors,
                        reserveDiffLane = options.showDiffMarkers && (savedText.isNotEmpty() || diffSide != null),
                        diffActionLines = if (options.showDiffMarkers) diffSide?.actionLines.orEmpty() else emptySet(),
                        onDiffAction = diffSide?.onAction,
                        reserveAnnotationLane = options.showDiagnosticAnnotations && (languageService != null || !collectDiagnostics),
                        showLineNumbers = options.showLineNumbers,
                        onToggleFold = { line -> foldState?.toggle(line) },
                        lineNumbers = options.lineNumbers,
                        caretLine = { state.document.offsetToLineCol(state.selection.end.coerceIn(0, state.document.length)).first },
                        onLineNumberTap = { line ->
                            val document = state.document
                            val end = if (line + 1 < document.lineCount) document.lineStart(line + 1) else document.length
                            state.withSelectionReason(SelectionChangeReason.Pointer) {
                                state.selection =
                                    TextRange(document.lineStart(line), end)
                            }
                            controller.requestFocus()
                        },
                        decorationMarks = gutterDecorationMarks,
                        glyphs = gutterGlyphs,
                        reserveGlyphLane = widgets?.keepsGlyphLane == true,
                        onClick = onGutterClick,
                        onAnnotationTap = { lineIndex ->
                            problemCounter = null
                            tooltipDiagnostic = shownDiagnostics
                                .filter { it.severity != DiagnosticSeverity.Hint && it.lineIn(state.document) == lineIndex }
                                .minByOrNull { it.severity }
                        },
                    )
                } else {
                    null
                },
                options = options,
                textColor = textColor,
                stickyRanges = stickyRanges,
                colorSwatches = { if (options.colorDecorators) state.documentColors else emptyList() },
                onZoom = zoom?.zoomBy,
                widgets = widgets,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                // ── Popups at the caret (or the symbol, or the diagnostic) ───────
                popups = {
                    AnnouncementRegion(announcer)
                    if (completionAtCaret && showCompletion && completionItems.isNotEmpty()) {
                        CompletionPopup(
                            anchor = view.caretRect(state.selection.end),
                            items = completionItems,
                            selected = completionSelected,
                            onAccept = { item ->
                                acceptCompletion(state, languageService, coroutineScope, item)
                                showCompletion = false
                                completionItems = emptyList()
                            },
                            onDismiss = { showCompletion = false },
                            resolve = { item ->
                                languageService?.let { service ->
                                    withContext(state.computeDispatcher) { resolvedCompletion(service, item) }
                                } ?: item
                            },
                            onOpenLink = openCardLink?.let { open ->
                                { target: String ->
                                    showCompletion = false
                                    open(target)
                                }
                            },
                        )
                    }
                    if (refusals > 0 && view.isOnScreen(state.selection.end)) {
                        EditorAnchoredPopup(view.caretRect(state.selection.end), onDismiss = { refusals = 0 }, preferAbove = true) {
                            RefusalCard(refusal)
                        }
                    }
                    val signatureHelp = currentSignatureHelp
                    if (showSignatureHelp && signatureHelp != null) {
                        EditorAnchoredPopup(
                            anchor = view.caretRect(state.selection.end),
                            preferAbove = true,
                            onDismiss = { showSignatureHelp = false },
                        ) { SignatureHelpCard(signatureHelp, onOpenLink = openCardLink) }
                    }
                    hover?.let { shown ->
                        val start = view.caretRect(shown.start)
                        val end = view.caretRect(shown.end)
                        EditorAnchoredPopup(
                            anchor = Rect(start.left, start.top, maxOf(end.right, start.left + 1f), start.bottom),
                            onDismiss = { hover = null },
                        ) {
                            val hoveredColor = if (options.readOnly) null else colorAt(shown.start)
                            EditorHoverCard(
                                modifier = Modifier.holdingHover(shown),
                                onPickColor = hoveredColor?.let { color ->
                                    {
                                        hover = null
                                        pickingColor = color
                                    }
                                },
                                messages = shown.messages,
                                diagnostics = shown.diagnostics,
                                doc = shown.doc,
                                onOpenLink = openCardLink?.let { open ->
                                    { target: String ->
                                        hover = null
                                        open(target)
                                    }
                                },
                                onQuickFix = if (shown.actions.isNotEmpty()) {
                                    {
                                        hover = null
                                        menuActions = shown.actions
                                        menuAnchor = shown.start
                                        showCodeActionsMenu = true
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                    pickingColor?.let { info ->
                        EditorAnchoredPopup(
                            anchor = view.caretRect(info.range.first),
                            focusable = true,
                            onDismiss = { pickingColor = null },
                        ) {
                            HoldsKeys(controller)
                            ColorPickerCard(
                                initial = info.color,
                                onPick = { color -> applyColor(info, color) },
                                onDismiss = {
                                    pickingColor = null
                                    controller.requestFocus()
                                },
                            )
                        }
                    }
                    if (showSymbolPicker) {
                        EditorAnchoredPopup(
                            anchor = Rect(0f, 0f, 0f, 0f),
                            focusable = true,
                            onDismiss = {
                                showSymbolPicker = false
                                controller.requestFocus()
                            },
                        ) {
                            HoldsKeys(controller)
                            SymbolPickerCard(
                                symbols = state.symbols,
                                onPick = goToSymbol,
                                onDismiss = {
                                    showSymbolPicker = false
                                    controller.requestFocus()
                                },
                            )
                        }
                    }
                    palette?.let { rows ->
                        val close = {
                            palette = null
                            controller.requestFocus()
                        }
                        EditorAnchoredPopup(anchor = Rect(0f, 0f, 0f, 0f), focusable = true, onDismiss = close) {
                            HoldsKeys(controller)
                            CommandPaletteCard(
                                rows = rows,
                                onPick = { item ->
                                    // The text has the focus again first: the command may move it on (find, a dialog).
                                    close()
                                    state.withSelectionReason(SelectionChangeReason.Keyboard) { controller.runPaletteItem(item) }
                                },
                                onDismiss = close,
                            )
                        }
                    }
                    references?.let { shown ->
                        EditorAnchoredPopup(anchor = view.caretRect(shown.offset), onDismiss = { references = null }) {
                            ReferencesPeekCard(
                                items = shown.items,
                                selected = referenceSelected,
                                onOpen = { item ->
                                    references = null
                                    openLocation(item.location)
                                },
                            )
                        }
                    }
                    if (showCodeActionsMenu && menuActions.isNotEmpty()) {
                        EditorAnchoredPopup(
                            anchor = view.caretRect(if (menuAnchor >= 0) menuAnchor else state.selection.end),
                            focusable = true,
                            onDismiss = { showCodeActionsMenu = false },
                        ) {
                            HoldsKeys(controller)
                            CodeActionCard(
                                actions = menuActions,
                                onSelectAction = { action ->
                                    state.applyTextEdits(action.edits)
                                    showCodeActionsMenu = false
                                    action.onApply?.let { rest -> coroutineScope.launch { applyRestOf(rest) } }
                                },
                                onDismiss = { showCodeActionsMenu = false },
                            )
                        }
                    }
                },
            )
        }

        // ── Completion strip (touch devices) ─────────────────────────────────
        if (!completionAtCaret) {
            CompletionDropdown(
                items = completionItems,
                visible = showCompletion,
                onAccept = { item ->
                    acceptCompletion(state, languageService, coroutineScope, item)
                    showCompletion = false
                    completionItems = emptyList()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // ── Keyboard toolbar (when placed at bottom) ─────────────────────────
        if (keyboardToolbarPlacement == KeyboardToolbarPlacement.BottomHover ||
            keyboardToolbarPlacement == KeyboardToolbarPlacement.BottomFixed
        ) {
            toolbar()
        }
    }
}

/** [CodeEditorLayout]'s `onOpenLink` when the host gives none. */
private val NoOpenLink: (String) -> Unit = {}

/**
 * Hover on screen: the [diagnostics] and the documentation of what is from [start] to [end], and
 * quick fixes. [restedAt] is where the mouse was when it was asked for, null when it was not over
 * the text: a mouse anywhere else by now has moved on.
 */
private class HoverShown(
    val doc: HoverDoc?,
    val start: Int,
    val end: Int,
    val diagnostics: List<Diagnostic> = emptyList(),
    val actions: List<CodeAction> = emptyList(),
    val messages: List<String> = emptyList(),
    val restedAt: Offset? = null,
) {
    /** The mouse is over the card, which stays until it leaves. */
    var holding by mutableStateOf(false)
}

/**
 * Keeps [HoverShown.holding] for this card. Only looks: clicks and scrolling go on untouched. Only
 * a mouse holds it: a finger that lifts in the card sends no Exit, so it could never let go.
 */
private fun Modifier.holdingHover(shown: HoverShown): Modifier = pointerInput(shown) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            when (event.type) {
                PointerEventType.Enter, PointerEventType.Move ->
                    if (event.changes.firstOrNull()?.type == PointerType.Mouse) shown.holding = true

                PointerEventType.Exit -> shown.holding = false

                else -> Unit
            }
        }
    }
}

/** The references list on screen: asked for at [offset], where it is anchored. */
private class ReferencesShown(val offset: Int, val items: List<ReferenceItem>)

/**
 * What [provider] answers for the text as it is now, or null to keep the ranges there are: it had no
 * answer, or the text moved on while it was waited for. Ranges edits have moved stay right where they
 * are, and an old answer laid over them would unfold whatever no longer starts on the same line.
 *
 * The cancellation of a new edit covers most of that, but it arrives with the next snapshot; the
 * version check covers the gap, and an edit made straight through the public [CodeDocument].
 */
private suspend fun currentFoldableRanges(state: CodeEditorState, provider: FoldingProvider): List<FoldRange>? {
    if (state.exceedsAnalysisLimit) return emptyList()
    val document = state.document.snapshot()
    val ranges = try {
        withContext(state.computeDispatcher) { provider.requestFoldableRanges(document) }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        return null
    }
    return ranges.takeIf { state.document.version == document.version }
}

/** What [provider] offers at [caret] in [document]; nothing if it fails, which costs its answer and not the editor. */
private suspend fun askForInlineCompletions(
    provider: InlineCompletionProvider,
    document: CodeDocument,
    caret: Int,
    state: CodeEditorState,
): List<InlineCompletion> = try {
    withContext(state.computeDispatcher) { provider.provideInlineCompletions(document, caret) }
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    emptyList()
}

/** A chosen [CodeAction.onApply]; a failure costs the rest of the action, not the editor. */
private suspend fun applyRestOf(onApply: suspend () -> Unit) {
    try {
        onApply()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
    }
}

/**
 * Applies what [service] answers to [typed] at [offset] in [document], as an undo step of its own,
 * if the text is still [document]: an answer about older text would land in the wrong place. A
 * failure costs the formatting, not the editor.
 */
private suspend fun formatAfterTyping(state: CodeEditorState, service: LanguageService, document: CodeDocument, offset: Int, typed: Char) {
    val edits = try {
        withContext(state.computeDispatcher) { service.formatOnType(document, offset, typed, state.formattingOptions) }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        return
    }
    if (edits.isEmpty() || state.document.version != document.version) return
    state.applyTextEdits(edits)
}

// ── Completion acceptance ──────────────────────────────────────────────────────

/** [item] as [service] resolves it, or as it is if that fails: the list works without an answer. */
private suspend fun resolvedCompletion(service: LanguageService, item: CompletionItem): CompletionItem = try {
    service.resolveCompletion(item)
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    item
}

/**
 * Applies [item] now, and what resolving it adds when that arrives, as Monaco does: an auto-import a
 * server only works out on resolve must not hold up the word being typed. Resolving is asked for
 * before the edit, on this thread, so that [service] answers about the text the edit has not touched,
 * and a language server gets the request ahead of the edit's `didChange`.
 *
 * Text that moved on by the time the answer comes keeps the word and goes without the rest: the
 * answer's ranges no longer say where it goes.
 */
private fun acceptCompletion(
    state: CodeEditorState,
    service: LanguageService?,
    scope: CoroutineScope,
    item: CompletionItem,
    cursor: Int = state.selection.start,
) {
    if (service == null || item.additionalEdits.isNotEmpty()) {
        applyCompletion(state, item, cursor)
        return
    }
    val answer = scope.async(start = CoroutineStart.UNDISPATCHED) { resolvedCompletion(service, item) }
    val target = completionReplaceRange(state.document, cursor, item)
    val lengthBefore = state.document.length
    applyCompletion(state, item, cursor)
    val grown = state.document.length - lengthBefore
    val version = state.document.version
    scope.launch(start = CoroutineStart.UNDISPATCHED) {
        val edits = answer.await().additionalEdits
        if (edits.isEmpty() || state.document.version != version) return@launch
        editsPast(edits, target, grown)?.let(state::applyTextEdits)
    }
}

/**
 * [edits], made for the text before [target] was replaced, moved for the text after, which [grown]
 * characters longer; null if one of them is in what was replaced, and so has nothing left to edit.
 */
private fun editsPast(edits: List<TextEdit>, target: IntRange, grown: Int): List<TextEdit>? = edits.map { edit ->
    when {
        edit.range.last < target.first -> edit
        edit.range.first > target.last -> edit.copy(range = edit.range.first + grown..edit.range.last + grown)
        else -> return null
    }
}

private fun applyCompletion(state: CodeEditorState, item: CompletionItem, cursor: Int = state.selection.start) {
    val target = completionReplaceRange(state.document, cursor, item)

    if (item.isSnippet) {
        state.insertSnippet(target, item.insertText, item.additionalEdits, adjustWhitespace = !item.keepWhitespace)
        return
    }

    if (item.additionalEdits.isEmpty()) {
        val newSelection = TextRange(target.first + item.insertText.length)
        state.applyEdit(target.first, target.last - target.first + 1, item.insertText, newSelection)
        return
    }

    // An auto-import completion inserts the symbol and its import together, so the two go in as one
    // batch: applyTextEdits orders them and records a single undo step, and the caret is placed
    // afterwards accounting for any edit that shifted text ahead of it.
    state.applyTextEdits(item.additionalEdits + TextEdit(target, item.insertText))
    val shiftBefore = item.additionalEdits
        .filter { it.range.first <= target.first }
        .sumOf { it.newText.length - (it.range.last - it.range.first + 1) }
    val caret = (target.first + shiftBefore + item.insertText.length).coerceIn(0, state.document.length)
    state.withSelectionReason(SelectionChangeReason.Edit) { state.selection = TextRange(caret) }
}

/**
 * [CompletionItem] re-addressed after [length] characters were inserted at [at], for a list that
 * outlives the text it was computed for. A provider's [CompletionItem.replaceRange] and
 * [CompletionItem.additionalEdits] are offsets into that older text; applying them verbatim after
 * a keystroke replaces the wrong span. Ranges after the insertion move along; a range the
 * insertion lands inside grows to keep covering the same text; and when [absorbing] a range ending
 * exactly at the insertion grows too, so the character just typed becomes part of the token the
 * completion replaces rather than a leftover after it.
 */
internal fun CompletionItem.shiftedForInsert(at: Int, length: Int, absorbing: Boolean): CompletionItem {
    val range = replaceRange?.let { shiftRangeForInsert(it, at, length, absorbing) }
    val extra = additionalEdits.map { TextEdit(shiftRangeForInsert(it.range, at, length, absorbing = false), it.newText) }
    return if (range == replaceRange && extra == additionalEdits) this else copy(replaceRange = range, additionalEdits = extra)
}

private fun shiftRangeForInsert(range: IntRange, at: Int, length: Int, absorbing: Boolean): IntRange = when {
    at < range.first -> range.first + length..range.last + length
    at <= range.last || (absorbing && at == range.last + 1) -> range.first..range.last + length
    else -> range
}

// ── Signature help context ─────────────────────────────────────────────────────

/** The longest selection Ctrl+F takes as its query, as VS Code's. */
private const val FIND_SEED_LIMIT = 200

/** How long a read-only editor's word on a refused edit stays. */
private const val REFUSAL_SHOWN_MS = 3_000L

/** How long the caret rests before its symbol's occurrences are highlighted, as VS Code's. */
private const val OCCURRENCES_DELAY_MS = 250L

/** How long after the caret moves the linked ranges at it are asked for. */
private const val LINKED_EDITING_DELAY_MS = 50L

/** How long after the last edit the editor asks the language service for the document's colours. */
private const val COLORS_DEBOUNCE_MS = 300L

/** How long typing has to pause before the language service is asked for semantic tokens. */
private const val SEMANTIC_TOKENS_DEBOUNCE_MS = 300L

/** How long typing, or scrolling past what was asked about, has to pause before asking for inlay hints. */
private const val INLAY_HINTS_DEBOUNCE_MS = 300L

/** How long typing, or scrolling to a lens still to be worked out, has to pause before asking for code lenses. */
private const val CODE_LENSES_DEBOUNCE_MS = 300L

/** How long typing has to pause before an inline completion provider is asked. */
private const val INLINE_COMPLETIONS_DEBOUNCE_MS = 300L

/** The smallest and largest font size zooming goes to, in sp. */
private const val MIN_FONT_SIZE = 6f
private const val MAX_FONT_SIZE = 72f

/** How long after the last edit the editor asks the language service for the document's links. */
private const val LINKS_DEBOUNCE_MS = 500L

/** How long after the last edit the editor asks the language service for the document's symbols. */
private const val SYMBOLS_DEBOUNCE_MS = 300L

/** Delay before the language service is asked for diagnostics, after the editor appears or an edit. */
private const val DIAGNOSTICS_DEBOUNCE_MS = 500L

/** Delay before the diff lane is recomputed after an edit. */
private const val DIFF_DEBOUNCE_MS = 300L

/** Delay before a signature-help request, so a language server isn't asked per keystroke. */
private const val SIGNATURE_HELP_DEBOUNCE_MS = 200L

/** How far back the call scan looks — a call opened further above the cursor isn't worth chasing. */
private const val CALL_SCAN_LIMIT = 2000

/**
 * Whether [offset] sits inside an unclosed `(` argument list, ignoring parentheses in comments and
 * string or character literals.
 *
 * The scan is bounded to the last [CALL_SCAN_LIMIT] characters, so it can start inside a multi-line
 * literal and misjudge; that only costs one extra signature-help request, which the language service
 * answers with null.
 */
internal fun isInsideCallArguments(text: CharSequence, offset: Int): Boolean {
    val cursor = offset.coerceIn(0, text.length)
    var i = (cursor - CALL_SCAN_LIMIT).coerceAtLeast(0)
    var depth = 0
    while (i < cursor) {
        when {
            text.startsWith("//", i) -> {
                val nl = text.indexOf('\n', i)
                i = if (nl < 0 || nl >= cursor) cursor else nl + 1
            }

            text.startsWith("/*", i) -> {
                val end = text.indexOf("*/", i + 2)
                i = if (end < 0 || end + 2 >= cursor) cursor else end + 2
            }

            text[i] == '"' || text[i] == '\'' -> i = endOfLiteral(text, i, cursor)

            text[i] == '(' -> {
                depth++
                i++
            }

            text[i] == ')' -> {
                depth = (depth - 1).coerceAtLeast(0)
                i++
            }

            else -> i++
        }
    }
    return depth > 0
}

/** Index just past the literal opened by the quote at [start], bounded by [limit]. */
private fun endOfLiteral(text: CharSequence, start: Int, limit: Int): Int {
    val quote = text[start]
    var i = start + 1
    while (i < limit) {
        when (text[i]) {
            '\\' -> i += 2
            quote -> return i + 1
            '\n' -> return i + 1
            else -> i++
        }
    }
    return limit
}

/**
 * The symbols in [symbols] that span more than one line, as fold ranges for sticky scroll: each
 * from the line it starts on to the line it ends on.
 */
internal fun symbolStickyRanges(symbols: List<DocumentSymbol>, document: CodeDocument): List<FoldRange> {
    if (symbols.isEmpty()) return emptyList()
    val out = ArrayList<FoldRange>()
    val length = document.length
    for ((symbol, _) in flattenSymbols(symbols)) {
        if (symbol.range.isEmpty()) continue
        val start = document.offsetToLineCol(symbol.range.first.coerceIn(0, length)).first
        val end = document.offsetToLineCol(symbol.range.last.coerceIn(0, length)).first
        if (end > start) out += FoldRange(start, end)
    }
    return out
}

/**
 * The replace preview: the current match's line, the match struck through and the replacement
 * after it, cut to [REPLACE_PREVIEW_CONTEXT] characters either side. Null with nothing to replace.
 * Reads one line of [document], never the whole text.
 */
internal fun replacePreviewOf(find: FindReplaceState, document: CodeDocument, removed: Color, added: Color): AnnotatedString? {
    if (!find.visible || !find.replaceMode) return null
    val match = find.matches.getOrNull(find.currentMatchIndex) ?: return null
    if (match.isEmpty() || match.last >= document.length) return null
    val newText = find.replaceEdits(document, listOf(match)).firstOrNull()?.newText ?: return null
    val line = document.offsetToLineCol(match.first).first
    val lineStart = document.lineStart(line)
    val lineEnd = document.lineEnd(line)
    val from = maxOf(lineStart, match.first - REPLACE_PREVIEW_CONTEXT)
    val to = minOf(lineEnd, match.last + 1 + REPLACE_PREVIEW_CONTEXT).coerceAtLeast(match.last + 1)
    return buildAnnotatedString {
        if (from > lineStart) append("…")
        append(document.subSequence(from, match.first).toString().trimStart())
        withStyle(SpanStyle(color = removed, textDecoration = TextDecoration.LineThrough)) {
            append(document.subSequence(match.first, match.last + 1).toString())
        }
        withStyle(SpanStyle(color = added)) { append(newText.replace("\n", "⏎")) }
        append(document.subSequence(match.last + 1, minOf(to, document.length)).toString())
        if (to < lineEnd) append("…")
    }
}

/** How much of the line the replace preview shows either side of the match. */
private const val REPLACE_PREVIEW_CONTEXT = 30

/** What the gutter's diff lane shows: a mark per line, and the lines with lines deleted above them. */
@androidx.compose.runtime.Immutable
internal class DiffLane(val marks: Map<Int, LineDiffKind>, val deletedAbove: Set<Int>) {
    companion object {
        val None = DiffLane(emptyMap(), emptySet())

        fun of(diffs: List<com.aardarch.aardink.core.LineDiff>): DiffLane {
            if (diffs.isEmpty()) return None
            val marks = HashMap<Int, LineDiffKind>()
            val deleted = HashSet<Int>()
            for (diff in diffs) if (diff.kind == LineDiffKind.Deleted) deleted += diff.lineIndex else marks[diff.lineIndex] = diff.kind
            return DiffLane(marks, deleted)
        }
    }
}

/**
 * What a diff editor gives one of its two editors, through [LocalDiffSide], so that
 * [CodeEditorLayout]'s own signature stays as it is. [onView] hands over the editor's renderer while
 * it is composed (and null when it leaves); [lane] and [colors] replace the gutter's lane, which then
 * does not compare with `savedText`; [actionLines] are the lines whose lane offers an arrow, and
 * [onAction] is told which was tapped.
 */
@androidx.compose.runtime.Immutable
internal class DiffSide(
    val onView: (EditorView?) -> Unit,
    val lane: DiffLane,
    val colors: DiffColors,
    val actionLines: Set<Int> = emptySet(),
    val onAction: ((Int) -> Unit)? = null,
)

/** Set by the diff editor around each of its two editors; null in any other [CodeEditorLayout]. */
internal val LocalDiffSide = staticCompositionLocalOf<DiffSide?> { null }
