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

/**
 * Something the editor can be asked to do, as a key, a menu or a toolbar button would:
 * [CodeEditorState.execute] runs it, [CodeEditorState.canExecute] says whether it would.
 *
 * Text commands ([Undo], [Redo], [ToggleComment], [MoveLines], [SelectAllOccurrences],
 * [InsertSnippet]) work on the state alone. The others need what a [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout]
 * showing the state has (the language service, the view, the find panel, the folds), and do
 * nothing while none shows it.
 *
 * Open: a minor version may add a member, so write an `else` in a `when` over it.
 */
public sealed class EditorCommand {
    /** Ctrl/Cmd+Z. */
    public data object Undo : EditorCommand()

    /** Ctrl/Cmd+Y, Ctrl/Cmd+Shift+Z. */
    public data object Redo : EditorCommand()

    /** Ctrl/Cmd+/: line comments, or a block comment, per the tokenizer's comment syntax. */
    public data object ToggleComment : EditorCommand()

    /** Ctrl/Cmd+Shift+L: a selection at every occurrence of the selection, or of the word at the caret. */
    public data object SelectAllOccurrences : EditorCommand()

    /**
     * [snippet], in VS Code's snippet syntax (`$1`, `${1:placeholder}`, `${1|a,b|}`, `$0`), in place
     * of the primary selection, indented as the line it lands on; Tab steps through its stops. For a
     * phone's toolbar button that inserts an element with its required attributes, say.
     */
    public data class InsertSnippet(val snippet: String) : EditorCommand()

    /** Shift+Alt+F with no selection: the whole document, through the language service's formatter. */
    public data object Format : EditorCommand()

    /** Shift+Alt+F with a selection: the selection, through the language service's `formatRange`. */
    public data object FormatSelection : EditorCommand()

    /** Ctrl+Space: the completion list at the caret. */
    public data object TriggerSuggest : EditorCommand()

    /** The diagnostics and documentation at the caret, as a resting mouse shows them. */
    public data object ShowHover : EditorCommand()

    /** Ctrl+.: the quick fixes for the diagnostic at the caret, or for the selection. */
    public data object ShowCodeActions : EditorCommand()

    /** F2: rename the symbol at the caret. */
    public data object Rename : EditorCommand()

    /** F12: to the definition of the symbol at the caret. */
    public data object GoToDefinition : EditorCommand()

    /** Shift+F12: the references to the symbol at the caret. */
    public data object FindReferences : EditorCommand()

    /** F8: select the next problem after the caret and show it. */
    public data object NextProblem : EditorCommand()

    /** Shift+F8: the previous problem. */
    public data object PreviousProblem : EditorCommand()

    /** Ctrl/Cmd+F: the find panel. */
    public data object ShowFind : EditorCommand()

    /** Ctrl+H: the find panel with its replace row. */
    public data object ShowReplace : EditorCommand()

    /**
     * Ctrl/Cmd+Shift+F: hands a search to the host's `onSearchWorkspace`, VS Code's Find in Files,
     * with the selection on one line, else the find panel's query, and the panel's options. Runs
     * only in an editor given `onSearchWorkspace`; elsewhere the key is left to the host.
     */
    public data object SearchWorkspace : EditorCommand()

    /**
     * F7: in a diff editor, moves the caret to the next change and shows it, after the last change
     * the first. Runs only in a diff editor; elsewhere the key is left to the host.
     */
    public data object NextChange : EditorCommand()

    /** Shift+F7: in a diff editor, the previous change, before the first the last. */
    public data object PreviousChange : EditorCommand()

    /**
     * In a diff editor, puts the original's lines of the change at the caret back in place of the
     * modified lines, as one undo step. Unbound by default.
     */
    public data object RevertChange : EditorCommand()

    /** Ctrl+G: asks the host for its go-to-line dialog. */
    public data object GoToLine : EditorCommand()

    /** Folds every foldable range. */
    public data object FoldAll : EditorCommand()

    /** Unfolds everything. */
    public data object UnfoldAll : EditorCommand()

    /** Ctrl+Shift+[ (Cmd+Option+[ on macOS): folds the innermost unfolded range at the caret. */
    public data object Fold : EditorCommand()

