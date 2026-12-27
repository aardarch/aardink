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
package com.aardarch.aardink.ui.view

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.text.TextRange
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.LanguageService
import com.aardarch.aardink.core.SelectionChangeReason
import com.aardarch.aardink.core.edit.EditingCommands
import com.aardarch.aardink.core.edit.SelectionSet
import com.aardarch.aardink.core.edit.TextNavigator
import com.aardarch.aardink.platform.PlatformInfo
import com.aardarch.aardink.platform.TypedTextDecoder
import com.aardarch.aardink.platform.editorClipboardFromKeys
import com.aardarch.aardink.platform.editorImeWindowed
import com.aardarch.aardink.platform.readPlainText
import com.aardarch.aardink.platform.writePlainText
import com.aardarch.aardink.ui.EditorKeyBinding
import com.aardarch.aardink.ui.EditorKeyBindings
import com.aardarch.aardink.ui.EditorMenuItem
import com.aardarch.aardink.ui.EditorStrings
import com.aardarch.aardink.ui.KeyBindingMatch
import com.aardarch.aardink.ui.KeyChord
import com.aardarch.aardink.ui.PasteEvent
import com.aardarch.aardink.ui.input.EditorImeAdapter
import com.aardarch.aardink.ui.input.EditorImeGeometry
import com.aardarch.aardink.ui.resolveKeyBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.sign

/** What the host layout does for commands that are not about the text: panels, dialogs, popups. */
internal class EditorHostActions(
    val onFind: () -> Unit = {},
    val onReplace: () -> Unit = {},
    val onGoToLine: () -> Unit = {},
    /** Escape with one caret: returns whether it closed something (a popup, the find panel). */
    val onEscape: () -> Boolean = { false },
    /** Closes the completion list; returns whether one was up. Ghost text waits for it, wherever it is. */
    val onCloseList: () -> Boolean = { false },
    /** Ctrl+Space. */
    val onTriggerSuggest: () -> Unit = {},
    /** After every input edit, with the character typed when it was one (completion follows it). */
    val onInput: (CodeEditorState.TypedInput?) -> Unit = {},
    /** F12 / Shift+F12 / Shift+Alt+F; each returns whether it did anything. */
    val onGoToDefinition: () -> Boolean = { false },
    val onFindReferences: () -> Boolean = { false },
    val onFormat: () -> Boolean = { false },
    /** Sees every key first, for a popup that takes keys while it is up; returns whether it took it. */
    val onPopupKey: (KeyEvent) -> Boolean = { false },
    /** Show the documentation of the symbol at an offset (the touch menu's "Info"). Null: no such item. */
    val onShowInfo: ((Int) -> Unit)? = null,
    /** F8 (forward) / Shift+F8: to the next or previous problem; returns whether there was one. */
    val onGoToProblem: (forward: Boolean) -> Boolean = { false },
    /** Ctrl+.: the quick fixes at the caret. */
    val onQuickFix: () -> Boolean = { false },
    /** F2: rename the symbol at the caret. */
    val onRename: () -> Boolean = { false },
    /** Alt+Enter while the find panel shows matches: a selection at every one. */
    val onSelectAllMatches: () -> Boolean = { false },
    /** A single tap (touch) placed the caret at an offset in the text. */
    val onTapText: (Int) -> Unit = {},
    /** Ctrl/Cmd+click at an offset: opens the link there; returns whether there was one. */
    val onOpenLink: (Int) -> Boolean = { false },
)

/**
 * Everything the editor's own renderer does with input: keys, typed text, input-method edits
 * (through [ime]), the pointer (through [pointer]), the clipboard, and the caret's place on
 * screen for the input method ([EditorImeGeometry]).
 */
@Stable
internal class EditorController(val state: CodeEditorState, val view: EditorView) : EditorImeGeometry {

    val ime = EditorImeAdapter(state, editorImeWindowed)

    /** Column selections, from the keys and the mouse alike, so one carries on from the other. */
    val columns = ColumnSelector(view)

    val pointer = EditorPointerHandler(view, columns)

    private val decoder = TypedTextDecoder()

    var readOnly by mutableStateOf(false)

    /** The strings the text node says, from the layout's [com.aardarch.aardink.ui.LocalEditorStrings]. */
    var strings by mutableStateOf(EditorStrings.Default)

