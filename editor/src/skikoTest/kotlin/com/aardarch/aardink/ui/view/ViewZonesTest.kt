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
import com.aardarch.aardink.core.FoldRange
import com.aardarch.aardink.core.FoldState
import com.aardarch.aardink.core.TextEdit
import com.aardarch.aardink.ui.view.InlineFixture.LINE_HEIGHT
import com.aardarch.aardink.ui.view.InlineFixture.PADDING
import com.aardarch.aardink.ui.view.InlineFixture.viewOf
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The 0.17 spike's step H1 (docs/spikes/0.17-host-surfaces.md): rows with a height in pixels, in the row map and the view. */
class ViewZonesTest {

    private val text = (0 until 200).joinToString("\n") { "line $it" }

    private fun EditorView.zone(line: Int, height: Int?, above: Boolean = true): ViewZone {
        val zone = ViewZone(state.document.lineStart(line), above, height) {}
        zones.add(state.document, listOf(zone))
        return zone
    }

    /** [ViewFrame] line tops on screen, by line. */
    private fun EditorView.screenTop(line: Int): Float =
        checkNotNull(frame.find(line)) { "line $line is not on screen" }.top - frame.scrollY

    @Test
    fun `the map finds every line from its pixels as a walk over the lines does`() {
        val random = Random(17)
        repeat(200) { round ->
            val lines = random.nextInt(1, 60)
            val rows = IntArray(lines) { if (it == 0) 1 else random.nextInt(0, 4) }
            val above = IntArray(lines) { if (random.nextInt(3) == 0) random.nextInt(0, 90) else 0 }
            val below = IntArray(lines) { if (random.nextInt(3) == 0) random.nextInt(0, 90) else 0 }
            val map = VisualLineMap()
            map.reset(lines) { rows[it] }
            map.resetExtra(true) { set -> for (i in 0 until lines) set(i, above[i], below[i]) }
            // Some set again afterwards, as measuring does.
            repeat(5) {
                val line = random.nextInt(lines)
                if (rows[line] > 0) {
                    above[line] = random.nextInt(0, 90)
                    below[line] = random.nextInt(0, 90)
                    map.setExtra(line, above[line], below[line])
                }
            }
            var y = 0f
            for (line in 0 until lines) {
                if (rows[line] == 0) continue
                val box = above[line] + rows[line] * 20f + below[line]
                assertEquals(y + above[line], map.firstRowOf(line) * 20f + map.extraBefore(line), "round $round: top of $line")
                for (at in listOf(y, y + box / 2, y + box - 0.5f)) assertEquals(line, map.lineAtY(at, 20f), "round $round: line at $at")
                y += box
            }
            assertEquals(y, map.totalRows * 20f + map.totalExtra)
        }
    }

    @Test
    fun `a zone pushes the lines below it down by its own height and hit testing follows`() {
        val view = viewOf(text)
        view.zone(5, 73)
        view.zone(5, 31, above = false)
        view.prepare(600, 400)
        assertEquals(PADDING + 4 * LINE_HEIGHT, view.screenTop(4))
        assertEquals(PADDING + 5 * LINE_HEIGHT + 73, view.screenTop(5))
        assertEquals(PADDING + 6 * LINE_HEIGHT + 73 + 31, view.screenTop(6))
        for (line in 0..9) {
            assertEquals(line, view.offsetAt(Offset(20f, view.screenTop(line) + 10f)).line)
            assertEquals(line, view.rowAt(view.screenTop(line) + 10f))
        }
        assertEquals(PADDING + 200 * LINE_HEIGHT + 104, view.scroll.contentHeight)
        // On the zone itself: its line, and no failure.
        assertEquals(5, view.offsetAt(Offset(20f, view.screenTop(5) - 10f)).line)
    }

    @Test
    fun `the caret goes past a zone as if it were not there`() {
        val view = viewOf(text)
        view.zone(5, 73)
        view.prepare(600, 400)
        val document = view.state.document
        assertEquals(document.lineStart(5), view.verticalMove(document.lineStart(4), 1))
        assertEquals(document.lineStart(4), view.verticalMove(document.lineStart(5), -1))
        val caret = view.caretRect(document.lineStart(5))
        assertTrue(caret.top >= view.screenTop(5) - 1f && caret.bottom <= view.screenTop(5) + LINE_HEIGHT + 1f, "$caret")
    }

