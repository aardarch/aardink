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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.ExperimentalAardinkApi
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.EditorCommand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** [EditorWidgets]: widgets over the text and in the corners, and what holds for them and zones alike. */
@OptIn(ExperimentalTestApi::class, ExperimentalAardinkApi::class)
class EditorWidgetsUiTest {

    private fun state(lines: Int = 200) = CodeEditorState((0 until lines).joinToString("\n") { "line $it" })

    private fun ComposeUiTest.show(
        state: CodeEditorState,
        widgets: EditorWidgets,
        onPointerEvent: ((EditorPointerEvent) -> Boolean)? = null,
    ) {
        setContent { CodeEditorLayout(state, Modifier.size(600.dp, 400.dp), widgets = widgets, onPointerEvent = onPointerEvent) }
        waitForIdle()
    }

    private fun ComposeUiTest.top(tag: String) = onNodeWithTag(tag).getBoundsInRoot().top.value

    @Test
    fun `a content widget is beside its place, follows it, and goes`() = runComposeUiTest {
        val state = state()
        val widgets = EditorWidgets()
        show(state, widgets)
        val at = state.document.lineStart(5) + 2
        val below = widgets.addContentWidget(at) { Box(Modifier.size(50.dp, 30.dp).testTag("below")) }
        val above = widgets.addContentWidget(at, ContentWidgetPlacement.Above) { Box(Modifier.size(50.dp, 30.dp).testTag("above")) }
        val exact = widgets.addContentWidget(at, ContentWidgetPlacement.Exact) { Box(Modifier.size(50.dp, 30.dp).testTag("exact")) }
        waitForIdle()
        val row = top("exact")
        assertTrue(top("below") > row)
        assertEquals(row - 30f, top("above"))
        val before = top("below")
        state.applyTextEdits(listOf(com.aardarch.aardink.core.TextEdit(0 until 0, "new\n")))
        waitForIdle()
        assertTrue(top("below") > before)
        listOf(below, above, exact).forEach { it.remove() }
        waitForIdle()
        onAllNodesWithTag("below").assertCountEquals(0)
        onAllNodesWithTag("exact").assertCountEquals(0)
    }

    @Test
    fun `one with no room above goes below, and one at the edge stays in the view`() = runComposeUiTest {
        val state = CodeEditorState("x".repeat(60) + "\nsecond")
        val widgets = EditorWidgets()
        show(state, widgets)
        val _ = widgets.addContentWidget(0, ContentWidgetPlacement.Above) { Box(Modifier.size(50.dp, 30.dp).testTag("above")) }
        val _ = widgets.addContentWidget(60) { Box(Modifier.size(500.dp, 30.dp).testTag("wide")) }
        waitForIdle()
        assertTrue(top("above") > 0f)
        assertTrue(onNodeWithTag("wide").getBoundsInRoot().right.value <= 600f)
    }

    @Test
    fun `only those on screen are composed, and one in the corner always is`() = runComposeUiTest {
        val state = state()
        val widgets = EditorWidgets()
        show(state, widgets)
        val _ = widgets.addContentWidget(state.document.lineStart(3)) { Box(Modifier.size(20.dp).testTag("content")) }
        val _ = widgets.addOverlayWidget(Alignment.BottomEnd) { Box(Modifier.size(20.dp).testTag("first")) }
        val _ = widgets.addOverlayWidget(Alignment.BottomEnd) { Box(Modifier.size(20.dp).testTag("second")) }
        waitForIdle()
        onAllNodesWithTag("content").assertCountEquals(1)
        assertEquals(top("second") - 20f, top("first"), "stacked")
        val corner = top("second")
        assertTrue(state.execute(EditorCommand.ScrollTo(2000f)))
        waitForIdle()
        onAllNodesWithTag("content").assertCountEquals(0)
        assertEquals(corner, top("second"))
    }

    @Test
    fun `where the text is is known from the first frame, and what holds the keys`() = runComposeUiTest {
        val state = state()
        val widgets = EditorWidgets()
        val areas = ArrayList<Rect>()
        widgets.onPlaced = { areas += widgets.textArea }
        show(state, widgets)
        assertTrue(!areas.last().isEmpty, "${areas.last()}")
        assertEquals((0..9).toList(), widgets.lineTops().map { it.first }.take(10))
        val first = widgets.lineTops().first()
        val target = widgets.targetAt(Offset(areas.last().left + 20f, first.second + 1f))
        assertEquals(0, (target as EditorPointerTarget.Text).line)
        assertEquals(null, widgets.targetAt(Offset(-1f, 0f)))

        assertEquals(false, widgets.textHasKeys)
        onNodeWithTag(EditorTestTags.EDITOR).performClick()
        waitForIdle()
        assertTrue(widgets.textHasKeys)
        assertTrue(state.execute(EditorCommand.ShowCommandPalette))
        waitForIdle()
        assertEquals(false, widgets.textHasKeys)
    }

