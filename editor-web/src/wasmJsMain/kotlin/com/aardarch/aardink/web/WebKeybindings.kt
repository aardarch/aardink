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

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.ui.EditorStrings
import com.aardarch.aardink.ui.KeyChord
import kotlinx.browser.window

/**
 * A host's keybinding: text, `"CtrlCmd+S"`, `"Shift+F8"`, or a chord of two keys separated by a
 * space, `"CtrlCmd+K CtrlCmd+S"` (see [KeyChord.parse]); or Monaco's number, `KeyMod.CtrlCmd |
 * KeyCode.KeyS`, a chord being `KeyMod.chord(first, second)`. Null for one it cannot read.
 */
internal fun parseKeybinding(text: String): List<KeyChord>? {
    text.trim().toIntOrNull()?.let { value ->
        val first = monacoChord(value and 0xFFFF) ?: return null
        val second = (value ushr 16) and 0xFFFF
        if (second == 0) return listOf(first)
        return listOf(first, monacoChord(second) ?: return null)
    }
    val strokes = text.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }
    if (strokes.size !in 1..2) return null
    return strokes.map { KeyChord.parse(it) ?: return null }
}

/** Monaco's `KeyMod | KeyCode` number for one key. */
private fun monacoChord(value: Int): KeyChord? {
    val key = MONACO_KEY_CODES[value and 0xFF] ?: return null
    return KeyChord(
        key,
        ctrlCmd = value and 2048 != 0,
        shift = value and 1024 != 0,
        alt = value and 512 != 0,
        winCtrl = value and 256 != 0,
    )
}

private val LETTERS = listOf(
    Key.A, Key.B, Key.C, Key.D, Key.E, Key.F, Key.G, Key.H, Key.I, Key.J, Key.K, Key.L, Key.M,
    Key.N, Key.O, Key.P, Key.Q, Key.R, Key.S, Key.T, Key.U, Key.V, Key.W, Key.X, Key.Y, Key.Z,
)
private val DIGITS = listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
private val FUNCTION_KEYS = listOf(Key.F1, Key.F2, Key.F3, Key.F4, Key.F5, Key.F6, Key.F7, Key.F8, Key.F9, Key.F10, Key.F11, Key.F12)

/** Monaco's `KeyCode` numbers, for the keys a command is bound to. */
private val MONACO_KEY_CODES: Map<Int, Key> = buildMap {
    put(1, Key.Backspace)
    put(2, Key.Tab)
    put(3, Key.Enter)
    put(9, Key.Escape)
    put(10, Key.Spacebar)
    put(11, Key.PageUp)
    put(12, Key.PageDown)
    put(13, Key.MoveEnd)
    put(14, Key.MoveHome)
    put(15, Key.DirectionLeft)
    put(16, Key.DirectionUp)
    put(17, Key.DirectionRight)
    put(18, Key.DirectionDown)
    put(19, Key.Insert)
    put(20, Key.Delete)
    DIGITS.forEachIndexed { i, key -> put(21 + i, key) }
    LETTERS.forEachIndexed { i, key -> put(31 + i, key) }
    FUNCTION_KEYS.forEachIndexed { i, key -> put(59 + i, key) }
    put(85, Key.Semicolon)
    put(86, Key.Equals)
    put(87, Key.Comma)
    put(88, Key.Minus)
    put(89, Key.Period)
    put(90, Key.Slash)
    put(91, Key.Grave)
    put(92, Key.LeftBracket)
    put(93, Key.Backslash)
    put(94, Key.RightBracket)
    put(95, Key.Apostrophe)
}

/** A command or action a host added, with the keys that run it. */
internal class WebAction(
    val id: String,
    val label: String,
    /** Each binding one key, or a chord of two. */
    val keybindings: List<List<KeyChord>>,
    val inContextMenu: Boolean,
    val inPalette: Boolean,
    val run: () -> Unit,
)

