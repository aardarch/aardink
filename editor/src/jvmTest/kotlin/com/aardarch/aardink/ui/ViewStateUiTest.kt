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
@file:OptIn(ExperimentalTestApi::class)

package com.aardarch.aardink.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.EditorViewState
import com.aardarch.aardink.core.FoldRange
import com.aardarch.aardink.core.FoldState
import com.aardarch.aardink.core.FoldingProvider
import com.aardarch.aardink.core.FormattingOptions
import com.aardarch.aardink.core.LanguageService
import com.aardarch.aardink.core.Location
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Several documents behind one layout: view states saved and restored, and what a new state starts with. */
class ViewStateUiTest {

    private val lines = (1..300).joinToString("\n") { "line $it" }

    /** Folds lines 0 to 9 and 20 to 29 of any document. */
    private object TwoFolds : FoldingProvider {
        override fun foldableRanges(document: CodeDocument): List<FoldRange> =
            listOf(FoldRange(0, 9), FoldRange(20, 29)).filter { it.endLine < document.lineCount }
    }

    private class Shown(first: CodeEditorState) {
        var state by mutableStateOf(first)
        val folds = FoldState()
    }

    private fun ComposeUiTest.show(shown: Shown) {
        setContent {
            CodeEditorLayout(
                state = shown.state,
                foldState = shown.folds,
                foldingProvider = TwoFolds,
                modifier = Modifier.size(400.dp, 300.dp),
            )
        }
        waitForIdle()
    }

    private fun ComposeUiTest.foldsKnown(folds: FoldState) = waitUntil(timeoutMillis = 5_000) { folds.foldableRanges.isNotEmpty() }

    @Test
    fun `a view state brings back the scroll, the selections and the folds after another document`() = runComposeUiTest {
        val first = CodeEditorState(lines)
        val second = CodeEditorState("other")
        val shown = Shown(first)
        show(shown)
        foldsKnown(shown.folds)
        runOnIdle {
            assertTrue(shown.folds.foldAt(20))
            first.execute(EditorCommand.ScrollTo(2_000f))
            first.selection = TextRange(100, 104)
        }
        waitForIdle()
        val top = first.viewport.firstVisibleLine
        assertTrue(top > 50, "scrolled well down, at $top")
        val saved = first.saveViewState()
        assertEquals(listOf(TextRange(100, 104)), saved.selections)
        assertEquals(listOf(20), saved.foldedLines)
        assertEquals(top, saved.firstVisibleLine)

        shown.state = second
        waitForIdle()
        assertEquals(0, shown.folds.foldedCount, "the first document's folds are not the second's")
        assertEquals(0, second.viewport.firstVisibleLine)
        assertEquals(saved, first.saveViewState(), "a document no layout shows keeps where it was")

        runOnIdle { first.selection = TextRange(0) }
        shown.state = first
        runOnIdle { first.restoreViewState(saved) }
        foldsKnown(shown.folds)
        waitForIdle()
        assertEquals(top, first.viewport.firstVisibleLine)
        assertEquals(TextRange(100, 104), first.selection)
        assertTrue(shown.folds.isFolded(20))
        assertFalse(shown.folds.isFolded(0))
    }

    @Test
    fun `a view state restored before the layout shows the document applies when it does`() = runComposeUiTest {
        val first = CodeEditorState("a")
        val later = CodeEditorState(lines)
        later.restoreViewState(EditorViewState(listOf(TextRange(3)), firstVisibleLine = 120, foldedLines = listOf(0)))
        val shown = Shown(first)
        show(shown)

        shown.state = later
        foldsKnown(shown.folds)
        waitForIdle()
        assertEquals(120, later.viewport.firstVisibleLine)
        assertEquals(TextRange(3), later.selection)
        assertTrue(shown.folds.isFolded(0), "folded once the provider reported the range")
    }

    @Test
    fun `a state no layout has shown saves the top of the document`() {
        val state = CodeEditorState("a\nb")
        state.selection = TextRange(2)
        assertEquals(EditorViewState(listOf(TextRange(2))), state.saveViewState())
    }

    @Test
    fun `the focus stays in the editor when it shows another document`() = runComposeUiTest {
        val first = CodeEditorState("one")
        val second = CodeEditorState("two")
        val shown = Shown(first)
        show(shown)
        onNodeWithTag(EditorTestTags.EDITOR).requestFocus()
        waitForIdle()
        assertTrue(first.isFocused)

        shown.state = second
        waitUntil(timeoutMillis = 5_000) { second.isFocused }
        assertFalse(first.isFocused)
    }

    /** Defines everything at line 1, column 4 of `file:///Main.kt`, by place alone. */
    private object ByPlace : LanguageService {
        override suspend fun definition(document: CodeDocument, offset: Int): Location? =
            Location("file:///Main.kt", IntRange.EMPTY, line = 1, column = 4)

        override suspend fun completions(document: CodeDocument, cursorOffset: Int) = emptyList<com.aardarch.aardink.core.CompletionItem>()

        override suspend fun diagnostics(document: CodeDocument) = emptyList<com.aardarch.aardink.core.Diagnostic>()

        override suspend fun hoverDoc(document: CodeDocument, offset: Int): com.aardarch.aardink.core.HoverDoc? = null

        override fun autoClose(document: CodeDocument, offset: Int, charTyped: Char): String? = null

        override fun smartIndent(document: CodeDocument, lineIndex: Int, options: FormattingOptions): String = ""

        override suspend fun format(document: CodeDocument, options: FormattingOptions): String = document.text
    }

    private fun ComposeUiTest.goToDefinition(state: CodeEditorState, opened: MutableList<Location>) {
        state.computeDispatcher = Dispatchers.Unconfined
        setContent {
            CodeEditorLayout(
                state = state,
                languageService = ByPlace,
                onNavigateToLocation = { opened += it },
                modifier = Modifier.size(400.dp, 300.dp),
            )
        }
        waitForIdle()
        onNodeWithTag(EditorTestTags.EDITOR).requestFocus()
        onNodeWithTag(EditorTestTags.EDITOR).performKeyInput { pressKey(Key.F12) }
        waitForIdle()
    }

    @Test
    fun `a location with the document's own uri is shown here, by line and column`() = runComposeUiTest {
        val state = CodeEditorState("fun main() {\nval answer = 42\n}", uri = "file:///Main.kt")
        val opened = mutableListOf<Location>()
        goToDefinition(state, opened)
        assertEquals(emptyList(), opened)
        assertEquals(TextRange(17, 23), state.selection, "the word at line 1, column 4")
    }

    @Test
    fun `a location with another uri still goes to the host`() = runComposeUiTest {
        val state = CodeEditorState("fun main() {\nval answer = 42\n}", uri = "file:///Other.kt")
        val opened = mutableListOf<Location>()
        goToDefinition(state, opened)
        assertEquals(listOf(Location("file:///Main.kt", IntRange.EMPTY, line = 1, column = 4)), opened)
    }
}
