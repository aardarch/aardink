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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeEditorState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `EditorOptions.placeholder` and `EditorOptions.readOnlyMessage`. */
@OptIn(ExperimentalTestApi::class)
class EmptyAndReadOnlyUiTest {

    private fun ComposeUiTest.show(state: CodeEditorState, options: EditorOptions) {
        setContent { CodeEditorLayout(state, Modifier.size(500.dp, 300.dp), options = options) }
        onNodeWithTag(EditorTestTags.EDITOR).performMouseInput { click(Offset(20f, 14f)) }
        waitForIdle()
    }

    private fun ComposeUiTest.messages(count: Int) = onAllNodesWithTag(EditorTestTags.READ_ONLY_MESSAGE).assertCountEquals(count)

    /** Colours on the text's first row, right of the caret. */
    private fun ComposeUiTest.drawn(): Int {
        val pixels = onNodeWithTag(EditorTestTags.EDITOR).captureToImage().toPixelMap()
        val colors = HashSet<Int>()
        for (x in 40 until 200) for (y in 6 until 22) colors += pixels[x, y].hashCode()
        return colors.size
    }

    @Test
    fun `a placeholder shows while the text is empty and is not the text`() = runComposeUiTest {
        val state = CodeEditorState("")
        show(state, EditorOptions(placeholder = "Write a query here", highlightCurrentLine = false))
        assertTrue(drawn() > 1)
        val editor = onNodeWithTag(EditorTestTags.EDITOR)
        assertEquals("", editor.fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text)
        editor.performTextInput("x")
        waitForIdle()
        assertEquals("x", state.text)
        assertEquals(1, drawn())
    }

    @Test
    fun `a refused key says so at the caret, and moving on takes it away`() = runComposeUiTest {
        val state = CodeEditorState("one\ntwo")
        show(state, EditorOptions(readOnly = true))
        val editor = onNodeWithTag(EditorTestTags.EDITOR)
        editor.performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        messages(0)
        editor.performKeyInput { pressKey(Key.Backspace) }
        waitForIdle()
        onNodeWithText(EditorStrings.Default.readOnlyMessage).assertExists()
        editor.performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        messages(0)
        editor.performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        messages(1)
        mainClock.advanceTimeBy(4_000)
        waitForIdle()
        messages(0)
        assertEquals("one\ntwo", state.text)
    }

    @Test
    fun `the host's own words, or none`() = runComposeUiTest {
        val state = CodeEditorState("one")
        show(state, EditorOptions(readOnly = true, readOnlyMessage = ""))
        onNodeWithTag(EditorTestTags.EDITOR).performKeyInput { pressKey(Key.Backspace) }
        waitForIdle()
        messages(0)
    }
}
