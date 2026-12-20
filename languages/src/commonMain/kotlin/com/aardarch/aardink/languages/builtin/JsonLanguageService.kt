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
package com.aardarch.aardink.languages.builtin

import androidx.compose.ui.graphics.Color
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.ColorInfo
import com.aardarch.aardink.core.ColorPresentation
import com.aardarch.aardink.core.CompletionItem
import com.aardarch.aardink.core.CompletionKind
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.DocumentSymbol
import com.aardarch.aardink.core.FormattingOptions
import com.aardarch.aardink.languages.internal.BaseLanguageService
import com.aardarch.aardink.languages.internal.CooperativePacer
import com.aardarch.aardink.languages.internal.HexColors
import com.aardarch.aardink.languages.internal.diagnosticsPacer
import com.aardarch.aardink.languages.internal.json.JsonSymbols

/**
 * Hand-written JSON validator, auto-close provider, completion provider, and formatter.
 * Reports syntax errors and duplicate keys as [Diagnostic]s with character-range precision.
 */
public object JsonLanguageService : BaseLanguageService() {

    override val triggerCharacters: Set<Char> = setOf('{', '[', ':', '"', ',')

    /** String values that are a hex colour, `#rgb` to `#rrggbbaa`. */
    override suspend fun documentColors(document: CodeDocument): List<ColorInfo> = HexColors.quoted(document.text, json = true)

    override suspend fun colorPresentations(document: CodeDocument, info: ColorInfo, color: Color): List<ColorPresentation> =
        HexColors.presentation(document, info, color, alphaFirst = false)

    override suspend fun diagnostics(document: CodeDocument): List<Diagnostic> {
        val text = document.text
        if (text.isBlank()) return emptyList()
        val parser = JsonParser(text, diagnosticsPacer())
        val diag = parser.parse() ?: return emptyList()
        return listOf(diag.toDiagnostic(document))
    }

    override suspend fun documentSymbols(document: CodeDocument): List<DocumentSymbol> = JsonSymbols.of(document.text, diagnosticsPacer())

    override fun autoClose(document: CodeDocument, offset: Int, charTyped: Char): String? = when (charTyped) {
        '{' -> "}"
        '[' -> "]"
        '"' -> "\""
        else -> null
    }

    override fun smartIndent(document: CodeDocument, lineIndex: Int, options: FormattingOptions): String {
        if (lineIndex <= 0) return ""
        val prevLine = document.lineText(lineIndex - 1)
        val trimmedPrev = prevLine.trim()
        val currLine = document.lineText(lineIndex).trim()

        var levels = 0
        if (trimmedPrev.endsWith("{") || trimmedPrev.endsWith("[") || trimmedPrev.endsWith(":")) levels++
        if (currLine.startsWith("}") || currLine.startsWith("]")) levels--
        return options.indentAfter(prevLine, levels)
    }

    override suspend fun completions(document: CodeDocument, cursorOffset: Int): List<CompletionItem> {
        val text = document.text
        val clampedOffset = cursorOffset.coerceIn(0, text.length)
        val textBefore = text.take(clampedOffset).trimEnd()

        if (textBefore.endsWith(":")) {
            return listOf(
                CompletionItem("true", CompletionKind.Value, " true"),
                CompletionItem("false", CompletionKind.Value, " false"),
                CompletionItem("null", CompletionKind.Value, " null"),
                CompletionItem("\"\"", CompletionKind.Value, " \"\""),
                CompletionItem("{}", CompletionKind.Snippet, " {\n\t\$0\n}", isSnippet = true),
                CompletionItem("[]", CompletionKind.Snippet, " [\n\t\$0\n]", isSnippet = true),
            )
        }

        // A comma continues whatever container it sits in, so `[1,` wants another element, not a
        // property that would leave the array invalid.
        val afterComma = textBefore.endsWith(",")
        val container = if (afterComma) enclosingContainer(textBefore) else textBefore.lastOrNull()
        return when (container) {
            '{' -> listOf(
                CompletionItem("\"id\"", CompletionKind.Property, "\"id\": \"\""),
                CompletionItem("\"name\"", CompletionKind.Property, "\"name\": \"\""),
                CompletionItem("\"type\"", CompletionKind.Property, "\"type\": \"\""),
                CompletionItem("\"version\"", CompletionKind.Property, "\"version\": \"\""),
                CompletionItem("\"enabled\"", CompletionKind.Property, "\"enabled\": true"),
            )

            '[' -> {
                val gap = if (afterComma) " " else ""
                listOf(
                    CompletionItem("true", CompletionKind.Value, "${gap}true"),
                    CompletionItem("false", CompletionKind.Value, "${gap}false"),
                    CompletionItem("null", CompletionKind.Value, "${gap}null"),
                    CompletionItem("\"\"", CompletionKind.Value, "$gap\"\""),
                    CompletionItem("{}", CompletionKind.Snippet, "$gap{\n\t\$0\n}", isSnippet = true),
                    CompletionItem("[]", CompletionKind.Snippet, "$gap[\n\t\$0\n]", isSnippet = true),
                )
            }

            else -> emptyList()
        }
    }

