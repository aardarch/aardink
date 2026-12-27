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
package com.aardarch.aardink.languages

import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.FormattingOptions
import com.aardarch.aardink.languages.builtin.KotlinLanguageService
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KotlinLanguageServiceTest {

    private suspend fun diagnose(text: String) = KotlinLanguageService.diagnostics(CodeDocument(text))

    @Test
    fun `valid Kotlin produces no diagnostics`() = runTest {
        val src = """
            package com.example
            @Composable
            fun Hello(name: String = "World") {
                val list = listOf(1, 2, 3)
                list.forEach { println(it) }
            }
        """.trimIndent()
        assertTrue(diagnose(src).isEmpty())
    }

    @Test
    fun `unclosed string flagged`() = runTest {
        val diags = diagnose("val x = \"hello")
        assertEquals(1, diags.size)
        assertEquals(DiagnosticSeverity.Error, diags[0].severity)
        assertTrue(diags[0].message.contains("Unterminated string", ignoreCase = true))
    }

    @Test
    fun `delimiters inside character literals are data`() = runTest {
        assertTrue(diagnose("val closing = '}'").isEmpty())
        assertTrue(diagnose("val opening = '{'").isEmpty())
        assertTrue(diagnose("fun f() { val p = '(' }").isEmpty())
        assertTrue(diagnose("""val escaped = '\''""").isEmpty())
        assertTrue(diagnose("""val backslash = '\\'""").isEmpty())
    }

    @Test
    fun `a lone quote does not hide a real unmatched delimiter`() = runTest {
        // Not a character literal, so the brace after it is still checked.
        val diags = diagnose("val s = \"it's\"\n}")
        assertTrue(diags.any { it.message.contains("Unmatched closing delimiter", ignoreCase = true) })
    }

    @Test
    fun `unmatched delimiter flagged`() = runTest {
        val diags = diagnose("fun foo() { val x = 1 } }")
        assertEquals(1, diags.size)
        assertEquals(DiagnosticSeverity.Error, diags[0].severity)
        assertTrue(diags[0].message.contains("Unmatched closing delimiter", ignoreCase = true))
    }

    @Test
    fun `dot completions suggest stdlib methods`() = runTest {
        val doc = CodeDocument("list.")
        val items = KotlinLanguageService.completions(doc, 5)
        assertTrue(items.any { it.label == "map { }" })
        assertTrue(items.any { it.label == "filter { }" })
    }

    @Test
    fun `annotation completions suggest composable`() = runTest {
        val doc = CodeDocument("@")
        val items = KotlinLanguageService.completions(doc, 1)
        assertTrue(items.any { it.label == "Composable" })
    }

    @Test
    fun `a space does not ask for completions`() {
        assertFalse(' ' in KotlinLanguageService.triggerCharacters)
    }

    @Test
    fun `nothing is offered in a comment`() = runTest {
        for (src in listOf("// see list.", "val a = 1 // note ", "/* one\ntwo.", "/** @", "/* a /* b */ c.", "val c = '\"' // x.")) {
            assertEquals(emptyList(), KotlinLanguageService.completions(CodeDocument(src), src.length).map { it.label }, src)
        }
        // The caret decides, not what follows it.
        assertEquals(emptyList(), KotlinLanguageService.completions(CodeDocument("/* a. */ b"), 5).map { it.label })
        for (src in listOf("// note\nlist.", "/* a /* b */ c */ list.", "val u = \"http://x\".", "val r = \"\"\"/* \"\"\".", "a / b.")) {
            assertTrue(KotlinLanguageService.completions(CodeDocument(src), src.length).any { it.label == "map { }" }, src)
        }
    }

    @Test
    fun `auto close brackets and quotes`() {
        val doc = CodeDocument("")
        assertEquals("}", KotlinLanguageService.autoClose(doc, 0, '{'))
        assertEquals(")", KotlinLanguageService.autoClose(doc, 0, '('))
        assertEquals("\"", KotlinLanguageService.autoClose(doc, 0, '"'))
    }

    @Test
    fun `format indents code blocks`() = runTest {
        val doc = CodeDocument("fun foo() {\nval x = 1\n}")
        val formatted = KotlinLanguageService.format(doc)
        assertEquals("fun foo() {\n    val x = 1\n}", formatted)
    }

    @Test
    fun `format indents with the editor's tab size and tabs`() = runTest {
        val src = "fun foo() {\nif (x) {\nval y = 1\n}\n}"
        assertEquals(
            "fun foo() {\n\tif (x) {\n\t\tval y = 1\n\t}\n}",
            KotlinLanguageService.format(CodeDocument(src), FormattingOptions(insertSpaces = false)),
        )
        assertEquals(
            "fun foo() {\n  if (x) {\n    val y = 1\n  }\n}",
            KotlinLanguageService.format(CodeDocument(src), FormattingOptions(tabSize = 2)),
        )
    }

    @Test
    fun `enter indents one level more after a brace, in tabs or spaces`() {
        val doc = CodeDocument("\tfun foo() {\n")
        assertEquals("\t\t", KotlinLanguageService.smartIndent(doc, 1, FormattingOptions(insertSpaces = false)))
        assertEquals("        ", KotlinLanguageService.smartIndent(doc, 1, FormattingOptions()))
        val closing = CodeDocument("    if (x) {\n}")
        assertEquals("    ", KotlinLanguageService.smartIndent(closing, 1, FormattingOptions()))
    }

    @Test
    fun `format preserves raw string contents`() = runTest {
        val q = "\"\"\""
        val src = "fun foo() {\nval s = $q\n    indented   \n$q\nval x = 1\n}"
        val formatted = KotlinLanguageService.format(CodeDocument(src))
        assertTrue(formatted.contains("\n    indented   \n"), "raw string content is data: $formatted")
        assertTrue(formatted.contains("\n    val x = 1\n"), "code after the string is still indented: $formatted")
    }

    @Test
    fun `a brace in a comment or a string does not shift the indent`() = runTest {
        val src = "fun foo() {\n// {\nval s = \"{\"\nval x = 1\n}"
        val formatted = KotlinLanguageService.format(CodeDocument(src))
        assertEquals("fun foo() {\n    // {\n    val s = \"{\"\n    val x = 1\n}", formatted)
    }

    @Test
    fun `nested block comments are comment all the way to the outer terminator`() = runTest {
        // The inner terminator closes only the inner comment; the brace after it is still comment,
        // so nothing here is an unmatched delimiter.
        val src = "fun f() {\n    /* outer /* inner */ } still comment */\n}"
        assertTrue(diagnose(src).isEmpty(), "was ${diagnose(src).map { it.message }}")
    }

    @Test
    fun `an unterminated nested block comment is still reported`() = runTest {
        val src = "fun f() {\n    /* outer /* inner */\n}"
        val diags = diagnose(src)
        assertEquals(1, diags.size)
        assertEquals(DiagnosticSeverity.Error, diags[0].severity)
        assertTrue(diags[0].message.startsWith("Unterminated block comment"), diags[0].message)
    }

    @Test
    fun `format takes no structure from braces inside a nested comment`() = runTest {
        val src = "fun f() {\n/* a /* b */ { */\nval x = 1\n}"
        val formatted = KotlinLanguageService.format(CodeDocument(src))
        assertEquals("fun f() {\n    /* a /* b */ { */\n    val x = 1\n}", formatted)
    }

    @Test
    fun `format counts every delimiter on a line`() = runTest {
        // `fun f() { if (x) {` opens two blocks; taking only the last character saw one, so the
        // body was under-indented and the closing braces then outdented too far.
        val src = "fun f() { if (x) {\nval y = 1\n}\n}"
        val formatted = KotlinLanguageService.format(CodeDocument(src))
        assertEquals("fun f() { if (x) {\n        val y = 1\n    }\n}", formatted)
    }

    @Test
    fun `format outdents a line that closes several blocks`() = runTest {
        val src = "fun f() {\nrun {\nval y = 1\n} }"
        val formatted = KotlinLanguageService.format(CodeDocument(src))
        assertEquals("fun f() {\n    run {\n        val y = 1\n} }", formatted)
    }

    @Test
    fun `format keeps a closing-then-opening line at one level`() = runTest {
        val src = "fun f() {\nif (x) {\nval y = 1\n} else {\nval z = 2\n}\n}"
        val formatted = KotlinLanguageService.format(CodeDocument(src))
        assertEquals(
            "fun f() {\n    if (x) {\n        val y = 1\n    } else {\n        val z = 2\n    }\n}",
            formatted,
        )
    }

    @Test
    fun `a raw string line still contributes its own delimiters`() = runTest {
        // The line is emitted verbatim, but the brace it opens still counts - otherwise everything
        // after the closing quotes was formatted at column 0.
        val q = "\"\"\""
        val src = "fun f() { val s = $q\ntext\n$q\nval x = 1\n}"
        val formatted = KotlinLanguageService.format(CodeDocument(src))
        assertTrue(formatted.contains("\n    val x = 1\n"), "code after the raw string stays indented: $formatted")
        assertTrue(formatted.endsWith("\n}"), "the closing brace returns to column 0: $formatted")
    }

    @Test
    fun `format does not read an apostrophe in a backtick name as a char literal`() = runTest {
        // `it's` opens no literal; treating it as one swallowed the brace and left the body unindented.
        val src = "fun `it's fine`() {\nval x = 1\n}"
        assertEquals("fun `it's fine`() {\n    val x = 1\n}", KotlinLanguageService.format(CodeDocument(src)))
        // A real char literal is still data: its brace is not structure.
        assertEquals("fun f() {\n    val y = '{'\n}", KotlinLanguageService.format(CodeDocument("fun f() {\nval y = '{'\n}")))
    }
}
