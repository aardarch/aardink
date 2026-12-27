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

import com.aardarch.aardink.core.Location
import com.aardarch.aardink.core.TextEdit
import kotlinx.browser.document
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.w3c.dom.HTMLElement
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Models apart from editors: Monaco's createModel, getModel, setModel and saveViewState. */
class WebModelsTest {

    private val mounted = mutableListOf<AardinkEditorHandle>()
    private val containers = mutableListOf<HTMLElement>()
    private val models = mutableListOf<AardinkModelHandle>()

    @AfterTest
    fun tearDown() {
        mounted.forEach(AardinkWeb::dispose)
        models.forEach(AardinkWeb::disposeModel)
        containers.forEach { it.remove() }
    }

    private fun container(): String {
        val div = document.createElement("div") as HTMLElement
        div.id = "aardink-models-test-${containers.size}"
        div.style.width = "600px"
        div.style.height = "400px"
        document.body!!.appendChild(div)
        containers += div
        return div.id
    }

    private fun model(text: String, languageId: String? = null, uri: String? = null) =
        AardinkWeb.createModel(text, languageId, uri).also { models += it }

    private fun mount(model: AardinkModelHandle?) = AardinkWeb.mount(container(), model).also { mounted += it }

    private suspend fun awaitUntil(condition: () -> Boolean) = withContext(Dispatchers.Main) {
        withTimeout(5_000) {
            while (!condition()) delay(16)
        }
    }

    @Test
    fun `a model's language comes from its id, else its uri's extension or name, else plain text`() {
        AardinkWeb.registerLanguage(
            """{ "id": "toy-named", "extensions": [".toy"], "filenames": ["Toyfile"], "grammar": { "tokenizer": { "root": [] } } }""",
        )

        assertEquals("json", model("{}", "json", "file:///a.toy").languageId.value)
        assertEquals("toy-named", model("", uri = "file:///work/b.toy").languageId.value)
        assertEquals("toy-named", model("", uri = "file:///work/Toyfile").languageId.value)
        assertEquals("plaintext", model("", uri = "file:///work/notes").languageId.value)
        assertEquals("plaintext", model("").languageId.value)
    }

    @Test
    fun `a uri names one live model, and is free again once it is disposed`() {
        val first = model("one", uri = "file:///same.txt")
        assertFailsWith<IllegalArgumentException> { AardinkWeb.createModel("two", null, "file:///same.txt") }
        assertSame(first, AardinkWeb.modelByUri("file:///same.txt"))

        AardinkWeb.disposeModel(first)
        assertTrue(AardinkWeb.isModelDisposed(first))
        assertNull(AardinkWeb.modelByUri("file:///same.txt"))
        assertEquals("two", AardinkWeb.getModelValue(model("two", uri = "file:///same.txt")))
    }

    @Test
    fun `an unnamed model gets an inmemory uri of its own, and the list holds models in the order made`() {
        val a = model("a")
        val b = model("b")
        assertTrue(a.uri.startsWith("inmemory://model/"))
        assertTrue(a.uri != b.uri)
        val listed = AardinkWeb.models()
        assertTrue(listed.indexOf(a) < listed.indexOf(b))
    }

    @Test
    fun `an unnamed model skips an inmemory uri a named model has taken`() {
        val probe = model("")
        val next = probe.uri.substringAfterLast('/').toInt()
        // Creating it takes a number too, so the next unnamed model would be given its uri.
        val taken = model("taken", uri = "inmemory://model/${next + 2}")
        val unnamed = model("unnamed")
        assertNotEquals(taken.uri, unnamed.uri)
        assertSame(taken, AardinkWeb.modelByUri(taken.uri))
        assertSame(unnamed, AardinkWeb.modelByUri(unnamed.uri))
    }

    @Test
    fun `an editor shows a model, edits it, and switches to another, which keeps its own text and history`() {
        val a = model("alpha")
        val b = model("beta")
        val editor = mount(a)
        val events = mutableListOf<String>()
        AardinkWeb.onDidChangeModel(editor) { events += it }

        editor.state.value.applyTextEdits(listOf(TextEdit(0 until 0, "x")))
        assertEquals("xalpha", AardinkWeb.getModelValue(a))

        AardinkWeb.setEditorModel(editor, b)
        assertSame(b, AardinkWeb.editorModel(editor))
        assertEquals("beta", AardinkWeb.getValue(editor))
        assertFalse(b.state.canUndo, "beta has no history of alpha's")
        assertTrue(a.state.canUndo, "alpha keeps its history while not shown")
        val event = Json.parseToJsonElement(events.single()).jsonObject
        assertEquals(a.uri, event["oldModelUrl"]!!.jsonPrimitive.content)
        assertEquals(b.uri, event["newModelUrl"]!!.jsonPrimitive.content)
    }

