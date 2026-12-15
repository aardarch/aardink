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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.FindReplaceState
import kotlin.test.Test
import kotlin.test.assertTrue

/** The replace row with a language's longer words: the field keeps room to type in. */
@OptIn(ExperimentalTestApi::class)
class FindReplaceLongStringsUiTest {
    private fun ComposeUiTest.show(strings: EditorStrings, width: Dp = 360.dp) {
        val state = FindReplaceState().apply { show(replace = true) }
        setContent {
            CompositionLocalProvider(LocalEditorStrings provides strings) {
                Box(Modifier.width(width)) {
                    FindReplacePanel(state, onNext = {}, onPrev = {}, onReplace = {}, onReplaceAll = {}, onClose = {})
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.bounds(tag: String): DpRect = onNodeWithTag(tag).getBoundsInRoot()

    @Test
    fun englishKeepsTheButtonsBesideTheField() = runComposeUiTest {
        show(EditorStrings.Default)
        val field = bounds(EditorTestTags.REPLACE_FIELD)
        val replace = bounds(EditorTestTags.REPLACE_BUTTON)
        val all = bounds(EditorTestTags.REPLACE_ALL_BUTTON)
        assertTrue(replace.left >= field.right && all.left >= replace.right, "one line: $field $replace $all")
        assertTrue(replace.top < field.bottom, "beside the field: $field $replace")
    }

    @Test
    fun longWordsGoUnderTheFieldAndTheFieldTakesTheRow() = runComposeUiTest {
        val long = object : EditorStrings() {
            override val replaceButton = "Replace the current match with this"
            override val replaceAllButton = "Replace every match in the document"
        }
        show(long)
        val field = bounds(EditorTestTags.REPLACE_FIELD)
        val replace = bounds(EditorTestTags.REPLACE_BUTTON)
        val all = bounds(EditorTestTags.REPLACE_ALL_BUTTON)
        assertTrue(replace.top >= field.bottom && all.top >= field.bottom, "under the field: $field $replace $all")
        assertTrue(field.right - field.left > 300.dp, "the field takes the row: $field")
        assertTrue(all.left >= replace.right, "the buttons in order: $replace $all")
        // A label cut short is still all there for a reader.
        onNodeWithTag(EditorTestTags.REPLACE_ALL_BUTTON, useUnmergedTree = false).assertTextEquals(long.replaceAllButton)
    }

    @Test
    fun aCollapsedPanelStillLaysOut() = runComposeUiTest {
        // A container that collapses, narrower than the gap between the buttons.
        show(EditorStrings.Default, width = 0.dp)
        onNodeWithTag(EditorTestTags.REPLACE_FIELD).assertExists()
    }

    @Test
    fun aPanelNarrowerThanTheGapStillLaysOut() = runComposeUiTest {
        show(EditorStrings.Default, width = 2.dp)
        onNodeWithTag(EditorTestTags.REPLACE_FIELD).assertExists()
    }
}
