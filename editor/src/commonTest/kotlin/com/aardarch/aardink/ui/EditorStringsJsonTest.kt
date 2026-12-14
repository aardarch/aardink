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

import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.SymbolKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditorStringsJsonTest {
    private val russianReferences =
        """{"referencesCount": {"one": "{count} ссылка", "few": "{count} ссылки", "many": "{count} ссылок", "other": "{count} ссылки"}}"""

    @Test
    fun `the tag and not the base chooses the category`() {
        for (base in listOf(EditorStrings.Default, EditorStrings.forLanguageTag("pt-BR"))) {
            val russian = EditorStrings.fromJson(russianReferences, "ru-RU", base)
            assertTrue(russian.pluralRulesKnown)
            assertEquals("21 ссылка", russian.referencesCount(21))
            assertEquals("22 ссылки", russian.referencesCount(22))
            assertEquals("25 ссылок", russian.referencesCount(25))
            assertEquals("11 ссылок", russian.referencesCount(11))
        }
        // The same JSON, read as English: 21 is `other`.
        assertEquals("21 ссылки", EditorStrings.fromJson(russianReferences, "en").referencesCount(21))
    }

    @Test
    fun `a tag whose rules are not written words every number as other, and says so`() {
        val strings = EditorStrings.fromJson(russianReferences, "xx")
        assertFalse(strings.pluralRulesKnown)
        assertEquals("1 ссылки", strings.referencesCount(1))
        assertEquals("21 ссылки", strings.referencesCount(21))
        assertTrue(strings.unusedKeys.isEmpty())
    }

    @Test
    fun `a category left out is worded as other, and without other the base words it`() {
        val strings = EditorStrings.fromJson(
            """{"foldedLines": {"other": "{count} hidden"}, "referencesCount": {"one": "one use"}}""",
            "en",
        )
        assertEquals("1 hidden", strings.foldedLines(1))
        assertEquals("one use", strings.referencesCount(1))
        assertEquals("3 references", strings.referencesCount(3))
    }

    @Test
    fun `a string where categories may be is used for every number`() {
        val strings = EditorStrings.fromJson("""{"diffUnchangedLines": "{count} 行"}""", "ja")
        assertEquals("1 行", strings.diffUnchangedLines(1))
        assertEquals("40 行", strings.diffUnchangedLines(40))
    }

    @Test
    fun `every key the JSON leaves out is the base's`() {
        val portuguese = EditorStrings.forLanguageTag("pt-BR")
        val strings = EditorStrings.fromJson("""{"cut": "Klipp"}""", "sv", portuguese)
        assertEquals("Klipp", strings.cut)
        assertEquals(portuguese.copy, strings.copy)
        assertEquals(portuguese.lineOfLines(2, 9), strings.lineOfLines(2, 9))
        assertEquals(portuguese.problemCount(1, 2), strings.problemCount(1, 2))
        assertEquals(portuguese.symbolKindLabel(SymbolKind.Class), strings.symbolKindLabel(SymbolKind.Class))
        assertEquals(portuguese.completionItem("a", "b", 1, 2), strings.completionItem("a", "b", 1, 2))
    }

    @Test
    fun `placeholders are filled by name, in the wording's order`() {
        val strings = EditorStrings.fromJson(
            """{"lineOfLines": "{lineCount} lines, on {line}", "renamePrompt": "Rename {currentName}"}""",
            "en",
        )
        assertEquals("10 lines, on 4", strings.lineOfLines(4, 10))
        assertEquals("Rename foo", strings.renamePrompt("foo"))
    }

    @Test
    fun `problemCount is worded from its four keys`() {
        val json = """
            {"problemCount": {
                "none": "Inga problem",
                "errors": {"one": "{errors} fel", "other": "{errors} fel"},
                "warnings": {"one": "{warnings} varning", "other": "{warnings} varningar"},
                "separator": " och "
            }}
        """.trimIndent()
        val strings = EditorStrings.fromJson(json, "sv")
        assertEquals("Inga problem", strings.problemCount(0, 0))
        assertEquals("1 fel", strings.problemCount(1, 0))
        assertEquals("2 varningar", strings.problemCount(0, 2))
        assertEquals("1 fel och 2 varningar", strings.problemCount(1, 2))
    }

    @Test
    fun `a part of problemCount left out is the base's`() {
        val strings = EditorStrings.fromJson("""{"problemCount.errors": {"other": "{errors} E"}}""", "en")
        assertEquals("No problems", strings.problemCount(0, 0))
        assertEquals("3 E, 1 warning", strings.problemCount(3, 1))
    }

    @Test
    fun `the kinds have a key each, and problemOnLine names them as the JSON does`() {
        val strings = EditorStrings.fromJson(
            """{"severityName.error": "fel", "symbolKindLabel": {"enumMember": "medlem"}, "problemOnLine": "{severity} – {message}"}""",
            "sv",
        )
        assertEquals("fel", strings.severityName(DiagnosticSeverity.Error))
        assertEquals("warning", strings.severityName(DiagnosticSeverity.Warning))
        assertEquals("medlem", strings.symbolKindLabel(SymbolKind.EnumMember))
        assertEquals("class", strings.symbolKindLabel(SymbolKind.Class))
        assertEquals("fel – oj", strings.problemOnLine(DiagnosticSeverity.Error, "oj"))
    }

    @Test
    fun `a completion is worded with or without its detail`() {
        val strings = EditorStrings.fromJson(
            """{"completionItem": {"withDetail": "{label} ({detail}), {index}/{count}", "withoutDetail": "{label}, {index}/{count}"}}""",
            "en",
        )
        assertEquals("map (fun), 1/3", strings.completionItem("map", "fun", 1, 3))
        assertEquals("map, 1/3", strings.completionItem("map", null, 1, 3))
        assertEquals("map, 1/3", strings.completionItem("map", " ", 1, 3))
    }

    @Test
    fun `a key written with a dot and the same key in an object are the same key`() {
        val flat = EditorStrings.fromJson("""{"severityName.hint": "tips"}""", "sv")
        val nested = EditorStrings.fromJson("""{"severityName": {"hint": "tips"}}""", "sv")
        assertEquals("tips", flat.severityName(DiagnosticSeverity.Hint))
        assertEquals("tips", nested.severityName(DiagnosticSeverity.Hint))
    }

    @Test
    fun `what cannot be taken is reported, and the rest loads`() {
        val json = """
            {
                "cut": "Klipp",
                "laterMember": "from a later version",
                "copy": 3,
                "lineOfLines": "Rad {line} av {lines}",
                "foldedLines": {"one": "{count} rad", "fewer": "{count}", "other": "{count} rader"},
                "referencesCount": {"one": "{n} ref"},
                "severityName": {"fatal": "ödesdigert"},
                "symbolKindLabel.class": ["klass"]
            }
        """.trimIndent()
        val strings = EditorStrings.fromJson(json, "sv")
        assertEquals(
            listOf(
                "laterMember",
                "copy",
                "lineOfLines",
                "foldedLines.fewer",
                "referencesCount.one",
                "severityName.fatal",
                "symbolKindLabel.class",
            ),
            strings.unusedKeys,
        )
        assertEquals("Klipp", strings.cut)
        assertEquals("Copy", strings.copy)
        assertEquals("Line 1 of 2", strings.lineOfLines(1, 2))
        assertEquals("1 rad", strings.foldedLines(1))
        assertEquals("5 rader", strings.foldedLines(5))
        assertEquals("1 reference", strings.referencesCount(1))
        assertEquals("class", strings.symbolKindLabel(SymbolKind.Class))
    }

    @Test
    fun `braces that are not a placeholder are text`() {
        val strings = EditorStrings.fromJson("""{"toolbarInsertChar": "Type { or {char}", "cut": "{cut}"}""", "en")
        assertEquals("Type { or }", strings.toolbarInsertChar("}"))
        assertEquals("{cut}", strings.cut)
        assertTrue(strings.unusedKeys.isEmpty())
    }

    @Test
    fun `JSON that is not an object is refused`() {
        assertFailsWith<IllegalArgumentException> { EditorStrings.fromJson("{\"cut\": ", "en") }
        assertFailsWith<IllegalArgumentException> { EditorStrings.fromJson("[\"cut\"]", "en") }
        assertFailsWith<IllegalArgumentException> { EditorStrings.fromJson("\"cut\"", "en") }
    }
}
