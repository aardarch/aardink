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

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.DiffEditorState
import com.aardarch.aardink.core.EditorCommand
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The accessible diff viewer: one change at a time, as lines a reader hears by kind and number. */
class AccessibleDiffViewerUiTest {

    private val original = (0 until 20).joinToString("\n") { "line $it" }

    /** Line 5 replaced by "five", and line 12 deleted. */
    private val modified = (0 until 20).mapNotNull {
        when (it) {
            5 -> "five"
            12 -> null
            else -> "line $it"
        }
    }.joinToString("\n")

    private fun ComposeUiTest.show(options: DiffEditorOptions = DiffEditorOptions()): DiffEditorState {
        val state = DiffEditorState(
            CodeEditorState(original).also { it.computeDispatcher = Dispatchers.Unconfined },
            CodeEditorState(modified).also { it.computeDispatcher = Dispatchers.Unconfined },
        )
        setContent { CodeDiffEditorLayout(state, Modifier.size(1000.dp, 800.dp), options) }
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) { state.changes.isNotEmpty() }
        waitForIdle()
        return state
    }

    private fun ComposeUiTest.viewerAnnounced(): String? = onAllNodesWithTag(EditorTestTags.ANNOUNCEMENTS, useUnmergedTree = true)
        .fetchSemanticsNodes()
        .mapNotNull { it.config.getOrElseNullable(SemanticsProperties.ContentDescription) { null }?.single() }
        .lastOrNull()?.trimEnd(' ')

    private fun ComposeUiTest.viewerKeys(block: androidx.compose.ui.test.KeyInjectionScope.() -> Unit) {
        onNodeWithTag(EditorTestTags.DIFF_VIEWER).performKeyInput(block)
        waitForIdle()
    }

    @Test
    fun `the lines of a change by kind and number`() {
        val state = DiffEditorState(CodeEditorState(original), CodeEditorState(modified))
        val change = com.aardarch.aardink.core.LineChange(5..5, 5..5, null)
        val lines = diffViewerLines(change, state.original.document, state.modified.document)
        assertEquals(
            listOf("unchanged, line 5: line 4", "removed, line 6: line 5", "added, line 6: five", "unchanged, line 7: line 6"),
            lines.map { EditorStrings.Default.describe(it) },
        )
    }

    @Test
    fun `the viewer opens at the caret's change, moves by line and change, and closes with escape`() = runComposeUiTest {
        val state = show()
        state.modified.selection = TextRange(0)
        runOnIdle { assertTrue(state.modified.execute(EditorCommand.ShowAccessibleDiffViewer)) }
        waitForIdle()
        onNodeWithTag(EditorTestTags.DIFF_VIEWER).assertIsFocused()
        val viewer = onNodeWithTag(EditorTestTags.DIFF_VIEWER, useUnmergedTree = true).fetchSemanticsNode().config
        assertEquals("Accessible diff viewer", viewer[SemanticsProperties.PaneTitle])
        assertEquals("Change 1 of 2, unchanged, line 5: line 4", viewerAnnounced())
        viewerKeys { pressKey(Key.DirectionDown) }
        assertEquals("removed, line 6: line 5", viewerAnnounced())
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true), useUnmergedTree = true)
            .fetchSemanticsNodes().single().config[SemanticsProperties.CollectionItemInfo].rowIndex.let { assertEquals(1, it) }
        viewerKeys { pressKey(Key.F7) }
        assertEquals(1, state.viewerChange)
        assertTrue(viewerAnnounced()!!.startsWith("Change 2 of 2, unchanged, line 12: line 11"))
        viewerKeys { withKeyDown(Key.ShiftLeft) { pressKey(Key.F7) } }
        assertEquals(0, state.viewerChange)
        viewerKeys { pressKey(Key.Escape) }
        assertNull(state.viewerChange)
        onNodeWithTag(EditorTestTags.DIFF_VIEWER).assertDoesNotExist()
    }

    @Test
    fun `enter goes to the line in its side`() = runComposeUiTest {
        val state = show()
        state.modified.selection = TextRange(state.modified.document.lineStart(10))
        runOnIdle { state.modified.execute(EditorCommand.ShowAccessibleDiffViewer) }
        waitForIdle()
        assertEquals(1, state.viewerChange, "the change after the caret")
        viewerKeys { pressKey(Key.DirectionDown) } // the deleted line 12
        viewerKeys { pressKey(Key.Enter) }
        assertNull(state.viewerChange)
        assertEquals(TextRange(state.original.document.lineStart(12)), state.original.selection)
        assertTrue(state.original.isFocused)
    }

    @Test
    fun `enter on a deleted line in the inline view goes where the modified text shows it`() = runComposeUiTest {
        val state = show(DiffEditorOptions(renderSideBySide = false))
        state.modified.selection = TextRange(state.modified.document.lineStart(10))
        runOnIdle { state.modified.execute(EditorCommand.ShowAccessibleDiffViewer) }
        waitForIdle()
        viewerKeys { pressKey(Key.DirectionDown) } // the deleted line 12
        assertEquals("removed, line 13: line 12", viewerAnnounced())
        viewerKeys { pressKey(Key.Enter) }
        assertNull(state.viewerChange)
        // Line 12 of the original was deleted above line 12 of the modified text ("line 13").
        assertEquals(TextRange(state.modified.document.lineStart(12)), state.modified.selection)
        assertTrue(state.modified.isFocused)
    }

    @Test
    fun `the buttons and a line's action do what the keys do, for a reader on a touch screen`() = runComposeUiTest {
        val state = show()
        state.modified.selection = TextRange(0)
        runOnIdle { state.modified.execute(EditorCommand.ShowAccessibleDiffViewer) }
        waitForIdle()
        onNodeWithContentDescription("Next change").performClick()
        waitForIdle()
        assertEquals(1, state.viewerChange)
        onNodeWithContentDescription("Previous change").performClick()
        waitForIdle()
        assertEquals(0, state.viewerChange)
        onNodeWithContentDescription("removed, line 6: line 5").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertNull(state.viewerChange)
        assertEquals(TextRange(state.original.document.lineStart(5)), state.original.selection)

        runOnIdle { state.modified.execute(EditorCommand.ShowAccessibleDiffViewer) }
        waitForIdle()
        onNodeWithContentDescription("Close accessible diff viewer").performClick()
        waitForIdle()
        assertNull(state.viewerChange)
        assertTrue(state.modified.isFocused)
    }

    @Test
    fun `the editors under the viewer are hidden from a reader, and the focus leaving it closes it`() = runComposeUiTest {
        val state = show()
        runOnIdle { state.modified.execute(EditorCommand.ShowAccessibleDiffViewer) }
        waitForIdle()
        onAllNodesWithTag(EditorTestTags.EDITOR).assertCountEquals(0)
        // Tab, or anything else, taking the focus to an editor under it.
        runOnIdle { state.original.focusRequests++ }
        waitForIdle()
        assertNull(state.viewerChange)
        assertTrue(state.original.isFocused)
        onAllNodesWithTag(EditorTestTags.EDITOR).assertCountEquals(2)
    }

    @Test
    fun `a layout shown again does not take the focus for a request answered before`() = runComposeUiTest {
        val state = CodeEditorState("abc").also { it.computeDispatcher = Dispatchers.Unconfined }
        val elsewhere = FocusRequester()
        var shown by mutableStateOf(true)
        setContent {
            Column {
                Box(Modifier.size(10.dp).focusRequester(elsewhere).focusable())
                if (shown) CodeEditorLayout(state, Modifier.size(300.dp, 200.dp))
            }
        }
        waitForIdle()
        runOnIdle { state.focusRequests++ }
        waitForIdle()
        assertTrue(state.isFocused)
        runOnIdle { elsewhere.requestFocus() }
        waitForIdle()
        assertFalse(state.isFocused)
        runOnIdle { shown = false }
        waitForIdle()
        runOnIdle { shown = true }
        waitForIdle()
        assertFalse(state.isFocused)
    }
}
