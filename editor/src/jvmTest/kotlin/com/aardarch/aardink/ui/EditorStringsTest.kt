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
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.SymbolKind
import java.io.File
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

class EditorStringsTest {
    /** Every member of the table, called with sample arguments where it takes any, by its JVM name. */
    private fun allStrings(strings: EditorStrings): Map<String, String> = EditorStrings::class.java.declaredMethods
        .filter { Modifier.isPublic(it.modifiers) && !Modifier.isStatic(it.modifiers) && it.returnType == String::class.java }
        .associate { method ->
            val args = method.parameterTypes.map<Class<*>, Any> { type ->
                when (type) {
                    Int::class.javaPrimitiveType -> 3
                    String::class.java -> "x"
                    SymbolKind::class.java -> SymbolKind.Class
                    DiagnosticSeverity::class.java -> DiagnosticSeverity.Error
                    else -> fail("No sample argument for ${method.name}'s ${type.simpleName}")
                }
            }
            method.name to method.invoke(strings, *args.toTypedArray()) as String
        }

    @Test
    fun noStringIsBlank() {
        val all = allStrings(EditorStrings.Default)
        assertTrue(all.size > 50, "the table was read: ${all.size} members")
        val blank = all.filterValues { it.isBlank() }.keys
        assertTrue(blank.isEmpty(), "blank strings: $blank")
        for (kind in SymbolKind.entries) assertTrue(EditorStrings.Default.symbolKindLabel(kind).isNotBlank(), "$kind has no label")
    }

    @Test
    fun theBaseIsUsEnglish() {
        assertEquals("Color", EditorStrings.Default.color)
        assertEquals("Pick color…", EditorStrings.Default.pickColor)
        assertEquals("1 reference", EditorStrings.Default.referencesCount(1))
        assertEquals("12 references", EditorStrings.Default.referencesCount(12))
        assertEquals("Line 4 of 10", EditorStrings.Default.lineOfLines(4, 10))
        assertEquals("1 more deleted line", EditorStrings.Default.diffMoreDeletedLines(1))
    }

    @Test
    fun aSubclassOverridesOnlyWhatItChanges() {
        val british = object : EditorStrings() {
            override val color = "Colour"
        }
        val base = allStrings(EditorStrings.Default)
        val changed = allStrings(british).filter { (name, value) -> base[name] != value }
        assertEquals(mapOf("getColor" to "Colour"), changed)
    }

    /**
     * No quoted literal with a letter in it is handed to `Text(`, a content description or a click
     * label in the UI sources: each goes through [EditorStrings]. The glyphs below are marks, not words.
     */
    @Test
    fun theUiHasNoLiteralText() {
        val allowed = setOf(
            "CE", // EditorAttributionBadge's mark
            "Aa", // the find panel's match-case chip
            "ab", // the find panel's whole-word chip
        )
        val ui = File("src/commonMain/kotlin/com/aardarch/aardink/ui")
        assertTrue(ui.isDirectory, "run from the module: ${ui.absolutePath}")
        val handedTo = Regex(
            """(?:\bText\(\s*(?:text\s*=\s*)?|\btext\s*=\s*|contentDescription\s*=\s*|stateDescription\s*=\s*|onClickLabel\s*=\s*|""" +
                """EditorMenuItem\(\s*|\blabel\s*=\s*)"((?:[^"\\]|\\.)*)"""",
        )
        // A template's expressions are code, not text: "${line + 1}" is a number.
        val template = Regex("""\$\{[^}]*}|\$[A-Za-z_][A-Za-z0-9_]*""")
        val found = ui.walkTopDown().filter { it.extension == "kt" && it.name != "EditorStrings.kt" }.flatMap { file ->
            file.readLines().withIndex().flatMap { (index, line) ->
                if (line.trimStart().startsWith("*") || line.trimStart().startsWith("//")) return@flatMap emptyList()
                handedTo.findAll(line).map { it.groupValues[1] }
                    .filter { literal -> literal.replace(template, "").any(Char::isLetter) && literal !in allowed }
                    .map { "${file.name}:${index + 1}: \"$it\"" }
                    .toList()
            }
        }.toList()
        assertTrue(found.isEmpty(), "literals in the UI, to move into EditorStrings:\n" + found.joinToString("\n"))
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun theEditorSaysWhatTheProvidedStringsSay() = runComposeUiTest {
        val strings = object : EditorStrings() {
            override val editorName = "Kodredigerare"
            override fun lineOfLines(line: Int, lineCount: Int) = "Rad $line av $lineCount"
        }
        val state = CodeEditorState("one\ntwo")
        setContent {
            CompositionLocalProvider(LocalEditorStrings provides strings) {
                Box { CodeEditorLayout(state) }
            }
        }
        val node = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Kodredigerare")))
        node.assertCountEquals(1)
        val description = node.fetchSemanticsNodes().single().config[SemanticsProperties.StateDescription]
        assertEquals("Rad 1 av 2", description)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun withoutAProviderTheEditorIsInUsEnglish() = runComposeUiTest {
        setContent { Text(LocalEditorStrings.current.color) }
        onAllNodesWithText("Color").assertCountEquals(1)
    }
}
