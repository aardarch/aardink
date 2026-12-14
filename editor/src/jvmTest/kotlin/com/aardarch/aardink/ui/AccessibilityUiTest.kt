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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.CompletionItem
import com.aardarch.aardink.core.CompletionKind
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.FindReplaceState
import com.aardarch.aardink.core.FormattingOptions
import com.aardarch.aardink.core.HoverDoc
import com.aardarch.aardink.core.LanguageService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tab focus mode, the screen-reader mode's live region and what the text node says in it. */
class AccessibilityUiTest {

    private val lines = (1..60).joinToString("\n") { "line $it" }

    private fun ComposeUiTest.keys(block: KeyInjectionScope.() -> Unit) {
        onNodeWithTag(EditorTestTags.EDITOR).performKeyInput(block)
        waitForIdle()
    }

    /** The editor with a text field after it, the next thing Tab can reach. */
    private fun ComposeUiTest.showWithField(state: CodeEditorState, options: EditorOptions) {
        setContent {
            Column {
                CodeEditorLayout(state = state, options = options, modifier = Modifier.size(600.dp, 300.dp))
                BasicTextField(rememberTextFieldState(), Modifier.testTag("after").size(200.dp, 40.dp))
            }
        }
        waitForIdle()
        onNodeWithTag(EditorTestTags.EDITOR).requestFocus()
        waitForIdle()
    }

    private fun ComposeUiTest.announced(): String? = onNodeWithTag(EditorTestTags.ANNOUNCEMENTS)
        .fetchSemanticsNode().config.getOrElseNullable(SemanticsProperties.ContentDescription) { null }?.single()?.trimEnd(' ')

