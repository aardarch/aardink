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
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.SymbolKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

class EditorStringsTest {
    /**
     * Every member of the table, called with sample arguments where it takes any, by its JVM name. Each
     * argument differs from the others (numbers from 7 up, text `arg1` and on), so [placeholdersAreAllUsed]
     * can tell which ones a wording left out.
     */
    private fun allStrings(strings: EditorStrings, number: (index: Int) -> Int = { 7 + it }): Map<String, String> =
        EditorStrings::class.java.declaredMethods
            .filter { Modifier.isPublic(it.modifiers) && !Modifier.isStatic(it.modifiers) && it.returnType == String::class.java }
            .associate { method -> method.name to method.invoke(strings, *sampleArguments(method, number).toTypedArray()) as String }

    private fun sampleArguments(
        method: Method,
        number: (index: Int) -> Int = {
            7 + it
        },
    ): List<Any> = method.parameterTypes.mapIndexed { index, type ->
        when (type) {
            Int::class.javaPrimitiveType -> number(index)
            String::class.java -> "arg${index + 1}"
            SymbolKind::class.java -> SymbolKind.Class
            DiagnosticSeverity::class.java -> DiagnosticSeverity.Error
            EditorCommand::class.java -> EditorCommand.ToggleComment
            else -> fail("No sample argument for ${method.name}'s ${type.simpleName}")
        }
    }

    /** The editor's own languages, by a tag of each, US English first. */
    private val languages: Map<String, EditorStrings> = EditorStrings.availableLanguageTags
        .associateWith { EditorStrings.forLanguageTag(it) }
        .entries.distinctBy { System.identityHashCode(it.value) }
        .associate { it.key to it.value }

    @Test
    fun noStringIsBlank() {
        assertTrue(languages.size > 1, "the languages were found: ${languages.keys}")
        for ((tag, strings) in languages) {
            val all = allStrings(strings)
            assertTrue(all.size > 50, "$tag: the table was read: ${all.size} members")
            val blank = all.filterValues { it.isBlank() }.keys
            assertTrue(blank.isEmpty(), "$tag: blank strings: $blank")
            for (kind in SymbolKind.entries) assertTrue(strings.symbolKindLabel(kind).isNotBlank(), "$tag: $kind has no label")
            for (severity in DiagnosticSeverity.entries) {
                assertTrue(
                    strings.severityName(severity).isNotBlank(),
                    "$tag: $severity has no name",
                )
            }
        }
    }

    /**
     * Each function's wording says every number and every text it is given, in every language: a
     * translation that drops `$count` or the name being renamed is caught here. The kinds (a symbol's,
     * a problem's) are words chosen by the function, not text in it, and a completion's detail is optional.
     */
    @Test
    fun placeholdersAreAllUsed() {
        val functions = EditorStrings::class.java.declaredMethods.filter {
            Modifier.isPublic(it.modifiers) && !Modifier.isStatic(it.modifiers) && it.returnType == String::class.java &&
                it.parameterCount > 0
        }
        for ((tag, strings) in languages) {
            for (method in functions) {
                val args = sampleArguments(method)
                val text = method.invoke(strings, *args.toTypedArray()) as String
                for (arg in args) {
                    if (arg is SymbolKind || arg is DiagnosticSeverity || arg is EditorCommand) continue
                    assertTrue(arg.toString() in text, "$tag: ${method.name} leaves out $arg: \"$text\"")
                }
            }
        }
    }

    /**
     * A full translation says nothing in English by accident: each member differs from the base,
     * but for those whose wording is the same in that language, named here.
     */
    @Test
    fun fullTranslationsLeaveNothingInEnglish() {
        val sameAsEnglish = mapOf(
            "pt-BR" to setOf("goToLineRange"),
            "sv" to setOf("goToLineRange", "getInfo", "getProblemName"),
        )
        // Symbol kinds that are loanwords, or the same word, in the languages above.
        val kindsNamedAsInEnglish = setOf("enum", "interface", "namespace", "array", "string", "struct", "null", "operator")
        val base = allStrings(EditorStrings.Default)
        for ((tag, same) in sameAsEnglish) {
            val translated = allStrings(EditorStrings.forLanguageTag(tag))
            val untranslated = translated.filter { (name, value) -> base[name] == value }.keys
            assertEquals(same, untranslated, "$tag: members still in English")
            for (kind in SymbolKind.entries.filter { it.name.lowercase() !in kindsNamedAsInEnglish }) {
                assertTrue(
                    EditorStrings.forLanguageTag(tag).symbolKindLabel(kind) != EditorStrings.Default.symbolKindLabel(kind),
                    "$tag: $kind is in English",
                )
            }
        }
    }

