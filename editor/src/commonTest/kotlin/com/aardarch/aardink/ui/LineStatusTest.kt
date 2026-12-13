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

import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.DiagnosticSeverity
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** The problems the screen-reader mode says are on a line: those the gutter and the squiggles put there. */
class LineStatusTest {

    private fun problem(range: IntRange, message: String, severity: DiagnosticSeverity = DiagnosticSeverity.Error) =
        Diagnostic(range, message, severity)

    private fun status(text: String, line: Int, vararg diagnostics: Diagnostic): List<String> =
        lineStatus(EditorStrings.Default, CodeEditorState(text), null, DiagnosticLines(diagnostics.toList()), line)

    @Test
    fun `a problem ending just before a line is not on it`() {
        // "abc\ndef": 0..3 is "abc" and its line break; line 2 starts at 4.
        assertEquals(listOf("error: first"), status("abc\ndef", 0, problem(0..3, "first")))
        assertEquals(emptyList(), status("abc\ndef", 1, problem(0..3, "first")))
    }

    @Test
    fun `an empty problem is on the line where it starts`() {
        assertEquals(listOf("error: here"), status("abc\ndef", 1, problem(4 until 4, "here")))
        assertEquals(emptyList(), status("abc\ndef", 0, problem(4 until 4, "here")))
    }

    @Test
    fun `a problem over several lines is on each, worst first, hints left out`() {
        val text = "a\nb\nc\nd"
        val diagnostics = arrayOf(
            problem(6..6, "late warning", DiagnosticSeverity.Warning),
            problem(0..4, "long", DiagnosticSeverity.Warning),
            problem(2..2, "hint", DiagnosticSeverity.Hint),
            problem(2..2, "error"),
        )
        assertEquals(listOf("error: error", "warning: long"), status(text, 1, *diagnostics))
        assertEquals(listOf("warning: long"), status(text, 2, *diagnostics))
        assertEquals(listOf("warning: late warning"), status(text, 3, *diagnostics))
    }

    @Test
    fun `the index finds what a scan of every problem finds`() {
        val random = Random(14)
        repeat(50) {
            val all = List(random.nextInt(0, 40)) {
                val first = random.nextInt(0, 200)
                val length = random.nextInt(-1, 30) // -1: an empty range
                problem(first..first + length, "p$it", DiagnosticSeverity.entries[random.nextInt(DiagnosticSeverity.entries.size)])
            }
            val lines = DiagnosticLines(all)
            repeat(20) {
                val start = random.nextInt(0, 220)
                val end = start + random.nextInt(0, 20)
                val scanned = all
                    .filter {
                        it.severity != DiagnosticSeverity.Hint && it.range.first <= end &&
                            maxOf(it.range.first, it.range.last) >= start
                    }
                    .sortedWith(compareBy<Diagnostic> { it.severity }.thenBy { it.range.first })
                assertEquals(scanned.toSet(), lines.on(start, end).toSet(), "on($start, $end)")
                assertEquals(scanned.map { it.severity }, lines.on(start, end).map { it.severity }, "worst first")
            }
        }
    }
}
