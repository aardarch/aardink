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
package com.aardarch.aardink.sampledesktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.EditorTheme
import com.aardarch.aardink.core.FoldState
import com.aardarch.aardink.languages.LanguageDefinition
import com.aardarch.aardink.languages.LanguageRegistry
import com.aardarch.aardink.sample.samples.SampleAssets
import com.aardarch.aardink.sample.theme.AardinkSampleTheme
import com.aardarch.aardink.ui.CodeEditorLayout
import com.aardarch.aardink.ui.EditorOptions
import com.aardarch.aardink.ui.EditorThemes
import com.aardarch.aardink.ui.KeyboardToolbarPlacement
import com.aardarch.aardink.ui.LocalEditorTypography
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.coroutines.ContinuationInterceptor

// As tall as the phone screenshots (SampleScreenshotTest: 360 x 800 dp at 3x, so 1080 x 2400 px)
// and at their density, but 16:9: a window of about 1422 x 800 dp.
private const val HEIGHT_PX = 2400
private const val WIDTH_PX = 4267
private const val DENSITY = 3f

/** Frames rendered before the one kept, and the pause between them: the editor's colours and folds arrive after short delays. */
private const val SETTLE_FRAMES = 10
private const val FRAME_MS = 100L

/** The same ids as the Android sample's `themeChoices`, so the two sets of files line up. */
private val captureThemes = mapOf(
    "midnight-ocean" to EditorThemes.MidnightOcean,
    "vscode-dark" to EditorThemes.VsCodeDark,
    "vscode-light" to EditorThemes.VsCodeLight,
    "material-dark" to EditorThemes.MaterialDark,
    "material-light" to EditorThemes.MaterialLight,
    "solarized-dark" to EditorThemes.SolarizedDark,
)

/** What a wide window has room for and a phone does not. */
private val wideOptions = EditorOptions(
    showMinimap = true,
    overviewRuler = true,
    stickyScroll = true,
    indentGuides = true,
    colorDecorators = true,
)

/**
 * Renders the editor as the desktop and the web draw it (both through Skia), offscreen, with every
 * language's sample in every bundled theme, to `desktop-<theme>-<language>.png`. Run by
 * `./gradlew :sample-desktop:captureScreenshots`, from `scripts/capture-screenshots.ps1`.
 *
 * Arguments: the folder to write to, and the monospace font file to draw the code in.
 */
fun main(args: Array<String>) = runBlocking {
    val outputDir = File(args[0]).apply { mkdirs() }
    val codeFont = FontFamily(Font(File(args[1])))
    val dispatcher = coroutineContext[ContinuationInterceptor]!!

    // So that a removed language or theme leaves no orphan behind.
    outputDir.listFiles { file -> file.name.startsWith("desktop-") && file.extension == "png" }?.forEach { it.delete() }

    for ((themeId, theme) in captureThemes) {
        for (language in LanguageRegistry.withBuiltIns().all) {
            val scope = CoroutineScope(dispatcher)
            // No debounce and no other thread: the text is tokenized before the first frame.
            val state = CodeEditorState(
                initialText = SampleAssets.forId(language.id),
                tokenizer = language.tokenizer,
                tokenizeDebounceMs = 0L,
                scope = scope,
            ).apply { computeDispatcher = Dispatchers.Unconfined }

            ImageComposeScene(WIDTH_PX, HEIGHT_PX, Density(DENSITY), dispatcher) {
                WideEditor(state, language, theme, codeFont)
            }.use { scene ->
                repeat(SETTLE_FRAMES) { frame ->
                    scene.render(frame * FRAME_MS * 1_000_000).close()
                    delay(FRAME_MS)
                }
                val png = scene.render(SETTLE_FRAMES * FRAME_MS * 1_000_000).use { image ->
                    checkNotNull(image.encodeToData()) { "Could not encode $themeId-${language.id}" }.use { it.bytes }
                }
                File(outputDir, "desktop-$themeId-${language.id}.png").writeBytes(png)
            }
            scope.cancel()
        }
        println("Captured $themeId")
    }
}

@Composable
private fun WideEditor(state: CodeEditorState, language: LanguageDefinition, theme: EditorTheme, codeFont: FontFamily) {
    AardinkSampleTheme(theme) {
        CompositionLocalProvider(LocalEditorTypography provides LocalEditorTypography.current.copy(fontFamily = codeFont)) {
            CodeEditorLayout(
                state = state,
                languageService = language.languageService,
                foldState = remember { FoldState() },
                foldingProvider = language.foldingProvider,
                keyboardToolbarPlacement = KeyboardToolbarPlacement.Hidden,
                options = wideOptions,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