    /**
     * The innermost unclosed `{` or `[` before the end of [text], or null at the top level.
     * Strings are skipped, escapes included, so a bracket or comma inside one is data, not structure.
     */
    private fun enclosingContainer(text: String): Char? {
        val open = ArrayDeque<Char>()
        var inString = false
        var escape = false
        for (c in text) {
            if (inString) {
                when {
                    escape -> escape = false
                    c == '\\' -> escape = true
                    c == '"' -> inString = false
                }
                continue
            }
            when (c) {
                '"' -> inString = true
                '{', '[' -> open.addLast(c)
                '}', ']' -> open.removeLastOrNull()
            }
        }
        return open.lastOrNull()
    }

    override suspend fun format(document: CodeDocument, options: FormattingOptions): String {
        val text = document.text
        if (text.isBlank()) return text

        val sb = StringBuilder()
        var depth = 0
        var inString = false
        var escape = false

        var i = 0
        while (i < text.length) {
            val c = text[i]

            if (inString) {
                sb.append(c)
                if (escape) {
                    escape = false
                } else if (c == '\\') {
                    escape = true
                } else if (c == '"') {
                    inString = false
                }
                i++
                continue
            }

            when (c) {
                '"' -> {
                    inString = true
                    sb.append(c)
                }

                '{', '[' -> {
                    sb.append(c)
                    depth++
                    sb.append('\n')
                    sb.append(options.indentOf(depth * options.tabSize))
                }

                '}', ']' -> {
                    depth = (depth - 1).coerceAtLeast(0)
                    sb.append('\n')
                    sb.append(options.indentOf(depth * options.tabSize))
                    sb.append(c)
                }

                ':' -> {
                    sb.append(": ")
                }

                ',' -> {
                    sb.append(',')
                    sb.append('\n')
                    sb.append(options.indentOf(depth * options.tabSize))
                }

                ' ', '\t', '\r', '\n' -> {
                    // Ignore unquoted whitespace
                }

                else -> {
                    sb.append(c)
                }
            }
            i++
        }

        return sb.toString()
    }

    private data class ParseError(val start: Int, val end: Int, val message: String) {
        fun toDiagnostic(document: CodeDocument): Diagnostic {
            val (line, _) = document.offsetToLineCol(start)
            return Diagnostic(
                range = start..end,
                message = message,
                severity = DiagnosticSeverity.Error,
                source = "json",
            )
        }
    }

    private class JsonParser(val text: String, private val pacer: CooperativePacer?) {
        var pos = 0

        suspend fun parse(): ParseError? {
            return try {
                skipWs()
                if (pos >= text.length) return ParseError(0, 0, "Empty JSON document")
                parseValue()
                skipWs()
                if (pos < text.length) {
                    return ParseError(pos, (pos + 1).coerceAtMost(text.length), "Unexpected trailing content")
                }
                null
            } catch (e: ParseFail) {
                ParseError(e.start, e.end, e.description)
            }
        }