    /** Tab and Shift+Tab move focus instead of indenting: [com.aardarch.aardink.ui.EditorOptions.tabFocusMode], or Ctrl+M. */
    var tabFocusMode by mutableStateOf(false)

    /** The screen-reader mode is on: the text node says what the gutter shows on the caret's line. */
    var screenReaderMode by mutableStateOf(false)

    /** What the gutter shows on a line, as words, for the text node in the screen-reader mode. */
    var lineStatus: (line: Int) -> List<String> by mutableStateOf({ emptyList() })

    var focused by mutableStateOf(false)
        internal set

    /** The last press was a touch: selection handles and the text toolbar show. */
    var touchMode by mutableStateOf(false)

    /** Where the right-click menu is open, in viewport coordinates; null when closed. */
    var contextMenuAt by mutableStateOf<Offset?>(null)

    /** The selection handle being dragged, if any. */
    var draggingHandle by mutableStateOf<SelectionHandle?>(null)

    /** Where the magnifier looks, in viewport coordinates, while a handle is dragged. */
    var magnifierCenter by mutableStateOf<Offset?>(null)

    /** The caret's handle was tapped: the touch menu shows over the caret, for pasting. */
    var showToolbarAtCaret by mutableStateOf(false)

    /** Where a mouse rests over the text, in viewport coordinates; null when it is elsewhere or pressed. */
    var hoverAt by mutableStateOf<Offset?>(null)

    /** Ctrl (Cmd on macOS) is held: the symbol under the mouse shows as a link, and a click follows it. */
    var linkModifier by mutableStateOf(false)

    /** The symbol under the mouse that has a definition to go to, while [linkModifier] is held; set by the host. */
    var link by mutableStateOf<TextRange?>(null)

    /** The text area's layout coordinates, from the input node. */
    var coordinates: LayoutCoordinates? = null

    var actions = EditorHostActions()

    /** The host's items in the touch menu and the right-click menu, after the editor's own. */
    var touchMenuItems: List<EditorMenuItem> = emptyList()
    var contextMenuItems: List<EditorMenuItem> = emptyList()

    /** Runs a host's menu item: its command through the state, else its click. */
    fun runMenuItem(item: EditorMenuItem) {
        val command = item.command
        if (command != null) state.execute(command) else item.onClick()
    }

    /** Runs what was picked in the command palette, which shows the caret as the command's key would. */
    fun runPaletteItem(item: EditorMenuItem) {
        val command = item.command
        if (command != null) run(command) else item.onClick()
    }

    /** Whether a host's menu item can be chosen now. */
    fun canRun(item: EditorMenuItem): Boolean = item.enabled && (item.command?.let(state::canExecute) ?: true)

    var languageService: () -> LanguageService? = { null }

    var clipboard: Clipboard? = null

    /** For clipboard work and anything else that suspends. */
    var scope: CoroutineScope? = null

    /** Moves focus to the text area. */
    var requestFocus: () -> Unit = {}

    /** Whether a stylus stroke can be handwriting now; see `rememberStylusHandwriting`. */
    var stylusHandwriting: () -> Boolean = { false }

    // What the last copy or cut put on the clipboard: pasting the same text back as whole lines
    // puts them above the caret's line, as in VS Code.
    private var lastCopy: EditingCommands.Copied? = null

    // The x the caret keeps while moving up and down through shorter lines.
    private var preferredX: Float? = null

    init {
        ime.service = { languageService() }
        ime.onInput = { typed ->
            actions.onInput(typed)
            revealCaret()
        }
        pointer.onPress = { touch, typing ->
            touchMode = touch
            hoverAt = null
            contextMenuAt = null
            showToolbarAtCaret = false
            preferredX = null
            if (typing) requestFocus()
            if (touch && typing && !readOnly) ime.keyboardRequests++
        }
        pointer.handwriting = { !readOnly && stylusHandwriting() }
        pointer.onHandwriting = { active ->
            if (active) {
                touchMode = true
                hoverAt = null
                contextMenuAt = null
                showToolbarAtCaret = false
                preferredX = null
                requestFocus()
            }
            ime.handwritingRequested = active
        }
        pointer.onContextMenu = { position -> contextMenuAt = position }
        pointer.onLinkClick = { actions.onOpenLink(state.selection.end) || actions.onGoToDefinition() }
        pointer.onTap = { offset -> actions.onTapText(offset) }
    }

