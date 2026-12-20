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
import com.aardarch.aardink.core.SymbolKind
import com.aardarch.aardink.languages.internal.BaseLanguageService
import com.aardarch.aardink.languages.internal.CooperativePacer
import com.aardarch.aardink.languages.internal.HexColors
import com.aardarch.aardink.languages.internal.diagnosticsPacer

/**
 * In-process language service for TOML documents.
 * Provides diagnostics (duplicate key detection, syntax validation), completions,
 * auto-close, smart indentation, and formatting.
 */
public object TomlLanguageService : BaseLanguageService() {

    override val triggerCharacters: Set<Char> = setOf('[', '=', '"', '\'', '{', '.')

    private const val MULTILINE_BASIC = "\"\"\""
    private const val MULTILINE_LITERAL = "'''"

    private val CATALOG_SECTIONS = listOf(
        "versions" to "Version catalog dependency versions",
        "libraries" to "Version catalog library declarations",
        "plugins" to "Version catalog plugin declarations",
        "bundles" to "Version catalog library bundles",
    )

    private val LIBRARY_KEYS = listOf(
        "module" to "Group and artifact ID",
        "group" to "Dependency group ID",
        "name" to "Dependency artifact name",
        "version.ref" to "Reference to [versions] entry",
    )

    private val PLUGIN_KEYS = listOf(
        "id" to "Plugin ID",
        "version.ref" to "Reference to [versions] entry",
    )

    /**
     * Tables (`[a.b]`, `[[array]]`) as symbols spanning to the next header, with their keys as
     * children; keys before the first header are top-level symbols. A key's range covers its
     * value, multiline ones included.
     */
    override suspend fun documentSymbols(document: CodeDocument): List<DocumentSymbol> {
        val lineCount = document.lineCount
        if (lineCount == 0 || document.length == 0) return emptyList()
        val states = lineStates(document, diagnosticsPacer())
        val pacer = diagnosticsPacer()
        val top = ArrayList<DocumentSymbol>()
        var table: DocumentSymbol? = null
        var tableKeys = ArrayList<DocumentSymbol>()
        var lastLine = -1

        fun endTable(last: Int) {
            val open = table ?: return
            top += open.copy(range = open.range.first..maxOf(open.range.first, last), children = tableKeys)
            table = null
            tableKeys = ArrayList()
        }

        var i = 0
        while (i < lineCount) {
            pacer?.onProgress(i)
            val line = document.lineText(i)
            val trimmed = line.trimStart()
            val start = document.lineStart(i) + (line.length - trimmed.length)
            if (states[i].isContinuation || trimmed.isEmpty() || trimmed.startsWith("#")) {
                // A table runs on through the comments and blank lines after its last key.
                lastLine = i
                i++
                continue
            }
            // The declaration runs on through the lines that continue its value.
            var end = i
            while (end + 1 < lineCount && states[end + 1].isContinuation) {
                end++
                pacer?.onProgress(end)
            }
            val last = document.lineEnd(end) - 1
            if (trimmed.startsWith("[")) {
                endTable(document.lineEnd(lastLine.coerceAtLeast(0)) - 1)
                val array = trimmed.startsWith("[[")
                val open = if (array) 2 else 1
                // A quoted name may hold a bracket: `["a]b"]` is the table `"a]b"`.
                val close = indexOutsideStrings(trimmed, if (array) "]]" else "]", open).let { if (it < 0) trimmed.length else it }
                val name = trimmed.substring(open, close).trim()
                val nameStart = start + open + (trimmed.substring(open, close).length - trimmed.substring(open, close).trimStart().length)
                table = DocumentSymbol(
                    name = name,
                    kind = if (array) SymbolKind.Array else SymbolKind.Object,
                    range = start..maxOf(start, last),
                    selectionRange = nameStart until nameStart + name.length,
                )
            } else {
                val eq = assignmentIndex(trimmed)
                if (eq > 0) {
                    val key = trimmed.substring(0, eq).trim()
                    val symbol = DocumentSymbol(key, SymbolKind.Property, start..maxOf(start, last), start until start + key.length)
                    if (table != null) tableKeys += symbol else top += symbol
                }
            }
            lastLine = end
            i = end + 1
        }
        endTable(document.lineEnd(lastLine.coerceAtLeast(0)) - 1)
        return top
    }

    /** String values that are a hex colour, `#rgb` to `#rrggbbaa`. */
    override suspend fun documentColors(document: CodeDocument): List<ColorInfo> = HexColors.quoted(document.text, json = false)

