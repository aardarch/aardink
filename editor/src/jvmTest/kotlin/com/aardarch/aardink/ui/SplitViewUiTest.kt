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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.ExperimentalAardinkApi
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.CompletionItem
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.DocumentSymbol
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.FormattingOptions
import com.aardarch.aardink.core.HoverDoc
import com.aardarch.aardink.core.LanguageService
import com.aardarch.aardink.core.TextEdit
import com.aardarch.aardink.core.Token
import com.aardarch.aardink.core.TokenType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The 0.17 spike's step V2 (docs/spikes/0.17-host-surfaces.md): one document in two layouts. */
@OptIn(ExperimentalTestApi::class, ExperimentalAardinkApi::class)
class SplitViewUiTest {

    @Test
    fun `two layouts of one document scroll, focus and take commands on their own`() = runComposeUiTest {
        val a = CodeEditorState(
            initialText = (0 until 300).joinToString("\n") { "word $it" },
            tokenizeDebounceMs = 0,
            scope = CoroutineScope(Dispatchers.Unconfined),
        ).apply { computeDispatcher = Dispatchers.Unconfined }
        val b = a.createView()
        setContent {
            Column {
                CodeEditorLayout(state = a, modifier = Modifier.size(600.dp, 300.dp))
                CodeEditorLayout(state = b, modifier = Modifier.size(600.dp, 300.dp))
            }
        }
        waitForIdle()
        val editors = onAllNodesWithTag(EditorTestTags.EDITOR)
        runOnIdle { assertTrue(b.execute(EditorCommand.ScrollTo(2_000f))) }
        waitForIdle()
        assertEquals(0f, a.viewport.scrollTop)
        assertEquals(2_000f, b.viewport.scrollTop)

        editors[1].requestFocus()
        waitForIdle()
        assertFalse(a.isFocused)
        assertTrue(b.isFocused)
        runOnIdle { b.selection = TextRange(b.document.lineStart(120)) }
        waitForIdle()
        val top = b.viewport.firstVisibleLine
        editors[0].requestFocus()
        editors[0].performTextInput("new\n")
        waitForIdle()
        assertTrue(a.text.startsWith("new\nword 0"))
        assertEquals(b.document.lineStart(121), b.selection.end)
        assertEquals(top + 1, b.viewport.firstVisibleLine, "the other view keeps its text in place")
        assertEquals(0, a.viewport.firstVisibleLine)
    }

    private fun ComposeUiTest.settle() {
        waitForIdle()
        mainClock.advanceTimeBy(2_000)
        waitForIdle()
    }

    private fun state(text: String) = CodeEditorState(text, tokenizeDebounceMs = 0, scope = CoroutineScope(Dispatchers.Unconfined))
        .apply { computeDispatcher = Dispatchers.Unconfined }

    /** Marks each "alpha" as a problem and a keyword, and counts what it is asked. */
    private class Service : LanguageService {
        var diagnosticsAsked = 0
        var tokensAsked = 0
        var symbolsAsked = 0

        override suspend fun completions(document: CodeDocument, cursorOffset: Int): List<CompletionItem> = emptyList()

        override fun smartIndent(document: CodeDocument, lineIndex: Int, options: FormattingOptions): String = ""

        override fun autoClose(document: CodeDocument, offset: Int, charTyped: Char): String? = null

        override suspend fun hoverDoc(document: CodeDocument, offset: Int): HoverDoc? = null

        override suspend fun format(document: CodeDocument, options: FormattingOptions): String = document.text

        override suspend fun diagnostics(document: CodeDocument): List<Diagnostic> {
            diagnosticsAsked++
            return listOf(Diagnostic(0..4, "first word", DiagnosticSeverity.Error))
        }

        override suspend fun documentSymbols(document: CodeDocument): List<DocumentSymbol> {
            symbolsAsked++
            return emptyList()
        }

        override suspend fun semanticTokens(document: CodeDocument): List<Token> {
            tokensAsked++
            return listOf(Token(0, 5, TokenType.Keyword))
        }
    }

    @Test
    fun `each view highlights the occurrences of its own caret`() = runComposeUiTest {
        val a = state("alpha beta alpha beta")
        val b = a.createView()
        a.selection = TextRange(1)
        b.selection = TextRange(7)
        val options = EditorOptions(occurrencesHighlight = true)
        setContent {
            Column {
                CodeEditorLayout(state = a, options = options, modifier = Modifier.size(600.dp, 200.dp))
                CodeEditorLayout(state = b, options = options, modifier = Modifier.size(600.dp, 200.dp))
            }
        }
        settle()
        assertEquals(listOf(0..4, 11..15), a.shownDecorations.map { it.range })
        assertEquals(listOf(6..9, 17..20), b.shownDecorations.map { it.range })
        assertEquals(emptyList(), a.hostDecorations)
    }

    @Test
    fun `one view asks the service and both hear, and the other takes over`() = runComposeUiTest {
        val a = state("alpha beta")
        val b = a.createView()
        val service = Service()
        val heard = ArrayList<String>()
        val options = EditorOptions(semanticHighlighting = true)
        var first by mutableStateOf(true)
        setContent {
            Column {
                val size = Modifier.size(600.dp, 200.dp)
                if (first) CodeEditorLayout(a, size, options, service, onDiagnosticsChange = { heard += "a${it.size}" })
                CodeEditorLayout(b, size, options, service, onDiagnosticsChange = { heard += "b${it.size}" })
            }
        }
        settle()
        assertEquals(listOf(1, 1, 1), listOf(service.diagnosticsAsked, service.tokensAsked, service.symbolsAsked))
        assertEquals(listOf("a1", "b1"), heard.sorted())
        first = false
        settle()
        val asked = service.diagnosticsAsked
        b.applyTextEdits(listOf(TextEdit(0 until 0, "x")))
        settle()
        assertEquals(asked + 1, service.diagnosticsAsked)
        assertEquals("b1", heard.last())
    }

    @Test
    fun `turning semantic highlighting off in one view leaves the other's`() = runComposeUiTest {
        val a = state("alpha beta")
        val b = a.createView()
        val service = Service()
        var on by mutableStateOf(true)
        setContent {
            Column {
                val size = Modifier.size(600.dp, 200.dp)
                CodeEditorLayout(a, size, EditorOptions(semanticHighlighting = on), service)
                CodeEditorLayout(b, size, EditorOptions(semanticHighlighting = true), service)
            }
        }
        settle()
        on = false
        settle()
        assertEquals(1, a.semanticStore?.lineTokens(0)?.size)
    }

    @Test
    fun `two layouts that each pass a list of diagnostics settle on the last`() = runComposeUiTest {
        val a = state("alpha beta")
        val b = a.createView()
        val lists = List(2) { listOf(Diagnostic(it..it, "problem $it", DiagnosticSeverity.Error)) }
        setContent {
            Column {
                CodeEditorLayout(a, Modifier.size(600.dp, 200.dp), diagnostics = lists[0])
                CodeEditorLayout(b, Modifier.size(600.dp, 200.dp), diagnostics = lists[1])
            }
        }
        settle()
        assertEquals(lists[1], a.shared.diagnosticsTracker.diagnostics)
    }

    @Test
    fun `closing the first state closes nothing`() {
        val a = state("alpha")
        val b = a.createView()
        a.closeView()
        b.closeView()
        assertEquals(listOf(a), a.shared.views)
    }
}