    /** A selection handle dragged to [position] (viewport coordinates): that end of the selection follows it. */
    fun dragHandle(handle: SelectionHandle, position: Offset) {
        val hit = view.offsetAt(position).offset
        val selection = state.selection
        val next = when (handle) {
            SelectionHandle.Start -> TextRange(selection.max, hit)
            SelectionHandle.End -> TextRange(selection.min, hit)
            SelectionHandle.Insertion -> TextRange(hit)
        }
        state.replaceSelections(SelectionSet.single(next))
        showToolbarAtCaret = false
        if (position.y < 0f || position.y > view.scroll.viewportHeight) view.requestReveal(hit)
    }

    // ── Keys ─────────────────────────────────────────────────────────────────

    fun onKeyEvent(event: KeyEvent): Boolean = state.withSelectionReason(SelectionChangeReason.Keyboard) { handleKey(event) }

    /** The first key of a chord (Ctrl+K), while the editor waits for its second. */
    internal var chordPending: KeyChord? = null
        private set

    /** The host's bindings ([com.aardarch.aardink.ui.EditorOptions.keyBindings]), before the editor's own. */
    var keyBindings: List<EditorKeyBinding> = emptyList()

    private fun handleKey(event: KeyEvent): Boolean {
        val isMac = PlatformInfo.isMacOs
        linkModifier = if (isMac) event.isMetaPressed else event.isCtrlPressed
        if (hostTakes(event)) return true
        showToolbarAtCaret = false
        val pending = chordPending
        if (pending != null) {
            // Modifier keys on their own neither complete nor cancel the chord.
            if (event.key in MODIFIER_KEYS) return false
            if (event.type != KeyEventType.KeyDown) return true
            chordPending = null
            // A pair that means nothing is swallowed, as VS Code does, and so is Escape.
            val match = resolveKeyBinding(keyBindings + EditorKeyBindings.defaults(isMac), event, isMac, pending)
            if (match is KeyBindingMatch.Run) run(match.command)
            return true
        }
        // Tab focus mode: Tab and Shift+Tab are left to the platform, which moves focus, as it does
        // from a one-line text field. Before a popup's keys: a list must not keep the keyboard in.
        if (tabFocusMode && event.key == Key.Tab && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) return false
        if (actions.onPopupKey(event)) return true
        when (val match = resolveKeyBinding(keyBindings + EditorKeyBindings.defaults(isMac), event, isMac, pending = null)) {
            // A command that cannot run now (zoom in an editor that does not zoom, undo with nothing
            // to undo) leaves its key to whatever else takes it, a browser's zoom say.
            is KeyBindingMatch.Run -> if (state.canExecute(match.command)) {
                run(match.command)
                touchMode = false
                return true
            } else if (readOnly && match.command.isRefusedReadOnly) {
                // Still the editor's key: Ctrl+Backspace must not take a browser elsewhere.
                onRefused()
                return true
            }

            is KeyBindingMatch.ChordStarted -> {
                chordPending = match.first
                return true
            }

            // Unbound by the host: no binding of the editor's own, so the key types if it types.
            // Escape too, which types nothing: the host gets every one, as before 0.9.
            KeyBindingMatch.Unbound -> return typeKey(event)

            null -> {}
        }
        val binding = KeyTable.resolve(event, isMac)
        if (binding != null && execute(binding)) {
            touchMode = false
            return true
        }
        return typeKey(event)
    }

    /** The host's look at a key before the editor's: true takes it. */
    var onHostKey: ((KeyEvent) -> Boolean)? = null

    private var hostTookKey = false

    private fun hostTakes(event: KeyEvent): Boolean {
        val listener = onHostKey ?: return false
        // The desktop sends what a key types as an event of its own, behind the key's: it goes with the key.
        if (event.type != KeyEventType.KeyDown && event.type != KeyEventType.KeyUp) return hostTookKey
        val taken = listener(event)
        if (event.type == KeyEventType.KeyDown) hostTookKey = taken
        return taken
    }

    /** How many menus and dialogs hold the keyboard now: see [HoldsKeys]. */
    var keyHolders = 0

    /** What the pointer does over the editor, for the host. */
    val pointerEvents = EditorPointerEvents()

