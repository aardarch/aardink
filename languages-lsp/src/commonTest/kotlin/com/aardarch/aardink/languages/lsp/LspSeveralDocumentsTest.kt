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
package com.aardarch.aardink.languages.lsp

import com.aardarch.aardink.core.TextEdit
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/** One connection, several documents: each its own `LspLanguageService`, opened, changed and closed on its own. */
class LspSeveralDocumentsTest {

    private val JsonObject.uri: String get() = params["textDocument"]!!.jsonObject["uri"]!!.jsonPrimitive.content

    private val JsonObject.version: Int get() = params["textDocument"]!!.jsonObject["version"]!!.jsonPrimitive.int

    @Test
    fun `each document is opened, changed and closed under its own uri, with its own versions`() = withServer("") {
        serverDeclares("""{"textDocumentSync":2}""")
        val other = LspLanguageService(client, OTHER_URI, "kotlin")
        val mainState = editorState("val a = 1")
        val otherState = editorState("val b = 2")
        service.attach(mainState)
        other.attach(otherState)
        val opened = listOf(nextSent(), nextSent())
        assertEquals(listOf("textDocument/didOpen" to URI, "textDocument/didOpen" to OTHER_URI), opened.map { it.method to it.uri })

        otherState.applyTextEdits(listOf(TextEdit(0 until 0, "x")))
        otherState.applyTextEdits(listOf(TextEdit(0 until 0, "y")))
        mainState.applyTextEdits(listOf(TextEdit(0 until 0, "z")))
        val changed = listOf(nextSent(), nextSent(), nextSent())
        assertEquals(
            listOf(OTHER_URI to 2, OTHER_URI to 3, URI to 2),
            changed.map { it.uri to it.version },
            "a document's versions count its own changes",
        )

        service.didClose()
        val closed = nextSent()
        assertEquals("textDocument/didClose" to URI, closed.method to closed.uri)
        otherState.applyTextEdits(listOf(TextEdit(0 until 0, "w")))
        assertEquals(OTHER_URI to 4, nextSent().let { it.uri to it.version }, "the other document is still followed")
    }

    @Test
    fun `a document hears only the diagnostics published for its own uri`() = withServer("") {
        serverDeclares("""{"textDocumentSync":2}""")
        val other = LspLanguageService(client, OTHER_URI, "kotlin")
        val mainState = editorState("val a = 1")
        val otherState = editorState("val b = 2")
        service.attach(mainState)
        other.attach(otherState)
        nextSent()
        nextSent()

        publish(OTHER_URI, """[{"range":${range(0, 4, 0, 5)},"severity":1,"message":"b is wrong"}]""")
        assertEquals(emptyList(), service.diagnostics(mainState.document).map { it.message })
        assertEquals(listOf("b is wrong"), other.diagnostics(otherState.document).map { it.message })

        publish(URI, """[{"range":${range(0, 4, 0, 5)},"severity":2,"message":"a is odd"}]""")
        assertEquals(listOf("a is odd"), service.diagnostics(mainState.document).map { it.message })
        assertEquals(listOf("b is wrong"), other.diagnostics(otherState.document).map { it.message })
    }
}