    /** Ctrl+Shift+] (Cmd+Option+] on macOS): unfolds the innermost folded range at the caret. */
    public data object Unfold : EditorCommand()

    /** Folds the ranges nested [level] deep, 1 being the outermost, as VS Code's "Fold Level". */
    public data class FoldLevel(val level: Int) : EditorCommand()

    /**
     * Shift+Alt+Right (Ctrl+Shift+Cmd+Right on macOS): grows the selection to the next larger
     * syntactic range, from the language service's selection ranges, else by word, string,
     * brackets and line.
     */
    public data object ExpandSelection : EditorCommand()

    /** Shift+Alt+Left (Ctrl+Shift+Cmd+Left on macOS): back to the selection before the last growth. */
    public data object ShrinkSelection : EditorCommand()

    /**
     * The colour picker for the colour at the caret, with
     * [EditorOptions.colorDecorators][com.aardarch.aardink.ui.EditorOptions.colorDecorators] on.
     */
    public data object ShowColorPicker : EditorCommand()

    /** Ctrl/Cmd+Shift+O: a list of the document's symbols to filter and jump to, as VS Code's "Go to Symbol". */
    public data object GoToSymbol : EditorCommand()

    /** Ctrl+J: joins the selected lines, or the caret's line with the next. */
    public data object JoinLines : EditorCommand()

    /** Sorts the selected lines, ascending, or [descending]. */
    public data class SortLines(val descending: Boolean = false) : EditorCommand()

    /** Upper-cases each selection, or the word at each caret. */
    public data object UpperCase : EditorCommand()

    /** Lower-cases each selection, or the word at each caret. */
    public data object LowerCase : EditorCommand()

    /** Ctrl+K Ctrl+X: removes trailing spaces and tabs from every line. */
    public data object TrimTrailingWhitespace : EditorCommand()

    /** Ctrl+Shift+Backslash: to the bracket matching the one at the caret. */
    public data object JumpToBracket : EditorCommand()

    /** Ctrl/Cmd+U: back to the carets and selections before the last change of them. */
    public data object CursorUndo : EditorCommand()

    /** Ctrl+K Ctrl+D: moves the last added selection to the next occurrence, as VS Code's. */
    public data object SkipOccurrence : EditorCommand()

    /** Ctrl/Cmd+F2: a selection at every occurrence of the word at the caret. */
    public data object ChangeAllOccurrences : EditorCommand()

    /** Shift+Alt+I: a caret at the end of every selected line. */
    public data object CursorsAtLineEnds : EditorCommand()

    /** Ctrl+Up / Ctrl+Down: scrolls [delta] lines, down when positive, without moving the caret. */
    public data class ScrollLines(val delta: Int) : EditorCommand()

    /** Ctrl+K Ctrl+C: comments the selected lines with the line comment. */
    public data object AddLineComment : EditorCommand()

    /** Ctrl+K Ctrl+U: uncomments the selected lines. */
    public data object RemoveLineComment : EditorCommand()

    /** Shift+Alt+A: wraps the selection in a block comment, or unwraps it. */
    public data object BlockComment : EditorCommand()

    /** Ctrl/Cmd+Enter: a new line below the caret's, the caret on it. */
    public data object InsertLineBelow : EditorCommand()

    /** Ctrl/Cmd+Shift+Enter: a new line above the caret's, the caret on it. */
    public data object InsertLineAbove : EditorCommand()

    /** Ctrl/Cmd+L: selects the caret's line, then the next with each repeat. */
    public data object SelectLine : EditorCommand()

    /** Ctrl/Cmd+=: a larger font, when the layout zooms (`pinchToZoom` or `onFontSizeChange`). */
    public data object ZoomIn : EditorCommand()

    /** Ctrl/Cmd+-: a smaller font. */
    public data object ZoomOut : EditorCommand()

    /** Ctrl/Cmd+0: the font size the editor started with. */
    public data object ZoomReset : EditorCommand()

    /** Scrolls the text so [top] (in dp) is at the top of the view, without moving the caret. */
    public data class ScrollTo(val top: Float) : EditorCommand()

    /** Scrolls [offset] into view, to the middle when [center], without moving the caret. */
    public data class Reveal(val offset: Int, val center: Boolean = false) : EditorCommand()