    /** The text [event] types, typed; false when it types nothing. */
    private fun typeKey(event: KeyEvent): Boolean {
        val typed = decoder.typedText(event) ?: return false
        if (readOnly) {
            // The key goes on to the host, which may have a use for it.
            if (typed.isNotEmpty()) onRefused()
            return false
        }
        if (typed.isNotEmpty()) type(typed)
        return true
    }

    /**
     * Runs a bound [command] as its key: through the state, then shows the caret when it moved or
     * the text changed, except for commands that scroll the view themselves.
     */
    private fun run(command: EditorCommand) {
        if (command == EditorCommand.DismissInlineCompletion) {
            dismissGhost()
            return
        }
        // Scrolling moves no caret, so the x it keeps going up and down is still its own.
        if (command !is EditorCommand.ScrollLines) preferredX = null
        val ran = state.execute(command)
        if (ran && !command.keepsView) revealCaret()
    }

    /**
     * The key that dismisses ghost text, Escape unless a host moved it. It is Escape's step on the way
     * to what else is open, so it does what Escape does up to there and shows nothing: the caret can
     * be far from the view. A list that is not at the caret, a phone's strip, takes no keys of its own
     * and leaves ghost text showing beside it, and it closes first.
     */
    private fun dismissGhost() {
        if (!state.canExecute(EditorCommand.DismissInlineCompletion)) return
        contextMenuAt = null
        preferredX = null
        if (!actions.onCloseList()) state.execute(EditorCommand.DismissInlineCompletion)
    }

    /** Types [text] at every selection, as a keyboard does. */
    fun type(text: String) {
        if (readOnly) return
        val primary = state.selection
        val typed = state.applyInput(primary.min, primary.max, text, service = languageService())
        preferredX = null
        actions.onInput(typed)
        revealCaret()
    }

    /** Runs [binding]; false when it does not apply (so the key goes on to others). */
    fun execute(binding: KeyBinding): Boolean {
        val document = state.document
        val select = binding.select
        val vertical = binding.command == KeyCommand.LineUp || binding.command == KeyCommand.LineDown ||
            binding.command == KeyCommand.PageUp || binding.command == KeyCommand.PageDown
        if (!vertical) preferredX = null
        val handled = when (binding.command) {
            KeyCommand.CharLeft -> move(select) { if (!select && !it.collapsed) it.min else TextNavigator.charLeft(document, it.end) }

            KeyCommand.CharRight -> move(select) { if (!select && !it.collapsed) it.max else TextNavigator.charRight(document, it.end) }

            KeyCommand.WordLeft -> move(select) { TextNavigator.wordLeft(document, it.end) }

            KeyCommand.WordRight -> move(select) { TextNavigator.wordRight(document, it.end) }

            KeyCommand.LineStart -> move(select) { TextNavigator.smartHome(document, it.end) }

            KeyCommand.LineEnd -> move(select) { TextNavigator.lineEnd(document, it.end) }

            KeyCommand.DocumentStart -> single(select, 0)

            KeyCommand.DocumentEnd -> single(select, document.length)

            KeyCommand.LineUp -> vertical(select, -1)

            KeyCommand.LineDown -> vertical(select, 1)

            KeyCommand.PageUp -> page(select, -1)

            KeyCommand.PageDown -> page(select, 1)

            KeyCommand.DeleteLeft -> edit { state.deleteLeft() }

            KeyCommand.DeleteRight -> edit { state.deleteRight() }

            KeyCommand.DeleteToLineStart -> edit {
                state.moveSelections(extend = true) { document.lineStart(document.offsetToLineCol(it.end).first) }
                state.deleteLeft()
            }

            KeyCommand.Enter -> accepts() && true.also { type("\n") }

            // In a snippet, Tab and Shift+Tab step through its tab stops instead, as in Monaco.
            KeyCommand.Indent -> edit { if (!state.moveInSnippet(forward = true)) state.indentSelection() }

            KeyCommand.Outdent -> edit { if (!state.moveInSnippet(forward = false)) state.outdentSelection() }

            KeyCommand.Copy -> editorClipboardFromKeys && true.also { copyToClipboard() }

            KeyCommand.Cut -> editorClipboardFromKeys && true.also { cutToClipboard() }

            KeyCommand.Paste -> editorClipboardFromKeys && accepts() && true.also { pasteFromClipboard() }

            KeyCommand.ColumnSelectLeft -> columnSelect(rows = 0, columns = -1)

            KeyCommand.ColumnSelectRight -> columnSelect(rows = 0, columns = 1)

            KeyCommand.ColumnSelectUp -> columnSelect(rows = -1, columns = 0)

            KeyCommand.ColumnSelectDown -> columnSelect(rows = 1, columns = 0)

            KeyCommand.ColumnSelectPageUp -> columnSelect(rows = view.pageRows(state.selection.end, -1), columns = 0)

            KeyCommand.ColumnSelectPageDown -> columnSelect(rows = view.pageRows(state.selection.end, 1), columns = 0)

            KeyCommand.Escape -> escape()

            KeyCommand.FormatDocument -> !readOnly && actions.onFormat()

            KeyCommand.SelectAllMatches -> actions.onSelectAllMatches()
        }
        return handled
    }