    @Test
    fun britishEnglishChangesOnlyTheColours() {
        val base = allStrings(EditorStrings.Default)
        val changed = allStrings(EditorStrings.forLanguageTag("en-GB")).filter { (name, value) -> base[name] != value }
        assertEquals(setOf("getColor", "getPickColor", "getColorPickerName", "getCommandShowColorPicker"), changed.keys)
    }

    /** `docs/i18n/en-US.json`, the base in the JSON form. */
    private val template: String by lazy {
        val file = File("../docs/i18n/en-US.json")
        assertTrue(file.isFile, "run from the module: ${file.absolutePath}")
        file.readText()
    }

    /** Every member, kind and count [strings] words, at the sample arguments, at 1 and at 0. */
    private fun everything(strings: EditorStrings): Map<String, String> = buildMap {
        putAll(allStrings(strings))
        putAll(allStrings(strings) { 1 }.mapKeys { "${it.key}(1)" })
        putAll(allStrings(strings) { 0 }.mapKeys { "${it.key}(0)" })
        for (kind in SymbolKind.entries) put("symbolKindLabel($kind)", strings.symbolKindLabel(kind))
        for (severity in DiagnosticSeverity.entries) put("severityName($severity)", strings.severityName(severity))
        put("completionItem(no detail)", strings.completionItem("label", null, 2, 5))
        for ((errors, warnings) in listOf(
            0 to 0,
            1 to 0,
            0 to 2,
            1 to 2,
        )) {
            put("problemCount($errors, $warnings)", strings.problemCount(errors, warnings))
        }
    }

    /**
     * The template read over any base is the base, US English, in every member: it has a key for each
     * and words each as the base does. Read over Portuguese, nothing of Portuguese is left.
     */
    @Test
    fun theJsonTemplateIsTheBase() {
        val expected = everything(EditorStrings.Default)
        for (base in listOf(EditorStrings.Default, EditorStrings.forLanguageTag("pt-BR"))) {
            val strings = EditorStrings.fromJson(template, "en-US", base)
            assertEquals(emptyList(), strings.unusedKeys)
            assertTrue(strings.pluralRulesKnown)
            val actual = everything(strings)
            val differ = expected.keys.filter { expected[it] != actual[it] }.map { "$it: \"${expected[it]}\" / \"${actual[it]}\"" }
            assertTrue(differ.isEmpty(), "the template words these otherwise:\n" + differ.joinToString("\n"))
        }
    }

    /**
     * Every member is read from its key: the template with each of its strings marked changes every
     * member, so a member added later without a key in the JSON form fails here.
     */
    @Test
    fun everyMemberIsReadFromTheJson() {
        fun mark(element: JsonElement): JsonElement = when (element) {
            is JsonObject -> JsonObject(element.mapValues { mark(it.value) })
            is JsonPrimitive -> if (element.isString) JsonPrimitive("«" + element.content + "»") else element
            else -> element
        }
        val marked = mark(Json.parseToJsonElement(template)).toString()
        val strings = EditorStrings.fromJson(marked, "en-US")
        assertEquals(emptyList(), strings.unusedKeys)
        val base = everything(EditorStrings.Default)
        val unchanged = everything(strings).filter { (name, value) -> base[name] == value }.keys
        assertTrue(unchanged.isEmpty(), "members not read from the JSON: $unchanged")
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
        val found = ui.walkTopDown().filter { it.extension == "kt" && !it.name.startsWith("EditorStrings") }.flatMap { file ->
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