    @Test
    fun `the model an editor made for itself goes when the editor shows another, one made apart stays`() {
        val editor = AardinkWeb.mount(container(), "own").also { mounted += it }
        val own = assertNotNull(AardinkWeb.editorModel(editor))
        val apart = model("apart")

        AardinkWeb.setEditorModel(editor, apart)
        assertTrue(AardinkWeb.isModelDisposed(own))

        AardinkWeb.setEditorModel(editor, null)
        assertNull(AardinkWeb.editorModel(editor))
        assertFalse(AardinkWeb.isModelDisposed(apart))
    }

    @Test
    fun `a model shows in several editors, each with its own selections, and a disposed one in none`() {
        val shared = model("shared text")
        val first = mount(shared)
        val second = mount(null)
        AardinkWeb.setEditorModel(second, shared)
        val third = mount(shared)
        assertSame(shared, AardinkWeb.editorModel(second))

        AardinkWeb.setSelections(first, listOf(WebSelection(1, 1, 1, 7)))
        AardinkWeb.setSelections(second, listOf(WebSelection(1, 3, 1, 3)))
        assertEquals(7, AardinkWeb.getPosition(first).column)
        assertEquals(3, AardinkWeb.getPosition(second).column)

        // One text and one history.
        AardinkWeb.replaceValue(second, "changed text")
        assertEquals("changed text", AardinkWeb.getValue(first))
        assertTrue(AardinkWeb.undo(third))
        assertEquals("shared text", AardinkWeb.getValue(second))

        // The first to leave takes nothing with it, and its place can be taken again.
        AardinkWeb.dispose(first)
        AardinkWeb.replaceValue(second, "after")
        assertEquals("after", AardinkWeb.getValue(third))
        val fourth = mount(shared)
        assertEquals("after", AardinkWeb.getValue(fourth))

        AardinkWeb.setModelLanguage(shared, "json")
        assertEquals(listOf("json", "json", "json"), listOf(second, third, fourth).map { AardinkWeb.currentOptions(it).language })

        AardinkWeb.disposeModel(shared)
        for (editor in listOf(second, third, fourth)) assertNull(AardinkWeb.editorModel(editor))
        assertFailsWith<IllegalStateException> { AardinkWeb.setEditorModel(second, shared) }
        assertFailsWith<IllegalStateException> { AardinkWeb.mount(container(), shared) }
    }

    @Test
    fun `disposing the model shown leaves its editor with none, which takes no edits`() {
        val shown = model("text")
        val editor = mount(shown)
        var willDispose = 0
        AardinkWeb.onWillDisposeModel(shown) { willDispose++ }

        AardinkWeb.disposeModel(shown)
        AardinkWeb.disposeModel(shown)

        assertEquals(1, willDispose)
        assertNull(AardinkWeb.editorModel(editor))
        assertEquals("null", AardinkWeb.saveViewStateJson(editor))
        AardinkWeb.setValue(editor, "typed")
        assertFalse(AardinkWeb.replaceValue(editor, "replaced"))
        assertEquals("", AardinkWeb.getValue(editor))
    }

    @Test
    fun `a view state brings the selections back after a switch`() = runTest {
        val a = model((1..200).joinToString("\n") { "line $it" })
        val b = model("other")
        val editor = mount(a)
        AardinkWeb.setSelections(editor, listOf(WebSelection(120, 2, 120, 5)))
        val saved = AardinkWeb.saveViewStateJson(editor)
        val root = Json.parseToJsonElement(saved).jsonObject
        assertEquals(120, root["cursorState"]!!.jsonArray.single().jsonObject["positionLineNumber"]!!.jsonPrimitive.int)
        assertTrue(root["viewState"] is JsonObject)
        assertTrue(root["folded"] is JsonArray)

        AardinkWeb.setEditorModel(editor, b)
        AardinkWeb.setEditorModel(editor, a)
        AardinkWeb.setSelections(editor, listOf(WebSelection(1, 1, 1, 1)))
        AardinkWeb.restoreViewStateJson(editor, saved)

        awaitUntil { AardinkWeb.getSelections(editor).single().positionLineNumber == 120 }
        assertEquals(WebSelection(120, 2, 120, 5), AardinkWeb.getSelections(editor).single())
        // Not JSON, or no model: nothing happens.
        AardinkWeb.restoreViewStateJson(editor, "not json")
    }

    @Test
    fun `markers belong to the model, shown or not`() {
        val a = model("alpha")
        val b = model("beta")
        val editor = mount(a)
        AardinkWeb.setModelMarkersJson(
            b,
            "lint",
            """[{ "line": 1, "startColumn": 1, "endColumn": 3, "message": "on beta" }]""",
        )
        assertNull(editor.ownerDiagnostics["lint"], "alpha has none")

        AardinkWeb.setEditorModel(editor, b)
        assertEquals(listOf("on beta"), editor.ownerDiagnostics["lint"]?.map { it.message })
    }

