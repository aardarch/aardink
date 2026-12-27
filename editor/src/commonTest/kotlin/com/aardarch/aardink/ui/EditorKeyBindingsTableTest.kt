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

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Pins [EditorKeyBindings.Default], which is stable API (docs/API_STABILITY.md): a user's fingers
 * are a consumer too. A change to a table here is a break to list in that version's migration guide.
 */
class EditorKeyBindingsTableTest {

    @Test
    fun `the default keys away from macOS are the pinned table`() = assertTable(OTHERS, EditorKeyBindings.defaults(isMac = false))

    @Test
    fun `the default keys on macOS are the pinned table`() = assertTable(MAC, EditorKeyBindings.defaults(isMac = true))

    private fun assertTable(table: String, actual: List<EditorKeyBinding>) {
        val expected = table.trim().lines().map { line ->
            val (keys, command) = line.split(" -> ")
            keys.split(' ').map(::chord) to command
        }
        // Row by row first, for a message that names the row rather than two whole tables.
        expected.zip(actual).forEachIndexed { row, (pinned, binding) ->
            assertEquals(pinned, binding.chord to binding.command.toString(), "row $row")
        }
        assertEquals(expected.size, actual.size, "the number of default bindings")
    }

    /** As [KeyChord.parse], with the two number pad keys it has no names for. */
    private fun chord(text: String): KeyChord = when (text) {
        "CtrlCmd+NumPadAdd" -> KeyChord(Key.NumPadAdd, ctrlCmd = true)
        "CtrlCmd+NumPadSubtract" -> KeyChord(Key.NumPadSubtract, ctrlCmd = true)
        else -> requireNotNull(KeyChord.parse(text)) { "cannot read the pinned key $text" }
    }

