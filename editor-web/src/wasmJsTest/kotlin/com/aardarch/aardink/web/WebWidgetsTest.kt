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

import com.aardarch.aardink.core.EditorCommand
import kotlinx.browser.document
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.w3c.dom.HTMLElement
import org.w3c.dom.get
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The page's own elements over the editor, and what is at a point. */
class WebWidgetsTest {

    private val container = element().also {
        it.id = "aardink-widgets-test"
        it.style.width = "600px"
        it.style.height = "400px"
        document.body!!.appendChild(it)
    }
    private val text = (1..100).joinToString("\n") { "line $it" }
    private val editor = AardinkWeb.mount(container.id, text)

    @AfterTest
    fun tearDown() {
        AardinkWeb.dispose(editor)
        container.remove()
    }

    private fun element() = document.createElement("div") as HTMLElement

    private suspend fun awaitUntil(what: String, condition: () -> Boolean) = withContext(Dispatchers.Main) {
        try {
            withTimeout(5_000) { while (!condition()) delay(16) }
        } catch (e: Exception) {
            throw AssertionError("$what: ${e.message}")
        }
    }

    private val HTMLElement.shown get() = isConnected && style.visibility == "visible"
    private val HTMLElement.top get() = getBoundingClientRect().top - container.getBoundingClientRect().top
    private val row = 20.0

    private fun targetAt(x: Double, y: Double): JsonObject? = Json.parseToJsonElement(AardinkWeb.targetAtJson(editor, x, y)) as? JsonObject
    private fun typeAt(x: Double, y: Double): Int? = targetAt(x, y)?.get("type")?.jsonPrimitive?.int

    @Test
    fun `a zone's element is under its line and moves with it`() = runTest {
        val zone = element()
        val id = AardinkWeb.addViewZone(editor, zone, 2, height = 50.0, lines = 1.0)
        awaitUntil("shown") { zone.shown }
        val top = zone.top
        assertEquals(50, zone.offsetHeight)
        assertTrue(zone.offsetWidth > 300)
        assertEquals(8, typeAt(300.0, top + 25))
        assertEquals("""{"viewZoneId":"$id","afterLineNumber":2}""", targetAt(300.0, top + 25)!!["detail"].toString())

        AardinkWeb.executeEdits(editor, listOf(WebEdit(WebRange(1, 1, 1, 1), "new\n")))
        awaitUntil("a line down") { abs(zone.top - top - row) < 1 }

        AardinkWeb.layoutViewZone(editor, id, 0, height = null, lines = 2.0)
        awaitUntil("over the first line, two lines high") { abs(zone.top - (top - 2 * row)) < 1 && zone.offsetHeight == 40 }

        AardinkWeb.setScrollTop(editor, 400.0)
        awaitUntil("scrolled away") { !zone.shown }
        AardinkWeb.setScrollTop(editor, 0.0)
        awaitUntil("back") { zone.shown }

        AardinkWeb.setValue(editor, text)
        awaitUntil("kept through setValue") { zone.shown && AardinkWeb.getScrollHeight(editor) >= 100 * row + 40 }

        AardinkWeb.removeViewZone(editor, id)
        assertTrue(!zone.isConnected)
        awaitUntil("its room gone") { abs(AardinkWeb.getScrollHeight(editor) - 100 * row) < 10 }
    }

    @Test
    fun `a content widget is as large as its element, at its place, and hides`() = runTest {
        val widget = element().also {
            it.style.width = "80px"
            it.style.height = "30px"
        }
        AardinkWeb.setContentWidget(editor, "tip", widget, 3, 2, "below")
        awaitUntil("shown") { widget.shown && widget.top > 2 * row }
        val top = widget.top
        assertEquals(9, typeAt(widget.getBoundingClientRect().left - container.getBoundingClientRect().left + 5, top + 5))

        AardinkWeb.setContentWidget(editor, "tip", widget, 5, 2, "below")
        awaitUntil("moved") { widget.shown && abs(widget.top - top - 2 * row) < 1 }
        AardinkWeb.setContentWidget(editor, "tip", widget, 1, 1, "")
        awaitUntil("hidden") { !widget.shown }
        AardinkWeb.removeContentWidget(editor, "tip")
        assertTrue(!widget.isConnected)
    }