    /** Told when typing, deleting or pasting is refused, as the editor is read-only. */
    var onRefused: () -> Unit = {}

    /** Whether an edit may be made; [onRefused] hears of it if not. */
    private fun accepts(): Boolean {
        if (readOnly) onRefused()
        return !readOnly
    }

    /** An editing command: nothing when read-only, but the key is still the editor's. */
    private inline fun edit(block: () -> Unit): Boolean {
        if (!accepts()) return true
        block()
        revealCaret()
        return true
    }

    private inline fun move(select: Boolean, crossinline target: (TextRange) -> Int): Boolean {
        state.moveSelections(select) { target(it) }
        revealCaret()
        return true
    }

    /** Document start or end: one caret, as in VS Code. */
    private fun single(select: Boolean, offset: Int): Boolean {
        val primary = state.selection
        state.replaceSelections(SelectionSet.single(if (select) TextRange(primary.start, offset) else TextRange(offset)))
        revealCaret()
        return true
    }

    /**
     * Ends ghost text ahead of going by rows. Going anywhere ends it, and its rows are not rows to go
     * to: text it pushes down is on the caret's own line, and Down would stop there.
     */
    private fun dropGhostRows() {
        state.inlineCompletions.shown?.let { ghost ->
            state.inlineCompletions.clear()
            view.measureRows(ghost.line)
        }
    }

    private fun vertical(select: Boolean, rows: Int): Boolean {
        dropGhostRows()
        val primary = state.selection
        val x = preferredX ?: view.caretX(primary.end)
        state.moveSelections(select) { range -> view.verticalMove(range.end, rows, if (range == primary) x else null) }
        preferredX = x
        revealCaret()
        return true
    }

    private fun page(select: Boolean, direction: Int): Boolean {
        val rows = view.pageRows(state.selection.end, direction)
        val lineHeight = view.style?.metrics?.lineHeight ?: 0f
        view.scroll.scrollToY(view.scroll.scrollY + (view.visibleRows - 1).coerceAtLeast(1) * direction * lineHeight)
        return vertical(select, rows)
    }

    /** A caret on the row above (or below) each caret, keeping their x. */
    fun addCursor(direction: Int): Boolean {
        dropGhostRows()
        val current = state.currentSelections()
        val added = current.ranges.map { TextRange(view.verticalMove(it.end, direction, view.caretX(it.end))) }
        state.replaceSelections(SelectionSet.of(current.ranges + added))
        view.requestReveal(added.first().end)
        return true
    }

    /**
     * Grows or shrinks the column selection by [rows] rows and [columns] characters at its active
     * corner; the first press starts one from the primary selection.
     */
    private fun columnSelect(rows: Int, columns: Int): Boolean {
        dropGhostRows()
        val charWidth = view.style?.metrics?.charWidth ?: return true
        if (view.totalRows == 0) return true
        val box = this.columns.current()
        this.columns.select(
            box.copy(
                activeRow = view.textRowFrom((box.activeRow + rows).coerceIn(0, view.totalRows - 1), rows.sign),
                activeX = (box.activeX + columns * charWidth).coerceAtLeast(0f),
            ),
        )
        revealCaret()
        return true
    }

    private fun escape(): Boolean {
        contextMenuAt = null
        if (state.snippet != null) {
            state.endSnippet()
            return true
        }
        if (!state.currentSelections().isSingle) {
            state.replaceSelections(state.currentSelections().collapsedToPrimary())
            return true
        }
        return actions.onEscape()
    }

