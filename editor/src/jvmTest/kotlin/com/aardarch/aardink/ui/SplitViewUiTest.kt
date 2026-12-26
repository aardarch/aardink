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
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.EditorCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The 0.17 spike's step V2 (docs/spikes/0.17-host-surfaces.md): one document in two layouts. */
@OptIn(ExperimentalTestApi::class)
class SplitViewUiTest {

    @Test
    fun `two layouts of one document scroll, focus and take commands on their own`() = runComposeUiTest {
        val a = CodeEditorState(
            initialText = (0 until 300).joinToString("\n") { "word $it" },
            tokenizeDebounceMs = 0,
            scope = CoroutineScope(Dispatchers.Unconfined),
        ).apply { computeDispatcher = Dispatchers.Unconfined }
        val b = a.openView()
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

    @Test
    fun `the occurrences of each view's caret are put on the one document`() = runComposeUiTest {
        val a = CodeEditorState("alpha beta alpha beta", tokenizeDebounceMs = 0, scope = CoroutineScope(Dispatchers.Unconfined))
            .apply { computeDispatcher = Dispatchers.Unconfined }
        val b = a.openView()
        a.selection = TextRange(1)
        b.selection = TextRange(7)
        val options = EditorOptions(occurrencesHighlight = true)
        setContent {
            Column {
                CodeEditorLayout(state = a, options = options, modifier = Modifier.size(600.dp, 200.dp))
                CodeEditorLayout(state = b, options = options, modifier = Modifier.size(600.dp, 200.dp))
            }
        }
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        // What the build has to change: one owner on a shared document, so the last view to ask wins in both.
        val shown = a.decorations(OCCURRENCES_OWNER)
        assertEquals(2, shown.size)
        assertEquals(shown, b.decorations(OCCURRENCES_OWNER))
        println("V2 occurrences shown in both views: ${a.decorations(OCCURRENCES_OWNER).map { it.range }}")
    }
}