    private fun ComposeUiTest.textNodeState(): String = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText))
        .fetchSemanticsNode().config[SemanticsProperties.StateDescription]

    @Test
    fun `with tab focus mode tab leaves the editor and types nothing`() = runComposeUiTest {
        val state = CodeEditorState("abc")
        showWithField(state, EditorOptions(tabFocusMode = true))
        keys { pressKey(Key.Tab) }
        assertEquals("abc", state.text)
        onNodeWithTag("after").assertIsFocused()
    }

    @Test
    fun `ctrl m switches tab focus mode and says so`() = runComposeUiTest {
        val state = CodeEditorState("abc")
        showWithField(state, EditorOptions())
        state.selection = TextRange(0)
        keys { pressKey(Key.Tab) }
        assertEquals("    abc", state.text, "Tab indents while the mode is off")
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.M) } }
        assertEquals("Tab moves focus", announced())
        keys { pressKey(Key.Tab) }
        assertEquals("    abc", state.text)
        onNodeWithTag("after").assertIsFocused()
        onNodeWithTag(EditorTestTags.EDITOR).requestFocus()
        waitForIdle()
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.M) } }
        assertEquals("Tab inserts a tab", announced())
        keys { pressKey(Key.Tab) }
        onNodeWithTag("after").assertIsNotFocused()
    }

    @Test
    fun `a jump to another line is announced with its text in the screen-reader mode`() = runComposeUiTest {
        val state = CodeEditorState(lines)
        val problem = Diagnostic(state.document.lineStart(39)..state.document.lineStart(39) + 3, "boom", DiagnosticSeverity.Error)
        setContent {
            CodeEditorLayout(
                state = state,
                options = EditorOptions(accessibilitySupport = AccessibilitySupport.On),
                diagnostics = listOf(problem),
                modifier = Modifier.size(600.dp, 300.dp),
            )
        }
        waitForIdle()
        state.selection = TextRange(state.document.lineStart(39))
        waitForIdle()
        assertEquals("Line 40: line 40, error: boom", announced())
        assertEquals("Line 40 of 60, error: boom", textNodeState())
        state.selection = TextRange(state.document.lineStart(40))
        waitForIdle()
        assertEquals("Line 40: line 40, error: boom", announced(), "a move of one line is the reader's to say")
    }

    @Test
    fun `without the mode nothing is announced and the text node is as before`() = runComposeUiTest {
        val state = CodeEditorState(lines)
        val problem = Diagnostic(0..3, "boom", DiagnosticSeverity.Error)
        setContent {
            CodeEditorLayout(
                state = state,
                options = EditorOptions(accessibilitySupport = AccessibilitySupport.Off),
                diagnostics = listOf(problem),
                modifier = Modifier.size(600.dp, 300.dp),
            )
        }
        waitForIdle()
        state.selection = TextRange(state.document.lineStart(39))
        waitForIdle()
        assertEquals(null, announced())
        state.selection = TextRange(0)
        waitForIdle()
        assertEquals("Line 1 of 60", textNodeState())
    }

    @Test
    fun `announce line status says the line, the column and the problems, whatever the mode`() = runComposeUiTest {
        val state = CodeEditorState("abc\ndef")
        setContent {
            CodeEditorLayout(
                state = state,
                options = EditorOptions(accessibilitySupport = AccessibilitySupport.Off),
                diagnostics = listOf(Diagnostic(4..5, "bad", DiagnosticSeverity.Warning)),
                modifier = Modifier.size(600.dp, 300.dp),
            )
        }
        waitForIdle()
        state.selection = TextRange(6)
        waitForIdle()
        assertTrue(state.canExecute(EditorCommand.AnnounceLineStatus))
        runOnIdle { state.execute(EditorCommand.AnnounceLineStatus) }
        waitForIdle()
        assertEquals("Line 2, column 3, warning: bad", announced())
    }

    @Test
    fun `the number of problems is announced once it settles`() = runComposeUiTest {
        val state = CodeEditorState("abc\ndef")
        var diagnostics by mutableStateOf(emptyList<Diagnostic>())
        setContent {
            CodeEditorLayout(
                state = state,
                options = EditorOptions(accessibilitySupport = AccessibilitySupport.On),
                diagnostics = diagnostics,
                modifier = Modifier.size(600.dp, 300.dp),
            )
        }
        waitForIdle()
        diagnostics = listOf(Diagnostic(0..1, "a", DiagnosticSeverity.Error), Diagnostic(4..5, "b", DiagnosticSeverity.Warning))
        waitForIdle()
        mainClock.advanceTimeBy(300)
        assertFalse(announced().orEmpty().contains("error"), "not before it settles")
        mainClock.advanceTimeBy(1200)
        waitForIdle()
        assertEquals("1 error, 1 warning", announced())
    }

    private object Words : LanguageService {
        override val triggerCharacters: Set<Char> = emptySet()

        override suspend fun completions(document: CodeDocument, cursorOffset: Int): List<CompletionItem> =
            listOf("alpha", "beta", "gamma").map { CompletionItem(it, CompletionKind.Keyword, it, detail = "a word") }

        override suspend fun diagnostics(document: CodeDocument): List<Diagnostic> = emptyList()

        override suspend fun hoverDoc(document: CodeDocument, offset: Int): HoverDoc? = null

        override suspend fun format(document: CodeDocument, options: FormattingOptions): String = document.text

        override fun autoClose(document: CodeDocument, offset: Int, charTyped: Char): String? = null

        override fun smartIndent(document: CodeDocument, lineIndex: Int, options: FormattingOptions): String = ""
    }

    @Test
    fun `the completion list is a named list with its selected row, announced in the mode`() = runComposeUiTest {
        val state = CodeEditorState("")
        setContent {
            CodeEditorLayout(
                state = state,
                languageService = Words,
                options = EditorOptions(accessibilitySupport = AccessibilitySupport.On),
                modifier = Modifier.size(600.dp, 400.dp),
            )
        }
        waitForIdle()
        onNodeWithTag(EditorTestTags.EDITOR).requestFocus()
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Spacebar) } }
        val list = onNodeWithTag(EditorTestTags.COMPLETION_LIST, useUnmergedTree = true).fetchSemanticsNode().config
        assertEquals("Suggestions", list[SemanticsProperties.PaneTitle])
        assertEquals(3, list[SemanticsProperties.CollectionInfo].rowCount)
        val selected = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true), useUnmergedTree = true)
        selected.assertCountEquals(1)
        assertEquals(0, selected.fetchSemanticsNodes().single().config[SemanticsProperties.CollectionItemInfo].rowIndex)
        assertEquals("alpha, a word, 1 of 3", announced())
        keys { pressKey(Key.DirectionDown) }
        assertEquals(1, selected.fetchSemanticsNodes().single().config[SemanticsProperties.CollectionItemInfo].rowIndex)
        assertEquals("beta, a word, 2 of 3", announced())
    }

    @Test
    fun `the find panel's glyph chips have names`() = runComposeUiTest {
        val state = CodeEditorState("abc")
        setContent {
            CodeEditorLayout(state = state, findReplaceState = remember { FindReplaceState() }, modifier = Modifier.size(600.dp, 400.dp))
        }
        waitForIdle()
        onNodeWithTag(EditorTestTags.EDITOR).requestFocus()
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.F) } }
        onNodeWithContentDescription("Match case").assertExists()
        onNodeWithContentDescription("Match whole word").assertExists()
        onNodeWithContentDescription("Use regular expression").assertExists()
    }
}