    @Test
    fun `a rename reaching another model applies to both, and to neither when one is no model`() = runTest {
        val elsewhere = model("val name = 1", uri = "file:///b.toyr")
        var target = elsewhere.uri
        AardinkWeb.registerLanguage(
            """{ "id": "toy-rename", "grammar": { "tokenizer": { "root": [] } } }""",
            WebLanguageProviders(
                rename = { _, _, _, newName ->
                    """{ "edits": [
                        { "textEdit": { "range": { "startLineNumber": 1, "startColumn": 1, "endLineNumber": 1, "endColumn": 5 }, "text": "$newName" } },
                        { "resource": "$target", "textEdit": { "range": { "startLineNumber": 1, "startColumn": 5, "endLineNumber": 1, "endColumn": 9 }, "text": "$newName" } }
                    ] }"""
                },
            ),
        )
        val here = model("name()", "toy-rename", "file:///a.toyr")
        val editor = mount(here)
        val service = assertNotNull(editor.languageService)

        val edits = withContext(Dispatchers.Main) { service.rename(here.state.document.snapshot(), 0, "size") }
        assertEquals(listOf(TextEdit(0..3, "size")), edits)
        assertEquals("val size = 1", AardinkWeb.getModelValue(elsewhere))

        target = "file:///nowhere.toyr"
        val none = withContext(Dispatchers.Main) { service.rename(here.state.document.snapshot(), 0, "count") }
        assertTrue(none.isEmpty())
        assertEquals("val size = 1", AardinkWeb.getModelValue(elsewhere))
    }

    @Test
    fun `a host's providers hear which model they are asked about`() = runTest {
        val heard = mutableListOf<String>()
        AardinkWeb.registerLanguage("""{ "id": "toy-asked", "provided": ["hover"], "grammar": { "tokenizer": { "root": [] } } }""") {
                method,
                _,
                argsJson,
            ->
            if (method == "hover") heard += argsJson
            null
        }
        val asked = model("word", "toy-asked", "file:///asked.toya")
        val editor = mount(asked)

        withContext(Dispatchers.Main) { editor.languageService!!.hoverDoc(asked.state.document.snapshot(), 1) }

        val last = Json.parseToJsonElement(heard.single()).jsonArray.last().jsonObject
        assertEquals("file:///asked.toya", last["aardinkModel"]!!.jsonPrimitive.content)
    }

    @Test
    fun `a place in another file goes to the host's opener, with the editor it came from`() {
        val editor = mount(model("text"))
        val opened = mutableListOf<Triple<AardinkEditorHandle, String, String>>()
        AardinkWeb.onOpenEditor { source, uri, range -> opened += Triple(source, uri, range) }
        try {
            AardinkWeb.openEditor(editor, Location("file:///other.kt", IntRange.EMPTY, line = 4, column = 2))
        } finally {
            AardinkWeb.onOpenEditor(null)
        }

        val (source, uri, rangeJson) = opened.single()
        assertSame(editor, source)
        assertEquals("file:///other.kt", uri)
        val range = Json.parseToJsonElement(rangeJson).jsonObject
        assertEquals(5, range["startLineNumber"]!!.jsonPrimitive.int)
        assertEquals(3, range["startColumn"]!!.jsonPrimitive.int)
    }

    @Test
    fun `a diff editor shows two models, and refuses one model on both sides`() {
        val diff = AardinkWeb.mountDiff(container(), "old", "new")
        try {
            val original = model("a\nb")
            val modified = model("a\nc")
            AardinkWeb.diffSetModels(diff, original, modified)
            assertSame(original, AardinkWeb.diffModels(diff).first)
            assertSame(modified, AardinkWeb.diffModels(diff).second)
            assertEquals("a\nc", AardinkWeb.getValue(diff.modified))
            assertFailsWith<IllegalArgumentException> { AardinkWeb.diffSetModels(diff, original, original) }
        } finally {
            AardinkWeb.diffDispose(diff)
        }
    }

    @Test
    fun `a diff follows a side switched in its own editor, and a side whose model is disposed`() {
        val diff = AardinkWeb.mountDiff(container(), "old", "new")
        try {
            val other = model("a\nc")
            AardinkWeb.setEditorModel(diff.modified, other)
            assertSame(other.state, diff.state.modified)
            assertSame(diff.original.state.value, diff.state.original)

            AardinkWeb.disposeModel(other)
            assertNull(AardinkWeb.editorModel(diff.modified))
            assertSame(diff.modified.state.value, diff.state.modified)
        } finally {
            AardinkWeb.diffDispose(diff)
        }
    }

    @Test
    fun `a host's folding provider hears which model it is asked about`() = runTest {
        val heard = mutableListOf<String>()
        AardinkWeb.registerLanguage(
            """{ "id": "toy-folds", "provided": ["foldingRanges"], "grammar": { "tokenizer": { "root": [] } } }""",
        ) { method, _, argsJson ->
            if (method == "foldingRanges") heard += argsJson
            null
        }
        val asked = model("a\nb", "toy-folds", "file:///folds.toyf")

        withContext(Dispatchers.Main) { asked.foldingProvider.requestFoldableRanges(asked.state.document.snapshot()) }

        val last = Json.parseToJsonElement(heard.single()).jsonArray.last().jsonObject
        assertEquals("file:///folds.toyf", last["aardinkModel"]!!.jsonPrimitive.content)
    }
}
