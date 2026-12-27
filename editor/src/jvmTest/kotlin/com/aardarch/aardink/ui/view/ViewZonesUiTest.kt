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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.ExperimentalAardinkApi
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.ui.CodeEditorLayout
import com.aardarch.aardink.ui.EditorTestTags
import com.aardarch.aardink.ui.EditorWidget
import com.aardarch.aardink.ui.EditorWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.TimeSource

/**
 * View zones ([EditorWidgets.addViewZone]), and the 0.17 spike's steps S and F
 * (docs/spikes/0.17-host-surfaces.md): zones composed in the real editor, what they cost a frame, and who has the focus when one of them holds a text field.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class, ExperimentalAardinkApi::class)
class ViewZonesUiTest {

    private val lineCount = 300

    private fun state(lines: Int = lineCount) = CodeEditorState(
        initialText = (0 until lines).joinToString("\n") { "line $it" },
        tokenizeDebounceMs = 0,
        scope = CoroutineScope(Dispatchers.Unconfined),
    ).apply { computeDispatcher = Dispatchers.Unconfined }

    private class Zone(val offset: Int, val height: Dp, val content: @Composable () -> Unit)

    private fun CodeEditorState.zoneAt(line: Int, height: Dp = Dp.Unspecified, content: @Composable () -> Unit) =
        Zone(document.lineStart(line), height, content)

    /** Zones above lines of a document, and the view that shows them. */
    private class Zones(private val initial: (CodeEditorState) -> List<Zone>) {
        val widgets = EditorWidgets()
        var added: List<EditorWidget> = emptyList()
        val view get() = widgets.view

        fun addTo(state: CodeEditorState) {
            added = initial(state).map { widgets.addViewZone(it.offset, above = true, height = it.height, content = it.content) }
        }
    }

    private class Field {
        val field = TextFieldState()
        val text get() = field.text.toString()
        var composed = false

        @Composable
        fun Show() {
            DisposableEffect(Unit) {
                composed = true
                onDispose { composed = false }
            }
            BasicTextField(field, Modifier.size(300.dp, 30.dp).testTag(TAG))
        }
    }

    private fun ComposeUiTest.show(state: CodeEditorState, zones: Zones, sessions: MutableList<String> = ArrayList()) {
        zones.addTo(state)
        var next = 0
        setContent {
            InterceptPlatformTextInput(
                interceptor = { request, handler ->
                    val id = next++
                    sessions += "start $id ${request.javaClass.simpleName}"
                    try {
                        handler.startInputMethod(request)
                    } finally {
                        sessions += "end $id"
                    }
                },
            ) {
                CodeEditorLayout(state = state, modifier = Modifier.size(800.dp, 500.dp), widgets = zones.widgets)
            }
        }
        waitForIdle()
    }

    @Test
    fun `a text field in a zone takes the keys and the input session, and a click gives them back`() = runComposeUiTest {
        val field = Field()
        val state = state()
        val before = state.text
        val sessions = ArrayList<String>()
        show(state, Zones { state -> listOf(state.zoneAt(3) { field.Show() }) }, sessions)
        val editor = onNodeWithTag(EditorTestTags.EDITOR)
        editor.requestFocus()
        waitForIdle()
        assertTrue(state.isFocused)
        assertEquals(1, sessions.size, "$sessions")

        onNodeWithTag(TAG).performClick()
        waitForIdle()
        onNodeWithTag(TAG).assertIsFocused()
        editor.assertIsNotFocused()
        assertFalse(state.isFocused)
        assertEquals(listOf("end 0"), sessions.filter { it.startsWith("end") }, "the text's session ended: $sessions")
        assertEquals(2, sessions.count { it.startsWith("start") }, "and the field's began: $sessions")
        onNodeWithTag(TAG).performTextInput("comment")
        onNodeWithTag(TAG).performKeyInput {
            pressKey(Key.Backspace)
            pressKey(Key.Enter)
            withKeyDown(Key.CtrlLeft) { pressKey(Key.A) }
            pressKey(Key.Delete)
        }
        waitForIdle()
        assertEquals("", field.text)
        assertEquals(before, state.text, "no key in the field reached the document")
        assertEquals(0, state.selection.end, "nor moved its caret")

        editor.performMouseInput { click(androidx.compose.ui.geometry.Offset(60f, 12f)) }
        waitForIdle()
        editor.assertIsFocused()
        assertEquals(listOf("end 0", "end 1"), sessions.filter { it.startsWith("end") }, "$sessions")
        assertEquals(3, sessions.count { it.startsWith("start") }, "$sessions")
        editor.performTextInput("x")
        waitForIdle()
        assertEquals(before.length + 1, state.document.length)
        assertEquals("", field.text)
    }

    @Test
    fun `a zone's node is beside the text's, whose text does not hold it`() = runComposeUiTest {
        val field = Field().apply { field.setTextAndPlaceCursorAtEnd("in the zone") }
        show(state(), Zones { state -> listOf(state.zoneAt(3) { field.Show() }) })
        val editor = onNodeWithTag(EditorTestTags.EDITOR).fetchSemanticsNode()
        fun SemanticsNode.holds(id: Int): Boolean = this.id == id || children.any { it.holds(id) }
        val inZone = onNodeWithTag(TAG).fetchSemanticsNode()
        assertFalse(editor.holds(inZone.id), "the field is not under the text's node")
        assertFalse(assertNotNull(editor.config.getOrNull(SemanticsProperties.EditableText)).text.contains("zone"))
        assertEquals("in the zone", inZone.config.getOrNull(SemanticsProperties.EditableText)?.text)
    }

    @Test
    fun `the zone with the focus stays composed when scrolled away, and the others do not`() = runComposeUiTest {
        val field = Field()
        val other = Field()
        val state = state()
        val zones =
            Zones { state ->
                listOf(state.zoneAt(3) { field.Show() }, state.zoneAt(6) { Box(Modifier.testTag("other")) { other.composedOnly() } })
            }
        show(state, zones)
        onNodeWithTag(TAG).performClick()
        waitForIdle()
        assertTrue(other.composed)
        val view = checkNotNull(zones.view)
        runOnIdle { view.scroll.scrollToY(3_000f) }
        waitForIdle()
        assertTrue(field.composed, "kept")
        assertFalse(other.composed, "gone")
        onNodeWithTag(TAG).assertIsFocused()
        onNodeWithTag(TAG).performTextInput("far")
        waitForIdle()
        assertEquals("far", field.text)
    }

    @Composable
    private fun Field.composedOnly() {
        DisposableEffect(Unit) {
            composed = true
            onDispose { composed = false }
        }
    }

    @Test
    fun `removing the zone with the focus gives the focus back to the text`() = runComposeUiTest {
        val field = Field()
        val state = state()
        val zones = Zones { state -> listOf(state.zoneAt(3) { field.Show() }) }
        show(state, zones)
        onNodeWithTag(TAG).performClick()
        waitForIdle()
        runOnIdle { zones.added.single().remove() }
        waitForIdle()
        assertFalse(field.composed)
        assertTrue(state.isFocused, "the text has the focus again")
    }

    @Test
    fun `the wheel over a zone scrolls the editor`() = runComposeUiTest {
        val zones = Zones { state -> listOf(state.zoneAt(3, height = 120.dp) { Box(Modifier.height(120.dp).testTag(TAG)) }) }
        show(state(), zones)
        onNodeWithTag(TAG).performMouseInput {
            moveTo(center)
            scroll(1f)
        }
        waitForIdle()
        assertTrue(checkNotNull(zones.view).scroll.scrollY > 0f)
    }

    @Test
    fun `content that grows moves what is below it only`() = runComposeUiTest {
        var tall by mutableStateOf(false)
        val zones = Zones { state -> listOf(state.zoneAt(3) { Box(Modifier.height(if (tall) 90.dp else 30.dp)) }) }
        show(state(), zones)
        val view = checkNotNull(zones.view)
        fun top(line: Int) = checkNotNull(view.frame.find(line)).top - view.frame.scrollY
        val above = top(2)
        val below = top(3)
        tall = true
        waitForIdle()
        assertEquals(above, top(2))
        assertEquals(below + 60f, top(3))
    }

    @Test
    fun `5,000 zones over 100,000 lines compose only those on screen`() = runComposeUiTest {
        val lines = 100_000
        for (count in listOf(0, 5_000)) {
            var composed = 0
            var most = 0
            var total = 0
            val state = state(lines)
            val zones = Zones { state ->
                List(count) { i ->
                    state.zoneAt(i * (lines / count)) {
                        DisposableEffect(Unit) {
                            composed++
                            total++
                            most = maxOf(most, composed)
                            onDispose { composed-- }
                        }
                        Box(Modifier.height((20 + i % 40).dp))
                    }
                }
            }
            showKeyed(state, zones)
            val view = checkNotNull(zones.view)
            repeat(100) {
                runOnIdle { view.scroll.scrollToY(view.scroll.scrollY + 90f) }
                waitForIdle()
            }
            val frames = List(300) {
                val mark = TimeSource.Monotonic.markNow()
                runOnIdle { view.scroll.scrollToY(view.scroll.scrollY + 90f) }
                waitForIdle()
                mark.elapsedNow().inWholeMicroseconds / 1000.0
            }.sorted()
            val jump = List(20) {
                val mark = TimeSource.Monotonic.markNow()
                runOnIdle { view.scroll.scrollToY(100_000f * (it + 1)) }
                waitForIdle()
                mark.elapsedNow().inWholeMicroseconds / 1000.0
            }.sorted()
            val editor = onNodeWithTag(EditorTestTags.EDITOR)
            editor.requestFocus()
            waitForIdle()
            fun keys(text: String) = List(30) {
                val mark = TimeSource.Monotonic.markNow()
                editor.performTextInput(text)
                waitForIdle()
                mark.elapsedNow().inWholeMicroseconds / 1000.0
            }.drop(10).sorted()
            val typed = keys("x")
            val enters = keys("\n")
            println(
                "S1 $count zones: scroll p50 ${frames[150]} p95 ${frames[285]} ms; jump p50 ${jump[10]} max ${jump.last()} ms; " +
                    "key p50 ${typed[10]} max ${typed.last()}; Enter p50 ${enters[10]} max ${enters.last()}; " +
                    "composed at once $most, ever $total",
            )
            assertTrue(most <= 12, "$most zones composed at once")
        }
    }

    private var shownState: CodeEditorState? by mutableStateOf(null)
    private var shownZones: Zones? by mutableStateOf(null)
    private var contentSet = false

    private fun ComposeUiTest.showKeyed(state: CodeEditorState, zones: Zones) {
        zones.addTo(state)
        shownState = state
        shownZones = zones
        if (!contentSet) {
            contentSet = true
            setContent {
                androidx.compose.runtime.key(shownState) {
                    CodeEditorLayout(checkNotNull(shownState), Modifier.size(800.dp, 500.dp), widgets = shownZones?.widgets)
                }
            }
        }
        waitForIdle()
    }

    private companion object {
        const val TAG = "zone-field"
    }
}