    private companion object {
        val OTHERS = """
CtrlCmd+Z -> Undo
CtrlCmd+Shift+Z -> Redo
CtrlCmd+Y -> Redo
CtrlCmd+/ -> ToggleComment
CtrlCmd+Shift+L -> SelectAllOccurrences
CtrlCmd+F -> ShowFind
CtrlCmd+H -> ShowReplace
CtrlCmd+Shift+F -> SearchWorkspace
CtrlCmd+G -> GoToLine
WinCtrl+Space -> TriggerSuggest
F12 -> GoToDefinition
Shift+F12 -> FindReferences
F8 -> NextProblem
Shift+F8 -> PreviousProblem
F7 -> NextChange
Shift+F7 -> PreviousChange
F2 -> Rename
CtrlCmd+. -> ShowCodeActions
CtrlCmd+Shift+O -> GoToSymbol
Shift+Alt+Right -> ExpandSelection
Shift+Alt+Left -> ShrinkSelection
CtrlCmd+Shift+[ -> Fold
CtrlCmd+Shift+] -> Unfold
WinCtrl+Up -> ScrollLines(delta=-1)
WinCtrl+Down -> ScrollLines(delta=1)
CtrlCmd+K CtrlCmd+0 -> FoldAll
CtrlCmd+K CtrlCmd+J -> UnfoldAll
CtrlCmd+K CtrlCmd+1 -> FoldLevel(level=1)
CtrlCmd+K CtrlCmd+2 -> FoldLevel(level=2)
CtrlCmd+K CtrlCmd+3 -> FoldLevel(level=3)
CtrlCmd+K CtrlCmd+4 -> FoldLevel(level=4)
CtrlCmd+K CtrlCmd+5 -> FoldLevel(level=5)
CtrlCmd+K CtrlCmd+C -> AddLineComment
CtrlCmd+K CtrlCmd+U -> RemoveLineComment
CtrlCmd+K CtrlCmd+D -> SkipOccurrence
CtrlCmd+K CtrlCmd+X -> TrimTrailingWhitespace
WinCtrl+J -> JoinLines
CtrlCmd+Shift+\ -> JumpToBracket
CtrlCmd+U -> CursorUndo
CtrlCmd+F2 -> ChangeAllOccurrences
Shift+Alt+I -> CursorsAtLineEnds
Shift+Alt+A -> BlockComment
CtrlCmd+Enter -> InsertLineBelow
CtrlCmd+Shift+Enter -> InsertLineAbove
CtrlCmd+L -> SelectLine
CtrlCmd+= -> ZoomIn
CtrlCmd+Shift+= -> ZoomIn
CtrlCmd+NumPadAdd -> ZoomIn
CtrlCmd+- -> ZoomOut
CtrlCmd+NumPadSubtract -> ZoomOut
CtrlCmd+0 -> ZoomReset
Tab -> AcceptInlineCompletion
CtrlCmd+M -> ToggleTabFocusMode
Escape -> DismissInlineCompletion
Alt+] -> CycleInlineCompletion(forward=true)
Alt+[ -> CycleInlineCompletion(forward=false)
Alt+Up -> MoveLines(down=false)
Alt+Down -> MoveLines(down=true)
Shift+Alt+Up -> CopyLines(down=false)
Shift+Alt+Down -> CopyLines(down=true)
CtrlCmd+Shift+K -> DeleteLines
CtrlCmd+Backspace -> DeleteWord(forward=false)
CtrlCmd+Delete -> DeleteWord(forward=true)
CtrlCmd+Shift+Backspace -> DeleteWord(forward=false)
CtrlCmd+Shift+Delete -> DeleteWord(forward=true)
CtrlCmd+Alt+Up -> AddCursor(below=false)
CtrlCmd+Alt+Down -> AddCursor(below=true)
CtrlCmd+D -> AddNextOccurrence
CtrlCmd+A -> SelectAll
F3 -> FindNext
Shift+F3 -> FindPrevious
F1 -> ShowCommandPalette
CtrlCmd+Shift+P -> ShowCommandPalette
"""

        val MAC = """
CtrlCmd+Z -> Undo
CtrlCmd+Shift+Z -> Redo
CtrlCmd+/ -> ToggleComment
CtrlCmd+Shift+L -> SelectAllOccurrences
CtrlCmd+F -> ShowFind
CtrlCmd+H -> ShowReplace
CtrlCmd+Shift+F -> SearchWorkspace
CtrlCmd+G -> GoToLine
WinCtrl+Space -> TriggerSuggest
F12 -> GoToDefinition
Shift+F12 -> FindReferences
F8 -> NextProblem
Shift+F8 -> PreviousProblem
F7 -> NextChange
Shift+F7 -> PreviousChange
F2 -> Rename
CtrlCmd+. -> ShowCodeActions
CtrlCmd+Shift+O -> GoToSymbol
CtrlCmd+WinCtrl+Shift+Right -> ExpandSelection
CtrlCmd+WinCtrl+Shift+Left -> ShrinkSelection
CtrlCmd+Alt+[ -> Fold
CtrlCmd+Alt+] -> Unfold
CtrlCmd+K CtrlCmd+0 -> FoldAll
CtrlCmd+K CtrlCmd+J -> UnfoldAll
CtrlCmd+K CtrlCmd+1 -> FoldLevel(level=1)
CtrlCmd+K CtrlCmd+2 -> FoldLevel(level=2)
CtrlCmd+K CtrlCmd+3 -> FoldLevel(level=3)
CtrlCmd+K CtrlCmd+4 -> FoldLevel(level=4)
CtrlCmd+K CtrlCmd+5 -> FoldLevel(level=5)
CtrlCmd+K CtrlCmd+C -> AddLineComment
CtrlCmd+K CtrlCmd+U -> RemoveLineComment
CtrlCmd+K CtrlCmd+D -> SkipOccurrence
CtrlCmd+K CtrlCmd+X -> TrimTrailingWhitespace
WinCtrl+J -> JoinLines
CtrlCmd+Shift+\ -> JumpToBracket
CtrlCmd+U -> CursorUndo
CtrlCmd+F2 -> ChangeAllOccurrences
Shift+Alt+I -> CursorsAtLineEnds
Shift+Alt+A -> BlockComment
CtrlCmd+Enter -> InsertLineBelow
CtrlCmd+Shift+Enter -> InsertLineAbove
CtrlCmd+L -> SelectLine
CtrlCmd+= -> ZoomIn
CtrlCmd+Shift+= -> ZoomIn
CtrlCmd+NumPadAdd -> ZoomIn
CtrlCmd+- -> ZoomOut
CtrlCmd+NumPadSubtract -> ZoomOut
CtrlCmd+0 -> ZoomReset
Tab -> AcceptInlineCompletion
WinCtrl+Shift+M -> ToggleTabFocusMode
Escape -> DismissInlineCompletion
Alt+] -> CycleInlineCompletion(forward=true)
Alt+[ -> CycleInlineCompletion(forward=false)
Alt+Up -> MoveLines(down=false)
Alt+Down -> MoveLines(down=true)
Shift+Alt+Up -> CopyLines(down=false)
Shift+Alt+Down -> CopyLines(down=true)
CtrlCmd+Shift+K -> DeleteLines
Alt+Backspace -> DeleteWord(forward=false)
Alt+Delete -> DeleteWord(forward=true)
Alt+Shift+Backspace -> DeleteWord(forward=false)
Alt+Shift+Delete -> DeleteWord(forward=true)
CtrlCmd+Alt+Up -> AddCursor(below=false)
CtrlCmd+Alt+Down -> AddCursor(below=true)
CtrlCmd+D -> AddNextOccurrence
CtrlCmd+A -> SelectAll
F3 -> FindNext
Shift+F3 -> FindPrevious
F1 -> ShowCommandPalette
CtrlCmd+Shift+P -> ShowCommandPalette
"""
    }
}
