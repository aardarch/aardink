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
package com.aardarch.aardink.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import com.aardarch.aardink.ExperimentalAardinkApi
import com.aardarch.aardink.InternalAardinkApi
import com.aardarch.aardink.core.edit.AppliedChange
import com.aardarch.aardink.core.edit.CommandEdit
import com.aardarch.aardink.core.edit.EditKind
import com.aardarch.aardink.core.edit.EditingCommands
import com.aardarch.aardink.core.edit.ExpandedSnippet
import com.aardarch.aardink.core.edit.LineCommands
import com.aardarch.aardink.core.edit.MinimalEdits
import com.aardarch.aardink.core.edit.OccurrenceFinder
import com.aardarch.aardink.core.edit.SelectionExpander
import com.aardarch.aardink.core.edit.SelectionSet
import com.aardarch.aardink.core.edit.SnippetParser
import com.aardarch.aardink.core.edit.SnippetSession
import com.aardarch.aardink.core.edit.TextChange
import com.aardarch.aardink.core.edit.TextNavigator
import com.aardarch.aardink.core.edit.TypingRules
import com.aardarch.aardink.core.edit.UndoHistory
import com.aardarch.aardink.core.edit.applyChanges
import com.aardarch.aardink.core.edit.mapOffset
import com.aardarch.aardink.core.edit.reapply
import com.aardarch.aardink.core.edit.revert
import com.aardarch.aardink.core.text.DocumentChange
import com.aardarch.aardink.platform.EditorDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.TimeSource

/**
 * The central state holder for a [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout].
 *
 * All mutations flow through this class — the document, token cache, undo manager, and selection
 * are co-located here so that invariants between them can be maintained atomically.
 *
 * This class is [@Stable][Stable]: Compose will only re-read snapshot-state-backed properties
 * ([text], [selection], [tokenVersion]) during recomposition. Heavy derived state (e.g.
 * [AnnotatedString] construction) should happen in [LaunchedEffect] or a ViewModel, not directly
 * in composition.
 *
 * @param initialText The document content to load on creation.
 * @param tokenizer The tokenizer used for syntax highlighting; see the [tokenizer] property.
 * @param tokenizeDebounceMs Delay (ms) after the last keystroke before incremental tokenization
 *   runs. A 0 value tokenizes synchronously (use only for tests or small documents).
 * @param scope The scope tokenization is scheduled on. Defaults to `Dispatchers.Main`, which
 *   Android and the browser provide out of the box. **On desktop JVM there is no Main
 *   dispatcher unless `kotlinx-coroutines-swing` (or `-javafx`) is on the runtime classpath**;
 *   without it, constructing a state with the default scope throws at runtime. Add that
 *   dependency, or pass a scope of your own.
 * @param uri The document's URI (`"file:///src/Main.kt"`), fixed for the state's life, or null for
 *   a document with no name. A [Location] with this URI is in this document: the editor shows it
 *   here rather than handing it to the host, also when it has only a line and column. A host showing
 *   several documents in one [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] keeps one
 *   state per document and tells them apart by it.
 */
