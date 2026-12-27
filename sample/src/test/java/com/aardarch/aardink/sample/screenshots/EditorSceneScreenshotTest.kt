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
@file:OptIn(ExperimentalAardinkApi::class)

package com.aardarch.aardink.sample.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aardarch.aardink.ExperimentalAardinkApi
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.CodeLens
import com.aardarch.aardink.core.Decoration
import com.aardarch.aardink.core.DecorationStyle
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.EditorTheme
import com.aardarch.aardink.core.FindReplaceState
import com.aardarch.aardink.core.FoldState
import com.aardarch.aardink.core.GutterGlyph
import com.aardarch.aardink.core.HoverDoc
import com.aardarch.aardink.core.InlayHint
import com.aardarch.aardink.core.InlineCompletion
import com.aardarch.aardink.core.InlineCompletionProvider
import com.aardarch.aardink.core.LanguageService
import com.aardarch.aardink.core.ParameterInformation
import com.aardarch.aardink.core.SignatureHelp
import com.aardarch.aardink.core.SignatureInformation
import com.aardarch.aardink.languages.LanguageRegistry
import com.aardarch.aardink.ui.CodeBlock
import com.aardarch.aardink.ui.CodeEditorLayout
import com.aardarch.aardink.ui.CursorStyle
import com.aardarch.aardink.ui.EditorOptions
import com.aardarch.aardink.ui.EditorThemes
import com.aardarch.aardink.ui.EditorWidgets
import com.aardarch.aardink.ui.KeyboardToolbarPlacement
import com.aardarch.aardink.ui.LineNumberStyle
import com.aardarch.aardink.ui.LocalCodeFenceTokenizers
import com.aardarch.aardink.ui.LocalEditorTheme
import com.aardarch.aardink.ui.RenderWhitespace
import com.aardarch.aardink.ui.WrappingIndent
import com.aardarch.aardink.ui.fromColorScheme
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
 * The editor's rendering of the things a sample screen does not show: soft wrap, a closed fold,
 * squiggles, a selection with find matches, a matched bracket pair, several carets with a column
 * selection, sticky scroll and the minimap, under
 * `screenshots/scene-<scene>.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h480dp-xxhdpi")
class EditorSceneScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val kotlin = LanguageRegistry.withBuiltIns().all.first { it.id == "kotlin" }

    private val options = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(imageComparator = SimpleImageComparator(maxDistance = 0.04f)),
    )

    private val code = """
        |package demo
        |
        |/** Greets everyone on the list, one line each, and says how many there were. */
        |class Greeter(private val names: List<String>) {
        |    fun greetAll(prefix: String = "Hello"): Int {
        |        for (name in names) {
        |            println("${'$'}prefix, ${'$'}name! This line is long enough to need wrapping on a phone screen.")
        |        }
        |        return names.size
        |    }
        |}
        |
        |fun main() {
        |    val count = Greeter(listOf("Ada", "Grace", "Linus")).greetAll()
        |    println(count)
        |}
    """.trimMargin()

    // Longer than a screen, for the scenes that scroll.
    private val longCode = """
        |package demo
        |
        |/** Keeps a list of shapes and answers questions about them. */
        |class ShapeCatalog(private val shapes: MutableList<Shape> = mutableListOf()) {
        |    fun add(shape: Shape) {
        |        require(shape.area() >= 0) { "negative area" }
        |        shapes += shape
        |    }
        |
        |    fun largest(): Shape? {
        |        var best: Shape? = null
        |        for (shape in shapes) {
        |            if (best == null || shape.area() > best.area()) {
        |                best = shape
        |            }
        |        }
        |        return best
        |    }
        |
        |    fun describe(): String {
        |        val builder = StringBuilder()
        |        for ((index, shape) in shapes.withIndex()) {
        |            builder.append(index + 1)
        |            builder.append(". ")
        |            builder.append(shape.name)
        |            builder.append(" with an area of ")
        |            builder.append(shape.area())
        |            builder.append('\n')
        |        }
        |        return builder.toString()
        |    }
        |
        |    fun byName(): Map<String, List<Shape>> {
        |        val groups = mutableMapOf<String, MutableList<Shape>>()
        |        for (shape in shapes) {
        |            groups.getOrPut(shape.name) { mutableListOf() } += shape
        |        }
        |        return groups
        |    }
        |
        |    fun totalArea(): Double {
        |        var total = 0.0
        |        for (shape in shapes) {
        |            total += shape.area()
        |        }
        |        return total
        |    }
        |}
    """.trimMargin()

    private fun stateOf(text: String) = CodeEditorState(initialText = text, tokenizer = kotlin.tokenizer, tokenizeDebounceMs = 0).apply {
        computeDispatcher = Dispatchers.Unconfined
    }

    private fun capture(
        scene: String,
        state: CodeEditorState,
        foldState: FoldState? = null,
        findReplaceState: FindReplaceState? = null,
        diagnostics: List<Diagnostic> = emptyList(),
        softWrap: Boolean = false,
        editorOptions: EditorOptions = EditorOptions(softWrap = softWrap),
        languageService: LanguageService? = null,
        theme: EditorTheme = EditorThemes.VsCodeDark,
        inlineCompletionProvider: InlineCompletionProvider? = null,
        widgets: EditorWidgets? = null,
        focused: (() -> Unit)? = null,
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalEditorTheme provides theme) {
                    CodeEditorLayout(
                        state = state,
                        foldState = foldState,
                        foldingProvider = kotlin.foldingProvider,
                        findReplaceState = findReplaceState,
                        diagnostics = diagnostics,
                        options = editorOptions,
                        languageService = languageService,
                        keyboardToolbarPlacement = KeyboardToolbarPlacement.Hidden,
                        inlineCompletionProvider = inlineCompletionProvider,
                        widgets = widgets,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        // Past the find and folding debounces, which run on the test clock.
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
        if (focused != null) {
            // Carets show only while the editor has focus, and blink: the clock stops so the
            // picture is taken while they are on (they are, for a moment after the selections change).
            composeTestRule.mainClock.autoAdvance = false
            composeTestRule.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.RequestFocus)
            focused()
            composeTestRule.mainClock.advanceTimeBy(100)
        }
        composeTestRule.onRoot().captureRoboImage("../screenshots/scene-$scene.png", roborazziOptions = options)
    }

    @Test
    fun wrap() = capture("wrap", stateOf(code), softWrap = true)

    @Test
    fun wrapIndent() {
        // Indented lines whose first word does not fit after the indentation: Android's line
        // breaker would put the indentation on a row of its own. The word stays with it, the
        // value breaks inside, the indentation keeps its dots and the tab its arrow.
        val text = """
            |<effect
            |      palette="#3A1C71,#D76D77,#FFAF7B,#FF6E40,#3A1C71,#D76D77"
            |      speed="0.04" />
            |	url="https://example.invalid/a/very/long/path/that/wraps/around"
            |
        """.trimMargin()
        capture("wrap-indent", stateOf(text), editorOptions = EditorOptions(softWrap = true, renderWhitespace = RenderWhitespace.All))
    }

    @Test
    fun fold() {
        val state = stateOf(code)
        val foldState = FoldState().apply {
            updateFoldableRanges(kotlin.foldingProvider.foldableRanges(state.document))
            toggle(5)
        }
        capture("fold", state, foldState = foldState)
    }

    @Test
    fun squiggles() {
        val state = stateOf(code)
        val document = state.document
        val names = document.text.indexOf("names.size")
        val count = document.text.indexOf("count)")
        capture(
            "squiggles",
            state,
            diagnostics = listOf(
                Diagnostic(
                    range = names until names + 10,
                    message = "Unresolved reference",
                    severity = DiagnosticSeverity.Error,
                ),
                Diagnostic(
                    range = count until count + 5,
                    message = "Name shadowed",
                    severity = DiagnosticSeverity.Warning,
                ),
            ),
        )
    }

    @Test
    fun selection() {
        val state = stateOf(code)
        val start = state.document.lineStart(5)
        state.selection = TextRange(start + 8, state.document.lineStart(7) + 12)
        val find = FindReplaceState().apply {
            show()
            query = "name"
        }
        capture("selection", state, findReplaceState = find)
    }

    @Test
    fun findReplace() {
        // The panel replacing within a selection: the place searched shaded, preserve case on, and
        // under the replace row the current match's line with the replacement made.
        val state = stateOf(code)
        val document = state.document
        state.selection = TextRange(document.lineStart(4), document.lineEnd(9))
        val find = FindReplaceState().apply {
            show(replace = true)
            inSelection = true
            preserveCase = true
            query = "name"
            replacement = "person"
        }
        capture("find-replace", state, findReplaceState = find)
    }

    @Test
    fun multicursor() {
        val state = stateOf(code)
        val document = state.document
        capture("multicursor", state) {
            // A column selection over five lines of greetAll, and a caret at the start of each line of main.
            val box = (4..8).map { line -> TextRange(document.lineColToOffset(line, 8), document.lineColToOffset(line, 12)) }
            val carets = (13..14).map { line -> TextRange(document.lineColToOffset(line, 4)) }
            state.setSelections(listOf(box.last()) + box.dropLast(1) + carets)
        }
    }

    @Test
    fun sticky() {
        // Scrolled into describe(): the class and the function stay pinned at the top.
        val state = stateOf(longCode)
        state.navigateTo(state.document.lineStart(40))
        capture("sticky", state, editorOptions = EditorOptions(stickyScroll = true))
    }

    @Test
    fun minimap() {
        val state = stateOf(longCode)
        state.navigateTo(state.document.lineStart(30))
        capture("minimap", state, editorOptions = EditorOptions(showMinimap = true))
    }

    @Test
    fun brackets() {
        val state = stateOf(code)
        // Just after the { that opens greetAll: its pair is boxed, the caret's line highlighted.
        val open = state.document.text.indexOf("Int {") + 4
        state.selection = TextRange(open + 1)
        capture("brackets", state)
    }

    @Test
    fun whitespace() {
        // Tab-indented, with a double space and trailing blanks: every kind of mark.
        val text = "fun main() {\n\tval x  = 1   \n\t\tprintln(x)\t\n}\n"
        capture("whitespace", stateOf(text), editorOptions = EditorOptions(renderWhitespace = RenderWhitespace.All))
    }

    @Test
    fun decorations() {
        // A whole-line highlight with a gutter bar (an assistant's change), a boxed word and an
        // underlined one (a preview's hover), and a minimap mark.
        val state = stateOf(code)
        val text = state.document.text
        val greeter = text.indexOf("Greeter")
        val names = text.indexOf("names.size")
        val line5 = state.document.lineStart(5)
        state.setDecorations(
            "assistant",
            listOf(
                Decoration(
                    line5 until state.document.lineEnd(6),
                    DecorationStyle(background = Color(0x3328A745), wholeLine = true, gutterColor = Color(0xFF28A745)),
                ),
            ),
        )
        state.setDecorations(
            "preview",
            listOf(
                Decoration(greeter until greeter + 7, DecorationStyle(border = Color(0xFFE5C07B), background = Color(0x22E5C07B))),
                Decoration(names until names + 5, DecorationStyle(underline = Color(0xFF61AFEF))),
            ),
        )
        capture("decorations", state)
    }

    @Test
    fun breadcrumbs() {
        // The caret inside greetAll's loop: the row shows Greeter › greetAll.
        val state = stateOf(code)
        state.selection = TextRange(state.document.lineStart(6) + 12)
        capture("breadcrumbs", state, editorOptions = EditorOptions(breadcrumbs = true), languageService = kotlin.languageService)
    }

    @Test
    fun overviewRuler() {
        // The long sample with an error, a warning, find matches, a decoration and the caret:
        // each in its lane of the ruler at the right edge, the visible region banded.
        val state = stateOf(longCode)
        val text = state.document.text
        val shape = text.indexOf("Shape")
        val area = text.lastIndexOf("area")
        state.setDecorations(
            "assistant",
            listOf(
                Decoration(
                    state.document.lineStart(20) until state.document.lineEnd(24),
                    DecorationStyle(overviewRulerColor = Color(0xFF28A745)),
                ),
            ),
        )
        val find = FindReplaceState().apply {
            show()
            query = "name"
        }
        capture(
            "overview-ruler",
            state,
            findReplaceState = find,
            diagnostics = listOf(
                Diagnostic(range = shape until shape + 5, message = "Unresolved", severity = DiagnosticSeverity.Error),
                Diagnostic(range = area until area + 4, message = "Unused", severity = DiagnosticSeverity.Warning),
            ),
            editorOptions = EditorOptions(overviewRuler = true),
        )
    }

    @Test
    fun occurrences() {
        // The caret resting on names: its other occurrences are highlighted.
        val state = stateOf(code)
        state.selection = TextRange(state.document.text.indexOf("names") + 2)
        capture("occurrences", state, editorOptions = EditorOptions(occurrencesHighlight = true))
    }

    @Test
    fun colors() {
        // Colour resources: each hex value gets a swatch before it, alpha first as Android writes them.
        val xml = LanguageRegistry.withBuiltIns().all.first { it.id == "xml" }
        val text = """
            |<resources>
            |    <color name="primary">#FF6200EE</color>
            |    <item name="accent" value="#03DAC5" />
            |    <item name="scrim" value="#80000000" />
            |    <item name="warning" value="#FFB300" />
            |</resources>
        """.trimMargin()
        val state = CodeEditorState(initialText = text, tokenizer = xml.tokenizer, tokenizeDebounceMs = 0).apply {
            computeDispatcher = Dispatchers.Unconfined
        }
        capture(
            "colors",
            state,
            editorOptions = EditorOptions(softWrap = true, colorDecorators = true),
            languageService = xml.languageService,
        )
    }

    @Test
    fun zoom() {
        // A larger font, set through the options, with ligatures off.
        capture("zoom", stateOf(code), editorOptions = EditorOptions(fontSize = 20.sp, fontLigatures = false))
    }

    @Test
    fun caretAndLineNumbers() {
        // Line numbers counted from the caret's line, and block carets, one at the end of a line.
        val state = stateOf(code)
        val document = state.document
        val options = EditorOptions(lineNumbers = LineNumberStyle.Relative, cursorStyle = CursorStyle.Block)
        capture("caret-line-numbers", state, editorOptions = options) {
            state.setSelections(listOf(TextRange(document.lineColToOffset(5, 8)), TextRange(document.lineEnd(9))))
        }
    }

    @Test
    fun wrappingIndent() {
        // Wrapped rows one indent in from their line, with whitespace drawn.
        val text = """
            |<effect
            |      palette="#3A1C71,#D76D77,#FFAF7B,#FF6E40,#3A1C71,#D76D77"
            |	url="https://example.invalid/a/very/long/path/that/wraps/around"
            |
        """.trimMargin()
        val options = EditorOptions(softWrap = true, wrappingIndent = WrappingIndent.Indent, renderWhitespace = RenderWhitespace.All)
        capture("wrapping-indent", stateOf(text), editorOptions = options)
    }

    @Test
    fun guides() {
        // Indent guides with the block holding the caret highlighted, and a ruler at 30. Bracket-pair
        // guides, drawn at the same columns in properly indented code, are left to the unit tests.
        val state = stateOf(code)
        val document = state.document
        val options = EditorOptions(indentGuides = true, rulers = listOf(30))
        capture("guides", state, editorOptions = options) {
            state.setSelections(listOf(TextRange(document.lineColToOffset(6, 12))))
        }
    }

    @Test
    fun highContrast() {
        // The high-contrast dark theme with what its chrome colours reach: indent guides with the
        // caret's block highlighted, a ruler, a lens and an inlay hint.
        val hinted = object : LanguageService by kotlin.languageService!! {
            override suspend fun codeLenses(document: CodeDocument) = listOf(CodeLens(code.indexOf("class Greeter"), "2 references"))

            override suspend fun inlayHints(document: CodeDocument, range: IntRange) =
                listOf(InlayHint(code.indexOf("names)") + 5, ": List<String>"))
        }
        val state = stateOf(code)
        val document = state.document
        capture(
            "high-contrast",
            state,
            editorOptions = EditorOptions(indentGuides = true, rulers = listOf(30), codeLens = true, inlayHints = true),
            languageService = hinted,
            theme = EditorThemes.HighContrastDark,
        ) {
            state.setSelections(listOf(TextRange(document.lineColToOffset(6, 12))))
        }
    }

    @Test
    fun material() {
        // The editor in an app's Material 3 colours.
        val scheme = lightColorScheme(primary = Color(0xFF00658E), secondary = Color(0xFF4F616E), tertiary = Color(0xFF7C4E7E))
        capture("material", stateOf(code), theme = EditorTheme.fromColorScheme(scheme, dark = false))
    }

    @Test
    fun inlineText() {
        // Inlay hints from a service, two of them where a line wraps, a decoration's text with a
        // colour and without, and a selection running across a hint on one row.
        val hinted = object : LanguageService by kotlin.languageService!! {
            override suspend fun inlayHints(document: CodeDocument, range: IntRange) = listOf(
                InlayHint(code.indexOf("names)") + 5, ": List<String>"),
                InlayHint(code.indexOf("\"${'$'}prefix"), "message: "),
                InlayHint(code.indexOf(" = Greeter"), ": Int"),
                InlayHint(code.indexOf("\"Ada\""), "elements: "),
                InlayHint(code.indexOf("count)"), "value: "),
            )
        }
        val state = stateOf(code)
        val size = code.indexOf("names.size")
        state.setDecorations(
            "scene",
            listOf(
                Decoration(
                    size until size + "names.size".length,
                    DecorationStyle(before = "<", after = ">", inlineColor = Color(0xFFE5C07B)),
                ),
                Decoration(code.indexOf("demo").let { it until it + 4 }, DecorationStyle(after = " /* faint */")),
            ),
        )
        val count = code.indexOf("count =")
        capture(
            "inline-text",
            state,
            editorOptions = EditorOptions(softWrap = true, inlayHints = true),
            languageService = hinted,
            focused = { state.selection = TextRange(count, count + "count = Gr".length) },
        )
    }

    @Test
    fun codeLens() {
        // A lens on its own, two sharing a row above an indented line, one whose title has yet to
        // come, holding its row, and a hint on a line under a lens.
        val lensed = object : LanguageService by kotlin.languageService!! {
            override suspend fun codeLenses(document: CodeDocument) = listOf(
                CodeLens(code.indexOf("class Greeter"), "2 references"),
                CodeLens(code.indexOf("fun greetAll"), "1 reference"),
                CodeLens(code.indexOf("fun greetAll"), "Run"),
                CodeLens(code.indexOf("fun main"), ""),
            )

            override suspend fun inlayHints(document: CodeDocument, range: IntRange) =
                listOf(InlayHint(code.indexOf("names)") + 5, ": List<String>"))
        }
        val state = stateOf(code)
        capture("code-lens", state, editorOptions = EditorOptions(codeLens = true, inlayHints = true), languageService = lensed)
    }

    @Test
    fun inlineCompletion() {
        // Ghost text from the middle of a line, as an assistant offers it: dim, its first row at the
        // caret, a row of its own below that, and the bracket it repeats after the last of it, once.
        val state = stateOf(code)
        state.selection = TextRange(code.indexOf("println(count)") + "println(count".length)
        capture(
            "inline-completion",
            state,
            inlineCompletionProvider = { _, _ -> listOf(InlineCompletion(".plus(1)\n            .also(::report))")) },
            focused = {
                composeTestRule.runOnUiThread { state.execute(EditorCommand.CycleInlineCompletion()) }
                composeTestRule.mainClock.advanceTimeBy(100)
            },
        )
    }

    // ── 0.17's host surfaces ─────────────────────────────────────────────────

    @OptIn(ExperimentalAardinkApi::class)
    @Test
    fun hostSurfaces() {
        // What a host puts in and over the text: a comment thread in rows of its own below greetAll,
        // which has no line number; a card over the text at main; a button in the corner; and a
        // breakpoint in the gutter.
        val state = stateOf(code)
        val size = code.indexOf("names.size")
        state.setDecorations(
            "breakpoints",
            listOf(Decoration(size until size + 1, DecorationStyle(gutterGlyph = GutterGlyph(ColorPainter(Color(0xFFE51400)))))),
        )
        val widgets = EditorWidgets()
        val _ = widgets.addViewZone(code.indexOf("fun greetAll")) {
            Box(Modifier.padding(4.dp).background(Color(0xFF2D3B4E)).padding(8.dp)) {
                Text("Should this return a Long?", color = Color.White)
            }
        }
        val _ = widgets.addContentWidget(code.indexOf("Greeter(listOf")) {
            Box(Modifier.background(Color(0xFF5A4A1F)).padding(4.dp)) { Text("3 names", color = Color.White, fontSize = 12.sp) }
        }
        val _ = widgets.addOverlayWidget {
            Box(Modifier.background(Color(0xFF28A745)).padding(6.dp)) { Text("Accept", color = Color.White, fontSize = 12.sp) }
        }
        capture("host-surfaces", state, widgets = widgets)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun commandPalette() {
        // The palette with nothing typed: every command that applies, with its key where it has one.
        val state = stateOf(code)
        showForScreen(state, kotlin.languageService)
        composeTestRule.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.runOnUiThread { state.execute(EditorCommand.ShowCommandPalette) }
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
        captureScreenRoboImage("../screenshots/scene-command-palette.png", roborazziOptions = options)
    }

    // ── 0.10's chrome ────────────────────────────────────────────────────────

    /** The editor with [service], [options] and the keyboard toolbar at [placement], for a scene whose picture includes a popup. */
    private fun showForScreen(
        state: CodeEditorState,
        service: LanguageService? = null,
        placement: KeyboardToolbarPlacement = KeyboardToolbarPlacement.Hidden,
        options: EditorOptions = EditorOptions(),
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalEditorTheme provides EditorThemes.VsCodeDark) {
                    CodeEditorLayout(
                        state = state,
                        languageService = service,
                        options = options,
                        keyboardToolbarPlacement = placement,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun signatureHelp() {
        // Signature help with the caret in the second argument of a call: two overloads, the first
        // active, its second parameter highlighted, and its documentation.
        val call = "greet(name, count)"
        val text = "fun demo(name: String, count: Int) {\n    $call\n}\n"
        val helping = object : LanguageService by kotlin.languageService!! {
            override suspend fun signatureHelp(document: CodeDocument, offset: Int) = SignatureHelp(
                signatures = listOf(
                    SignatureInformation(
                        label = "fun greet(name: String, times: Int): Unit",
                        documentation = "Greets *name*, `times` times over.",
                        parameters = listOf(ParameterInformation("name: String"), ParameterInformation("times: Int", "How often")),
                    ),
                    SignatureInformation(label = "fun greet(name: String): Unit"),
                ),
                activeSignature = 0,
                activeParameter = 1,
            )
        }
        val state = stateOf(text)
        showForScreen(state, helping)
        composeTestRule.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.runOnUiThread { state.selection = TextRange(text.indexOf("count)")) }
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
        captureScreenRoboImage("../screenshots/scene-signature-help.png", roborazziOptions = options)
    }

    @Test
    fun keyboardToolbar() {
        // The keyboard toolbar fixed at the bottom, as a host without a soft keyboard shows it:
        // undo and redo, the cursor nudges and the language's quick characters.
        val state = stateOf(code)
        showForScreen(state, placement = KeyboardToolbarPlacement.BottomFixed)
        composeTestRule.onRoot().captureRoboImage("../screenshots/scene-keyboard-toolbar.png", roborazziOptions = options)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun markdownHover() {
        // Hover on Greeter, through the editor's own command: a heading, emphasis, inline code, a
        // nested list, a fence and a link. The card is a popup, so the capture is of the screen.
        val fence = """Greeter(listOf("Ada")).greetAll()"""
        val documented = object : LanguageService by kotlin.languageService!! {
            override suspend fun hoverDoc(document: CodeDocument, offset: Int) = HoverDoc(
                title = "class Greeter",
                content = """
                    |# Greeter
                    |
                    |Greets *everyone* on the list, **one line each**, through `println`. See [the guide](https://example.invalid/guide).
                    |
                    |- Takes a `List<String>`
                    |  - in order
                    |- Returns the count
                    |
                    |1. Build it
                    |2. Call `greetAll`
                    |
                    |```kotlin
                    |$fence
                    |```
                    |
                    |Raw <b>HTML</b> stays as written.
                """.trimMargin(),
            )
        }
        val state = stateOf(code)
        state.selection = TextRange(state.document.text.indexOf("Greeter") + 2)
        composeTestRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(
                    LocalEditorTheme provides EditorThemes.VsCodeDark,
                    LocalCodeFenceTokenizers provides { if (it == "kotlin") kotlin.tokenizer else null },
                ) {
                    CodeEditorLayout(
                        state = state,
                        languageService = documented,
                        // A link only looks like one with somewhere to go.
                        onOpenLink = {},
                        keyboardToolbarPlacement = KeyboardToolbarPlacement.Hidden,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread { state.execute(EditorCommand.ShowHover) }
        composeTestRule.mainClock.advanceTimeBy(1_000)
        // The fence is coloured off the main thread, which the test clock does not wait for.
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.onAllNodes(hasText(fence)).fetchSemanticsNodes().any { node ->
                node.config[SemanticsProperties.Text].single().spanStyles.isNotEmpty()
            }
        }
        composeTestRule.waitForIdle()
        captureScreenRoboImage("../screenshots/scene-markdown-hover.png", roborazziOptions = options)
    }

    @Test
    fun codeBlock() {
        composeTestRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalEditorTheme provides EditorThemes.VsCodeDark) {
                    Box(Modifier.fillMaxSize().background(Color(0xFF303030)).padding(16.dp)) {
                        CodeBlock(text = code.lines().take(10).joinToString("\n"), tokenizer = kotlin.tokenizer)
                    }
                }
            }
        }
        // The block is coloured by a tokenizer on a background thread, which waitForIdle does not wait for.
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasText("package demo", substring = true)).fetchSemanticsNodes().any { node ->
                node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.any { it.spanStyles.isNotEmpty() }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage("../screenshots/scene-codeblock.png", roborazziOptions = options)
    }
}