    /**
     * Tab while ghost text shows: puts it in the document, as one undo step, with the caret at the end
     * of what it added. A soft keyboard has no Tab, so a toolbar button runs this. It can run only
     * while ghost text shows, which is what leaves Tab to indent otherwise.
     */
    public data object AcceptInlineCompletion : EditorCommand()

    /**
     * Alt+] ([forward]) and Alt+[: the next or previous of the completions on offer, wrapping. With
     * none showing, asks the layout's [InlineCompletionProvider] now, without waiting for a pause.
     */
    public data class CycleInlineCompletion(val forward: Boolean = true) : EditorCommand()

    /**
     * Escape while ghost text shows: takes it away, and what was being asked for with it. It stays
     * gone until the next edit asks again. A soft keyboard has no Escape, so a toolbar button runs
     * this. It can run only while ghost text shows, which is what leaves Escape to the rest of what
     * it does otherwise.
     */
    public data object DismissInlineCompletion : EditorCommand()

    /**
     * Ctrl+M (Ctrl+Shift+M on macOS), as VS Code's: switches tab focus mode, in which Tab and
     * Shift+Tab move focus out of the editor instead of indenting (`EditorOptions.tabFocusMode` sets
     * where it starts). The change is announced. Runs in a `CodeEditorLayout`.
     */
    public data object ToggleTabFocusMode : EditorCommand()

    /**
     * Says, through the screen-reader mode's live region, where the caret is and what the gutter
     * shows on its line: the line and column, a fold, the problems there. Bound to nothing; runs in
     * a `CodeEditorLayout` whatever `EditorOptions.accessibilitySupport` is.
     */
    public data object AnnounceLineStatus : EditorCommand()

    /**
     * In a diff editor: opens the accessible diff viewer at the change at the caret, or the next one
     * after it, as Monaco's. It lists one change at a time as lines, each named added, removed or
     * unchanged with its line number: Up and Down move through them, F7 and Shift+F7 to the next and
     * previous change, Enter goes to the line, Escape closes it. Bound to nothing: F7 stays
     * [NextChange].
     */
    public data object ShowAccessibleDiffViewer : EditorCommand()

    /** Alt+Up / Alt+Down: moves the selected lines past the line above, or below with [down]. */
    public data class MoveLines(val down: Boolean) : EditorCommand()

    /** Shift+Alt+Up / Shift+Alt+Down: copies the selected lines, the selection staying on the upper copy, or the lower with [down]. */
    public data class CopyLines(val down: Boolean) : EditorCommand()

    /** Ctrl/Cmd+Shift+K: deletes the selected lines. */
    public data object DeleteLines : EditorCommand()

    /** Ctrl+Backspace, Ctrl+Delete (with Option on macOS): deletes to the word's start, or to its end with [forward]. */
    public data class DeleteWord(val forward: Boolean) : EditorCommand()

    /**
     * Ctrl+Alt+Up / Ctrl+Alt+Down (Cmd+Option on macOS): a caret on the row above each caret as well,
     * or [below]. Needs the rows of a `CodeEditorLayout`.
     */
    public data class AddCursor(val below: Boolean) : EditorCommand()

    /** Ctrl/Cmd+D: selects the word at the caret, then adds the next occurrence of the selection. */
    public data object AddNextOccurrence : EditorCommand()

    /** Ctrl/Cmd+A: the whole text. */
    public data object SelectAll : EditorCommand()

    /** Indents the selected lines, or inserts an indent at a caret, as Tab does outside a snippet. Bound to nothing: Tab is a fixed key. */
    public data object Indent : EditorCommand()

    /** Takes an indent off the selected lines, as Shift+Tab does. Bound to nothing. */
    public data object Outdent : EditorCommand()

    /** F3: to the find panel's next match; opens the panel when there is none to go to. */
    public data object FindNext : EditorCommand()

    /** Shift+F3: to the previous match. */
    public data object FindPrevious : EditorCommand()

    /**
     * F1, Ctrl/Cmd+Shift+P: a list of what the editor can do now, with its keys, to filter and run
     * from, as Monaco's. A host adds its own entries with `CodeEditorLayout(commandPaletteItems)`.
     */
    public data object ShowCommandPalette : EditorCommand()
}