    @Test
    fun `a zone follows its line through edits and stays where deleted text was`() {
        val view = viewOf(text)
        val zone = view.zone(5, 40)
        val document = view.state.document
        view.state.applyTextEdits(listOf(TextEdit(0 until 0, "new\nlines\n")))
        view.prepare(600, 400)
        assertEquals(7, zone.line)
        assertEquals(PADDING + 7 * LINE_HEIGHT + 40, view.screenTop(7))
        // Enter at the start of its line takes it along with the line.
        view.state.applyTextEdits(listOf(TextEdit(document.lineStart(7) until document.lineStart(7), "\n")))
        assertEquals(8, zone.line)
        // Its line deleted together with those around it: where they were.
        view.state.applyTextEdits(listOf(TextEdit(document.lineStart(4) until document.lineStart(12), "")))
        view.prepare(600, 400)
        assertEquals(4, zone.line)
        assertEquals(PADDING + 4 * LINE_HEIGHT + 40, view.screenTop(4))
        // At the end of a line, Enter leaves it.
        val after = ViewZone(document.lineEnd(20), above = false, height = 10) {}
        view.zones.add(document, listOf(after))
        view.state.applyTextEdits(listOf(TextEdit(document.lineEnd(20) until document.lineEnd(20), "\n")))
        assertEquals(20, after.line)
    }

    @Test
    fun `zones left on one line are measured only on screen and a new text drops them`() {
        val view = viewOf(text)
        for (line in 5 until 105) view.zone(line, null)
        view.state.applyTextEdits(listOf(TextEdit(view.state.document.lineStart(5) until view.state.document.lineStart(105), "")))
        val measured = HashSet<ViewZone>()
        for (y in listOf(0f, 1_000f, 1_400f, 700f)) {
            measured.clear()
            view.scroll.scrollToY(y)
            view.prepare(600, 400) {
                measured += it
                30
            }
            assertTrue(measured.size in 1..22, "at $y: ${measured.size} of 100 measured")
        }
        view.state.loadText("other")
        view.prepare(600, 400) { 30 }
        assertTrue(view.zones.isEmpty)
        assertEquals(PADDING + LINE_HEIGHT, view.scroll.contentHeight)
    }

    @Test
    fun `a zone in a closed fold takes no room`() {
        val folds = FoldState()
        folds.updateFoldableRanges(listOf(FoldRange(3, 8, "...")))
        val view = viewOf(text, foldState = folds)
        view.zone(5, 40)
        view.prepare(600, 400)
        assertEquals(PADDING + 9 * LINE_HEIGHT + 40, view.screenTop(9))
        folds.toggle(3)
        view.prepare(600, 400)
        assertEquals(PADDING + 4 * LINE_HEIGHT, view.screenTop(9))
        folds.toggle(3)
        view.prepare(600, 400)
        assertEquals(PADDING + 9 * LINE_HEIGHT + 40, view.screenTop(9))
    }

    @Test
    fun `a zone measured late moves only what is below it and what comes in from above moves nothing`() {
        val view = viewOf(text)
        for (line in 5 until 200 step 5) view.zone(line, null)
        val height: (ViewZone) -> Int = { 37 + it.line % 50 }
        view.prepare(600, 400, height)
        // Down: what is on screen above the new zone stays where the scroll put it.
        var y = 0f
        while (y < 2_000f) {
            val before = view.frame.lines.associate { it.line to it.top - view.frame.scrollY }
            y = view.scroll.scrollY + 30f
            view.scroll.scrollToY(y)
            view.prepare(600, 400, height)
            for (line in view.frame.lines) before[line.line]?.let { assertEquals(it - 30f, line.top - view.frame.scrollY, 0.51f) }
        }
        // Straight to the middle, then up over zones never measured, by less and by more than they are
        // counted as: the lines on screen move by the scroll alone.
        for (delta in listOf(10f, 30f, 120f)) {
            val fresh = viewOf(text)
            for (line in 5 until 200 step 5) fresh.zone(line, null)
            fresh.prepare(600, 400, height)
            fresh.scroll.scrollToY(3_500f)
            fresh.prepare(600, 400, height)
            repeat((2_400 / delta).toInt()) { step ->
                val before = fresh.frame.lines.associate { it.line to it.top - fresh.frame.scrollY }
                fresh.scroll.scrollToY(fresh.scroll.scrollY - delta)
                fresh.prepare(600, 400, height)
                for (line in fresh.frame.lines) {
                    before[line.line]?.let {
                        assertEquals(it + delta, line.top - fresh.frame.scrollY, 0.51f, "by $delta, step $step, line ${line.line}")
                    }
                }
                val first = fresh.frame.lines.first()
                assertTrue(
                    fresh.contentTop(first.line) - fresh.lineMap.extraAbove(first.line) <= fresh.scroll.scrollY,
                    "by $delta, step $step: a gap at the top",
                )
            }
        }
    }

    @Test
    fun `a zone that measures lower than counted leaves no gap at the top`() {
        val view = viewOf(text)
        view.zones.estimate = 300
        for (line in 5 until 200 step 5) view.zone(line, null)
        view.prepare(600, 400) { 25 }
        view.scroll.scrollToY(6_000f)
        view.prepare(600, 400) { 25 }
        repeat(80) { step ->
            view.scroll.scrollToY(view.scroll.scrollY - 40f)
            view.prepare(600, 400) { 25 }
            val first = view.frame.lines.first()
            assertTrue(
                view.contentTop(first.line) - view.lineMap.extraAbove(first.line) <= view.scroll.scrollY + 0.5f || first.line == 0,
                "step $step: a gap at the top",
            )
        }
    }
}
