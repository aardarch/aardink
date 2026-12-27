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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.aardarch.aardink.core.edit.UndoHistory
import com.aardarch.aardink.core.text.DocumentChange
import com.aardarch.aardink.core.text.DocumentChangeListener
import com.aardarch.aardink.platform.EditorDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * What belongs to a document rather than to a view of it: the storage behind the members of
 * [CodeEditorState] that every view of one document shares. [CodeEditorState] works on it; it only
 * keeps it, and moves with each edit what stands at a place in the text.
 */
internal class SharedDocument(
    initialText: String,
    var tokenizer: IncrementalTokenizer,
    val tokenizeDebounceMs: Long,
    val scope: CoroutineScope,
    val uri: String?,
) {
    val document = CodeDocument(initialText)
    val tokenStore = TokenStore(document)
    val brackets = BracketIndex(document, tokenStore).also { index ->
        tokenStore.onRetokenized = { lines -> if (lines == null) index.invalidateAll() else index.invalidate(lines.first, lines.last) }
    }
    val history = UndoHistory()

    var semanticStore: TokenStore? = null
    var semanticVersion by mutableIntStateOf(0)

    var textVersion by mutableIntStateOf(0)
    var tokenVersion by mutableIntStateOf(0)
    var canUndo by mutableStateOf(false)
    var canRedo by mutableStateOf(false)
    var alternativeVersionId by mutableLongStateOf(0L)
    var lastChangeKind by mutableStateOf(EditChangeKind.Flush)
    var revalidations by mutableIntStateOf(0)
    var languageRefreshes by mutableIntStateOf(0)

    var computeDispatcher: CoroutineDispatcher = EditorDispatchers.compute
    var computeOnMainThread: Boolean = EditorDispatchers.computeIsMainThread
    var tokenizationJob: Job? = null
    var lastTokenizerResult: List<Token>? = null
    var tokenizerIsIncremental: Boolean? = null
    var slowPartialPasses = 0
    var visibleLines: IntRange? = null

    // ── Views ─────────────────────────────────────────────────────────────────

    /** The states over this document; one, unless a split view opened more. */
    var views: List<CodeEditorState> = emptyList()

    /** The view that made the last edit: another's next one starts an undo step of its own. */
    private var lastEditor: CodeEditorState? = null

    /** The changes since the views were last told, while there is more than one view. */
    private val unseen = ArrayList<DocumentChange>()

    /** [editor] made the changes since the last call: every other view follows them. */
    fun moveOthers(editor: CodeEditorState) {
        if (unseen.isEmpty()) return
        val changes = unseen.toList()
        unseen.clear()
        for (view in views) if (view !== editor) view.followOtherView(changes)
    }

    /** Before [editor] records an edit: keeps two views' typing in steps of their own. */
    fun editedBy(editor: CodeEditorState) {
        if (lastEditor !== editor) {
            if (lastEditor != null) history.pushStop()
            lastEditor = editor
        }
    }

    // ── What follows the text ─────────────────────────────────────────────────

    var contentListeners: List<(List<ContentChange>) -> Unit> = emptyList()

    /** What the document reported since the last time the listeners were told, while any listen. */
    val pendingContentChanges = ArrayList<ContentChange>()

    private val contentRecorder = DocumentChangeListener { change ->
        if (contentListeners.isEmpty()) return@DocumentChangeListener
        val inserted = if (change.isReset) {
            document.text
        } else {
            document.subSequence(
                change.offset,
                change.offset + change.insertedLength,
            ).toString()
        }
        pendingContentChanges += ContentChange(
            offset = change.offset,
            deletedLength = change.deletedLength,
            insertedText = inserted,
            startLine = change.startLine,
            startColumn = change.startColumn,
            oldEndLine = change.startLine + change.removedLines,
            oldEndColumn = change.oldTailColumn,
            version = change.version,
            kind = EditChangeKind.Edit,
            isReset = change.isReset,
        )
    }

    /** The problems shown on the text: a language service's, or a host's list. */
    val diagnosticsTracker = DiagnosticsTracker()

    /** The layouts to tell of each list that a language service gives. */
    var diagnosticsListeners: List<(List<Diagnostic>) -> Unit> = emptyList()

    /** Which view asks a language service about the whole text. */
    val asks = SharedAsks()

    /** By view, the lines on its screen with a code lens still to be worked out, while there is more than one view. */
    var lensesWaiting by mutableStateOf<Map<CodeEditorState, List<Int>>>(emptyMap())

    val symbolTracker = SymbolTracker()
    val decorationOwners = LinkedHashMap<String, DecorationTracker>()
    var decorationOwnersVersion by mutableIntStateOf(0)

    /**
     * Moves every owner's decorations with an edit. One listener, added before any view can be, so
     * that what a view asks of [CodeEditorState.forEachInlineDecoration] while it splices its rows is already moved.
     */
    private val decorationMover = DocumentChangeListener { change ->
        for (tracker in decorationOwners.values) tracker.onDocumentChange(change)
    }

    var inlineListeners: List<() -> Unit> = emptyList()
    val lensTracker = OffsetTracker<CodeLens>({ it.offset }, { lens, offset -> lens.copy(offset = offset) })
    val colorTracker =
        TrackedRanges<ColorInfo>({ it.range }, { info, range -> info.copy(range = range) }, keepsOneCharacter = false)

    /** [CodeEditorState.diffRows], changed in place: a patch or an edit within a line touches only its own lines. */
    var rowTable = HashMap<Int, List<com.aardarch.aardink.ui.view.Injection>>()
    var diffListeners: List<(lines: List<Int>) -> Unit> = emptyList()

    private val diffRowMover = DocumentChangeListener { change ->
        if (rowTable.isEmpty()) return@DocumentChangeListener
        if (change.isReset) {
            rowTable = HashMap()
            return@DocumentChangeListener
        }
        if (change.lineDelta == 0 && change.removedLines == 0) {
            // Typing within a line: only that line's rows can change, and no other line moves.
            val rows = rowTable[change.startLine] ?: return@DocumentChangeListener
            val kept = rows.filter { it.isRowAbove }
            when {
                kept.size == rows.size -> Unit
                kept.isEmpty() -> rowTable.remove(change.startLine)
                else -> rowTable[change.startLine] = kept
            }
            return@DocumentChangeListener
        }
        val replacedEnd = change.startLine + change.removedLines
        val moved = HashMap<Int, List<com.aardarch.aardink.ui.view.Injection>>(rowTable.size)
        for ((line, rows) in rowTable) {
            when {
                line < change.startLine -> moved[line] = rows

                line > replacedEnd -> moved[line + change.lineDelta] = rows

                // Rows above the first changed line stay with it; any others there went with the text.
                line == change.startLine -> rows.filter { it.isRowAbove }.takeIf { it.isNotEmpty() }?.let { moved[line] = it }
            }
        }
        rowTable = moved
    }

    init {
        document.addChangeListener(contentRecorder)
        document.addChangeListener(diagnosticsTracker)
        document.addChangeListener(symbolTracker)
        document.addChangeListener(decorationMover)
        document.addChangeListener(diffRowMover)
        document.addChangeListener(lensTracker)
        document.addChangeListener(colorTracker)
        document.addChangeListener { if (views.size > 1) unseen += it }
    }
}