    override suspend fun colorPresentations(document: CodeDocument, info: ColorInfo, color: Color): List<ColorPresentation> =
        HexColors.presentation(document, info, color, alphaFirst = false)

    override suspend fun diagnostics(document: CodeDocument): List<Diagnostic> {
        val lineCount = document.lineCount
        if (lineCount == 0 || document.text.isBlank()) return emptyList()

        val diags = mutableListOf<Diagnostic>()
        var currentSection = ""
        // Keys seen per table, keyed by normalized header. Reopening [section] later in the file
        // continues the same table, so its keys must still be remembered; a [[array]] entry starts
        // a fresh instance and gets its own set, which `arrayInstance` counts off.
        // Key paths stay as segment lists rather than a joined string: `"a.b" = 1` is one segment
        // containing a dot and `a.b = 1` is two, which are different TOML keys that a join would
        // conflate. The table key pairs the path with an instance number, 0 for a plain table.
        val keysByTable = mutableMapOf<Pair<List<String>, Int>, MutableSet<List<String>>>()
        val arrayInstances = mutableMapOf<List<String>, Int>()
        var sectionKeys = keysByTable.getOrPut(emptyList<String>() to 0) { mutableSetOf() }
        val lineStates = lineStates(document, diagnosticsPacer())
        val pacer = diagnosticsPacer()

        for (i in 0 until lineCount) {
            pacer?.onProgress(i)
            val lineText = document.lineText(i)
            val trimmed = lineText.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            // Part of a value opened on an earlier line (a multiline string or array), not a
            // declaration of its own.
            if (lineStates[i].isContinuation) continue

            val lineStartOffset = document.lineStart(i)

            // Table header [section] or [[array]] — an inline comment may follow it.
            if (trimmed.startsWith("[")) {
                val header = headerOf(trimmed)
                if (!header.endsWith("]")) {
                    val start = lineStartOffset + lineText.indexOf('[')
                    val end = lineStartOffset + lineText.length
                    diags.add(
                        Diagnostic(
                            range = start..end,
                            message = "Unclosed table header",
                            severity = DiagnosticSeverity.Error,
                            source = "toml",
                        ),
                    )
                } else {
                    currentSection = header
                    val isArrayEntry = header.startsWith("[[")
                    val path = normalizedTablePath(header)
                    // Each [[array]] element is its own table, so give it its own bucket.
                    val instance = if (isArrayEntry) {
                        val next = (arrayInstances[path] ?: 0) + 1
                        arrayInstances[path] = next
                        next
                    } else {
                        0
                    }
                    sectionKeys = keysByTable.getOrPut(path to instance) { mutableSetOf() }
                }
                continue
            }

            // Key = Value — the '=' inside a quoted key ("a=b" = 1) is part of the key.
            val eqIdx = assignmentIndex(lineText)
            if (eqIdx < 0) {
                // Not a table header, comment, blank, or key=value assignment
                val start = lineStartOffset
                val end = lineStartOffset + lineText.length
                diags.add(
                    Diagnostic(
                        range = start..end,
                        message = "Expected '=' in key-value declaration",
                        severity = DiagnosticSeverity.Error,
                        source = "toml",
                    ),
                )
                continue
            }

            val rawKey = lineText.substring(0, eqIdx).trim()
            if (rawKey.isEmpty()) {
                val start = lineStartOffset
                val end = lineStartOffset + eqIdx
                diags.add(
                    Diagnostic(
                        range = start..end,
                        message = "Missing key name before '='",
                        severity = DiagnosticSeverity.Error,
                        source = "toml",
                    ),
                )
            } else if (!sectionKeys.add(normalizedKeyPath(rawKey))) {
                val keyOffset = lineStartOffset + lineText.indexOf(rawKey)
                val keyEnd = keyOffset + rawKey.length
                diags.add(
                    Diagnostic(
                        range = keyOffset..keyEnd,
                        message = "Duplicate key '$rawKey' in section $currentSection",
                        severity = DiagnosticSeverity.Warning,
                        source = "toml",
                    ),
                )
            }
        }

        return diags
    }

