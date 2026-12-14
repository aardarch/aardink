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
package com.aardarch.aardink.sample.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.FindReplaceState
import com.aardarch.aardink.languages.LanguageRegistry
import com.aardarch.aardink.ui.AnnotationTooltip
import com.aardarch.aardink.ui.CodeEditorLayout
import com.aardarch.aardink.ui.EditorStrings
import com.aardarch.aardink.ui.EditorThemes
import com.aardarch.aardink.ui.KeyboardToolbarPlacement
import com.aardarch.aardink.ui.LocalEditorStrings
import com.aardarch.aardink.ui.LocalEditorTheme
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The chrome with longer text than English's: a table whose every visible string is half as long
 * again, and the editor's own languages, on a phone's width. A translation runs longer than English,
 * and a row of one line must not clip what it says. Pictures in `screenshots/scene-strings-<scene>.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h480dp-xxhdpi")
class LongStringsSceneScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val kotlin = LanguageRegistry.withBuiltIns().all.first { it.id == "kotlin" }

    private val options = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(imageComparator = SimpleImageComparator(maxDistance = 0.04f)),
    )

    private val code = """
        |class Greeter(private val names: List<String>) {
        |    fun greetAll(prefix: String = "Hello"): Int {
        |        for (name in names) {
        |            println("${'$'}prefix, ${'$'}name!")
        |        }
        |        return names.size
        |    }
        |}
    """.trimMargin()

    private fun stateOf(text: String) = CodeEditorState(initialText = text, tokenizer = kotlin.tokenizer, tokenizeDebounceMs = 0).apply {
        computeDispatcher = Dispatchers.Unconfined
    }

    private fun show(strings: EditorStrings, state: CodeEditorState, find: FindReplaceState? = null) {
        composeTestRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalEditorTheme provides EditorThemes.VsCodeDark, LocalEditorStrings provides strings) {
                    CodeEditorLayout(
                        state = state,
                        foldingProvider = kotlin.foldingProvider,
                        findReplaceState = find,
                        keyboardToolbarPlacement = KeyboardToolbarPlacement.Hidden,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
    }

    /** The find panel replacing in a selection, every row showing, as `scene-find-replace` but in [strings]. */
    private fun findReplace(scene: String, strings: EditorStrings) {
        val state = stateOf(code)
        state.selection = TextRange(state.document.lineStart(1), state.document.lineEnd(5))
        val find = FindReplaceState().apply {
            show(replace = true)
            inSelection = true
            preserveCase = true
            query = "name"
            replacement = "person"
        }
        show(strings, state, find)
        composeTestRule.onRoot().captureRoboImage("../screenshots/scene-strings-$scene.png", roborazziOptions = options)
    }

    @Test
    fun longFindReplace() = findReplace("long-find-replace", LongStrings)

    @Test
    fun portugueseFindReplace() = findReplace("pt-find-replace", EditorStrings.forLanguageTag("pt-BR"))

    @Test
    fun swedishFindReplace() = findReplace("sv-find-replace", EditorStrings.forLanguageTag("sv"))

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun longTouchMenu() {
        // A long press on a word selects it and shows the touch menu over it: a popup, so the
        // capture is of the screen.
        show(LongStrings, stateOf(code))
        composeTestRule.onNode(hasTestTag("aardink.editor")).performTouchInput {
            longClick(Offset(8.dp.toPx() + 4f, 8.dp.toPx() + 10.dp.toPx()))
        }
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
        captureScreenRoboImage("../screenshots/scene-strings-long-touch-menu.png", roborazziOptions = options)
    }

    @Test
    fun longProblem() {
        // A problem's strip with its quick fix and close button, and a message of its own length.
        composeTestRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalEditorTheme provides EditorThemes.VsCodeDark, LocalEditorStrings provides LongStrings) {
                    Box(Modifier.fillMaxWidth()) {
                        AnnotationTooltip(
                            message = "Unresolved reference 'greetAl'",
                            severity = DiagnosticSeverity.Error,
                            onDismiss = {},
                            onQuickFix = {},
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage("../screenshots/scene-strings-long-problem.png", roborazziOptions = options)
    }
}

/** [text] half as long again, in brackets, so that what a row cuts off shows. */
private fun longer(text: String): String = "[" + text + " " + "·".repeat((text.length / 2).coerceAtLeast(2)) + "]"

/** US English with every string the chrome shows as text half as long again. */
private object LongStrings : EditorStrings() {
    private val base = EditorStrings.Default
    override val cut = longer(base.cut)
    override val copy = longer(base.copy)
    override val paste = longer(base.paste)
    override val selectAll = longer(base.selectAll)
    override val info = longer(base.info)
    override val format = longer(base.format)
    override val quickFix = longer(base.quickFix)
    override val color = longer(base.color)
    override val findPlaceholder = longer(base.findPlaceholder)
    override val replacePlaceholder = longer(base.replacePlaceholder)
    override val replaceButton = longer(base.replaceButton)
    override val replaceAllButton = longer(base.replaceAllButton)
    override val findInSelection = longer(base.findInSelection)
    override val findPreserveCase = longer(base.findPreserveCase)
    override val findSearchAllFiles = longer(base.findSearchAllFiles)
}