/**
 * What is asked of a language service about the whole text, and answered for every view of it: one view
 * asks at a time, and when it goes the next one takes over. On the main thread only, as the views are.
 */
internal class SharedAsks {
    private val turns = HashMap<String, Mutex>()
    private val asking = HashMap<String, Int>()
    private val sources = HashMap<String, LanguageService>()

    /** Whether a view asks about [kind], or waits to. */
    fun isAsked(kind: String): Boolean = (asking[kind] ?: 0) > 0

    /**
     * Runs [ask], which goes on until it is cancelled, once no other view asks about [kind]. [onNewSource]
     * is called first when the answers there are come from another service. With no [service] (none, or the
     * view has the feature off) nothing is asked, and [clear] is called unless another view still asks.
     */
    suspend fun ask(
        kind: String,
        service: LanguageService?,
        clear: () -> Unit = {},
        onNewSource: () -> Unit = {},
        ask: suspend (LanguageService) -> Unit,
    ) {
        if (service == null) {
            if (!isAsked(kind)) {
                sources.remove(kind)
                clear()
            }
            return
        }
        asking[kind] = (asking[kind] ?: 0) + 1
        try {
            turns.getOrPut(kind) { Mutex() }.withLock {
                if (sources.put(kind, service) !== service) onNewSource()
                ask(service)
            }
        } finally {
            asking[kind] = (asking[kind] ?: 1) - 1
        }
    }

    companion object {
        const val DIAGNOSTICS = "diagnostics"
        const val SYMBOLS = "symbols"
        const val SEMANTIC_TOKENS = "semanticTokens"
        const val CODE_LENSES = "codeLenses"
        const val COLORS = "colors"
    }
}
