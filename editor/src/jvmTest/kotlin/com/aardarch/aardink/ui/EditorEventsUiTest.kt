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

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.Decoration
import com.aardarch.aardink.core.DecorationStyle
import com.aardarch.aardink.core.GutterGlyph
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What the host hears of the pointer, the keys and a paste, and the gutter's glyphs. */
@OptIn(ExperimentalTestApi::class)
class EditorEventsUiTest {

    private val text = (0 until 100).joinToString("\n") { "line $it" }

    private val lineHeight = 20f

    private fun lineY(line: Int) = 4f + line * lineHeight + lineHeight / 2f

    private fun ComposeUiTest.show(state: CodeEditorState, content: @androidx.compose.runtime.Composable (Modifier) -> Unit) {
        setContent { content(Modifier.size(600.dp, 400.dp)) }
        waitForIdle()
    }

    private fun glyph() = DecorationStyle(gutterGlyph = GutterGlyph(ColorPainter(Color.Red), contentDescription = "Breakpoint"))

    @Test
    fun `a click in the gutter says the line and the part, and one taken selects nothing`() = runComposeUiTest {
        val clicks = ArrayList<Pair<Int, GutterPart>>()
        var take by mutableStateOf(true)
        val state = CodeEditorState(text)
        show(state) { size ->
            CodeEditorLayout(state, size, onGutterClick = { line, part ->
                clicks += line to part
                take
            })
        }
        val gutter = onNodeWithTag(EditorTestTags.GUTTER)
        gutter.performMouseInput { click(Offset(width - 12f, lineY(2))) }
        waitForIdle()
        assertEquals(listOf(2 to GutterPart.LineNumber), clicks)
        assertEquals(TextRange(0), state.selection)
        take = false
        gutter.performMouseInput { click(Offset(width - 12f, lineY(3))) }
        waitForIdle()
        assertEquals(3 to GutterPart.LineNumber, clicks.last())
        assertEquals(TextRange(state.document.lineStart(3), state.document.lineStart(4)), state.selection)
    }

    @Test
    fun `the glyphs' lane is there while a decoration has one`() = runComposeUiTest {
        val clicks = ArrayList<Pair<Int, GutterPart>>()
        val state = CodeEditorState(text)
        show(state) { size ->
            CodeEditorLayout(state, size, onGutterClick = { line, part -> clicks.add(line to part) })
        }
        val gutter = onNodeWithTag(EditorTestTags.GUTTER)
        val before = gutter.getBoundsInRoot().width
        state.setDecorations("test", listOf(Decoration(state.document.lineStart(4).let { it until it }, glyph())))
        waitForIdle()
        assertTrue(gutter.getBoundsInRoot().width > before)
        // The lane, not only the glyph: a click on a line without one can set it.
        gutter.performMouseInput {
            click(Offset(5f, lineY(4)))
            click(Offset(5f, lineY(7)))
        }
        waitForIdle()
        assertEquals(listOf(4 to GutterPart.Glyph, 7 to GutterPart.Glyph), clicks)
        state.clearDecorations("test")
        waitForIdle()
        assertEquals(before, gutter.getBoundsInRoot().width)
    }

    @Test
    fun `a glyph's description is read with its line`() {
        val state = CodeEditorState(text)
        state.setDecorations("test", listOf(Decoration(state.document.lineStart(4).let { it until it }, glyph())))
        assertEquals(listOf("Breakpoint"), lineStatus(EditorStrings.Default, state, null, DiagnosticLines(emptyList()), 4))
        assertEquals(emptyList(), lineStatus(EditorStrings.Default, state, null, DiagnosticLines(emptyList()), 3))
    }

