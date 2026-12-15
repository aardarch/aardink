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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.DiffEditorState
import com.aardarch.aardink.core.FindReplaceState
import com.aardarch.aardink.core.PlainTextTokenizer
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Under a right-to-left layout direction the code stays left to right (its lines, gutter, minimap,
 * ruler, the two sides of a diff) and the chrome mirrors (§20, right to left).
 */
@OptIn(ExperimentalTestApi::class)
class RightToLeftUiTest {
    // A line that starts with Hebrew, one with only brackets, and an indented one: each is laid out
    // differently as a right-to-left paragraph.
    private val code = "fun main() {\n    val s = \"שלום\"\n    println(s)\n}\nשלום = 1\n"

    private fun pixelsOf(direction: LayoutDirection, content: @Composable () -> Unit): List<Int> {
        var pixels = emptyList<Int>()
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.testTag("shot").size(800.dp, 300.dp)) { content() }
                }
            }
            waitForIdle()
            val map = onNodeWithTag("shot").captureToImage().toPixelMap()
            pixels = List(map.width * map.height) { map[it % map.width, it / map.width].hashCode() }
        }
        return pixels
    }

    private fun assertSameEitherWay(what: String, content: @Composable () -> Unit) {
        val ltr = pixelsOf(LayoutDirection.Ltr, content)
        val rtl = pixelsOf(LayoutDirection.Rtl, content)
        val differing = ltr.indices.count { ltr[it] != rtl[it] }
        assertEquals(0, differing, "$what is drawn otherwise right to left: $differing pixels differ")
    }

    @Test
    fun theEditorsCodeIsDrawnAsItIsLeftToRight() = assertSameEitherWay("the editor") {
        CodeEditorLayout(CodeEditorState(code), options = EditorOptions(showMinimap = true, overviewRuler = true, stickyScroll = true))
    }

    @Test
    fun theDiffEditorKeepsTheOriginalOnTheLeft() = assertSameEitherWay("the diff editor") {
        CodeDiffEditorLayout(
            DiffEditorState(CodeEditorState(code), CodeEditorState(code.replace("println", "print"))),
            options = DiffEditorOptions(renderSideBySideInlineBreakpoint = 0.dp),
        )
    }

    @Test
    fun aCodeBlockIsLeftToRight() = assertSameEitherWay("a code block") {
        CodeBlock(code, PlainTextTokenizer, Modifier.fillMaxWidth())
    }

    private fun ComposeUiTest.showFind(direction: LayoutDirection) {
        val find = FindReplaceState().apply { show(replace = true) }
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                CodeEditorLayout(CodeEditorState(code), findReplaceState = find, modifier = Modifier.size(600.dp, 400.dp))
            }
        }
        waitForIdle()
    }

    @Test
    fun theGutterStaysLeftOfTheText() = runComposeUiTest {
        showFind(LayoutDirection.Rtl)
        val gutter = onNodeWithTag(EditorTestTags.GUTTER).getBoundsInRoot()
        val text = onNodeWithTag(EditorTestTags.EDITOR).getBoundsInRoot()
        assertTrue(gutter.right <= text.left, "gutter $gutter, text $text")
    }

    @Test
    fun theFindPanelMirrors() = runComposeUiTest {
        showFind(LayoutDirection.Rtl)
        val field = onNodeWithTag(EditorTestTags.FIND_FIELD).getBoundsInRoot()
        val close = onNodeWithContentDescription(EditorStrings.Default.findCloseDescription).getBoundsInRoot()
        val matchCase = onNodeWithContentDescription(EditorStrings.Default.findMatchCaseDescription).getBoundsInRoot()
        assertTrue(close.right <= field.left, "close at the left end: close $close, field $field")
        assertTrue(matchCase.left >= field.left, "the chips start at the right: match case $matchCase, field $field")
    }

    @Test
    fun theFindPanelIsLeftToRightForALeftToRightHost() = runComposeUiTest {
        showFind(LayoutDirection.Ltr)
        val field = onNodeWithTag(EditorTestTags.FIND_FIELD).getBoundsInRoot()
        val close = onNodeWithContentDescription(EditorStrings.Default.findCloseDescription).getBoundsInRoot()
        assertTrue(close.left >= field.right, "close at the right end: close $close, field $field")
    }

    @Test
    fun theContextMenuOpensAtTheClick() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                CodeEditorLayout(CodeEditorState(code), modifier = Modifier.size(600.dp, 400.dp))
            }
        }
        waitForIdle()
        val editor = onNodeWithTag(EditorTestTags.EDITOR)
        val clickX = 400f
        editor.performMouseInput { rightClick(Offset(clickX, 20f)) }
        waitForIdle()
        val at = editor.fetchSemanticsNode().boundsInWindow.left + clickX
        val menu = onNodeWithText(EditorStrings.Default.selectAll).fetchSemanticsNode().boundsInWindow
        // Right to left, the menu opens leftwards from the click: its right edge is there.
        assertTrue(abs(menu.right - at) < 2f, "menu $menu, click at x = $at")
    }

    @Test
    fun chromeInsideTheCodeGoesBackToTheHostsDirection() = runComposeUiTest {
        val seen = mutableListOf<LayoutDirection>()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                CodeDirection {
                    seen += LocalLayoutDirection.current
                    ChromeDirection {
                        seen += LocalLayoutDirection.current
                        // A diff side: an editor inside chrome inside code.
                        CodeDirection {
                            seen += LocalLayoutDirection.current
                            ChromeDirection { seen += LocalLayoutDirection.current }
                        }
                    }
                }
            }
        }
        waitForIdle()
        assertEquals(listOf(LayoutDirection.Ltr, LayoutDirection.Rtl, LayoutDirection.Ltr, LayoutDirection.Rtl), seen.take(4))
    }
}