        private suspend fun parseValue() {
            pacer?.onProgress(pos)
            skipWs()
            if (pos >= text.length) fail("Expected a JSON value")
            when (val c = text[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true")
                'f' -> parseLiteral("false")
                'n' -> parseLiteral("null")
                '-', in '0'..'9' -> parseNumber()
                else -> fail("Unexpected character '$c'")
            }
        }

        private suspend fun parseObject() {
            expect('{')
            skipWs()
            if (peek() == '}') {
                pos++
                return
            }
            val keys = mutableSetOf<String>()
            while (true) {
                skipWs()
                if (peek() != '"') fail("Expected a string key")
                val keyStart = pos
                // The decoded key, not its spelling: "a" and "\u0061" name one member.
                val keyName = parseString()
                if (!keys.add(keyName)) {
                    fail("Duplicate key '$keyName' in object", keyStart, pos)
                }
                skipWs()
                if (peek() != ':') fail("Expected ':' after object key")
                pos++
                parseValue()
                skipWs()
                when (peek()) {
                    ',' -> {
                        pos++
                        skipWs()
                        if (peek() == '}') fail("Trailing comma in object")
                    }

                    '}' -> {
                        pos++
                        return
                    }

                    null -> fail("Unterminated object")

                    else -> fail("Expected ',' or '}' in object")
                }
            }
        }

        private suspend fun parseArray() {
            expect('[')
            skipWs()
            if (peek() == ']') {
                pos++
                return
            }
            while (true) {
                parseValue()
                skipWs()
                when (peek()) {
                    ',' -> {
                        pos++
                        skipWs()
                        if (peek() == ']') fail("Trailing comma in array")
                    }

                    ']' -> {
                        pos++
                        return
                    }

                    null -> fail("Unterminated array")

                    else -> fail("Expected ',' or ']' in array")
                }
            }
        }

        /**
         * Consumes a string literal and returns the string it denotes, escapes resolved.
         *
         * Callers reading a value discard it; the object parser keeps it, because two members
         * spelled differently can still name the same key — `"a"` and `"a"` are one member.
         */
        private fun parseString(): String {
            val start = pos
            val decoded = StringBuilder()
            expect('"')
            while (pos < text.length) {
                when (val c = text[pos]) {
                    '"' -> {
                        pos++
                        return decoded.toString()
                    }

                    '\\' -> {
                        pos++
                        if (pos >= text.length) fail("Unterminated escape sequence", start)
                        val esc = text[pos]
                        if (esc == 'u') {
                            if (pos + 4 >= text.length) fail("Invalid \\u escape", start)
                            for (k in 1..4) {
                                if (!isHex(text[pos + k])) fail("Invalid \\u escape", start)
                            }
                            decoded.append(text.substring(pos + 1, pos + 5).toInt(16).toChar())
                            pos += 5
                        } else {
                            if (esc !in "\"\\/bfnrt") fail("Invalid escape \\$esc", pos - 1)
                            decoded.append(jsonUnescape(esc))
                            pos++
                        }
                    }

                    '\n' -> fail("Unterminated string", start)

                    else -> if (c.code < 0x20) {
                        fail("Unescaped control character in string", pos)
                    } else {
                        decoded.append(c)
                        pos++
                    }
                }
            }
            fail("Unterminated string", start)
        }

        private fun parseNumber() {
            val start = pos
            if (peek() == '-') pos++
            if (pos >= text.length || !text[pos].isDigit()) fail("Invalid number", start)
            if (text[pos] == '0') {
                pos++
            } else {
                while (pos < text.length && text[pos].isDigit()) pos++
            }
            if (pos < text.length && text[pos] == '.') {
                pos++
                if (pos >= text.length || !text[pos].isDigit()) fail("Invalid number (digit expected after '.')", start)
                while (pos < text.length && text[pos].isDigit()) pos++
            }
            if (pos < text.length && (text[pos] == 'e' || text[pos] == 'E')) {
                pos++
                if (pos < text.length && (text[pos] == '+' || text[pos] == '-')) pos++
                if (pos >= text.length || !text[pos].isDigit()) fail("Invalid number (exponent expected)", start)
                while (pos < text.length && text[pos].isDigit()) pos++
            }
        }

        private fun parseLiteral(literal: String) {
            val start = pos
            if (pos + literal.length > text.length || text.substring(pos, pos + literal.length) != literal) {
                fail("Expected '$literal'", start, start + 1)
            }
            pos += literal.length
        }

        private fun expect(c: Char) {
            if (pos >= text.length || text[pos] != c) fail("Expected '$c'")
            pos++
        }

        private fun peek(): Char? = if (pos < text.length) text[pos] else null

        private fun skipWs() {
            while (pos < text.length && text[pos].isWhitespace()) pos++
        }

        private fun isHex(c: Char): Boolean = c.isDigit() || c in 'a'..'f' || c in 'A'..'F'

        private fun fail(message: String, start: Int = pos, end: Int = (start + 1).coerceAtMost(text.length)): Nothing =
            throw ParseFail(start, end, message)

        private class ParseFail(val start: Int, val end: Int, val description: String) : RuntimeException()
    }
}

/** The character a JSON single-letter escape stands for; the escape set is checked by the caller. */
internal fun jsonUnescape(esc: Char): Char = when (esc) {
    'b' -> '\b'
    'f' -> '\u000C'
    'n' -> '\n'
    'r' -> '\r'
    't' -> '\t'
    else -> esc // '"', '\\' and '/' stand for themselves
}