@Stable
public class CodeEditorState(
    initialText: String = "",
    tokenizer: IncrementalTokenizer = PlainTextTokenizer,
    tokenizeDebounceMs: Long = 150L,
    scope: CoroutineScope = CoroutineScope(Dispatchers.Main),
    uri: String? = null,
) {
    /**
     * What this state shares with the document's other views. It comes in through the scope for a view
     * ([createView]): the public constructor has to stay the primary one, as only a primary constructor
     * whose parameters all have defaults gets the no-argument constructor the JVM's ABI has.
     */
    internal val shared: SharedDocument = (scope as? ViewScope)?.shared
        ?: SharedDocument(initialText, tokenizer, tokenizeDebounceMs, scope, uri)

    /** Not a scope to launch in: how [createView] hands its document to the constructor. */
    private class ViewScope(val shared: SharedDocument) : CoroutineScope by shared.scope

    /** Delay (ms) after the last keystroke before incremental tokenization runs. */
    public val tokenizeDebounceMs: Long get() = shared.tokenizeDebounceMs

    /** The document's URI, or null for a document with no name. */
    public val uri: String? get() = shared.uri

    /**
     * The tokenizer used for syntax highlighting. Defaults to [PlainTextTokenizer].
     *
     * Assigning a different one re-highlights the document with it and keeps everything else:
     * text, selection, and undo history. That is how a host switches the language of an open
     * document.
     */
    public var tokenizer: IncrementalTokenizer
        get() = shared.tokenizer
        set(value) {
            if (value === shared.tokenizer) return
            shared.tokenizer = value
            lastTokenizerResult = null
            tokenizerIsIncremental = null
            slowPartialPasses = 0
            scheduleTokenization(debounce = false)
        }

    public val document: CodeDocument get() = shared.document
    internal val tokenStore: TokenStore get() = shared.tokenStore

    /** Bracket depth per line, for bracket-pair colours; kept in step with edits and passes. */
    internal val brackets: BracketIndex get() = shared.brackets

    /**
     * The language service's semantic tokens, a layer over [tokenStore] that a line's layout merges
     * in. It moves with edits as that store does. Null while there is no answer to keep, and while
     * [EditorOptions.semanticHighlighting][com.aardarch.aardink.ui.EditorOptions] is off, so that
     * an edit then costs nothing more than it did without it.
     */
    internal var semanticStore: TokenStore? by shared::semanticStore
        private set

    /** Bumped when [semanticStore] changes what any line shows, as [tokenVersion] is for [tokenStore]. */
    internal var semanticVersion by shared::semanticVersion
        private set

    /**
     * Shows [tokens], the language service's answer about [snapshot], unless an edit overtakes them.
     * No tokens is no layer: most services have none to give, and an edit should not pay for that.
     */
    internal suspend fun applySemanticTokens(tokens: List<Token>, snapshot: CodeDocument) {
        if (document.version != snapshot.version) return
        if (tokens.isEmpty()) {
            clearSemanticTokens()
            return
        }
        val store = semanticStore ?: TokenStore(document).also { semanticStore = it }
        if (store.overlay(tokens, snapshot)) semanticVersion++
    }

    /**
     * Shows [tokens], the language service's answer about lines [lines] of [snapshot] alone, ahead of
     * its answer about the whole text: the other lines keep what they show. An answer with no
     * tokens clears the lines it covers of tokens an earlier answer left there.
     */
    internal suspend fun applySemanticTokensToLines(tokens: List<Token>, snapshot: CodeDocument, lines: IntRange) {
        if (document.version != snapshot.version) return
        // An empty answer says the lines have no tokens: it clears what an earlier answer left there, if anything.
        if (tokens.isEmpty() && semanticStore == null) return
        val store = semanticStore ?: TokenStore(document).also { semanticStore = it }
        if (store.overlay(tokens, snapshot, onlyLines = lines)) semanticVersion++
    }

    /** Back to the syntax colours alone. */
    internal fun clearSemanticTokens() {
        val store = semanticStore ?: return
        store.close()
        semanticStore = null
        semanticVersion++
    }

    /**
     * How the editor indents, from [EditorOptions.tabSize][com.aardarch.aardink.ui.EditorOptions]
     * and `insertSpaces`; set by the layout from its options, and passed to the language service
     * for Enter and formatting.
     */
    internal var formattingOptions: FormattingOptions = FormattingOptions()

    /** What Tab inserts and one indentation step is: `tabSize` spaces, or a tab without `insertSpaces`. */
    internal val indentUnit: String
        get() = formattingOptions.indentUnit

    /** [EditorOptions.eol][com.aardarch.aardink.ui.EditorOptions.eol], set by the layout. */
    internal var lineEndingOverride: LineEnding? = null

    /** The line ending typing and pasting insert: the option's, or the document's own. */
    internal val lineEnding: LineEnding
        get() = lineEndingOverride ?: document.eol

    private val history: UndoHistory get() = shared.history

    // ── Snapshot-backed observable state ──────────────────────────────────────

    /** Incremented every time the document text changes. Triggers recomposition of text-dependent UI. */
    public var textVersion: Int by shared::textVersion
        private set

    /** Incremented every time the token cache is updated. Triggers recomposition of the syntax overlay. */
    public var tokenVersion: Int by shared::tokenVersion
        private set

    /**
     * Bumped by every mutation that did not come from typing — every call to [applyEdit],
     * [applyTextEdits], [executeEdits], [replaceText], [loadText], [undo], [redo], and the
     * editor's key commands.
     * [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] uses this to dismiss transient
     * UI (the completion dropdown, a diagnostic tooltip, the code-action menu) whose state
     * describes text that just changed out from under it.
     */
    @InternalAardinkApi
    public var externalEditVersion: Int by mutableIntStateOf(0)
        private set

    /**
     * The primary cursor or selection, in document-absolute character offsets. Setting it replaces
     * every selection with this one.
     */
    public var selection: TextRange
        get() = currentSelections().primary
        set(value) = setSelections(listOf(value))

    /**
     * Every selection, primary first (as in Monaco's `getSelections`). A range's `start` is its
     * anchor and its `end` the caret, so a range selected backwards has `start > end`.
     */
    public val selections: List<TextRange>
        get() = currentSelections().ranges

    /**
     * Replaces the selections; the first becomes the primary one. Ranges that overlap are merged;
     * each is clamped to the document.
     *
     * @throws IllegalArgumentException if [selections] is empty.
     */
    public fun setSelections(selections: List<TextRange>) {
        applySelections(SelectionSet.of(selections).clampedTo(document.length))
    }

    /** The selections, snapshot state: reading them in composition or drawing observes them. */
    private var selectionSet by mutableStateOf(SelectionSet.caret(0))

    internal fun currentSelections(): SelectionSet = selectionSet

    private fun applySelections(set: SelectionSet) {
        val changed = set != selectionSet
        if (changed) rememberSelections(selectionSet)
        selectionSet = set
        leaveSnippetIfOutside()
        inlineCompletions.afterSelection()
        if (changed) emitSelectionChange(selectionReasonContext ?: SelectionChangeReason.Api)
    }

    /** Whether [undo] would change anything. Snapshot state: a toolbar button can observe it. */
    public var canUndo: Boolean by shared::canUndo
        private set

    /** Whether [redo] would change anything. */
    public var canRedo: Boolean by shared::canRedo
        private set

    /**
     * Monaco's alternative version id: a new value for every edit, and after [undo] or [redo] the
     * value the document had at that point. Store it when saving; the document is unchanged since
     * the save exactly while it still equals the stored value, however it got there.
     */
    public var alternativeVersionId: Long by shared::alternativeVersionId
        private set

    /** What the last change to the document was: an edit, an undo, a redo, or a whole new text. */
    public var lastChangeKind: EditChangeKind by shared::lastChangeKind
        private set

    /**
     * Ends the current undo step, so the next edit starts a new one (Monaco's `pushUndoStop`).
     * Typing otherwise joins one step until the caret moves or a space follows a word; call this
     * before a programmatic edit that should undo on its own, or after saving.
     */
    public fun pushUndoStop() {
        history.pushStop()
    }

    private fun refreshHistoryState() {
        canUndo = history.canUndo
        canRedo = history.canRedo
        alternativeVersionId = history.alternativeVersionId
    }

    /** Cursor line (0-based). Derived from [selection] and the document's line index. */
    public val cursorLine: Int
        get() = document.offsetToLineCol(selection.start).first

    /** Cursor column (0-based, UTF-16). Derived from [selection] and the document's line index. */
    public val cursorColumn: Int
        get() = document.offsetToLineCol(selection.start).second

    /** Whether the current selection is non-empty (a range rather than a cursor). */
    public val hasSelection: Boolean
        get() = !selection.collapsed

    /**
     * One-shot navigation request. Set by Find/Replace and Go-To-Line; consumed by
     * [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] which scrolls the viewport to the
     * target offset and (optionally) updates the selection. A host calls [navigateTo].
     */
    @InternalAardinkApi
    public var pendingNavigation: Navigation? by mutableStateOf<Navigation?>(null)
        private set

    /** A [pendingNavigation]: where to scroll, and what to select there. */
    @InternalAardinkApi
    public data class Navigation(val targetOffset: Int, val select: TextRange? = null)

    /** Requests the editor to scroll to [offset] and optionally place a [select] there. */
    public fun navigateTo(offset: Int, select: TextRange? = null) {
        pendingNavigation = Navigation(offset.coerceIn(0, document.length), select)
    }

    /** Called by [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] after consuming [pendingNavigation]. */
    @InternalAardinkApi
    public fun clearNavigation() {
        pendingNavigation = null
    }

    /**
     * One-shot rename request. Set by the host app (a menu item, a toolbar button); consumed by
     * [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout], which resolves the symbol at the
     * offset through the language service and opens the rename dialog. A host calls [requestRename].
     */
    @InternalAardinkApi
    public var pendingRename: Rename? by mutableStateOf<Rename?>(null)
        private set

    /** A [pendingRename]: the offset of the symbol to rename. */
    @InternalAardinkApi
    public data class Rename(val offset: Int)

    /** Requests the editor to rename the symbol at [offset], defaulting to the one at the cursor. */
    public fun requestRename(offset: Int = selection.start) {
        pendingRename = Rename(offset.coerceIn(0, document.length))
    }

    /** Called by [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] after consuming [pendingRename]. */
    @InternalAardinkApi
    public fun clearRename() {
        pendingRename = null
    }

    /** Bumped by [revalidate]; [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] asks again on each. */
    internal var revalidations by shared::revalidations
        private set

    /**
     * Asks the language service for diagnostics again now, without waiting for an edit: for when
     * what they depend on outside the text has changed (another file, a setting). An edit made
     * before they arrive is asked about once typing pauses, as usual. Does nothing while the
     * layout shows a list the host passed rather than collecting its own.
     */
    public fun revalidate() {
        revalidations++
    }

    /** Bumped by [refreshLanguageFeatures]; the layout asks again for everything it shows from the service. */
    internal var languageRefreshes by shared::languageRefreshes
        private set

    /**
     * Asks the language service again, without waiting for an edit, for everything the editor
     * shows from it: diagnostics, document symbols, folds, colours, links, semantic tokens, inlay
     * hints and code lenses, each as the options have it on. For when what they depend on outside
     * the text has changed: a language server sends `workspace/inlayHint/refresh` and the like for
     * this, and `:languages-lsp`'s `LspLanguageService` calls this on the state it is attached to. Each is asked on its usual schedule, after its pause; what shows stays until the
     * answer. Safe from any thread.
     */
    public fun refreshLanguageFeatures() {
        languageRefreshes++
        revalidations++
    }

    // ── Change events ─────────────────────────────────────────────────────────

    /**
     * Whether the editor's text has the keyboard focus. Snapshot state: a toolbar can observe it.
     * Set by [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout]; false while no layout
     * shows this state.
     */
    public var isFocused: Boolean by mutableStateOf(false)
        internal set

    /** Counts requests for the layout showing this state to take the focus; the layout answers each. */
    internal var focusRequests by mutableIntStateOf(0)

    private var contentListeners: List<(List<ContentChange>) -> Unit> by shared::contentListeners
    private var selectionListeners: List<(List<TextRange>, SelectionChangeReason) -> Unit> = emptyList()

    /** What the document reported since the last time the listeners were told, while any listen. */
    private val pendingContentChanges: MutableList<ContentChange> get() = shared.pendingContentChanges

    /**
     * Calls [listener] after every change to the text with the [ContentChange]s that made it, in
     * order, once the state is consistent again: the selections are placed and [textVersion],
     * [canUndo] and [lastChangeKind] are up to date. One edit at several carets, a Replace All or
     * an undo step is one call. It runs on the thread that edited, before the editor redraws.
     *
     * Do not edit the document from inside [listener]. A change made straight through the public
     * [CodeDocument] methods, bypassing this state, is reported with the next edit the state makes.
     */
    public fun addContentListener(listener: (List<ContentChange>) -> Unit) {
        contentListeners = contentListeners + listener
    }

    /** Stops calling [listener], added with [addContentListener]. */
    public fun removeContentListener(listener: (List<ContentChange>) -> Unit) {
        contentListeners = contentListeners - listener
        if (contentListeners.isEmpty()) pendingContentChanges.clear()
    }

    /**
     * The changes [addContentListener] reports, as a cold [Flow]: each collector listens while it
     * collects, and none of the changes is dropped however slowly it collects.
     */
    public fun contentChanges(): Flow<List<ContentChange>> = callbackFlow {
        val listener: (List<ContentChange>) -> Unit = { trySend(it) }
        addContentListener(listener)
        awaitClose { removeContentListener(listener) }
    }.buffer(Channel.UNLIMITED)

    /**
     * Calls [listener] whenever the selections change, with all of them (primary first, as
     * [selections]) and why. Not called when they are set to what they already were.
     */
    public fun addSelectionListener(listener: (List<TextRange>, SelectionChangeReason) -> Unit) {
        selectionListeners = selectionListeners + listener
    }

    /** Stops calling [listener], added with [addSelectionListener]. */
    public fun removeSelectionListener(listener: (List<TextRange>, SelectionChangeReason) -> Unit) {
        selectionListeners = selectionListeners - listener
    }

    /**
     * The reason selections set while it is not null are reported with; the input layer sets it
     * around a key, a pointer gesture or an input method's edit.
     */
    internal var selectionReasonContext: SelectionChangeReason? = null

    /** Runs [block] with selection changes it makes reported as [reason]. */
    internal fun <T> withSelectionReason(reason: SelectionChangeReason, block: () -> T): T {
        val previous = selectionReasonContext
        selectionReasonContext = reason
        try {
            return block()
        } finally {
            selectionReasonContext = previous
        }
    }

    private fun emitContentChanges(kind: EditChangeKind) {
        if (pendingContentChanges.isEmpty()) return
        val changes = pendingContentChanges.map { if (it.kind == kind) it else it.copy(kind = kind) }
        pendingContentChanges.clear()
        for (listener in contentListeners) listener(changes)
    }

    private fun emitSelectionChange(reason: SelectionChangeReason) {
        if (selectionListeners.isEmpty()) return
        val ranges = selectionSet.ranges
        for (listener in selectionListeners) listener(ranges, reason)
    }

    // ── The view ──────────────────────────────────────────────────────────────

    /**
     * Where the view of the [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] showing
     * this state is: its scroll position and the lines on screen. Snapshot state, updated as it
     * scrolls; all zero while no layout shows the state. Scroll with [EditorCommand.ScrollTo].
     */
    public var viewport: ViewportInfo by mutableStateOf(ViewportInfo())
        internal set

    // ── View state ────────────────────────────────────────────────────────────

    /** The layout showing this state, while one does. */
    private var positionHost: ViewPositionHost? = null

    /**
     * The scroll and folds to put back: from [restoreViewState] until a layout shows the state, and
     * from a layout letting go of it until the next one does, so [saveViewState] answers either way.
     */
    private var heldPosition: ViewPosition? = null

    /** Whether [heldPosition] came from [restoreViewState], and so is to be applied when a layout shows the state. */
    private var restorePending = false

    /**
     * Where this document is being looked at: the selections, the scroll and the folds, for
     * [restoreViewState] to put back, as Monaco's `saveViewState`. Without a layout showing the state,
     * the scroll and folds are those of the last layout that did (or of a view state waiting to be
     * restored), else the top of the document with nothing folded.
     */
    @ExperimentalAardinkApi
    public fun saveViewState(): EditorViewState {
        val position = positionHost?.position() ?: heldPosition
        return EditorViewState(
            selections = selections,
            firstVisibleLine = position?.firstVisibleLine ?: 0,
            firstLineOffset = position?.firstLineOffset ?: 0f,
            scrollLeft = position?.scrollLeft ?: 0f,
            foldedLines = position?.foldedLines.orEmpty(),
        )
    }

    /**
     * Puts back what [saveViewState] returned, as Monaco's `restoreViewState`: the selections at once,
     * clamped to the text as it is now, and the scroll and folds in the layout showing this state.
     * Without one they wait until a layout shows the state, so a host may restore a document before
     * or after giving it to the layout. A fold whose range the folding provider has not reported yet
     * closes when it does. The caret is not revealed: the view goes where it was.
     */
    @ExperimentalAardinkApi
    public fun restoreViewState(viewState: EditorViewState) {
        if (viewState.selections.isNotEmpty()) setSelections(viewState.selections)
        val position = ViewPosition(
            firstVisibleLine = viewState.firstVisibleLine.coerceAtLeast(0),
            firstLineOffset = viewState.firstLineOffset.coerceAtLeast(0f),
            scrollLeft = viewState.scrollLeft.coerceAtLeast(0f),
            foldedLines = viewState.foldedLines,
        )
        val host = positionHost
        if (host != null) {
            host.restore(position)
        } else {
            heldPosition = position
            restorePending = true
        }
    }

    /** A layout starts showing this state: it gets the view state restored while none did. */
    internal fun showIn(host: ViewPositionHost) {
        positionHost = host
        val held = heldPosition.takeIf { restorePending }
        heldPosition = null
        restorePending = false
        if (held != null) host.restore(held)
    }

    /** [host] stops showing this state; where it was stays for [saveViewState]. */
    internal fun hiddenFrom(host: ViewPositionHost) {
        if (positionHost !== host) return
        heldPosition = host.position()
        restorePending = false
        positionHost = null
    }

    // ── Document symbols ──────────────────────────────────────────────────────

    private val symbolTracker: SymbolTracker get() = shared.symbolTracker

    /**
     * The document's structure, as the language service of the
     * [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] showing this state last described
     * it ([LanguageService.documentSymbols]): a tree in document order. The layout asks again after
     * each pause in typing; between answers each symbol's range moves along with the edits. Empty
     * while no layout with a language service shows the state. Snapshot state: reading it in
     * composition, or in `snapshotFlow`, follows each new answer and each edit.
     */
    public val symbols: List<DocumentSymbol>
        get() = symbolTracker.items

    /**
     * The symbols whose range holds [offset], outermost first: the element the caret is in, its
     * parent and so on up. This is how a host maps the caret to what it describes (an element of a
     * preview, say): `snapshotFlow { state.symbolPathAt(state.selection.end) }`. Empty when no
     * symbol holds it.
     */
    public fun symbolPathAt(offset: Int): List<DocumentSymbol> = symbolPath(symbols, offset)

    /** The layout's newest answer from the language service, for the document as it is now. */
    internal fun publishSymbols(list: List<DocumentSymbol>) {
        symbolTracker.replace(list)
    }

    // ── Decorations ───────────────────────────────────────────────────────────

    private val decorationOwners: LinkedHashMap<String, DecorationTracker> get() = shared.decorationOwners

    /** Bumped when an owner is added or removed; each owner's list is snapshot state of its own. */
    private var decorationOwnersVersion by shared::decorationOwnersVersion

    /**
     * Shows [decorations] for [owner] (a name of the host's choosing: `"assistant"`, `"preview"`),
     * in place of what that owner set before; other owners' stay. Their ranges address the
     * document as it is now and follow each edit from then on, as Monaco's decorations do. An empty
     * list is the same as [clearDecorations].
     */
    public fun setDecorations(owner: String, decorations: List<Decoration>) {
        if (decorations.isEmpty()) {
            clearDecorations(owner)
            return
        }
        val length = document.length
        val clamped = decorations.map { decoration ->
            val range = decoration.range
            val first = range.first.coerceIn(0, length)
            val last = if (range.isEmpty()) first - 1 else range.last.coerceIn(first, (length - 1).coerceAtLeast(first))
            if (first == range.first && last == range.last) decoration else decoration.copy(range = first..last)
        }
        val tracker = decorationOwners[owner] ?: DecorationTracker().also {
            decorationOwners[owner] = it
            decorationOwnersVersion++
        }
        tracker.replace(clamped)
        val hadInline = tracker.hasInline
        tracker.hasInline = clamped.any { it.style.isInline }
        if (hadInline || tracker.hasInline) inlineChanged()
    }

    /** [owner]'s decorations as they are now, moved along with the edits since they were set. */
    public fun decorations(owner: String): List<Decoration> {
        decorationOwnersVersion
        return decorationOwners[owner]?.items.orEmpty()
    }

    /** Removes [owner]'s decorations. */
    public fun clearDecorations(owner: String) {
        val tracker = decorationOwners.remove(owner) ?: return
        decorationOwnersVersion++
        if (tracker.hasInline) inlineChanged()
    }

    /** Told when what is part of a line's layout changes, other than by an edit moving it. */
    internal var inlineListeners: List<() -> Unit> by shared::inlineListeners

    private fun inlineChanged() = inlineListeners.forEach { it() }

    /** Whether anything from the decorations, the hints or the lenses is part of a line's layout. */
    internal val hasInlineContent: Boolean
        get() = hintTracker.items.isNotEmpty() || lensTracker.items.isNotEmpty() || colorTracker.items.isNotEmpty() ||
            decorationOwners.values.any { it.hasInline }

    /** Calls [action] with every decoration that is part of a line's layout, as they are now. */
    internal fun forEachInlineDecoration(action: (Decoration) -> Unit) {
        for (tracker in decorationOwners.values) {
            if (!tracker.hasInline) continue
            for (decoration in tracker.items) if (decoration.style.isInline) action(decoration)
        }
    }

    private val hintTracker = InlayHintTracker()

    /** The language service's newest inlay hints, moved along with the edits since. */
    internal val inlayHints: List<InlayHint> get() = hintTracker.items

    /** Shows [hints] in place of those before, at offsets of the document as it is now. */
    internal fun publishInlayHints(hints: List<InlayHint>) {
        if (hints == hintTracker.items) return
        hintTracker.replace(hints)
        inlineChanged()
    }

    private val lensTracker: OffsetTracker<CodeLens> get() = shared.lensTracker

    private val colorTracker: TrackedRanges<ColorInfo> get() = shared.colorTracker

    /** The colours in the text the language service found, each shown with a swatch, moved along with the edits since. */
    internal val documentColors: List<ColorInfo> get() = colorTracker.items

    /** Shows [colors] in place of those before, at offsets of the document as it is now. */
    internal fun publishDocumentColors(colors: List<ColorInfo>) {
        if (colors == colorTracker.items) return
        colorTracker.replace(colors)
        inlineChanged()
    }

    /** The language service's newest code lenses, moved along with the edits since. */
    internal val codeLenses: List<CodeLens> get() = lensTracker.items

    /** Shows [lenses] in place of those before, at offsets of the document as it is now. */
    internal fun publishCodeLenses(lenses: List<CodeLens>) {
        if (lenses == lensTracker.items) return
        lensTracker.replace(lenses)
        inlineChanged()
    }

    /**
     * Rows a diff shows on lines of this document that are not its text: another document's deleted
     * lines and blank filler rows, by line, each already styled. Rows above a line are
     * [com.aardarch.aardink.ui.view.Injection.isRowAbove]; rows after the last line are injected at
     * its end. An edit moves them with the lines below it and drops those on the lines it replaced,
     * until the diff is worked out again.
     */
    internal val diffRows: Map<Int, List<com.aardarch.aardink.ui.view.Injection>> get() = rowTable

    /** [diffRows], changed in place: a patch or an edit within a line touches only its own lines. */
    private var rowTable by shared::rowTable

    /**
     * What runs [EditorCommand.NextChange], [EditorCommand.PreviousChange] and
     * [EditorCommand.RevertChange], installed by a diff editor while it shows this state; null
     * elsewhere, which leaves their keys to the host.
     */
    internal var diffCommands: ((EditorCommand) -> Boolean)? by mutableStateOf(null)

    /** Told which lines' [diffRows] changed, other than by an edit moving them. */
    internal var diffListeners: List<(lines: List<Int>) -> Unit> by shared::diffListeners

    /** Shows [rows] in place of those before. */
    internal fun publishDiffRows(rows: Map<Int, List<com.aardarch.aardink.ui.view.Injection>>) {
        val before = rowTable
        if (rows == before) return
        rowTable = HashMap(rows)
        val changed = (before.keys + rows.keys).filter { before[it] != rows[it] }.sorted()
        if (changed.isNotEmpty()) diffListeners.forEach { it(changed) }
    }

    /**
     * Puts [rows] on their lines in place of what those had, a null or empty list clearing one, and
     * leaves every other line as it is. What [publishDiffRows] does for a few lines, without
     * comparing the rest.
     */
    internal fun patchDiffRows(rows: Map<Int, List<com.aardarch.aardink.ui.view.Injection>?>) {
        if (rows.isEmpty()) return
        val changed = ArrayList<Int>()
        for ((line, list) in rows) {
            if (list.isNullOrEmpty()) {
                if (rowTable.remove(line) != null) changed += line
            } else if (rowTable[line] != list) {
                rowTable[line] = list
                changed += line
            }
        }
        if (changed.isEmpty()) return
        changed.sort()
        diffListeners.forEach { it(changed) }
    }

    /** Told which lines' ghost text changed, other than by an edit moving it. */
    internal var ghostListeners: List<(lines: List<Int>) -> Unit> = emptyList()

    /** The inline completions on offer at the caret, and the ghost text of the one showing. */
    internal val inlineCompletions = GhostTextTracker(
        document,
        ::singleCaret,
        expandSnippet = { template, at -> expandSnippet(template, at, adjustWhitespace = true).text },
    ) { lines -> ghostListeners.forEach { it(lines) } }

    /** The caret, if it is one that ghost text can show at. */
    private fun singleCaret(): Int? {
        val selections = currentSelections()
        val primary = selections.primary
        return primary.end.takeIf { !readOnly && snippet == null && selections.isSingle && primary.collapsed }
    }

    /** The other places of the symbol at this view's caret, highlighted in it alone. */
    private val occurrenceTracker = DecorationTracker()

    /** Highlights [decorations] in this view, in place of those before. */
    internal fun showOccurrences(decorations: List<Decoration>) {
        if (decorations.isNotEmpty() || occurrenceTracker.items.isNotEmpty()) occurrenceTracker.replace(decorations)
    }

    /** Every owner's decorations and this view's occurrences, in order of where they start: what the view draws. */
    internal val shownDecorations: List<Decoration> by derivedStateOf {
        decorationOwnersVersion
        val all = decorationOwners.values.flatMap { it.items } + occurrenceTracker.items
        all.sortedBy { it.range.first }
    }

    /** [shownDecorations] without those the editor sets itself. */
    internal val hostDecorations: List<Decoration> by derivedStateOf {
        decorationOwnersVersion
        decorationOwners.filterKeys { !it.startsWith(EDITOR_OWNER_PREFIX) }.values.flatMap { it.items }.sortedBy { it.range.first }
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    /** Read-only, as the layout's options say: the editing commands do nothing then, as their keys do. */
    internal var readOnly by mutableStateOf(false)

    /** Runs the commands that need a layout; set by the layout showing this state, null while none does. */
    internal var uiCommandHandler: ((EditorCommand) -> Boolean)? = null

    /** What [leaveByTab] asks: the layout showing this state, while there is one. */
    internal var tabLeaveHandler: (() -> Boolean)? = null

    /**
     * Whether Tab moves focus out of the text now (`EditorOptions.tabFocusMode`, or as
     * [EditorCommand.ToggleTabFocusMode] left it), for a host that has to move the focus itself: a web
     * page, whose own Tab Compose keeps from it. When it does, the completion list closes, as the text
     * is about to be left.
     */
    @InternalAardinkApi
    public fun leaveByTab(): Boolean = tabLeaveHandler?.invoke() ?: false

    /** The layout's commands it can run now (its language service formats, its folds fold...); set by it. */
    internal var uiCommandsAvailable by mutableStateOf<Set<EditorCommand>>(emptySet())

    /**
     * The commands without parameters that [execute] would run now, for a host's toolbar or menu to
     * enable its buttons by. Snapshot state: reading it in composition recomposes when it changes
     * (after an undo, when the language service changes). [EditorCommand.InsertSnippet],
     * [EditorCommand.FoldLevel], [EditorCommand.MoveLines] and the others with a parameter are not
     * listed; ask [canExecute].
     */
    public val availableCommands: Set<EditorCommand>
        get() = buildSet {
            if (!readOnly) {
                if (canUndo) add(EditorCommand.Undo)
                if (canRedo) add(EditorCommand.Redo)
                if (tokenizer.commentSyntax != null) add(EditorCommand.ToggleComment)
                if (tokenizer.commentSyntax?.line != null) addAll(listOf(EditorCommand.AddLineComment, EditorCommand.RemoveLineComment))
                if (tokenizer.commentSyntax?.blockStart != null) add(EditorCommand.BlockComment)
                addAll(listOf(EditorCommand.JoinLines, EditorCommand.UpperCase, EditorCommand.LowerCase))
                addAll(listOf(EditorCommand.TrimTrailingWhitespace, EditorCommand.InsertLineBelow, EditorCommand.InsertLineAbove))
                addAll(listOf(EditorCommand.DeleteLines, EditorCommand.Indent, EditorCommand.Outdent))
                if (inlineCompletions.shown != null) add(EditorCommand.AcceptInlineCompletion)
            }
            addAll(listOf(EditorCommand.SelectAll, EditorCommand.SelectAllOccurrences, EditorCommand.AddNextOccurrence))
            add(EditorCommand.ExpandSelection)
            addAll(listOf(EditorCommand.SelectLine, EditorCommand.CursorsAtLineEnds, EditorCommand.SkipOccurrence))
            addAll(listOf(EditorCommand.ChangeAllOccurrences, EditorCommand.JumpToBracket))
            if (cursorHistory.isNotEmpty()) add(EditorCommand.CursorUndo)
            if (canShrinkSelection) add(EditorCommand.ShrinkSelection)
            if (inlineCompletions.shown != null) add(EditorCommand.DismissInlineCompletion)
            addAll(uiCommandsAvailable)
        }

    /** Whether [execute] would run [command] now. */
    public fun canExecute(command: EditorCommand): Boolean = when (command) {
        is EditorCommand.InsertSnippet -> !readOnly
        is EditorCommand.FoldLevel -> command.level >= 1 && EditorCommand.FoldAll in uiCommandsAvailable
        is EditorCommand.SortLines, is EditorCommand.MoveLines, is EditorCommand.CopyLines, is EditorCommand.DeleteWord -> !readOnly
        is EditorCommand.AddCursor -> uiCommandHandler != null
        is EditorCommand.ScrollLines -> uiCommandHandler != null
        is EditorCommand.ScrollTo -> uiCommandHandler != null
        is EditorCommand.Reveal -> uiCommandHandler != null
        is EditorCommand.CycleInlineCompletion -> uiCommandHandler != null && inlineCompletions.canCycle
        else -> command in availableCommands
    }

    /**
     * Runs [command] as its key, menu item or button would, and returns whether it did anything.
     * Text commands work on this state alone; the others go to the
     * [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] showing it, and return false while
     * none does. Commands that ask the language service (format, hover, quick fixes, definition)
     * return once they have asked; the answer arrives a moment later.
     */
    public fun execute(command: EditorCommand): Boolean {
        if (!canExecute(command)) return false
        return when (command) {
            EditorCommand.Undo -> undo() != null

            EditorCommand.Redo -> redo() != null

            EditorCommand.ToggleComment -> toggleComment()

            EditorCommand.SelectAllOccurrences -> selectAllOccurrences()

            // A layout asks its language service; without one, the editor's own ranges.
            EditorCommand.ExpandSelection -> uiCommandHandler?.invoke(command) ?: expandSelectionByText()

            EditorCommand.ShrinkSelection -> shrinkSelection()

            EditorCommand.JoinLines -> joinLines()

            is EditorCommand.SortLines -> sortLines(command.descending)

            EditorCommand.UpperCase -> transformCase(upper = true)

            EditorCommand.LowerCase -> transformCase(upper = false)

            EditorCommand.TrimTrailingWhitespace -> trimTrailingWhitespace()

            EditorCommand.JumpToBracket -> jumpToBracket()

            EditorCommand.CursorUndo -> cursorUndo()

            EditorCommand.SkipOccurrence -> skipOccurrence()

            EditorCommand.ChangeAllOccurrences -> changeAllOccurrences()

            EditorCommand.CursorsAtLineEnds -> cursorsAtLineEnds()

            EditorCommand.AddLineComment -> setLineComments(add = true)

            EditorCommand.RemoveLineComment -> setLineComments(add = false)

            EditorCommand.BlockComment -> blockComment()

            EditorCommand.InsertLineBelow -> insertLine(above = false)

            EditorCommand.InsertLineAbove -> insertLine(above = true)

            EditorCommand.SelectLine -> selectLine()

            is EditorCommand.MoveLines -> moveLines(up = !command.down)

            is EditorCommand.CopyLines -> copyLines(command.down)

            EditorCommand.DeleteLines -> deleteLines()

            is EditorCommand.DeleteWord -> if (command.forward) deleteRight(word = true) else deleteLeft(word = true)

            EditorCommand.AddNextOccurrence -> addNextOccurrence()

            EditorCommand.SelectAll -> true.also { selectAll() }

            EditorCommand.Indent -> textVersion.let { before ->
                indentSelection()
                textVersion != before
            }

            EditorCommand.Outdent -> textVersion.let { before ->
                outdentSelection()
                textVersion != before
            }

            EditorCommand.AcceptInlineCompletion -> acceptInlineCompletion()

            EditorCommand.DismissInlineCompletion -> true.also { inlineCompletions.clear() }

            is EditorCommand.InsertSnippet -> {
                val primary = selection
                insertSnippet(primary.min until primary.max, command.snippet)
                true
            }

            else -> uiCommandHandler?.invoke(command) ?: false
        }
    }

    /**
     * Puts the ghost text showing in the document: what it shows and nothing else, so that text it
     * repeats stays as it is, along with what is anchored to it. Then asks for what might come next
     * without waiting, as Monaco does. The caret can end up lines below where the view stops, and a
     * host's button has no key to show it, so this does.
     *
     * A snippet replaces its whole range instead, as Monaco does, and selects its first tab stop.
     * While that is being filled in nothing is asked for: ghost text does not show in a snippet.
     */
    private fun acceptInlineCompletion(): Boolean {
        val pieces = inlineCompletions.settled?.pieces ?: return false
        inlineCompletions.settledSnippet?.let { ghost ->
            val version = document.version
            insertSnippet(ghost.start until ghost.end, ghost.template)
            if (document.version == version) return false
            val _ = uiCommandHandler?.invoke(EditorCommand.Reveal(selectionSet.primary.end))
            if (snippet == null) inlineCompletions.askAgain(now = true)
            return true
        }
        val changes = pieces.map { TextChange(it.offset, it.offset, TypingRules.withLineEnding(it.text, lineEnding)) }
        val caret = changes.last().start + changes.sumOf { it.text.length }
        return applyChanges(changes, EditKind.Other) { SelectionSet.caret(caret) }.also {
            val _ = uiCommandHandler?.invoke(EditorCommand.Reveal(caret))
            inlineCompletions.askAgain(now = true)
        }
    }

    // ── Convenience reads ─────────────────────────────────────────────────────

    /**
     * The syntax tokens on [line] (0-based), with document-absolute offsets, as of the last
     * tokenization pass. Read [tokenVersion] to recompose when they change. Between an edit and the
     * next pass the tokens of the edited lines are shifted to follow the text, so they may briefly
     * miss a character or two. A token that spans lines is returned as one token per line.
     */
    public fun tokensForLine(line: Int): List<Token> = tokenStore.tokensForLine(line)

    /**
     * Current document text. Calls [CodeDocument.text] which copies the internal buffer — prefer
     * reading [document] fields directly in tight loops.
     */
    public val text: String get() {
        textVersion
        return document.text
    }

    // ── Mutations ─────────────────────────────────────────────────────────────

    /**
     * Replaces the entire document content with [newText] and resets undo/redo history.
     * Use this when loading a file from disk — not for user edits.
     */
    public fun loadText(newText: String) {
        endSnippet()
        document.replaceAll(newText)
        // A new document, not an edit: highlight it with a full pass.
        lastTokenizerResult = null
        history.clear()
        shared.moveOthers(this)
        val moved = placeSelections(SelectionSet.caret(0))
        lastChangeKind = EditChangeKind.Flush
        refreshHistoryState()
        textVersion++
        scheduleTokenization(debounce = false)
        emitContentChanges(EditChangeKind.Flush)
        if (moved) emitSelectionChange(SelectionChangeReason.Flush)
    }

    /**
     * Applies a programmatic text edit — from the keyboard toolbar, find/replace, a completion
     * accept, or a quick fix — inserting [insertText] (may be empty) after deleting
     * [deleteLength] characters starting at [deleteOffset], then placing the selection at
     * [newSelection]. One undo step.
     */
    public fun applyEdit(deleteOffset: Int, deleteLength: Int, insertText: String, newSelection: TextRange) {
        val start = deleteOffset.coerceIn(0, document.length)
        val end = (deleteOffset + deleteLength).coerceIn(start, document.length)
        applyChanges(listOf(TextChange(start, end, insertText)), EditKind.Other) { SelectionSet.single(newSelection) }
    }

    /**
     * Applies a batch of [TextEdit]s atomically to the document as one undo step, and carries
     * every selection through them: a rename or import inserted above a caret must not leave it at
     * a number that now points into unrelated text. A caret inside a replaced range ends up after
     * the replacement. Several inserts at one offset land in the order given, as LSP specifies.
     */
    public fun applyTextEdits(edits: List<TextEdit>) {
        if (edits.isEmpty()) return
        val changes = edits.map { edit ->
            val start = edit.range.first.coerceIn(0, document.length)
            TextChange(start, (edit.range.last + 1).coerceIn(start, document.length), edit.newText)
        }
        val before = currentSelections()
        applyChanges(changes, EditKind.Other) { before.map { mapOffset(it, changes) } }
    }

    /**
     * Applies [edits] as one undo step of their own, keeping the history before it, as Monaco's
     * `executeEdits`: [undo] takes the text back to what it was, and [alternativeVersionId] back to
     * its value then. Each edit is first reduced to the characters it really changes (lines
     * compared, then characters, as for a formatter's result), so carets, folds and diagnostics in
     * text it leaves as it was stay where they are, even when an edit replaces the whole document.
     * The selections are then [selectionsAfter] when given (offsets in the text after the edits,
     * as Monaco's `endCursorState`, clamped to it; an empty list counts as none), and otherwise
     * carried through the edits as [applyTextEdits] carries them. Edit ranges are offsets in the
     * text before the edits; those past its end are clamped to it.
     *
     * Returns whether the text changed; when it did not, nothing is recorded and only the selections
     * are placed.
     *
     * @throws IllegalArgumentException if two edits overlap (an insert may touch a replaced range).
     */
    public fun executeEdits(edits: List<TextEdit>, selectionsAfter: List<TextRange>? = null): Boolean {
        val requested = edits.map { edit ->
            val start = edit.range.first.coerceIn(0, document.length)
            TextChange(start, (edit.range.last + 1).coerceIn(start, document.length), edit.newText)
        }
        // Sorted by start, an edit overlaps another exactly when it overlaps the next one.
        requested.sortedWith(compareBy({ it.start }, { it.end })).zipWithNext().forEach { (a, b) ->
            require(b.start >= a.end) { "Overlapping edits: ${a.start}..${a.end} and ${b.start}..${b.end}" }
        }
        val changes = requested.flatMap { change ->
            if (change.start == change.end) return@flatMap listOf(change)
            MinimalEdits.between(document.subSequence(change.start, change.end).toString(), change.text).map {
                TextChange(change.start + it.range.first, change.start + it.range.last + 1, it.newText)
            }
        }
        val before = currentSelections()
        val requestedAfter = selectionsAfter?.takeIf { it.isNotEmpty() }
        return applyChanges(changes, EditKind.Other) {
            if (requestedAfter != null) SelectionSet.of(requestedAfter) else before.map { mapOffset(it, changes) }
        }
    }

    /**
     * Replaces the whole text with [newText] as one undo step, keeping the history: unlike
     * [loadText], [undo] brings the old text back. Only what differs changes, so carets, folds and
     * diagnostics in unchanged text stay where they are (see [executeEdits]). For a whole new text
     * from a tool or an assistant; returns whether the text changed.
     */
    public fun replaceText(newText: String): Boolean = executeEdits(listOf(TextEdit(0 until document.length, newText)))

    /**
     * Undoes the most recent undo step, restoring the selections from before it, and returns the
     * new document text (for a host that wants to react to it), or null if there is nothing to undo.
     */
    public fun undo(): String? {
        val entry = history.undo() ?: return null
        document.revert(entry.changes)
        afterHistoryStep(entry.selectionsBefore, EditChangeKind.Undo)
        return document.text
    }

    /** Redoes the last undone step and returns the new document text, or null. */
    public fun redo(): String? {
        val entry = history.redo() ?: return null
        document.reapply(entry.changes)
        afterHistoryStep(entry.selectionsAfter, EditChangeKind.Redo)
        return document.text
    }

    private fun afterHistoryStep(selections: SelectionSet, kind: EditChangeKind) {
        shared.moveOthers(this)
        endSnippet()
        val moved = placeSelections(selections.clampedTo(document.length))
        lastChangeKind = kind
        refreshHistoryState()
        textVersion++
        scheduleTokenization()
        emitContentChanges(kind)
        if (moved) emitSelectionChange(if (kind == EditChangeKind.Redo) SelectionChangeReason.Redo else SelectionChangeReason.Undo)
    }

    // -- Line commands --------------------------------------------------------

    /**
     * Tab. With only carets, inserts an indent at each; with a selection, indents every line it
     * touches and then selects those lines whole, so Tab can be pressed repeatedly.
     */
    public fun indentSelection() {
        val before = currentSelections()
        val edit = LineCommands.indent(document, before, indentUnit)
        if (before.ranges.all { it.collapsed }) applyCommand(edit) else applyKeepingLinesSelected(edit.changes, before)
        inlineCompletions.askAgain()
    }

    /**
     * Shift+Tab. Removes up to one indent (four spaces, or one tab) from every line the selections
     * touch; lines with no leading whitespace are left alone rather than eating real text.
     */
    public fun outdentSelection() {
        val before = currentSelections()
        val edit = LineCommands.outdent(document, before, indentUnit) ?: return
        if (before.ranges.all { it.collapsed }) applyCommand(edit) else applyKeepingLinesSelected(edit.changes, before)
    }

    /** Whether [offset] is code rather than inside a string or a comment, as the tokens have it. */
    internal fun isCode(offset: Int): Boolean = tokenTypeAt(offset)?.isCommentOrString != true

    /** The type of the token over the character at [offset], as of the last pass; null for none. */
    private fun tokenTypeAt(offset: Int): TokenType? {
        val (line, column) = document.offsetToLineCol(offset)
        val runs = tokenStore.lineTokens(line)
        for (i in 0 until runs.size) {
            if (runs.start(i) > column) break
            if (column < runs.end(i)) return runs.types[i]
        }
        return null
    }

    /**
     * The type of the token a character just typed at [offset] is in. The tokens alone cannot say:
     * they wait for a pause in typing, and until then a character at the end of a comment is outside
     * it. So the waiting pass is run now, unless it would be a long one, as VS Code does.
     */
    internal suspend fun typedTokenType(offset: Int): TokenType? {
        if (document.dirtyLines != null && !nextPassIsLong) {
            scheduleTokenization(debounce = false)
            tokenizationJob?.join()
        }
        return tokenTypeAt(offset)
    }

    /** The bracket pair the primary caret touches, or null. */
    internal fun matchingBracket(): BracketMatcher.Match? {
        val primary = selection
        if (!primary.collapsed) return null
        return BracketMatcher.find(document, primary.end, ::isCode)
    }

    /** Ctrl+/: toggles line comments (or a block comment) per [IncrementalTokenizer.commentSyntax]. */
    internal fun toggleComment(): Boolean = applyCommand(LineCommands.toggleComment(document, currentSelections(), tokenizer.commentSyntax))

    /** Alt+Up / Alt+Down: moves the selected lines. */
    internal fun moveLines(up: Boolean): Boolean = applyCommand(LineCommands.moveLines(document, currentSelections(), up))

    /** Shift+Alt+Down / Up: copies the selected lines below themselves. */
    internal fun copyLines(down: Boolean): Boolean = applyCommand(LineCommands.copyLines(document, currentSelections(), down))

    // ── The editing commands of 0.8 ──────────────────────────────────────────

    internal fun joinLines(): Boolean = applyCommand(LineCommands.joinLines(document, currentSelections()))

    internal fun sortLines(descending: Boolean): Boolean = applyCommand(LineCommands.sortLines(document, currentSelections(), descending))

    internal fun transformCase(upper: Boolean): Boolean = applyCommand(LineCommands.transformCase(document, currentSelections(), upper))

    internal fun trimTrailingWhitespace(): Boolean = applyCommand(LineCommands.trimTrailingWhitespace(document, currentSelections()))

    internal fun insertLine(above: Boolean): Boolean =
        applyCommand(LineCommands.insertLine(document, currentSelections(), above, lineEnding.text))

    internal fun setLineComments(add: Boolean): Boolean =
        applyCommand(LineCommands.setLineComments(document, currentSelections(), tokenizer.commentSyntax, add))

    internal fun blockComment(): Boolean =
        applyCommand(LineCommands.toggleBlockComment(document, currentSelections(), tokenizer.commentSyntax))

    internal fun selectLine(): Boolean {
        applySelections(LineCommands.selectLines(document, currentSelections()).clampedTo(document.length))
        return true
    }

    internal fun cursorsAtLineEnds(): Boolean {
        val carets = LineCommands.cursorsAtLineEnds(document, currentSelections()) ?: return false
        applySelections(carets.clampedTo(document.length))
        return true
    }

    /** To the bracket matching the one the caret touches. */
    internal fun jumpToBracket(): Boolean {
        val match = matchingBracket() ?: return false
        val caret = selection.end
        // From the opening bracket (on either side of it) to just before the closing one, and back.
        val target = if (caret == match.open || caret == match.open + 1) match.close else match.open
        applySelections(SelectionSet.caret(target))
        return true
    }

    /** Moves the last added selection (the primary) to the next occurrence of the selection. */
    internal fun skipOccurrence(): Boolean {
        val current = currentSelections()
        val primary = current.primary
        if (primary.collapsed) return addNextOccurrence()
        val word = TextNavigator.wordAt(document, primary.min)
        val wholeWord = word.first == primary.min && word.last + 1 == primary.max
        val next = OccurrenceFinder.addNext(document, current, wholeWord) ?: return false
        // The new one is first; the one it replaces, the old primary, second.
        applySelections(SelectionSet.of(listOf(next.ranges.first()) + next.ranges.drop(2)))
        return true
    }

    /** A selection at every occurrence of the word at the caret, as a whole word. */
    internal fun changeAllOccurrences(): Boolean {
        val primary = selection
        if (primary.collapsed) {
            val word = TextNavigator.wordAt(document, primary.start)
            if (word.isEmpty()) return false
            applySelections(SelectionSet.single(TextRange(word.first, word.last + 1)))
        }
        return selectAllOccurrences()
    }

    // ── Cursor undo (Ctrl+U) ──────────────────────────────────────────────────

    /** The selections before each change of them, the latest last, up to [CURSOR_HISTORY]. */
    private var cursorHistory: List<SelectionSet> = emptyList()
    private var undoingCursor = false

    private fun rememberSelections(previous: SelectionSet) {
        if (undoingCursor) return
        cursorHistory = (cursorHistory + previous).takeLast(CURSOR_HISTORY)
    }

    /** Back to the selections before the last change of them. */
    internal fun cursorUndo(): Boolean {
        val previous = cursorHistory.lastOrNull() ?: return false
        cursorHistory = cursorHistory.dropLast(1)
        undoingCursor = true
        try {
            applySelections(previous.clampedTo(document.length))
        } finally {
            undoingCursor = false
        }
        return true
    }

    /** Ctrl+Shift+K: deletes the selected lines. */
    internal fun deleteLines(): Boolean = applyCommand(LineCommands.deleteLines(document, currentSelections()))

    /** Ctrl/Cmd+D: selects the word at each caret, then adds the next occurrence of the selection. */
    internal fun addNextOccurrence(): Boolean {
        val current = currentSelections()
        val primary = current.primary
        // Whole words when the selection is exactly a word, as after the first Ctrl+D.
        val word = TextNavigator.wordAt(document, primary.min)
        val wholeWord = !primary.collapsed && word.first == primary.min && word.last + 1 == primary.max
        val next = OccurrenceFinder.addNext(document, current, wholeWord) ?: return false
        applySelections(next)
        return true
    }

    /** Ctrl+Shift+L: selects every occurrence of the primary selection (or of the word at the caret). */
    internal fun selectAllOccurrences(): Boolean {
        val all = OccurrenceFinder.selectAll(document, currentSelections()) ?: return false
        applySelections(all)
        return true
    }

    private fun applyCommand(edit: CommandEdit?): Boolean {
        edit ?: return false
        return applyChanges(edit.changes, EditKind.Other) { edit.selectionsAfter }
    }

    /** Applies [changes] and selects every line the [before] selections covered, whole. */
    private fun applyKeepingLinesSelected(changes: List<TextChange>, before: SelectionSet) {
        // Indenting changes no line numbers, so the blocks stay valid across the edit.
        val lines = before.ranges.map { range -> LineCommands.lineBlocks(document, SelectionSet.single(range)).first() }
        applyChanges(changes, EditKind.Other) {
            SelectionSet.of(lines.map { TextRange(document.lineStart(it.first), document.lineEnd(it.last)) })
        }
    }

    /**
     * The one path every programmatic edit takes: applies [changes] to the document, records them
     * as one undo step (joining the open one when [kind] continues it), places the selections
     * [selectionsAfter] gives (evaluated once the document has changed), and schedules tokenization.
     * Returns whether the text changed.
     */
    private fun applyChanges(
        changes: List<TextChange>,
        kind: EditKind,
        external: Boolean = true,
        selectionsAfter: () -> SelectionSet,
    ): Boolean {
        val before = currentSelections()
        val versionBefore = document.version
        val applied = document.applyChanges(changes).toMutableList()
        var after = selectionsAfter().clampedTo(document.length)
        if (applied.isEmpty()) {
            applySelections(after)
            return false
        }
        val linkable = before.isSingle && (kind == EditKind.DeletingLeft || kind == EditKind.DeletingRight)
        if (linkable) {
            mirrorLinked(changes, after, versionBefore)?.let { (mirrored, moved) ->
                applied += mirrored
                after = moved
            }
        }
        shared.editedBy(this)
        history.record(kind, applied, before, after)
        afterEdit(after, external)
        return true
    }

    // ── Linked editing ────────────────────────────────────────────────────────

    /**
     * The ranges linked editing keeps equal ([com.aardarch.aardink.ui.EditorOptions.linkedEditing]),
     * each `start until end`, for the document at [linkedVersion]; set by the layout from the
     * language service, kept up by the edits mirrored here, and stale after any other edit.
     */
    private var linkedRanges: List<IntRange> = emptyList()
    private var linkedVersion = -1L

    /** The linked ranges the language service gave for the document at [version] (`start until end` each). */
    internal fun setLinkedRanges(ranges: List<IntRange>, version: Long) {
        if (version != document.version) return
        linkedRanges = ranges.sortedBy { it.first }
        linkedVersion = version
    }

    /** The linked ranges, while they still describe the document. */
    internal val currentLinkedRanges: List<IntRange>
        get() = if (linkedVersion == document.version) linkedRanges else emptyList()

    /**
     * When [changes] (just applied to the document at [versionBefore]) are one edit inside one of
     * the linked ranges that leaves a name there, the same name written into the others: returns
     * those changes as applied and [after] moved by them, or null when there is nothing to mirror.
     */
    private fun mirrorLinked(
        changes: List<TextChange>,
        after: SelectionSet,
        versionBefore: Long,
    ): Pair<List<AppliedChange>, SelectionSet>? {
        val ranges = linkedRanges
        if (ranges.size < 2 || linkedVersion != versionBefore) return null
        val change = changes.singleOrNull() ?: return null
        val own = ranges.indexOfFirst { change.start >= it.first && change.end <= it.last + 1 }
        if (own < 0 || change.text.any { !it.isLinkedNameChar() }) return null
        val delta = change.text.length - (change.end - change.start)
        // The ranges after the edit: its own grows or shrinks, those after it move.
        val moved = ranges.mapIndexed { index, range ->
            when {
                index == own -> range.first until range.last + 1 + delta
                range.first >= change.end -> (range.first + delta) until (range.last + 1 + delta)
                else -> range
            }
        }
        val name = document.subSequence(moved[own].first, moved[own].last + 1).toString()
        if (name.any { !it.isLinkedNameChar() }) return null
        val mirrors = moved.withIndex().filter { it.index != own }.map { TextChange(it.value.first, it.value.last + 1, name) }
        val applied = document.applyChanges(mirrors)
        val selections = SelectionSet.of(after.ranges.map { TextRange(mapOffset(it.start, mirrors), mapOffset(it.end, mirrors)) })
            .clampedTo(document.length)
        var shift = 0
        linkedRanges = moved.map { range ->
            val start = range.first + shift
            shift += name.length - (range.last + 1 - range.first)
            start until start + name.length
        }
        linkedVersion = document.version
        return applied to selections
    }

    private fun Char.isLinkedNameChar(): Boolean = isLetterOrDigit() || this == '_' || this == '-' || this == '.' || this == ':'

    // ── Selection growth (Shift+Alt+Right and Left) ──────────────────────────

    /** Grows the primary selection by the editor's own ranges ([SelectionExpander]); false at the whole document. */
    internal fun expandSelectionByText(): Boolean {
        val primary = selection
        val next = SelectionExpander.ranges(document, primary.min, primary.max).firstOrNull() ?: return false
        growSelection(next.first until next.last + 1)
        return true
    }

    /** The selections before each growth, innermost last, while the selection is still the grown one. */
    private var shrinkStack: List<SelectionSet> = emptyList()
    private var grown: SelectionSet? = null

    /** Grows the primary selection to [range] (`start until end`), remembering the one before for [shrinkSelection]. */
    internal fun growSelection(range: IntRange) {
        val current = currentSelections()
        if (grown != current) shrinkStack = emptyList()
        shrinkStack = shrinkStack + current
        applySelections(SelectionSet.single(TextRange(range.first, range.last + 1)).clampedTo(document.length))
        grown = currentSelections()
    }

    /** Back to the selection before the last growth; false when the selection is not a grown one. */
    internal fun shrinkSelection(): Boolean {
        if (!canShrinkSelection) return false
        val previous = shrinkStack.last()
        shrinkStack = shrinkStack.dropLast(1)
        applySelections(previous)
        grown = if (shrinkStack.isEmpty()) null else currentSelections()
        return true
    }

    /** Whether [shrinkSelection] would do anything. */
    internal val canShrinkSelection: Boolean
        get() = grown == currentSelections() && shrinkStack.isNotEmpty()

    /** What every edit ends with: the selections placed, history state and versions updated, tokenization scheduled. */
    private fun afterEdit(selections: SelectionSet, external: Boolean) {
        shared.moveOthers(this)
        val moved = placeSelections(selections, external)
        lastChangeKind = EditChangeKind.Edit
        refreshHistoryState()
        textVersion++
        scheduleTokenization()
        emitContentChanges(EditChangeKind.Edit)
        if (moved) emitSelectionChange(SelectionChangeReason.Edit)
    }

    // ── Snippets ──────────────────────────────────────────────────────────────

    /** The snippet whose tab stops Tab steps through, while one is being filled in. */
    internal var snippet: SnippetSession? by mutableStateOf(null)
        private set

    /**
     * Inserts [template], in VS Code's snippet syntax, in place of [target] (inclusive, as a
     * completion's range), with [additionalEdits] in the same undo step, and selects its first tab
     * stop. With [adjustWhitespace], the snippet's lines follow the indentation of the line it lands
     * on and its leading tabs become [indentUnit] (Monaco does so unless `KeepWhitespace` is set).
     */
    internal fun insertSnippet(
        target: IntRange,
        template: String,
        additionalEdits: List<TextEdit> = emptyList(),
        adjustWhitespace: Boolean = true,
    ) {
        endSnippet()
        val start = target.first.coerceIn(0, document.length)
        val end = (target.last + 1).coerceIn(start, document.length)
        val expanded = expandSnippet(template, start, adjustWhitespace)
        val additional = additionalEdits.map { edit ->
            val from = edit.range.first.coerceIn(0, document.length)
            TextChange(from, (edit.range.last + 1).coerceIn(from, document.length), edit.newText)
        }
        val changes = additional + TextChange(start, end, expanded.text)
        // Where the snippet's text starts once every change is in: edits above it move it, and one
        // inserted at the same place (an import at the start of the document) lands before it.
        val base = mapOffset(start, additional, stickToEnd = true)
        val session = SnippetSession(base, expanded)
        applyChanges(changes, EditKind.Other) { session.selections() }
        // Only a final stop: the caret goes there and there is nothing to step through.
        if (session.isAtFinal) return
        document.addChangeListener(session)
        snippet = session
        history.pushStop()
    }

    /** What [template] becomes inserted at [at]: its variables for that place and, with [adjustWhitespace], that line's indentation. */
    private fun expandSnippet(template: String, at: Int, adjustWhitespace: Boolean): ExpandedSnippet {
        val start = at.coerceIn(0, document.length)
        val line = document.offsetToLineCol(start).first
        val lineStart = document.lineStart(line)
        val lineText = document.subSequence(lineStart, document.lineEnd(line)).toString()
        val indent = lineText.takeWhile { it == ' ' || it == '\t' }
        return SnippetParser.expand(
            template,
            variable = { name -> snippetVariable(name, line, lineText, start - lineStart) },
            indent = if (adjustWhitespace) indent else null,
            indentUnit = if (adjustWhitespace) indentUnit else null,
        )
    }

    /**
     * Tab ([forward]) or Shift+Tab while a snippet is being filled in: selects the next or the
     * previous tab stop. Reaching the final one ends the snippet. Returns false, doing nothing,
     * when there is no snippet (or no previous stop), so the key does its usual work.
     */
    internal fun moveInSnippet(forward: Boolean): Boolean {
        val session = snippet ?: return false
        if (session.isBroken) {
            endSnippet()
            return false
        }
        if (!session.move(forward)) return false
        history.pushStop()
        val selections = session.selections().clampedTo(document.length)
        if (session.isAtFinal) endSnippet()
        applySelections(selections)
        return true
    }

    /** Stops filling in the snippet: Escape, or the caret went elsewhere. */
    internal fun endSnippet() {
        val session = snippet ?: return
        document.removeChangeListener(session)
        snippet = null
    }

    /** Ends the snippet when the caret left its current tab stop, as Monaco does. */
    private fun leaveSnippetIfOutside() {
        val session = snippet ?: return
        if (session.isBroken || !session.contains(selectionSet.primary.start) || !session.contains(selectionSet.primary.end)) endSnippet()
    }

    /** The value of the snippet variable [name] for a snippet inserted at [column] of [line]. */
    private fun snippetVariable(name: String, line: Int, lineText: String, column: Int): String? = when (name) {
        "TM_SELECTED_TEXT" -> selectionSet.primary.let { if (it.collapsed) "" else document.subSequence(it.min, it.max).toString() }

        "TM_CURRENT_LINE" -> lineText

        "TM_CURRENT_WORD" -> {
            var from = column.coerceIn(0, lineText.length)
            var to = from
            while (from > 0 && lineText[from - 1].isWordChar()) from--
            while (to < lineText.length && lineText[to].isWordChar()) to++
            lineText.substring(from, to)
        }

        "TM_LINE_INDEX" -> line.toString()

        "TM_LINE_NUMBER" -> (line + 1).toString()

        else -> null
    }

    private fun Char.isWordChar(): Boolean = isLetterOrDigit() || this == '_'

    // ── Input (the editor's own renderer) ────────────────────────────────────

    /** A character [applyInput] typed at [offset], and how many characters were auto-closed after it. */
    internal class TypedInput(val offset: Int, val char: Char, val autoCloseLength: Int, val composing: Boolean = false)

    /**
     * Text from the keyboard or an input method: replaces [start, end) with [text] and places the
     * primary caret at [selectionAfter] (after the text when null). An edit around the primary
     * selection (typing over it, or an input method's backspace replacing a character before it)
     * is repeated at every other selection, as with several cursors in VS Code; while [composing],
     * only when the composition ends ([endComposition]). A single character typed at a caret gets
     * the typing rules ([TypingRules]: smart indent, auto-close) from [service], except while
     * [composing]; typed over the selections, it may surround them instead
     * ([LanguageService.surroundingClose]).
     *
     * Not an external edit: popups that follow typing stay up. Returns the character when one was
     * typed at a caret, for the completion trigger; null for anything else.
     */
    internal fun applyInput(
        start: Int,
        end: Int,
        text: String,
        selectionAfter: TextRange? = null,
        composing: Boolean = false,
        service: LanguageService? = null,
    ): TypedInput? {
        if (!composing && service != null && surroundSelections(start, end, text, service)) return null
        val eol = lineEnding
        val normalized = TypingRules.withLineEnding(TypingRules.normalizeLineEndings(text), eol)
        val from = start.coerceIn(0, document.length)
        val to = end.coerceIn(from, document.length)
        val before = currentSelections()
        val primary = before.primary
        // How far the edit reaches past the primary selection on either side: an input method's
        // backspace takes one character before it, typing none.
        val reachBefore = primary.min - from
        val reachAfter = to - primary.max
        val aroundPrimary = !before.isSingle && reachBefore >= 0 && reachAfter >= 0
        val mirrored = !composing && aroundPrimary
        val changes = if (mirrored) {
            mirroredChanges(before.inDocumentOrder, reachBefore, reachAfter, normalized)
        } else {
            listOf(TextChange(from, to, normalized))
        }
        if (composing) trackComposition(from, to, normalized.length, before, aroundPrimary)
        val versionBefore = document.version
        val applied = document.applyChanges(changes).toMutableList()
        // A caret the input method placed means nothing once normalisation changed the text's length.
        val primaryAfter = selectionAfter?.takeIf { normalized.length == text.length } ?: TextRange(from + normalized.length)
        var after = if (mirrored) {
            SelectionSet.of(before.ranges.map { TextRange(mapOffset(it.max, changes)) })
        } else {
            SelectionSet.of(
                listOf(primaryAfter) + before.ranges.drop(1).map {
                    TextRange(mapOffset(it.start, changes), mapOffset(it.end, changes))
                },
            )
        }.clampedTo(document.length)
        if (applied.isEmpty()) {
            applySelections(after)
            return null
        }
        // Linked editing: typing a name inside a linked range (an element's tag name) writes it in
        // the others too, in the same undo step.
        if (!mirrored && !composing && before.isSingle) {
            mirrorLinked(changes, after, versionBefore)?.let { (mirroredChanges, moved) ->
                applied += mirroredChanges
                after = moved
            }
        }
        // Enter in a CR LF document inserts two characters, and is still a typed line break.
        val typedChar = if (normalized == eol.text) '\n' else normalized.singleOrNull()
        val typed = typedChar?.takeIf { changes.all { it.start == it.end } }
        var autoCloseLength = 0
        if (typed != null && service != null && !composing) {
            // The follow-up at each caret the character was typed at, in document order; every
            // insertion moves the carets after it.
            val carets = after.ranges.withIndex().filter { mirrored || it.index == 0 }.sortedBy { it.value.end }
            val placed = after.ranges.toMutableList()
            var shift = 0
            for ((index, caret) in carets) {
                val position = caret.end + shift
                placed[index] = TextRange(position)
                if (position == 0 || document[position - 1] != typed) continue
                val followUp =
                    TypingRules.afterTyping(document, service, position - 1, typed, options = formattingOptions, eol = eol) ?: continue
                applied += document.applyChanges(listOf(TextChange(followUp.insertAt, followUp.insertAt, followUp.text)))
                placed[index] = TextRange(followUp.caret)
                shift += followUp.text.length
                if (index == 0 && typed != '\n') autoCloseLength = followUp.text.length
            }
            after = SelectionSet.of(placed).clampedTo(document.length)
        }
        val primaryChange = changes.firstOrNull { it.start <= primary.min && it.end >= primary.max } ?: changes.first()
        val kind = if (composing) EditKind.Composing else kindOfInput(primaryChange, before)
        shared.editedBy(this)
        history.record(kind, applied, before, after)
        afterEdit(after, external = false)
        compositionMirror?.let {
            it.selections = currentSelections()
            it.version = textVersion
        }
        if (!composing) inlineCompletions.askAgain()
        return typed?.let { TypedInput(from, it, autoCloseLength, composing) }
    }

    /**
     * Wraps the selections when [text] is one character typed over all of them that [service]
     * surrounds with: one undo step, and the selections stay on the text inside. Returns whether
     * it did; a caret costs no more than a look at the primary selection.
     */
    private fun surroundSelections(start: Int, end: Int, text: String, service: LanguageService): Boolean {
        val typed = text.singleOrNull() ?: return false
        val before = currentSelections()
        val primary = before.primary
        if (primary.collapsed || start != primary.min || end != primary.max) return false
        val close = service.surroundingClose(typed) ?: return false
        val edit = EditingCommands.surround(document, before, typed, close, lineEnding) ?: return false
        return applyChanges(edit.changes, EditKind.Other, external = false) { edit.selectionsAfter }
    }

    /**
     * [text] in place of each of [ranges] (in document order), reaching [before] characters
     * before each and [after] after it. Replacements that would overlap merge into one.
     */
    private fun mirroredChanges(ranges: List<TextRange>, before: Int, after: Int, text: String): List<TextChange> {
        val changes = ArrayList<TextChange>(ranges.size)
        for (range in ranges) {
            val start = (range.min - before).coerceAtLeast(0)
            val end = (range.max + after).coerceAtMost(document.length)
            val last = changes.lastOrNull()
            if (last != null && start < last.end) {
                changes[changes.size - 1] = TextChange(last.start, maxOf(last.end, end), text)
            } else {
                changes.add(TextChange(start, end, text))
            }
        }
        return changes
    }

    /**
     * An input method composing while there are several selections: the composition happens at
     * the primary one only, and when it ends its net edit is repeated at the others, as in VS
     * Code. The composition has replaced the primary selection, with [reachBefore] characters
     * before it and [reachAfter] after it, by the text now at [start, end).
     */
    private class CompositionMirror(var start: Int, var end: Int, var reachBefore: Int, var reachAfter: Int) {
        /** What the composition's last step left; anything else changing them cancels the mirror. */
        var selections: SelectionSet? = null
        var version: Int = -1
    }

    private var compositionMirror: CompositionMirror? = null

    /** Follows a composing edit of [from, to) to [inserted] characters, for [endComposition]. */
    private fun trackComposition(from: Int, to: Int, inserted: Int, before: SelectionSet, aroundPrimary: Boolean) {
        val mirror = compositionMirror
        if (mirror == null || mirror.version != textVersion || mirror.selections != before) {
            // The composition's first step (or the first since something else happened).
            compositionMirror = if (aroundPrimary) {
                CompositionMirror(from, from + inserted, before.primary.min - from, to - before.primary.max)
            } else {
                null
            }
            return
        }
        // A later step may reach into text on either side that the composition had not touched.
        if (from < mirror.start) mirror.reachBefore += mirror.start - from
        if (to > mirror.end) mirror.reachAfter += to - mirror.end
        val start = minOf(mirror.start, from)
        mirror.end = maxOf(mirror.end, to) - (to - from) + inserted
        mirror.start = start
    }

    /**
     * An input method's composition ended, committed or left as it stands: what it did at the
     * primary selection is repeated at the others, in the same undo step. Nothing with one
     * selection, or when anything else has changed the text or the selections since.
     */
    internal fun endComposition() {
        val mirror = compositionMirror ?: return
        compositionMirror = null
        val current = currentSelections()
        if (current.isSingle || mirror.version != textVersion || mirror.selections != current) return
        val text = document.subSequence(mirror.start, mirror.end).toString()
        val others = current.ranges.drop(1).sortedBy { it.min }
        val changes = mirroredChanges(others, mirror.reachBefore, mirror.reachAfter, text)
            .filter { it.end <= mirror.start || it.start >= mirror.end }
        if (changes.isEmpty()) return
        applyChanges(changes, EditKind.Composing, external = false) {
            SelectionSet.of(
                listOf(TextRange(mapOffset(current.primary.start, changes), mapOffset(current.primary.end, changes))) +
                    current.ranges.drop(1).map { TextRange(mapOffset(it.max, changes)) },
            )
        }
    }

    /** How the undo history groups an input edit: typing, backspace, forward delete, or anything else. */
    private fun kindOfInput(change: TextChange, before: SelectionSet): EditKind {
        val primary = before.primary
        return when {
            change.text.isNotEmpty() -> TypingRules.kindOfTyping(change.text, change.end - change.start)
            primary.collapsed && primary.start == change.end -> EditKind.DeletingLeft
            primary.collapsed && primary.start == change.start -> EditKind.DeletingRight
            else -> EditKind.Other
        }
    }

    /** Backspace, or Ctrl+Backspace with [word], at every selection. */
    internal fun deleteLeft(word: Boolean = false): Boolean {
        val before = currentSelections()
        val edit = EditingCommands.deleteLeft(document, before, word) ?: return false
        val kind = if (!word && before.ranges.all { it.collapsed }) EditKind.DeletingLeft else EditKind.Other
        return applyChanges(edit.changes, kind) { edit.selectionsAfter }.also { inlineCompletions.askAgain() }
    }

    /** Delete, or Ctrl+Delete with [word], at every selection. */
    internal fun deleteRight(word: Boolean = false): Boolean {
        val before = currentSelections()
        val edit = EditingCommands.deleteRight(document, before, word) ?: return false
        val kind = if (!word && before.ranges.all { it.collapsed }) EditKind.DeletingRight else EditKind.Other
        return applyChanges(edit.changes, kind) { edit.selectionsAfter }.also { inlineCompletions.askAgain() }
    }

    /** What copying the selections puts on the clipboard (their lines, when all are carets). */
    internal fun copySelections(): EditingCommands.Copied = EditingCommands.copy(document, currentSelections())

    /** Cuts the selections (their lines, when all are carets) and returns what to put on the clipboard. */
    internal fun cutSelections(): EditingCommands.Copied? {
        val (copied, edit) = EditingCommands.cut(document, currentSelections()) ?: return null
        applyChanges(edit.changes, EditKind.Other) { edit.selectionsAfter }
        return copied
    }

    /** Pastes [text] at every selection; see [EditingCommands.paste] for [wholeLines] and spreading lines. */
    internal fun paste(text: String, wholeLines: Boolean = false): Boolean = pasteRanges(text, wholeLines).isNotEmpty()

    /** [paste], returning the characters each caret's paste became, in document order; none when nothing was pasted. */
    internal fun pasteRanges(text: String, wholeLines: Boolean = false): List<IntRange> {
        val edit = EditingCommands.paste(document, currentSelections(), text, wholeLines, lineEnding) ?: return emptyList()
        val pasted = applyChanges(edit.changes, EditKind.Other) { edit.selectionsAfter }
        inlineCompletions.askAgain()
        if (!pasted) return emptyList()
        var shift = 0
        return edit.changes.map { change ->
            val start = change.start + shift
            shift += change.text.length - (change.end - change.start)
            start until start + change.text.length
        }
    }

    /** Ctrl+A. */
    internal fun selectAll() {
        applySelections(SelectionSet.single(TextRange(0, document.length)))
    }

    /** Moves every caret to [target] of its selection; with [extend], the anchors stay (Shift+arrows). */
    internal fun moveSelections(extend: Boolean, target: (TextRange) -> Int) {
        applySelections(EditingCommands.move(currentSelections(), extend, target).clampedTo(document.length))
    }

    /** Replaces the selections, clamped to the document. */
    internal fun replaceSelections(set: SelectionSet) {
        applySelections(set.clampedTo(document.length))
    }

    // ── Tokenization scheduling ───────────────────────────────────────────────

    /**
     * Dispatcher for tokenization and the other pure-computation passes the editor runs off the
     * main thread.
     *
     * Defaults to [EditorDispatchers.compute], which is a background pool on Android and JVM and
     * the single event loop on wasmJs. Tests override it with a test dispatcher to keep work on
     * the test scheduler; hosts rarely need to.
     */
    public var computeDispatcher: CoroutineDispatcher by shared::computeDispatcher

    /**
     * Whether [computeDispatcher] shares a thread with the UI, which is what switches on the
     * [EditorLimits] guards. Mirrors [EditorDispatchers.computeIsMainThread]; tests flip it to
     * exercise the wasmJs paths on the JVM.
     */
    internal var computeOnMainThread: Boolean by shared::computeOnMainThread

    /**
     * True when the document is too large to tokenize or fold on this platform at all (see
     * [EditorLimits.plainTextFallbackChars]); it then renders in the plain text colour.
     */
    internal val exceedsAnalysisLimit: Boolean
        get() = computeOnMainThread && document.length > EditorLimits.plainTextFallbackChars

    private var tokenizationJob: Job? by shared::tokenizationJob

    /**
     * The list the tokenizer returned from its last pass over this document, passed back to it as
     * `previousTokens`: the built-in tokenizers recognise their own result and rescan only what
     * changed since. Null until a pass completes, and after [loadText] or a new [tokenizer].
     */
    private var lastTokenizerResult: List<Token>? by shared::lastTokenizerResult

    /**
     * On a single-threaded host, whether [IncrementalTokenizer.tokenizeLines] is cheap for this
     * tokenizer (null until a call shows it). A tokenizer whose partial pass is really a full scan
     * blocks the UI for as long as that scan takes, so once [SLOW_PARTIAL_PASSES] calls in a row
     * take longer than [SLOW_PARTIAL_PASS_MS] the editor goes back to chunked full passes for it.
     * One slow call is not enough: the first ones after a mount run while the browser is still
     * compiling the code, and a collection can land in any, and giving up is for the document's life.
     */
    private var tokenizerIsIncremental: Boolean? by shared::tokenizerIsIncremental

    /** Partial passes in a row that took longer than [SLOW_PARTIAL_PASS_MS]. */
    private var slowPartialPasses by shared::slowPartialPasses

    /**
     * The document lines on screen, reported by the layout. Highlighted first when a large
     * document is tokenized from scratch on a single-threaded host.
     */
    internal var visibleLines: IntRange? by shared::visibleLines

    init {
        document.addChangeListener(hintTracker)
        document.addChangeListener(occurrenceTracker)
        document.addChangeListener(inlineCompletions)
        shared.views += this
        // Tokenize the initial document so consumers see syntax highlighting on first frame
        // without having to type a character first.
        if (shared.views.size == 1 && document.length > 0) scheduleTokenization(debounce = false)
    }

    /**
     * Schedules an incremental tokenization pass after [tokenizeDebounceMs].
     * Cancels any in-flight pass so only the final state of a burst of edits is processed. The state
     * schedules its own passes; a host has no need to.
     */
    @InternalAardinkApi
    public fun scheduleTokenization() {
        scheduleTokenization(debounce = true)
    }

    /**
     * Without [debounce] the pass starts at once: a new document or a new tokenizer is not a
     * burst of typing, and its colours should not wait for one to end.
     */
    private fun scheduleTokenization(debounce: Boolean) {
        tokenizationJob?.cancel()
        tokenizationJob = shared.scope.launch {
            if (debounce && tokenizeDebounceMs > 0) delay(tokenizeDebounceMs)
            runTokenization()
        }
    }

    /** Whether the next pass goes over a whole large document, in slices, on the UI's thread. */
    private val nextPassIsLong: Boolean
        get() = computeOnMainThread && document.length > EditorLimits.cooperativeTokenizeThresholdChars &&
            (lastTokenizerResult == null || tokenizerIsIncremental == false)

    private suspend fun runTokenization() {
        if (exceedsAnalysisLimit) {
            // Also clears dirtyLines, so shrinking back under the limit retokenizes from scratch.
            tokenStore.replaceAll(emptyList())
            lastTokenizerResult = null
            tokenVersion++
            return
        }

        val snapshot = document.text
        val version = document.version
        val dirty = document.dirtyLines
        val previous = lastTokenizerResult
        val large = computeOnMainThread && snapshot.length > EditorLimits.cooperativeTokenizeThresholdChars

        // A partial pass: only what changed since the last one, when there is a last one.
        if (dirty != null && previous != null && !(large && tokenizerIsIncremental == false)) {
            val lines = if (tokenizer.canSpanLines(dirty.first, previous)) 0..dirty.last else dirty
            // Timed where it runs: on a single-threaded host, getting onto the dispatcher waits
            // for whatever the browser runs first, a frame or another editor's work, and that
            // wait would make a quick pass look slow and give up partial passes for good.
            val (updated, took) = withContext(computeDispatcher) {
                val started = TimeSource.Monotonic.markNow()
                tokenizer.tokenizeLines(snapshot, lines, previous) to started.elapsedNow()
            }
            if (large) countPartialPass(took.inWholeMilliseconds)
            // Every edit schedules a new pass and cancels this one; the version check covers an
            // edit made straight through the public CodeDocument, which schedules nothing.
            if (document.version != version) return
            tokenStore.merge(lines, updated)
            lastTokenizerResult = updated
            tokenVersion++
            return
        }

        // A full pass. On a single-threaded host a large document is tokenized in chunks that
        // yield to the UI, after a quick provisional pass over the lines on screen.
        val allTokens = if (large) {
            if (tokenizerIsIncremental != false) highlightVisibleLinesFirst(snapshot, version)
            withContext(computeDispatcher) { tokenizer.tokenizeFullCooperative(snapshot) }
        } else {
            withContext(computeDispatcher) { tokenizer.tokenizeFull(snapshot) }
        }
        if (document.version != version) return
        tokenStore.replaceAll(allTokens)
        lastTokenizerResult = allTokens
        tokenVersion++
    }

    /** Counts a partial pass that took [millis]; [SLOW_PARTIAL_PASSES] slow ones in a row give up on them. */
    private fun countPartialPass(millis: Long) {
        if (millis < SLOW_PARTIAL_PASS_MS) {
            slowPartialPasses = 0
            tokenizerIsIncremental = true
        } else if (++slowPartialPasses >= SLOW_PARTIAL_PASSES) {
            tokenizerIsIncremental = false
        }
    }

    /**
     * Tokenizes just the visible lines, with no previous tokens (a provisional pass the built-in
     * tokenizers answer by scanning only those lines), so they are coloured before the full pass
     * over a large document finishes.
     */
    private fun highlightVisibleLinesFirst(snapshot: String, version: Long) {
        val last = document.lineCount - 1
        val visible = visibleLines ?: 0..INITIAL_VISIBLE_LINES
        val lines = visible.first.coerceIn(0, last)..visible.last.coerceIn(0, last)
        val started = TimeSource.Monotonic.markNow()
        val provisional = tokenizer.tokenizeLines(snapshot, lines, emptyList())
        countPartialPass(started.elapsedNow().inWholeMilliseconds)
        if (document.version != version) return
        tokenStore.merge(lines, provisional)
        tokenVersion++
    }

    // ── Views of one document ─────────────────────────────────────────────────

    private val isView = scope is ViewScope

    /**
     * Another view of this state's document, for a split editor: give each its own
     * [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout], with a [FoldState] of its own.
     *
     * The text, its undo history, tokens, symbols, diagnostics, decorations and content listeners are the
     * document's, so what one view does to them shows in the other. Selections, scroll, focus, navigation,
     * snippets, inline completions and [saveViewState] are each view's. Undo in either view undoes the last
     * edit, wherever it was made, and places the selections in the view that asked.
     *
     * Both layouts should have the same language service, which one of them then asks for both. A
     * language server follows the document through any one of its views: attach it to one, once.
     *
     * The new view starts with this one's selections. The document keeps it until [closeView], so call that
     * when its layout is gone.
     */
    @ExperimentalAardinkApi
    public fun createView(): CodeEditorState = CodeEditorState(scope = ViewScope(shared)).also { it.applySelections(currentSelections()) }

    /**
     * Ends a view from [createView]: it follows no edit from then on, and is not to be shown again. The
     * document and its other views go on. Does nothing on a state that [createView] did not make.
     */
    @ExperimentalAardinkApi
    public fun closeView() {
        if (!isView) return
        endSnippet()
        document.removeChangeListener(hintTracker)
        document.removeChangeListener(occurrenceTracker)
        document.removeChangeListener(inlineCompletions)
        shared.views -= this
        shared.lensesWaiting -= this
    }

    /** Another view made [changes]: this one's selections stay on their text, and what hangs on the old text goes. */
    internal fun followOtherView(changes: List<DocumentChange>) {
        val before = selectionSet
        val moved = before.map { offset -> changes.fold(offset) { at, change -> change.moved(at) } }.clampedTo(document.length)
        selectionSet = moved
        cursorHistory = emptyList()
        leaveSnippetIfOutside()
        inlineCompletions.afterEdit(true)
        externalEditVersion++
        if (moved != before) emitSelectionChange(SelectionChangeReason.Edit)
    }

    private fun DocumentChange.moved(at: Int): Int = when {
        isReset -> 0
        at <= offset -> at
        at < offset + deletedLength -> offset
        else -> at + insertedLength - deletedLength
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    /**
     * Places the selections after a change to the text, and bumps [externalEditVersion] when the
     * change did not come from typing ([external]).
     */
    private fun placeSelections(selections: SelectionSet, external: Boolean = true): Boolean {
        val changed = selections != selectionSet
        if (changed) rememberSelections(selectionSet)
        selectionSet = selections
        leaveSnippetIfOutside()
        inlineCompletions.afterEdit(external)
        if (external) externalEditVersion++
        return changed
    }
}

/**
 * Creates and [remember]s a [CodeEditorState]; a different [tokenizer] creates a new one from
 * [initialText]. To switch the language of an open document and keep its text and undo history,
 * assign [CodeEditorState.tokenizer] instead.
 */
@Composable
public fun rememberCodeEditorState(
    initialText: String = "",
    tokenizer: IncrementalTokenizer = PlainTextTokenizer,
    tokenizeDebounceMs: Long = 150L,
): CodeEditorState = remember(tokenizer) {
    CodeEditorState(initialText, tokenizer, tokenizeDebounceMs)
}

/** Lines highlighted first when the layout has not reported what is on screen yet. */
private const val INITIAL_VISIBLE_LINES = 100

/** A partial tokenization pass slower than this is treated as a full scan on single-threaded hosts. */
private const val SLOW_PARTIAL_PASS_MS = 50L

/** Slow partial passes in a row after which a tokenizer's partial passes are taken for full scans. */
private const val SLOW_PARTIAL_PASSES = 3

/** How many earlier selections cursor undo (Ctrl+U) can go back through. */
private const val CURSOR_HISTORY = 64