    @Test
    fun `widgets outlive a change of model and zones do not`() = runTest {
        val zone = element()
        val widget = element().also { it.style.width = "80px" }
        val corner = element().also { it.style.width = "80px" }
        AardinkWeb.addViewZone(editor, zone, 1, 20.0, 1.0)
        AardinkWeb.setContentWidget(editor, "tip", widget, 2, 1, "exact")
        AardinkWeb.setOverlayWidget(editor, "corner", corner, "topRight")
        awaitUntil("shown") { zone.shown && widget.shown && corner.shown }

        val other = AardinkWeb.createModel(text)
        AardinkWeb.setEditorModel(editor, other)
        assertTrue(!zone.isConnected)
        awaitUntil("widgets back") { widget.shown && corner.shown }
        AardinkWeb.disposeModel(other)
    }

    @Test
    fun `glyphs are beside their lines, by class and by element`() = runTest {
        awaitUntil("text") { typeAt(300.0, 5.0) == 6 || typeAt(300.0, 5.0) == 7 }
        val range = """{ "startLineNumber": 2, "startColumn": 1, "endLineNumber": 3, "endColumn": 3 }"""
        AardinkWeb.setDecorationsJson(editor, "marks", """[{ "range": $range, "options": { "glyphMarginClassName": "stop" } }]""")
        fun stops() = container.getElementsByClassName("stop").let { found ->
            (0 until found.length).map { found[it] as HTMLElement }.filter { it.shown }
        }
        awaitUntil("a class on two lines") { stops().size == 2 }
        val tops = stops().map { it.top }.sorted()
        assertTrue(abs(tops[1] - tops[0] - row) < 1, "$tops")
        awaitUntil("the lane open") { typeAt(5.0, tops[0] + 5) == 2 }

        AardinkWeb.executeEdits(editor, listOf(WebEdit(WebRange(1, 1, 1, 1), "new\n")))
        awaitUntil("moved with the text") { stops().map { it.top }.sorted().let { it.size == 2 && abs(it[0] - tops[0] - row) < 1 } }
        AardinkWeb.setDecorationsJson(editor, "marks", "[]")
        awaitUntil("gone") { stops().isEmpty() }

        val node = element()
        AardinkWeb.setGlyphMarginWidget(editor, "run", node, 2)
        awaitUntil("a widget") { node.shown && abs(node.top - tops[0]) < 1 }
        AardinkWeb.setValue(editor, text)
        awaitUntil("kept through setValue") { node.shown && AardinkWeb.getValue(editor) == text }
        AardinkWeb.removeGlyphMarginWidget(editor, "run")
        assertTrue(!node.isConnected)
    }

    @Test
    fun `what is at a point is told apart as Monaco does`() = runTest {
        awaitUntil("text") { typeAt(300.0, 5.0) == 7 }
        assertEquals("""{"lineNumber":1,"column":7}""", targetAt(300.0, 5.0)!!["position"].toString())
        assertEquals("null", AardinkWeb.targetAtJson(editor, -1.0, 5.0))
        assertEquals("null", AardinkWeb.targetAtJson(editor, 5.0, 4000.0))
        assertTrue(typeAt(1.0, 15.0) in setOf(3, 4))
    }

    @Test
    fun `monaco's ids run the new commands, and labels follow the locale`() {
        for ((id, command) in listOf(
            "editor.action.quickCommand" to EditorCommand.ShowCommandPalette,
            "editor.action.moveLinesDownAction" to EditorCommand.MoveLines(down = true),
            "editor.action.copyLinesUpAction" to EditorCommand.CopyLines(down = false),
            "deleteWordLeft" to EditorCommand.DeleteWord(forward = false),
            "editor.action.insertCursorBelow" to EditorCommand.AddCursor(below = true),
            "editor.action.addSelectionToNextFindMatch" to EditorCommand.AddNextOccurrence,
        )) {
            assertEquals(command, MonacoActions.command(id))
            assertNotNull(AardinkWeb.actionLabel(editor, id), id)
        }
        val english = AardinkWeb.actionLabel(editor, "undo")
        AardinkWeb.patchOptions(editor, """{ "locale": "sv" }""")
        assertTrue(AardinkWeb.actionLabel(editor, "undo") != english)
        assertNull(AardinkWeb.actionLabel(editor, "no.such.action"))
        AardinkWeb.setPosition(editor, 1, 1)
        assertTrue(AardinkWeb.trigger(editor, "editor.action.deleteLines"))
        assertEquals("line 2", AardinkWeb.getValue(editor).lineSequence().first())
    }
}
