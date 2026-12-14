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
package com.aardarch.aardink.ui.view

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.FoldRange
import com.aardarch.aardink.core.FoldState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** [EditorView]'s geometry with a real text measurer: hit-testing, carets, movement, scrolling. */
class EditorViewTest {

    private val measurer = TextMeasurer(createFontFamilyResolver(), LocaleList("en-US"), Density(1f), LayoutDirection.Ltr, cacheSize = 0)

    private val textStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Proportional, LineHeightStyle.Trim.None),
    )

    private val charWidth = measurer.measure("0".repeat(64), textStyle).getLineRight(0) / 64f

    private fun viewOf(
        text: String,
        softWrap: Boolean = false,
        foldState: FoldState? = null,
        textStyle: TextStyle = this.textStyle,
    ): EditorView {
        val state = CodeEditorState(initialText = "", tokenizeDebounceMs = 0, scope = CoroutineScope(Dispatchers.Unconfined)).apply {
            computeDispatcher = Dispatchers.Unconfined
            loadText(text)
        }
        return EditorView(state).apply {
            style = ViewStyle(
                measurer = measurer,
                textStyle = textStyle,
                tokenStyle = { null },
                placeholderStyle = SpanStyle(color = Color.Gray),
                metrics = EditorMetrics(
                    lineHeight = 20f,
                    charWidth = charWidth,
                    paddingTop = 8f,
                    paddingBottom = 0f,
                    paddingStart = 8f,
                    paddingEnd = 8f,
                ),
                softWrap = softWrap,
                tabSize = 4,
                columnWidthEm = charWidth / 14f,
                joinIndentation = true,
            )
            this.foldState = foldState
            attach()
        }
    }

    private fun lines(count: Int) = (0 until count).joinToString("\n") { "line number $it" }

    @Test
    fun `a new density or font scale lays the lines out again`() {
        val view = viewOf(lines(3))
        view.prepare(400, 200)
        val before = view.layoutFor(0)
        assertTrue(before === view.layoutFor(0), "cached")
        // Browser zoom or a move to another screen: a new Density (with its measurer) is a new style.
        val zoomed =
            TextMeasurer(createFontFamilyResolver(), LocaleList("en-US"), Density(2f, fontScale = 1.5f), LayoutDirection.Ltr, cacheSize = 0)
        view.style = view.style!!.copy(measurer = zoomed)
        val after = view.layoutFor(0)
        assertTrue(after !== before)
        assertTrue(after.size.width > before.size.width * 2.5f, "${after.size.width} vs ${before.size.width}")
    }

    @Test
    fun `a tab reaches the next tab stop`() {
        val view = viewOf("\tx\nab\tx")
        view.prepare(400, 200)
        // Column 0 to 4, and column 2 to 4: x is in column 4 on both lines.
        val first = view.caretRect(1)
        val second = view.caretRect(view.state.document.lineStart(1) + 3)
        assertTrue(abs(first.left - (8f + 4 * charWidth)) < 1f, "first x was ${first.left}")
        assertTrue(abs(second.left - (8f + 4 * charWidth)) < 1f, "second x was ${second.left}")
        // The tab is still one character: the offset after it is the x.
        assertEquals(1, view.offsetAt(Offset(8f + 4.2f * charWidth, 8f + 10f)).offset)
    }

    @Test
    fun `a point in the text maps to the character under it`() {
        val view = viewOf(lines(20))
        view.prepare(400, 200)
        // Row 2, between characters 3 and 4.
        val hit = view.offsetAt(Offset(8f + 3.4f * charWidth, 8f + 2 * 20f + 10f))
        assertEquals(2, hit.line)
        assertEquals(view.state.document.lineStart(2) + 3, hit.offset)
    }

    @Test
    fun `the caret sits at its column and row`() {
        val view = viewOf(lines(20))
        view.prepare(400, 200)
        val rect = view.caretRect(view.state.document.lineStart(3) + 5)
        assertTrue(abs(rect.left - (8f + 5 * charWidth)) < 1f, "caret x was ${rect.left}")
        assertEquals(8f + 3 * 20f, rect.top, 0.5f)
    }

    @Test
    fun `vertical movement steps over a closed fold`() {
        val folds = FoldState().apply {
            updateFoldableRanges(listOf(FoldRange(1, 5)))
            toggle(1)
        }
        val view = viewOf(lines(10), foldState = folds)
        view.prepare(400, 400)
        val document = view.state.document
        val below = view.verticalMove(document.lineStart(1) + 2, rows = 1)
        assertEquals(6, document.offsetToLineCol(below).first)
        val above = view.verticalMove(below, rows = -1)
        assertEquals(1, document.offsetToLineCol(above).first)
    }

    @Test
    fun `with soft wrap, vertical movement goes row by row inside a line`() {
        val long = (1..40).joinToString(" ") { "w$it" }
        val view = viewOf("$long\nend", softWrap = true)
        view.prepare(200, 400)
        assertTrue(view.lineMap.rowsOf(0) > 2, "the long line wraps")
        val next = view.verticalMove(0, rows = 1)
        assertEquals(0, view.state.document.offsetToLineCol(next).first, "still on the long line, one row down")
        assertTrue(next > 0)
    }

    @Test
    fun `an indentation is laid out as wide as it is`() {
        // Under soft wrap the indentation is measured as invisible glyphs, so the first word
        // cannot be parted from it; they must still be the width of the spaces and tabs they
        // stand for, and the document's text must still be what is drawn as whitespace.
        val palette = "       palette=\"#3A1C71,#D76D77,#FFAF7B,#FF6E40\""
        val view = viewOf("$palette\n\t\tx\ty\n        ", softWrap = true)
        view.prepare((32 * charWidth).toInt() + 16, 400)
        val layout = view.layoutFor(0)
        assertEquals(palette.length, layout.result.layoutInput.text.length)
        assertTrue(layout.lineCount > 1, "the palette line wraps")
        assertTrue(layout.getLineStart(1) > 7, "the first row holds more than the indentation: ${layout.getLineStart(1)}")
        assertEquals(1, view.layoutFor(2).lineCount, "a line of only spaces is one row")
        assertEquals(palette, view.frame.lines[0].text)
        for (column in listOf(3, 7)) {
            assertTrue(abs(view.caretRect(column).left - (8f + column * charWidth)) < 1f, "caret at column $column")
        }
        assertEquals(3, view.offsetAt(Offset(8f + 3.4f * charWidth, 8f + 10f)).offset)
        // Two leading tabs reach columns 4 and 8; the inner tab, still a placeholder, column 12.
        val second = view.state.document.lineStart(1)
        assertTrue(abs(view.caretRect(second + 1).left - (8f + 4 * charWidth)) < 1f, "after the first tab")
        assertTrue(abs(view.caretRect(second + 2).left - (8f + 8 * charWidth)) < 1f, "after the second tab")
        assertTrue(abs(view.caretRect(second + 4).left - (8f + 12 * charWidth)) < 1f, "after the inner tab")
        val secondRowY = view.caretRect(second).top + 10f
        assertEquals(second + 1, view.offsetAt(Offset(8f + 6f * charWidth, secondRowY)).offset)
    }

    @Test
    fun `wrapped rows sit at the view's pitch, not the layout's`() {
        // A text engine that lays wrapped rows out further apart than the view's rows (an Android
        // phone did, by about a seventh): the rows, the caret and hit-testing follow the view.
        val tall = textStyle.copy(lineHeight = 30.sp)
        val long = (1..40).joinToString(" ") { "w$it" }
        val view = viewOf("$long\nend", softWrap = true, textStyle = tall)
        view.prepare(200, 400)
        val layout = view.layoutFor(0)
        assertTrue(layout.lineCount > 2, "the long line wraps")
        assertTrue(layout.getLineTop(1) > 25f, "the layout's own pitch is the tall one: ${layout.getLineTop(1)}")
        assertFalse(layout.rowsAtPitch(20f))
        assertTrue(view.layoutFor(1).rowsAtPitch(20f), "a single row is always at pitch")
        assertEquals(0f, layout.rowShift(0, 20f))
        assertEquals(2 * 20f, layout.getLineTop(2) + layout.rowShift(2, 20f), 0.5f)

        // Carets step by the view's rows, from wherever the font puts the caret inside row 0.
        val row0 = view.caretRect(0).top
        val onRow2 = view.verticalMove(0, rows = 2)
        assertEquals(2, layout.rowFor(onRow2))
        assertEquals(2 * 20f, view.caretRect(onRow2).top - row0, 0.5f)
        val nextLine = view.state.document.lineStart(1)
        assertEquals(layout.lineCount * 20f, view.caretRect(nextLine).top - row0, 0.5f)
        // A tap on the third row's band lands on the third row.
        val hit = view.offsetAt(Offset(8f + charWidth, 8f + 2 * 20f + 10f))
        assertEquals(0, hit.line)
        assertEquals(2, layout.rowFor(hit.offset))
    }

    @Test
    fun `lines inserted above the view do not move what is on screen`() {
        val view = viewOf(lines(500))
        view.prepare(400, 200)
        view.scroll.scrollToY(8f + 100 * 20f)
        view.prepare(400, 200)
        assertEquals(100, view.frame.lines.first().line)
        view.state.applyEdit(0, 0, "a\nb\nc\n", TextRange(0))
        view.prepare(400, 200)
        assertEquals(103, view.frame.lines.first().line)
        assertEquals("line number 100", view.state.document.lineText(view.frame.lines.first().line))
    }

    @Test
    fun `a reveal request scrolls the offset into view`() {
        val view = viewOf(lines(1000))
        view.prepare(400, 200)
        view.requestReveal(view.state.document.lineStart(700), center = true)
        view.prepare(400, 200)
        assertTrue(view.frame.lines.any { it.line == 700 }, "line 700 is on screen: ${view.frame.lines.map { it.line }}")
        val top = view.frame.lines.first().line
        assertTrue(top in 690..699, "centred rather than at an edge, top line was $top")
    }

    @Test
    fun `a very long line is laid out only up to the render limit`() {
        val view = viewOf("x".repeat(EditorView.MAX_RENDERED_LINE_CHARS * 2))
        view.prepare(400, 200)
        val line = view.frame.lines.single()
        assertEquals(EditorView.MAX_RENDERED_LINE_CHARS, line.shownLength)
        assertEquals(EditorView.MAX_RENDERED_LINE_CHARS, line.layout.result.layoutInput.text.length)
    }
}
