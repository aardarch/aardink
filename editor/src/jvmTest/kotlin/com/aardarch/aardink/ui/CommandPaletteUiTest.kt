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
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.EditorCommand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** The command palette (F1), and the keys that became commands with it (docs/AARDINK_ROADMAP.md §22). */
@OptIn(ExperimentalTestApi::class)
class CommandPaletteUiTest {

    private fun ComposeUiTest.openPalette() {
        onNodeWithTag(EditorTestTags.EDITOR).performMouseInput { click() }
        onNodeWithTag(EditorTestTags.EDITOR).performKeyInput { pressKey(Key.F1) }
        waitForIdle()
    }

    /** Every member of [EditorCommand]: its objects, and each of its data classes at the values a palette lists. */
    private fun everyCommand(): List<EditorCommand> = EditorCommand::class.java.declaredClasses
        .filter { EditorCommand::class.java.isAssignableFrom(it) }
        .flatMap { type ->
            val instance = type.declaredFields.firstOrNull { it.name == "INSTANCE" }
            if (instance != null) return@flatMap listOf(instance.get(null) as EditorCommand)
            when (type) {
                EditorCommand.InsertSnippet::class.java -> listOf(EditorCommand.InsertSnippet("x"))
                EditorCommand.FoldLevel::class.java -> listOf(EditorCommand.FoldLevel(1))
                EditorCommand.ScrollLines::class.java -> listOf(EditorCommand.ScrollLines(1))
                EditorCommand.ScrollTo::class.java -> listOf(EditorCommand.ScrollTo(0f))
                EditorCommand.Reveal::class.java -> listOf(EditorCommand.Reveal(0))
                EditorCommand.SortLines::class.java -> listOf(false, true).map(EditorCommand::SortLines)
                EditorCommand.CycleInlineCompletion::class.java -> listOf(false, true).map(EditorCommand::CycleInlineCompletion)
                EditorCommand.MoveLines::class.java -> listOf(false, true).map(EditorCommand::MoveLines)
                EditorCommand.CopyLines::class.java -> listOf(false, true).map(EditorCommand::CopyLines)
                EditorCommand.DeleteWord::class.java -> listOf(false, true).map(EditorCommand::DeleteWord)
                EditorCommand.AddCursor::class.java -> listOf(false, true).map(EditorCommand::AddCursor)
                else -> fail("${type.simpleName}: add it here, to EditorStrings.commandLabel and to paletteCommands")
            }
        }

    @Test
    fun `every command has a label of its own and is in the palette, but for the few that need an argument`() {
        val without = everyCommand().filter { EditorStrings.Default.commandLabel(it) == null }
        assertEquals(
            setOf("InsertSnippet", "FoldLevel", "ScrollLines", "ScrollTo", "Reveal"),
            without.map { it::class.simpleName }.toSet(),
        )
        val labelled = everyCommand() - without.toSet()
        val labels = labelled.groupBy { EditorStrings.Default.commandLabel(it) }
        assertTrue(labels.all { it.value.size == 1 }, "two commands share a label: ${labels.filter { it.value.size > 1 }}")
        assertEquals(labelled.toSet() - EditorCommand.ShowCommandPalette, paletteCommands.toSet())
        assertEquals(paletteCommands.size, paletteCommands.toSet().size)
    }

    @Test
    fun `keys show as the platform writes them, and a host's binding takes the place of the editor's`() {
        val palette = EditorCommand.ShowCommandPalette
        assertEquals("F1", shortcutLabel(palette, emptyList(), isMac = false))
        assertEquals("Ctrl+K Ctrl+X", shortcutLabel(EditorCommand.TrimTrailingWhitespace, emptyList(), isMac = false))
        assertEquals("⇧⌘K", shortcutLabel(EditorCommand.DeleteLines, emptyList(), isMac = true))
        assertEquals("Alt+↑", shortcutLabel(EditorCommand.MoveLines(down = false), emptyList(), isMac = false))
        assertEquals("Shift+Alt+F", shortcutLabel(EditorCommand.Format, emptyList(), isMac = false))
        assertNull(shortcutLabel(EditorCommand.Indent, emptyList(), isMac = false))
        // F1 is the host's: the palette keeps its other key.
        val taken = listOf(EditorKeyBinding(KeyChord(Key.F1), EditorCommand.Format))
        assertEquals("Ctrl+Shift+P", shortcutLabel(palette, taken, isMac = false))
        assertEquals("F1", shortcutLabel(EditorCommand.Format, taken, isMac = false))
        // Unbound, by either name of Ctrl.
        val unbound = listOf(EditorKeyBinding(KeyChord(Key.D, winCtrl = true), null))
        assertNull(shortcutLabel(EditorCommand.AddNextOccurrence, unbound, isMac = false))
        assertEquals("⌘D", shortcutLabel(EditorCommand.AddNextOccurrence, unbound, isMac = true))
    }