    override suspend fun completions(document: CodeDocument, cursorOffset: Int): List<CompletionItem> {
        val (lineIndex, col) = document.offsetToLineCol(cursorOffset)
        val lineText = document.lineText(lineIndex)
        val textBeforeCursor = lineText.take(col).trimStart()

        // 1. Table header completions after typing '[' or '[['
        if (textBeforeCursor == "[" || textBeforeCursor == "[[") {
            val open = textBeforeCursor
            val close = "]".repeat(open.length)
            // The auto-closer has already put a ']' (or ']]') after the cursor. Accepting an item
            // writes the whole header, so the replaced range must swallow those brackets too —
            // otherwise the document ends up as `[versions]]`.
            val lineStart = document.lineStart(lineIndex)
            val headerStart = lineStart + lineText.indexOf('[')
            val trailingBrackets = lineText.drop(col).takeWhile { it == ']' }.length.coerceAtMost(close.length)
            val replaceRange = headerStart until (cursorOffset + trailingBrackets)
            return CATALOG_SECTIONS.mapIndexed { index, (name, doc) ->
                CompletionItem(
                    label = name,
                    kind = CompletionKind.Element,
                    insertText = "$open$name$close",
                    documentation = doc,
                    sortPriority = index,
                    replaceRange = replaceRange,
                )
            }
        }

        // 2. Value completions after '='
        if (textBeforeCursor.endsWith("=")) {
            return listOf(
                CompletionItem("true", CompletionKind.Value, " true"),
                CompletionItem("false", CompletionKind.Value, " false"),
                CompletionItem(
                    label = "{ module = \"...\", version.ref = \"...\" }",
                    kind = CompletionKind.Snippet,
                    insertText = " { module = \"\$1\", version.ref = \"\$2\" }",
                    documentation = "Inline library specification with version reference",
                    isSnippet = true,
                ),
                CompletionItem(
                    label = "{ id = \"...\", version.ref = \"...\" }",
                    kind = CompletionKind.Snippet,
                    insertText = " { id = \"\$1\", version.ref = \"\$2\" }",
                    documentation = "Inline plugin specification",
                    isSnippet = true,
                ),
            )
        }

        // 3. Key completions based on current active section
        val activeSection = findActiveSection(document, lineIndex)
        val keys = when (activeSection) {
            "[libraries]" -> LIBRARY_KEYS
            "[plugins]" -> PLUGIN_KEYS
            else -> return emptyList()
        }
        // These keys are dotted ("version.ref") and '.' is a token boundary to the editor, so a
        // half-typed "version." would survive and be duplicated. Name the range explicitly.
        val keyStart = document.lineStart(lineIndex) + startOfDottedKey(lineText, col)
        return keys.map { (name, doc) ->
            CompletionItem(
                label = name,
                kind = CompletionKind.Property,
                insertText = "$name = \"\$1\"",
                documentation = doc,
                replaceRange = keyStart until cursorOffset,
                isSnippet = true,
            )
        }
    }

    /** Start column of the (possibly dotted) bare key being typed at [col] on [lineText]. */
    private fun startOfDottedKey(lineText: String, col: Int): Int {
        var start = col.coerceIn(0, lineText.length)
        while (start > 0 && (lineText[start - 1].isLetterOrDigit() || lineText[start - 1] in "_-.")) start--
        return start
    }

    override fun autoClose(document: CodeDocument, offset: Int, charTyped: Char): String? = when (charTyped) {
        '[' -> "]"
        '{' -> "}"
        '"' -> "\""
        '\'' -> "'"
        else -> null
    }

    override fun smartIndent(document: CodeDocument, lineIndex: Int, options: FormattingOptions): String {
        if (lineIndex <= 0) return ""
        val prevLine = document.lineText(lineIndex - 1)
        val trimmed = prevLine.trim()
        val opens = trimmed.endsWith("{") || trimmed.endsWith("[") || trimmed.endsWith("=")
        return options.indentAfter(prevLine, if (opens) 1 else 0)
    }