    @Test
    fun `a zone added above the first line shows at the very top, and further down moves nothing on screen`() = runComposeUiTest {
        val state = state()
        val widgets = EditorWidgets()
        show(state, widgets)
        val _ = widgets.addViewZone(0, above = true) { Box(Modifier.size(50.dp, 60.dp).testTag("first")) }
        waitForIdle()
        onAllNodesWithTag("first").assertCountEquals(1)
        assertTrue(top("first") >= 0f)
        assertEquals(0f, state.viewport.scrollTop)

        val _ = widgets.addContentWidget(state.document.lineStart(30), ContentWidgetPlacement.Exact) {
            Box(Modifier.size(20.dp).testTag("mark"))
        }
        assertTrue(state.execute(EditorCommand.ScrollTo(500f)))
        waitForIdle()
        val before = top("mark")
        val _ = widgets.addViewZone(0, above = true, height = 60.dp) { Box(Modifier) }
        waitForIdle()
        assertEquals(before, top("mark"), 1f)
    }

    @Test
    fun `a whole new text drops what is on the text and keeps the corners`() = runComposeUiTest {
        val state = state()
        val widgets = EditorWidgets()
        val _ = widgets.addViewZone(0) { Box(Modifier.size(20.dp).testTag("zone")) }
        val _ = widgets.addContentWidget(0) { Box(Modifier.size(20.dp).testTag("content")) }
        val _ = widgets.addOverlayWidget { Box(Modifier.size(20.dp).testTag("overlay")) }
        show(state, widgets)
        for (tag in listOf("zone", "content", "overlay")) onAllNodesWithTag(tag).assertCountEquals(1)
        state.loadText("other")
        waitForIdle()
        for (tag in listOf("zone", "content")) onAllNodesWithTag(tag).assertCountEquals(0)
        onAllNodesWithTag("overlay").assertCountEquals(1)
    }

    @Test
    fun `another state shown drops them, and the same one shown again has them where they were`() = runComposeUiTest {
        val first = state()
        val second = state()
        var shown by mutableStateOf<CodeEditorState?>(first)
        val widgets = EditorWidgets()
        setContent { shown?.let { CodeEditorLayout(it, Modifier.size(600.dp, 400.dp), widgets = widgets) } }
        waitForIdle()
        val _ = widgets.addViewZone(0, height = 40.dp) { Box(Modifier.size(20.dp).testTag("zone")) }
        waitForIdle()
        shown = null
        waitForIdle()
        shown = first
        waitForIdle()
        onAllNodesWithTag("zone").assertCountEquals(1)
        shown = second
        waitForIdle()
        onAllNodesWithTag("zone").assertCountEquals(0)
    }

    @Test
    fun `the pointer over one is told as it, and removing it gives the text the focus`() = runComposeUiTest {
        val events = ArrayList<EditorPointerEvent>()
        val state = state()
        val widgets = EditorWidgets()
        val field = TextFieldState()
        show(state, widgets) {
            events += it
            false
        }
        val widget = widgets.addContentWidget(0) { BasicTextField(field, Modifier.size(100.dp, 30.dp).testTag("field")) }
        waitForIdle()
        onNodeWithTag("field").performClick()
        onNodeWithTag("field").performMouseInput { click() }
        waitForIdle()
        assertEquals(EditorPointerTarget.Widget(widget), events.last { it.kind == EditorPointerEvent.Kind.Press }.target)
        assertFalse(state.isFocused)
        widget.remove()
        waitForIdle()
        assertTrue(state.isFocused)
    }

    @Test
    fun `beside a zone the gutter has no line`() = runComposeUiTest {
        val clicks = ArrayList<Int>()
        val state = state()
        val widgets = EditorWidgets()
        val _ = widgets.addViewZone(0, height = 100.dp) { }
        setContent {
            CodeEditorLayout(state, Modifier.size(600.dp, 400.dp), widgets = widgets, onGutterClick = { line, _ -> clicks.add(line) })
        }
        waitForIdle()
        onNodeWithTag(EditorTestTags.GUTTER).performMouseInput {
            click(Offset(width - 12f, 60f))
            click(Offset(width - 12f, 10f))
        }
        waitForIdle()
        assertEquals(listOf(0), clicks)
    }

    @Test
    fun `Page Down goes a view's height, zones and all`() = runComposeUiTest {
        val state = state()
        val widgets = EditorWidgets()
        for (line in 0 until 100) {
            val _ = widgets.addViewZone(state.document.lineStart(line), height = 60.dp) { }
        }
        show(state, widgets)
        val view = checkNotNull(widgets.view)
        val rows = view.pageRows(0, 1)
        assertTrue(rows in 3..6, "a 400 px view holds five lines and their zones, not $rows")
        assertEquals(-1, view.pageRows(0, -1))
    }
}