/** Monaco's ids for the editor's own actions, for `trigger` and `getAction`. */
internal object MonacoActions {
    private val byId: Map<String, EditorCommand> = buildMap {
        put("editor.action.formatDocument", EditorCommand.Format)
        put("editor.action.formatSelection", EditorCommand.FormatSelection)
        put("editor.action.triggerSuggest", EditorCommand.TriggerSuggest)
        put("editor.action.inlineSuggest.commit", EditorCommand.AcceptInlineCompletion)
        put("editor.action.inlineSuggest.showNext", EditorCommand.CycleInlineCompletion(forward = true))
        put("editor.action.inlineSuggest.showPrevious", EditorCommand.CycleInlineCompletion(forward = false))
        put("editor.action.inlineSuggest.hide", EditorCommand.DismissInlineCompletion)
        put("editor.action.showHover", EditorCommand.ShowHover)
        put("editor.action.toggleTabFocusMode", EditorCommand.ToggleTabFocusMode)
        put("editor.action.quickFix", EditorCommand.ShowCodeActions)
        put("editor.action.rename", EditorCommand.Rename)
        put("editor.action.revealDefinition", EditorCommand.GoToDefinition)
        put("editor.action.goToReferences", EditorCommand.FindReferences)
        put("editor.action.referenceSearch.trigger", EditorCommand.FindReferences)
        put("editor.action.marker.next", EditorCommand.NextProblem)
        put("editor.action.marker.prev", EditorCommand.PreviousProblem)
        put("actions.find", EditorCommand.ShowFind)
        put("editor.action.startFindReplaceAction", EditorCommand.ShowReplace)
        // VS Code's id: Monaco has no such action; the web editor runs it for onSearchWorkspace.
        put("workbench.action.findInFiles", EditorCommand.SearchWorkspace)
        put("editor.action.gotoLine", EditorCommand.GoToLine)
        put("editor.foldAll", EditorCommand.FoldAll)
        put("editor.unfoldAll", EditorCommand.UnfoldAll)
        for (level in 1..7) put("editor.foldLevel$level", EditorCommand.FoldLevel(level))
        put("undo", EditorCommand.Undo)
        put("redo", EditorCommand.Redo)
        put("editor.action.commentLine", EditorCommand.ToggleComment)
        put("editor.action.selectHighlights", EditorCommand.SelectAllOccurrences)
        put("editor.action.quickOutline", EditorCommand.GoToSymbol)
        put("editor.action.smartSelect.expand", EditorCommand.ExpandSelection)
        put("editor.action.smartSelect.shrink", EditorCommand.ShrinkSelection)
        put("editor.fold", EditorCommand.Fold)
        put("editor.unfold", EditorCommand.Unfold)
        put("editor.action.joinLines", EditorCommand.JoinLines)
        put("editor.action.sortLinesAscending", EditorCommand.SortLines())
        put("editor.action.sortLinesDescending", EditorCommand.SortLines(descending = true))
        put("editor.action.transformToUppercase", EditorCommand.UpperCase)
        put("editor.action.transformToLowercase", EditorCommand.LowerCase)
        put("editor.action.trimTrailingWhitespace", EditorCommand.TrimTrailingWhitespace)
        put("editor.action.jumpToBracket", EditorCommand.JumpToBracket)
        put("cursorUndo", EditorCommand.CursorUndo)
        put("editor.action.moveSelectionToNextFindMatch", EditorCommand.SkipOccurrence)
        put("editor.action.changeAll", EditorCommand.ChangeAllOccurrences)
        put("editor.action.insertCursorAtEndOfEachLineSelected", EditorCommand.CursorsAtLineEnds)
        put("editor.action.addCommentLine", EditorCommand.AddLineComment)
        put("editor.action.removeCommentLine", EditorCommand.RemoveLineComment)
        put("editor.action.blockComment", EditorCommand.BlockComment)
        put("editor.action.insertLineAfter", EditorCommand.InsertLineBelow)
        put("editor.action.insertLineBefore", EditorCommand.InsertLineAbove)
        put("expandLineSelection", EditorCommand.SelectLine)
        put("editor.action.showColorPicker", EditorCommand.ShowColorPicker)
        put("editor.action.quickCommand", EditorCommand.ShowCommandPalette)
        put("editor.action.moveLinesUpAction", EditorCommand.MoveLines(down = false))
        put("editor.action.moveLinesDownAction", EditorCommand.MoveLines(down = true))
        put("editor.action.copyLinesUpAction", EditorCommand.CopyLines(down = false))
        put("editor.action.copyLinesDownAction", EditorCommand.CopyLines(down = true))
        put("editor.action.deleteLines", EditorCommand.DeleteLines)
        put("deleteWordLeft", EditorCommand.DeleteWord(forward = false))
        put("deleteWordRight", EditorCommand.DeleteWord(forward = true))
        put("editor.action.insertCursorAbove", EditorCommand.AddCursor(below = false))
        put("editor.action.insertCursorBelow", EditorCommand.AddCursor(below = true))
        put("editor.action.addSelectionToNextFindMatch", EditorCommand.AddNextOccurrence)
        put("editor.action.selectAll", EditorCommand.SelectAll)
        put("editor.action.indentLines", EditorCommand.Indent)
        put("editor.action.outdentLines", EditorCommand.Outdent)
        put("editor.action.nextMatchFindAction", EditorCommand.FindNext)
        put("editor.action.previousMatchFindAction", EditorCommand.FindPrevious)
        // The diff editor's: Monaco's ids for the accessible diff viewer's next and previous difference, which F7 and
        // Shift+F7 run (older Monaco: diffReview), and the workbench's compare ones; each runs in either side of a diff editor.
        for (id in listOf(
            "editor.action.accessibleDiffViewer.next",
            "editor.action.diffReview.next",
            "workbench.action.compareEditor.nextChange",
        )) {
            put(id, EditorCommand.NextChange)
        }
        for (id in listOf(
            "editor.action.accessibleDiffViewer.prev",
            "editor.action.diffReview.prev",
            "workbench.action.compareEditor.previousChange",
        )) {
            put(id, EditorCommand.PreviousChange)
        }
    }

    fun command(id: String): EditorCommand? = byId[id]

    /** What the action [id] is called in [strings]; null for an id that is not here. */
    fun label(id: String, strings: EditorStrings = EditorStrings.Default): String? {
        val command = byId[id] ?: return null
        // The strings have no label for a level, which the palette does not offer.
        return strings.commandLabel(command) ?: (command as? EditorCommand.FoldLevel)?.let { "Fold Level ${it.level}" }
    }
}