    override suspend fun format(document: CodeDocument, options: FormattingOptions): String {
        val lineCount = document.lineCount
        if (lineCount == 0) return ""

        val formattedLines = mutableListOf<String>()
        val lineStates = lineStates(document, diagnosticsPacer())
        for (i in 0 until lineCount) {
            val line = document.lineText(i)
            // Whitespace inside a multiline string is data — reformatting it changes the document.
            if (lineStates[i].touchesMultilineString) {
                formattedLines.add(line)
                continue
            }
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("[")) {
                formattedLines.add(trimmed)
                continue
            }
            // An array element or inline-table member — an '=' here belongs to the value, not to a
            // key/value declaration this line could be split on.
            if (lineStates[i].isContinuation) {
                formattedLines.add(trimmed)
                continue
            }
            // Split on the assignment '=', never on one inside a quoted key: formatting
            // `"a=b" = 1` must not rewrite the key to `"a = b"`.
            val eqIdx = assignmentIndex(trimmed)
            if (eqIdx > 0) {
                val key = trimmed.substring(0, eqIdx).trim()
                val value = trimmed.substring(eqIdx + 1).trim()
                formattedLines.add("$key = $value")
            } else {
                formattedLines.add(trimmed)
            }
        }
        return formattedLines.joinToString("\n")
    }

    /**
     * How a line relates to the values around it.
     *
     * @param isContinuation The line continues a value opened earlier — a multiline string, array
     *   or inline table — so it is not a declaration in its own right.
     * @param touchesMultilineString Any part of the line lies inside a `"""` / `'''` string, whose
     *   leading and trailing whitespace is data and must survive formatting verbatim.
     */
    private data class TomlLineState(val isContinuation: Boolean, val touchesMultilineString: Boolean)

    /**
     * Classifies every line of [document]. TOML values span lines — `"""` / `'''` strings and
     * bracketed arrays or inline tables — so a line is only its own declaration once the lines
     * above it have closed everything they opened. A whole-document pass gives a [pacer] to pause
     * for the browser.
     */
    private suspend fun lineStates(document: CodeDocument, pacer: CooperativePacer?): List<TomlLineState> {
        val states = ArrayList<TomlLineState>(document.lineCount)
        var openDelimiter: String? = null
        var depth = 0

        for (i in 0 until document.lineCount) {
            pacer?.onProgress(i)
            val line = document.lineText(i)
            val startedInsideString = openDelimiter != null
            val startedInsideValue = startedInsideString || depth > 0
            val isHeader = !startedInsideValue && line.trimStart().startsWith("[")
            var openedString = false
            var j = 0

            while (j < line.length) {
                val delimiter = openDelimiter
                if (delimiter != null) {
                    val close = line.indexOf(delimiter, j)
                    if (close < 0) {
                        j = line.length
                    } else {
                        openDelimiter = null
                        j = close + delimiter.length
                    }
                    continue
                }
                when {
                    line[j] == '#' -> j = line.length

                    line.startsWith(MULTILINE_BASIC, j) || line.startsWith(MULTILINE_LITERAL, j) -> {
                        openDelimiter = line.substring(j, j + 3)
                        openedString = true
                        j += 3
                    }

                    line[j] == '"' || line[j] == '\'' -> j = endOfBasicString(line, j)

                    line[j] == '[' || line[j] == '{' -> {
                        depth++
                        j++
                    }

                    line[j] == ']' || line[j] == '}' -> {
                        depth = (depth - 1).coerceAtLeast(0)
                        j++
                    }

                    else -> j++
                }
            }

            // An unclosed table header is reported on its own line; don't let it swallow the rest
            // of the document as one long continuation.
            if (isHeader) depth = 0
            states.add(TomlLineState(startedInsideValue, startedInsideString || openedString))
        }
        return states
    }

    /**
     * A dotted key as TOML understands it, so two spellings of one key compare equal.
     *
     * `a`, `"a"` and `'a'` all name the key `a`, and `a.b` is the same key path however its
     * segments are quoted. Escapes inside a basic-string segment are resolved; a literal segment
     * has none.
     *
     * The segments stay a list. Joining them back into one string would make `"a.b"` — a single
     * key whose name contains a dot — indistinguishable from the two-segment path `a.b`, which
     * TOML treats as a different key entirely.
     */
    private fun normalizedKeyPath(rawKey: String): List<String> = splitKeySegments(rawKey).map { unquoteKey(it) }

    /** The header's key path, normalized like [normalizedKeyPath]: `[[a.b]]` and `[a.b]` agree. */
    private fun normalizedTablePath(header: String): List<String> = normalizedKeyPath(header.trim().trim('[', ']'))

    /** Splits a dotted key on the dots that separate segments, ignoring any inside quotes. */
    private fun splitKeySegments(rawKey: String): List<String> {
        val segments = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < rawKey.length) {
            val c = rawKey[i]
            when {
                c == '.' -> {
                    segments.add(current.toString())
                    current.clear()
                    i++
                }

                c == '"' || c == '\'' -> {
                    val end = endOfBasicString(rawKey, i)
                    current.append(rawKey, i, end)
                    i = end
                }

                else -> {
                    current.append(c)
                    i++
                }
            }
        }
        segments.add(current.toString())
        return segments
    }

    /** One key segment with its quotes removed and, for a basic string, its escapes resolved. */
    private fun unquoteKey(segment: String): String {
        val s = segment.trim()
        if (s.length < 2) return s
        return when {
            s.startsWith("'") && s.endsWith("'") -> s.substring(1, s.length - 1)
            s.startsWith("\"") && s.endsWith("\"") -> unescapeBasic(s.substring(1, s.length - 1))
            else -> s
        }
    }

    /** A value Unicode can actually encode: within range, and not half of a surrogate pair. */
    private fun isUnicodeScalar(code: Int): Boolean = code in 0..0x10FFFF && code !in 0xD800..0xDFFF

    /**
     * Portable replacement for the JVM-only `StringBuilder.appendCodePoint`: encodes [codePoint]
     * as one UTF-16 code unit, or a surrogate pair for values above the Basic Multilingual Plane.
     * [codePoint] must already be a valid Unicode scalar (see [isUnicodeScalar]) — callers check
     * that before calling this.
     */
    private fun StringBuilder.appendCodePoint(codePoint: Int) {
        if (codePoint <= 0xFFFF) {
            append(codePoint.toChar())
        } else {
            val adjusted = codePoint - 0x10000
            append(((adjusted shr 10) + 0xD800).toChar())
            append(((adjusted and 0x3FF) + 0xDC00).toChar())
        }
    }

    /** Resolves the escapes TOML allows in a basic string; an unknown one is left as written. */
    private fun unescapeBasic(body: String): String {
        if ('\\' !in body) return body
        val out = StringBuilder(body.length)
        var i = 0
        while (i < body.length) {
            val c = body[i]
            if (c != '\\' || i + 1 >= body.length) {
                out.append(c)
                i++
                continue
            }
            when (val esc = body[i + 1]) {
                'b' -> {
                    out.append('\b')
                    i += 2
                }

                't' -> {
                    out.append('\t')
                    i += 2
                }

                'n' -> {
                    out.append('\n')
                    i += 2
                }

                'f' -> {
                    out.append('\u000C')
                    i += 2
                }

                'r' -> {
                    out.append('\r')
                    i += 2
                }

                '"' -> {
                    out.append('"')
                    i += 2
                }

                '\\' -> {
                    out.append('\\')
                    i += 2
                }

                'u', 'U' -> {
                    val digits = if (esc == 'u') 4 else 8
                    val hex = body.drop(i + 2).take(digits)
                    val code = hex.takeIf { it.length == digits }?.toIntOrNull(16)
                    // `\U` takes eight hex digits, so this parses values far outside Unicode, and
                    // surrogate halves are not scalars either. `appendCodePoint` throws on both,
                    // which would crash diagnostics over a malformed key; leave the escape as
                    // written instead, and it simply compares as the text it is.
                    if (code == null || !isUnicodeScalar(code)) {
                        out.append(c)
                        i++
                    } else {
                        out.appendCodePoint(code)
                        i += 2 + digits
                    }
                }

                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString()
    }

    /**
     * The table header at the start of [trimmedLine], with any inline comment dropped —
     * `[versions] # catalog` is a perfectly closed `[versions]`.
     */
    private fun headerOf(trimmedLine: String): String {
        var i = 0
        while (i < trimmedLine.length) {
            val c = trimmedLine[i]
            when {
                c == '#' -> return trimmedLine.substring(0, i).trimEnd()
                c == '"' || c == '\'' -> i = endOfBasicString(trimmedLine, i)
                else -> i++
            }
        }
        return trimmedLine.trimEnd()
    }

    /**
     * Index of the `=` that separates key from value in [line], or -1 when the line has none.
     * An `=` inside a quoted key or after a comment marker is not an assignment.
     */
    private fun assignmentIndex(line: String): Int = indexOutsideStrings(line, "=")

    /**
     * Index of [needle] in [line], searching from [from], or -1 when it has none. A [needle]
     * inside a quoted string or after a comment marker does not count.
     */
    private fun indexOutsideStrings(line: String, needle: String, from: Int = 0): Int {
        var i = from
        while (i < line.length) {
            val c = line[i]
            when {
                c == '#' -> return -1
                line.startsWith(needle, i) -> return i
                c == '"' || c == '\'' -> i = endOfBasicString(line, i)
                else -> i++
            }
        }
        return -1
    }

    /** Index just past the single-line string opening at [start], or the line end if unterminated. */
    private fun endOfBasicString(line: String, start: Int): Int {
        val quote = line[start]
        var i = start + 1
        while (i < line.length) {
            when {
                quote == '"' && line[i] == '\\' -> i += 2
                line[i] == quote -> return i + 1
                else -> i++
            }
        }
        return line.length
    }

    private fun findActiveSection(document: CodeDocument, currentLine: Int): String {
        for (i in currentLine downTo 0) {
            val trimmed = document.lineText(i).trim()
            if (!trimmed.startsWith("[")) continue
            val header = headerOf(trimmed)
            if (header.endsWith("]")) return header
        }
        return ""
    }
}