    @Test
    fun `F1 opens the palette, typing filters it, and Enter runs what is selected and gives the text the focus`() = runComposeUiTest {
        val state = CodeEditorState("one\ntwo")
        setContent { CodeEditorLayout(state) }
        openPalette()
        onNodeWithTag(EditorTestTags.COMMAND_PALETTE_FIELD).performTextInput("uppercase")
        waitForIdle()
        onAllNodesWithText("Transform to Lowercase").assertCountEquals(0)
        onNodeWithTag(EditorTestTags.COMMAND_PALETTE_FIELD).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onAllNodesWithTag(EditorTestTags.COMMAND_PALETTE).assertCountEquals(0)
        assertTrue("ONE" in state.text || "TWO" in state.text, state.text)
        assertTrue(state.isFocused)
    }

    @Test
    fun `Escape closes it and runs nothing`() = runComposeUiTest {
        val state = CodeEditorState("one")
        setContent { CodeEditorLayout(state) }
        openPalette()
        onNodeWithTag(EditorTestTags.COMMAND_PALETTE_FIELD).performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        onAllNodesWithTag(EditorTestTags.COMMAND_PALETTE).assertCountEquals(0)
        assertEquals("one", state.text)
        assertTrue(state.isFocused)
    }

    @Test
    fun `it lists what can run now, and the host's items by label`() = runComposeUiTest {
        var ran = 0
        val items = listOf(
            EditorMenuItem("Aardvark count") { ran++ },
            EditorMenuItem("Abacus off", enabled = false),
        )
        val state = CodeEditorState("one")
        setContent { CodeEditorLayout(state, options = EditorOptions(readOnly = true), commandPaletteItems = items) }
        openPalette()
        onAllNodesWithText("Abacus off").assertCountEquals(0)
        onNodeWithTag(EditorTestTags.COMMAND_PALETTE_FIELD).performTextInput("transform")
        waitForIdle()
        onNodeWithText("No matching commands").assertExists()
        onNodeWithTag(EditorTestTags.COMMAND_PALETTE_FIELD).performKeyInput { repeat(9) { pressKey(Key.Backspace) } }
        waitForIdle()
        onNodeWithText("Aardvark count").performClick()
        waitForIdle()
        assertEquals(1, ran)
        onAllNodesWithTag(EditorTestTags.COMMAND_PALETTE).assertCountEquals(0)
    }

    @Test
    fun `a key that moved from the fixed table can be bound to something else`() = runComposeUiTest {
        val state = CodeEditorState("one\ntwo")
        val keys = listOf(EditorKeyBinding(KeyChord(Key.DirectionDown, alt = true), EditorCommand.UpperCase))
        setContent { CodeEditorLayout(state, options = EditorOptions(keyBindings = keys)) }
        onNodeWithTag(EditorTestTags.EDITOR).performMouseInput { click() }
        state.selection = TextRange(0)
        onNodeWithTag(EditorTestTags.EDITOR).performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.DirectionDown) } }
        waitForIdle()
        assertEquals("ONE\ntwo", state.text)
        onNodeWithTag(EditorTestTags.EDITOR).performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.DirectionUp) } }
        waitForIdle()
        assertEquals("ONE\ntwo", state.text)
    }

    @Test
    fun `the new commands run without a layout, but for a caret above or below`() {
        val state = CodeEditorState("one two\nthree")
        assertFalse(state.canExecute(EditorCommand.AddCursor(below = true)))
        assertFalse(state.canExecute(EditorCommand.ShowCommandPalette))
        assertTrue(state.execute(EditorCommand.MoveLines(down = true)))
        assertEquals("three\none two", state.text)
        assertTrue(state.execute(EditorCommand.CopyLines(down = true)))
        assertEquals("three\none two\none two", state.text)
        assertTrue(state.execute(EditorCommand.DeleteLines))
        assertEquals("three\none two", state.text)
        assertTrue(state.execute(EditorCommand.SelectAll))
        assertEquals(TextRange(0, state.document.length), state.selection)
        assertTrue(state.execute(EditorCommand.Indent))
        assertTrue(state.text.startsWith("    three"))
        assertTrue(state.execute(EditorCommand.Outdent))
        assertFalse(state.execute(EditorCommand.Outdent), "nothing left to take off")
        state.selection = TextRange(5)
        assertTrue(state.execute(EditorCommand.DeleteWord(forward = false)))
        assertEquals("\none two", state.text)
        assertNotNull(state.undo())
    }

    @Test
    fun `a caret below is a command of the layout`() = runComposeUiTest {
        val state = CodeEditorState("one\ntwo\nsix")
        setContent { CodeEditorLayout(state) }
        waitForIdle()
        assertTrue(state.execute(EditorCommand.AddCursor(below = true)))
        assertEquals(setOf(TextRange(0), TextRange(4)), state.selections.toSet())
    }
}