    @Test
    fun `the pointer's events come with what is under it, and a press taken does nothing`() = runComposeUiTest {
        val events = ArrayList<EditorPointerEvent>()
        var take by mutableStateOf(false)
        val state = CodeEditorState(text)
        val decoration =
            Decoration(state.document.lineStart(2) until state.document.lineStart(2) + 4, DecorationStyle(underline = Color.Red))
        state.setDecorations("test", listOf(decoration))
        show(state) { size ->
            CodeEditorLayout(state, size, onPointerEvent = {
                events += it
                take
            })
        }
        val editor = onNodeWithTag(EditorTestTags.EDITOR)
        editor.performMouseInput { click(Offset(14f, lineY(2))) }
        waitForIdle()
        val press = events.single { it.kind == EditorPointerEvent.Kind.Press }
        assertEquals(1, press.clicks)
        assertEquals(decoration, assertIs<EditorPointerTarget.Decoration>(press.target).decoration)
        assertEquals(2, state.document.offsetToLineCol(state.selection.end).first)
        val gutterWidth = onNodeWithTag(EditorTestTags.GUTTER).fetchSemanticsNode().size.width
        assertEquals(Offset(14f + gutterWidth, lineY(2)), press.position)

        take = true
        val at = state.selection
        editor.performMouseInput { click(Offset(300f, lineY(5))) }
        waitForIdle()
        val target = events.last { it.kind == EditorPointerEvent.Kind.Press }.target
        assertEquals(EditorPointerTarget.Text(state.document.lineEnd(5), 5, beyondText = true), target)
        assertEquals(at, state.selection)

        editor.performMouseInput { rightClick(Offset(14f, lineY(6))) }
        waitForIdle()
        assertEquals(EditorPointerEvent.Kind.ContextMenu, events.last { it.kind != EditorPointerEvent.Kind.Move }.kind)
        assertEquals(at, state.selection, "the caret did not go there, as the menu did not open")
    }

    @Test
    fun `moves are told as they are over the parts, and leaving once`() = runComposeUiTest {
        val events = ArrayList<EditorPointerEvent>()
        val state = CodeEditorState(text)
        show(state) { size -> CodeEditorLayout(state, size, onPointerEvent = { events.add(it) }) }
        onNodeWithTag(EditorTestTags.GUTTER).performMouseInput { moveTo(Offset(width - 12f, lineY(1))) }
        waitForIdle()
        assertEquals(EditorPointerTarget.Gutter(1, GutterPart.LineNumber), events.last().target)
        onNodeWithTag(EditorTestTags.EDITOR).performMouseInput { moveTo(Offset(14f, lineY(1))) }
        waitForIdle()
        assertIs<EditorPointerTarget.Text>(events.last().target)
        assertTrue(events.all { it.kind == EditorPointerEvent.Kind.Move }, "from the gutter to the text is no leave: $events")
        onNodeWithTag(EditorTestTags.EDITOR).performMouseInput { exit(Offset(14f, lineY(1))) }
        waitForIdle()
        assertEquals(EditorPointerEvent.Kind.Leave, events.last().kind)
        assertEquals(EditorPointerTarget.None, events.last().target)
    }

    @Test
    fun `a tap is a press, and a swipe is not`() = runComposeUiTest {
        val events = ArrayList<EditorPointerEvent>()
        val state = CodeEditorState(text)
        show(state) { size -> CodeEditorLayout(state, size, onPointerEvent = { events.add(it) }) }
        val editor = onNodeWithTag(EditorTestTags.EDITOR)
        editor.performTouchInput {
            down(Offset(200f, 300f))
            repeat(10) {
                moveBy(Offset(0f, -20f))
                advanceEventTime(16)
            }
            up()
        }
        waitForIdle()
        assertEquals(emptyList(), events.toList())
        assertTrue(state.viewport.scrollTop > 0f, "taking what it was not told of must not stop the scroll")
        editor.performTouchInput { click(Offset(14f, 100f)) }
        waitForIdle()
        assertEquals(EditorPointerEvent.Kind.Press, events.single().kind)
        assertEquals(TextRange(0), state.selection, "taken")
    }

    @Test
    fun `the host sees a key first, and what it takes types nothing`() = runComposeUiTest {
        val seen = ArrayList<Key>()
        var takes: Key? = null
        val state = CodeEditorState("one\ntwo")
        show(state) { size ->
            CodeEditorLayout(state, size, onEditorKeyEvent = { event ->
                if (event.type == KeyEventType.KeyDown) seen += event.key
                event.key == takes
            })
        }
        val editor = onNodeWithTag(EditorTestTags.EDITOR)
        editor.performMouseInput { click(Offset(14f, lineY(0))) }
        state.selection = TextRange(0)
        takes = Key.DirectionDown
        editor.performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(TextRange(0), state.selection)
        takes = null
        editor.performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.Enter)
        }
        waitForIdle()
        assertEquals("one\n\ntwo", state.text)
        assertEquals(listOf(Key.DirectionDown, Key.DirectionDown, Key.Enter), seen)
    }
}