    fun revealCaret() {
        view.requestReveal(state.selection.end)
    }

    // ── Clipboard ────────────────────────────────────────────────────────────

    /** Copies the selections (or the carets' lines); returns the text. */
    fun copyText(): String {
        val copied = state.copySelections()
        lastCopy = copied
        return copied.text
    }

    /** Cuts the selections (or the carets' lines); returns the text, or just copies when read-only. */
    fun cutText(): String? {
        if (readOnly) return copyText()
        val copied = state.cutSelections() ?: return null
        lastCopy = copied
        revealCaret()
        return copied.text
    }

    /** Pastes [text]: whole lines above the caret's line when it is what the last copy of carets took. */
    fun pasteText(text: String) {
        if (!accepts()) return
        val last = lastCopy
        val ranges = state.pasteRanges(text, wholeLines = last != null && last.wholeLines && last.text == text)
        revealCaret()
        if (ranges.isNotEmpty()) onPaste?.invoke(PasteEvent(text, ranges))
    }

    /** The host, told of each paste after it. */
    var onPaste: ((PasteEvent) -> Unit)? = null

    fun copyToClipboard() {
        val text = copyText()
        launchWithClipboard { writePlainText(text) }
    }

    fun cutToClipboard() {
        val text = cutText() ?: return
        launchWithClipboard { writePlainText(text) }
    }

    fun pasteFromClipboard() {
        launchWithClipboard { readPlainText()?.let { pasteText(it) } }
    }

    private fun launchWithClipboard(block: suspend Clipboard.() -> Unit) {
        val clipboard = clipboard ?: return
        scope?.launch { clipboard.block() }
    }

    // ── Geometry for the input method ────────────────────────────────────────

    private fun attached(): LayoutCoordinates? = coordinates?.takeIf { it.isAttached }

    override fun caretRectInRoot(): Rect? {
        val coordinates = attached() ?: return null
        // Snapshot reads: the web re-places its hidden text area when these change.
        view.scroll.scrollY
        view.scroll.scrollX
        val caret = view.caretRect(state.selection.end)
        return caret.translate(coordinates.localToRoot(Offset.Zero))
    }

    override fun boundsInRoot(): Rect? = attached()?.boundsInRoot()

    override fun textOriginInRoot(): Offset? {
        val coordinates = attached() ?: return null
        val metrics = view.style?.metrics ?: return null
        return coordinates.localToRoot(Offset(metrics.paddingStart - view.scroll.scrollX, metrics.paddingTop - view.scroll.scrollY))
    }

    override fun characterBoundsInRoot(offset: Int): Rect? {
        val coordinates = attached() ?: return null
        val frame = view.frame
        val line = frame.lineContaining(offset) ?: return null
        val column = offset - line.start
        if (column >= line.shownLength) return null
        val layout = line.layout
        val box = layout.charBox(column)
        val shift = layout.rowShift(layout.charRow(column), frame.metrics.lineHeight)
        return box.translate(Offset(frame.textLeft, line.top - frame.scrollY + shift) + coordinates.localToRoot(Offset.Zero))
    }
}

/** Whether the view stays where it is when this runs as a key, or goes where the command takes it. */
private val EditorCommand.keepsView: Boolean
    get() = when (this) {
        is EditorCommand.ScrollLines, is EditorCommand.Reveal, is EditorCommand.AddCursor -> true
        EditorCommand.SelectAll, EditorCommand.FindNext, EditorCommand.FindPrevious, EditorCommand.ShowCommandPalette -> true
        else -> false
    }

/** The editing commands whose keys a read-only editor keeps, as it keeps Backspace, rather than leave to the host. */
private val EditorCommand.isRefusedReadOnly: Boolean
    get() = this is EditorCommand.MoveLines || this is EditorCommand.CopyLines || this is EditorCommand.DeleteWord ||
        this == EditorCommand.DeleteLines

/** Keys that are only modifiers, which do not complete a chord. */
private val MODIFIER_KEYS = setOf(
    Key.CtrlLeft,
    Key.CtrlRight,
    Key.ShiftLeft,
    Key.ShiftRight,
    Key.AltLeft,
    Key.AltRight,
    Key.MetaLeft,
    Key.MetaRight,
)
