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

import com.aardarch.aardink.core.TextEdit
import com.aardarch.aardink.ui.view.InlineFixture.viewOf
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.measureTime

/** The 0.17 spike's step H2: finding a line from a scroll position with 5,000 zones over 100,000 lines, and without. */
class ViewZonesScaleTest {

    @Test
    fun `5,000 zones over 100,000 lines do not slow finding a line`() {
        val lines = 100_000
        val text = (0 until lines).joinToString("\n") { "line $it of the document" }
        val report = ArrayList<String>()
        for (count in listOf(0, 5_000)) {
            val view = viewOf(text)
            view.prepare(600, 400)
            val zones = List(count) { ViewZone(view.state.document.lineStart(it * (lines / count)), true, null) {} }
            val add = measureTime {
                if (count > 0) view.zones.add(view.state.document, zones)
                view.prepare(600, 400) { 30 }
            }
            val map = view.lineMap
            val random = Random(1)
            val total = map.totalRows * 20f + map.totalExtra
            val ys = FloatArray(1_000_000) { random.nextFloat() * total }
            var sum = 0L
            repeat(3) { for (y in ys) sum += map.lineAtY(y, 20f) }
            val find = measureTime { for (y in ys) sum += map.lineAtY(y, 20f) }
            val tops = measureTime { for (y in ys) sum += view.contentTop((y / total * (lines - 1)).toInt()).toLong() }
            val document = view.state.document
            val newlines = List(300) { i ->
                measureTime {
                    val at = document.lineStart(500)
                    view.state.applyTextEdits(listOf(TextEdit(at until at, if (i % 2 == 0) "\n" else "x")))
                    view.prepare(600, 400) { 30 }
                }.inWholeMicroseconds
            }
            fun median(enter: Boolean) = newlines.filterIndexed { i, _ -> i >= 100 && (i % 2 == 0) == enter }.sorted()[50]
            report += "H2 $count zones: added and laid out in ${add.inWholeMilliseconds} ms; " +
                "line at y ${find.inWholeNanoseconds / ys.size} ns; top of line ${tops.inWholeNanoseconds / ys.size} ns; " +
                "Enter ${median(enter = true)} us, a character ${median(enter = false)} us ($sum)"
            assertTrue(find.inWholeNanoseconds / ys.size < 2_000)
        }
        report.forEach(::println)
    }
}
