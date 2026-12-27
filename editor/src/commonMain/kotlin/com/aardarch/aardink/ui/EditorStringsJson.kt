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

import com.aardarch.aardink.ExperimentalAardinkApi
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.SymbolKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * A table read from the JSON form by [EditorStrings.fromJson]: each key the JSON has, worded as it
 * says, and its `base` for every other. It is a table like any other, to provide as it is; it also
 * says what it could not take.
 *
 * A member is worded from the JSON only by its own key. [problemOnLine] is one to watch: the base
 * words it with the base's [severityName], so a JSON that renames the severities says
 * `problemOnLine` too.
 */
@ExperimentalAardinkApi
public class JsonEditorStrings internal constructor(
    private val base: EditorStrings,
    private val parsed: ParsedEditorStrings,
    private val plural: PluralRule,
    /**
     * The keys not taken, in the order the JSON has them: unknown keys (a table from a later
     * version, a misspelling), values of the wrong type, wordings with a placeholder the key does
     * not have, and plural categories CLDR does not have. A key inside an object is named with a dot:
     * `foldedLines.fewer`. The rest of the JSON loaded.
     */
    public val unusedKeys: List<String>,
    /**
     * Whether the editor has the plural rules of the `languageTag` given. When it does not, every
     * number is worded with the `other` category.
     */
    public val pluralRulesKnown: Boolean,
) : EditorStrings() {
    private fun text(key: String, fallback: String): String = parsed.texts[key] ?: fallback

    private fun worded(key: String, vararg values: Pair<String, Any>): String? = parsed.wordings[key]?.fill(values)

    private fun counted(key: String, count: Int, slot: String = "count"): String? {
        val forms = parsed.plurals[key] ?: return null
        val wording = forms[plural(count)] ?: forms[PluralCategory.Other] ?: return null
        return wording.fill(arrayOf(slot to count))
    }

    override val cut: String = text("cut", base.cut)
    override val copy: String = text("copy", base.copy)
    override val paste: String = text("paste", base.paste)
    override val selectAll: String = text("selectAll", base.selectAll)
    override val editorName: String = text("editorName", base.editorName)

    override fun lineOfLines(line: Int, lineCount: Int): String =
        worded("lineOfLines", "line" to line, "lineCount" to lineCount) ?: base.lineOfLines(line, lineCount)

    override val tabFocusModeOn: String = text("tabFocusModeOn", base.tabFocusModeOn)
    override val tabFocusModeOff: String = text("tabFocusModeOff", base.tabFocusModeOff)

    override fun linePosition(line: Int, column: Int): String =
        worded("linePosition", "line" to line, "column" to column) ?: base.linePosition(line, column)

    override fun lineAnnouncement(line: Int, text: String): String =
        worded("lineAnnouncement", "line" to line, "text" to text) ?: base.lineAnnouncement(line, text)

    override val blankLine: String = text("blankLine", base.blankLine)

    override fun foldedLines(count: Int): String = counted("foldedLines", count) ?: base.foldedLines(count)

    override fun severityName(severity: DiagnosticSeverity): String =
        parsed.texts[SEVERITY_NAME + severity.jsonKey] ?: base.severityName(severity)

    override fun problemOnLine(severity: DiagnosticSeverity, message: String): String =
        worded("problemOnLine", "severity" to severityName(severity), "message" to message)
            ?: base.problemOnLine(severity, message)

    override fun problemCount(errors: Int, warnings: Int): String {
        if (PROBLEM_COUNT_KEYS.none { it in parsed.texts || it in parsed.plurals }) return base.problemCount(errors, warnings)
        if (errors == 0 && warnings == 0) return parsed.texts[PROBLEM_COUNT_NONE] ?: base.problemCount(0, 0)
        val parts = buildList {
            if (errors > 0) add(counted(PROBLEM_COUNT_ERRORS, errors, "errors") ?: base.problemCount(errors, 0))
            if (warnings > 0) add(counted(PROBLEM_COUNT_WARNINGS, warnings, "warnings") ?: base.problemCount(0, warnings))
        }
        return parts.joinToString(parsed.texts[PROBLEM_COUNT_SEPARATOR] ?: ", ")
    }

    override fun completionItem(label: String, detail: String?, index: Int, count: Int): String {
        val shown = detail?.takeIf { it.isNotBlank() }
        val wording = if (shown == null) {
            worded("completionItem.withoutDetail", "label" to label, "index" to index, "count" to count)
        } else {
            worded("completionItem.withDetail", "label" to label, "detail" to shown, "index" to index, "count" to count)
        }
        return wording ?: base.completionItem(label, detail, index, count)
    }

    override val info: String = text("info", base.info)
    override val format: String = text("format", base.format)
    override val formatDocument: String = text("formatDocument", base.formatDocument)
    override val formatSelection: String = text("formatSelection", base.formatSelection)
    override val goToDefinition: String = text("goToDefinition", base.goToDefinition)
    override val findReferences: String = text("findReferences", base.findReferences)
    override val renameSymbol: String = text("renameSymbol", base.renameSymbol)
    override val quickFix: String = text("quickFix", base.quickFix)
    override val quickFixMenu: String = text("quickFixMenu", base.quickFixMenu)
    override val quickFixesAndActions: String = text("quickFixesAndActions", base.quickFixesAndActions)
    override val color: String = text("color", base.color)
    override val pickColor: String = text("pickColor", base.pickColor)
    override val suggestionsName: String = text("suggestionsName", base.suggestionsName)
    override val hoverName: String = text("hoverName", base.hoverName)
    override val parameterHintsName: String = text("parameterHintsName", base.parameterHintsName)
    override val colorPickerName: String = text("colorPickerName", base.colorPickerName)
    override val problemName: String = text("problemName", base.problemName)
    override val dismissDiagnostic: String = text("dismissDiagnostic", base.dismissDiagnostic)

    override fun diagnosticCounter(message: String, current: Int, total: Int): String =
        worded("diagnosticCounter", "message" to message, "current" to current, "total" to total)
            ?: base.diagnosticCounter(message, current, total)

    override val findPlaceholder: String = text("findPlaceholder", base.findPlaceholder)
    override val replacePlaceholder: String = text("replacePlaceholder", base.replacePlaceholder)
    override val replaceButton: String = text("replaceButton", base.replaceButton)
    override val replaceAllButton: String = text("replaceAllButton", base.replaceAllButton)
    override val findShowReplaceDescription: String = text("findShowReplaceDescription", base.findShowReplaceDescription)
    override val findHideReplaceDescription: String = text("findHideReplaceDescription", base.findHideReplaceDescription)
    override val findPreviousMatchDescription: String = text("findPreviousMatchDescription", base.findPreviousMatchDescription)
    override val findNextMatchDescription: String = text("findNextMatchDescription", base.findNextMatchDescription)
    override val findCloseDescription: String = text("findCloseDescription", base.findCloseDescription)
    override val findMatchCaseDescription: String = text("findMatchCaseDescription", base.findMatchCaseDescription)
    override val findWholeWordDescription: String = text("findWholeWordDescription", base.findWholeWordDescription)
    override val findRegexDescription: String = text("findRegexDescription", base.findRegexDescription)
    override val findInSelection: String = text("findInSelection", base.findInSelection)
    override val findPreserveCase: String = text("findPreserveCase", base.findPreserveCase)
    override val findSearchAllFiles: String = text("findSearchAllFiles", base.findSearchAllFiles)
    override val cancel: String = text("cancel", base.cancel)
    override val apply: String = text("apply", base.apply)
    override val goToLineTitle: String = text("goToLineTitle", base.goToLineTitle)
    override val goToLineLabel: String = text("goToLineLabel", base.goToLineLabel)

    override fun goToLineRange(lineCount: Int): String = worded("goToLineRange", "lineCount" to lineCount) ?: base.goToLineRange(lineCount)

    override val goToLineConfirm: String = text("goToLineConfirm", base.goToLineConfirm)
    override val renameTitle: String = text("renameTitle", base.renameTitle)

    override fun renamePrompt(currentName: String): String =
        worded("renamePrompt", "currentName" to currentName) ?: base.renamePrompt(currentName)

    override val renameNewNameLabel: String = text("renameNewNameLabel", base.renameNewNameLabel)
    override val renameConfirm: String = text("renameConfirm", base.renameConfirm)
    override val toolbarUndo: String = text("toolbarUndo", base.toolbarUndo)
    override val toolbarRedo: String = text("toolbarRedo", base.toolbarRedo)
    override val toolbarMoveLeft: String = text("toolbarMoveLeft", base.toolbarMoveLeft)
    override val toolbarMoveRight: String = text("toolbarMoveRight", base.toolbarMoveRight)

    override fun toolbarInsertChar(char: String): String = worded("toolbarInsertChar", "char" to char) ?: base.toolbarInsertChar(char)

    override val goToSymbolPlaceholder: String = text("goToSymbolPlaceholder", base.goToSymbolPlaceholder)
    override val noSymbols: String = text("noSymbols", base.noSymbols)
    override val noMatchingSymbols: String = text("noMatchingSymbols", base.noMatchingSymbols)

    override fun symbolKindLabel(kind: SymbolKind): String = parsed.texts[SYMBOL_KIND_LABEL + kind.jsonKey] ?: base.symbolKindLabel(kind)

    override fun referencesCount(count: Int): String = counted("referencesCount", count) ?: base.referencesCount(count)

    override val diffAcceptChange: String = text("diffAcceptChange", base.diffAcceptChange)
    override val diffRevertChange: String = text("diffRevertChange", base.diffRevertChange)
    override val diffNextChange: String = text("diffNextChange", base.diffNextChange)
    override val diffPreviousChange: String = text("diffPreviousChange", base.diffPreviousChange)
    override val diffViewerName: String = text("diffViewerName", base.diffViewerName)
    override val diffViewerClose: String = text("diffViewerClose", base.diffViewerClose)

    override fun diffViewerChange(index: Int, count: Int): String =
        worded("diffViewerChange", "index" to index, "count" to count) ?: base.diffViewerChange(index, count)

    override val diffLineAdded: String = text("diffLineAdded", base.diffLineAdded)
    override val diffLineRemoved: String = text("diffLineRemoved", base.diffLineRemoved)
    override val diffLineUnchanged: String = text("diffLineUnchanged", base.diffLineUnchanged)

    override fun diffViewerLine(kind: String, line: Int, text: String): String =
        worded("diffViewerLine", "kind" to kind, "line" to line, "text" to text) ?: base.diffViewerLine(kind, line, text)

    override fun diffUnchangedLines(count: Int): String = counted("diffUnchangedLines", count) ?: base.diffUnchangedLines(count)

    override fun diffMoreDeletedLines(count: Int): String = counted("diffMoreDeletedLines", count) ?: base.diffMoreDeletedLines(count)

    override val commandPalettePlaceholder: String = text("commandPalettePlaceholder", base.commandPalettePlaceholder)
    override val noMatchingCommands: String = text("noMatchingCommands", base.noMatchingCommands)
    override val readOnlyMessage: String = text("readOnlyMessage", base.readOnlyMessage)
    override val commandShowCommandPalette: String = text("commandShowCommandPalette", base.commandShowCommandPalette)
    override val commandUndo: String = text("commandUndo", base.commandUndo)
    override val commandRedo: String = text("commandRedo", base.commandRedo)
    override val commandToggleComment: String = text("commandToggleComment", base.commandToggleComment)
    override val commandAddLineComment: String = text("commandAddLineComment", base.commandAddLineComment)
    override val commandRemoveLineComment: String = text("commandRemoveLineComment", base.commandRemoveLineComment)
    override val commandBlockComment: String = text("commandBlockComment", base.commandBlockComment)
    override val commandTriggerSuggest: String = text("commandTriggerSuggest", base.commandTriggerSuggest)
    override val commandShowHover: String = text("commandShowHover", base.commandShowHover)
    override val commandNextProblem: String = text("commandNextProblem", base.commandNextProblem)
    override val commandPreviousProblem: String = text("commandPreviousProblem", base.commandPreviousProblem)
    override val commandFind: String = text("commandFind", base.commandFind)
    override val commandReplace: String = text("commandReplace", base.commandReplace)
    override val commandFindNext: String = text("commandFindNext", base.commandFindNext)
    override val commandFindPrevious: String = text("commandFindPrevious", base.commandFindPrevious)
    override val commandSearchWorkspace: String = text("commandSearchWorkspace", base.commandSearchWorkspace)
    override val commandNextChange: String = text("commandNextChange", base.commandNextChange)
    override val commandPreviousChange: String = text("commandPreviousChange", base.commandPreviousChange)
    override val commandRevertChange: String = text("commandRevertChange", base.commandRevertChange)
    override val commandShowAccessibleDiffViewer: String = text("commandShowAccessibleDiffViewer", base.commandShowAccessibleDiffViewer)
    override val commandGoToLine: String = text("commandGoToLine", base.commandGoToLine)
    override val commandGoToSymbol: String = text("commandGoToSymbol", base.commandGoToSymbol)
    override val commandJumpToBracket: String = text("commandJumpToBracket", base.commandJumpToBracket)
    override val commandFoldAll: String = text("commandFoldAll", base.commandFoldAll)
    override val commandUnfoldAll: String = text("commandUnfoldAll", base.commandUnfoldAll)
    override val commandFold: String = text("commandFold", base.commandFold)
    override val commandUnfold: String = text("commandUnfold", base.commandUnfold)
    override val commandExpandSelection: String = text("commandExpandSelection", base.commandExpandSelection)
    override val commandShrinkSelection: String = text("commandShrinkSelection", base.commandShrinkSelection)
    override val commandSelectLine: String = text("commandSelectLine", base.commandSelectLine)
    override val commandSelectAllOccurrences: String = text("commandSelectAllOccurrences", base.commandSelectAllOccurrences)
    override val commandAddNextOccurrence: String = text("commandAddNextOccurrence", base.commandAddNextOccurrence)
    override val commandSkipOccurrence: String = text("commandSkipOccurrence", base.commandSkipOccurrence)
    override val commandChangeAllOccurrences: String = text("commandChangeAllOccurrences", base.commandChangeAllOccurrences)
    override val commandCursorUndo: String = text("commandCursorUndo", base.commandCursorUndo)
    override val commandCursorsAtLineEnds: String = text("commandCursorsAtLineEnds", base.commandCursorsAtLineEnds)
    override val commandAddCursorAbove: String = text("commandAddCursorAbove", base.commandAddCursorAbove)
    override val commandAddCursorBelow: String = text("commandAddCursorBelow", base.commandAddCursorBelow)
    override val commandMoveLinesUp: String = text("commandMoveLinesUp", base.commandMoveLinesUp)
    override val commandMoveLinesDown: String = text("commandMoveLinesDown", base.commandMoveLinesDown)
    override val commandCopyLinesUp: String = text("commandCopyLinesUp", base.commandCopyLinesUp)
    override val commandCopyLinesDown: String = text("commandCopyLinesDown", base.commandCopyLinesDown)
    override val commandDeleteLines: String = text("commandDeleteLines", base.commandDeleteLines)
    override val commandDeleteWordLeft: String = text("commandDeleteWordLeft", base.commandDeleteWordLeft)
    override val commandDeleteWordRight: String = text("commandDeleteWordRight", base.commandDeleteWordRight)
    override val commandIndent: String = text("commandIndent", base.commandIndent)
    override val commandOutdent: String = text("commandOutdent", base.commandOutdent)
    override val commandJoinLines: String = text("commandJoinLines", base.commandJoinLines)
    override val commandSortLinesAscending: String = text("commandSortLinesAscending", base.commandSortLinesAscending)
    override val commandSortLinesDescending: String = text("commandSortLinesDescending", base.commandSortLinesDescending)
    override val commandUpperCase: String = text("commandUpperCase", base.commandUpperCase)
    override val commandLowerCase: String = text("commandLowerCase", base.commandLowerCase)
    override val commandTrimTrailingWhitespace: String = text("commandTrimTrailingWhitespace", base.commandTrimTrailingWhitespace)
    override val commandInsertLineBelow: String = text("commandInsertLineBelow", base.commandInsertLineBelow)
    override val commandInsertLineAbove: String = text("commandInsertLineAbove", base.commandInsertLineAbove)
    override val commandShowColorPicker: String = text("commandShowColorPicker", base.commandShowColorPicker)
    override val commandZoomIn: String = text("commandZoomIn", base.commandZoomIn)
    override val commandZoomOut: String = text("commandZoomOut", base.commandZoomOut)
    override val commandZoomReset: String = text("commandZoomReset", base.commandZoomReset)
    override val commandAcceptInlineCompletion: String = text("commandAcceptInlineCompletion", base.commandAcceptInlineCompletion)
    override val commandNextInlineCompletion: String = text("commandNextInlineCompletion", base.commandNextInlineCompletion)
    override val commandPreviousInlineCompletion: String = text("commandPreviousInlineCompletion", base.commandPreviousInlineCompletion)
    override val commandDismissInlineCompletion: String = text("commandDismissInlineCompletion", base.commandDismissInlineCompletion)
    override val commandToggleTabFocusMode: String = text("commandToggleTabFocusMode", base.commandToggleTabFocusMode)
    override val commandAnnounceLineStatus: String = text("commandAnnounceLineStatus", base.commandAnnounceLineStatus)
}

private const val SEVERITY_NAME = "severityName."
private const val SYMBOL_KIND_LABEL = "symbolKindLabel."
private const val PROBLEM_COUNT_NONE = "problemCount.none"
private const val PROBLEM_COUNT_ERRORS = "problemCount.errors"
private const val PROBLEM_COUNT_WARNINGS = "problemCount.warnings"
private const val PROBLEM_COUNT_SEPARATOR = "problemCount.separator"
private val PROBLEM_COUNT_KEYS = listOf(PROBLEM_COUNT_NONE, PROBLEM_COUNT_ERRORS, PROBLEM_COUNT_WARNINGS, PROBLEM_COUNT_SEPARATOR)

/** A kind's part of its key: `error`, `enumMember`. */
private val Enum<*>.jsonKey: String get() = name.replaceFirstChar(Char::lowercaseChar)

/** What a key of the JSON form holds. */
private sealed interface StringKey {
    /** A string as it is. */
    data object Text : StringKey

    /** A string with these placeholders. */
    class Wording(val slots: Set<String>) : StringKey

    /** A string, or an object of plural categories, each a string with these placeholders. */
    class Plural(val slots: Set<String>) : StringKey
}

/** Every key of the JSON form, by name: a member's name, or a member's name and a part of it. */
private val stringKeys: Map<String, StringKey> by lazy {
    fun wording(vararg slots: String) = StringKey.Wording(slots.toSet())
    val count = StringKey.Plural(setOf("count"))
    val texts = listOf(
        "cut", "copy", "paste", "selectAll", "editorName", "tabFocusModeOn", "tabFocusModeOff", "blankLine",
        "info", "format", "formatDocument", "formatSelection", "goToDefinition", "findReferences", "renameSymbol",
        "quickFix", "quickFixMenu", "quickFixesAndActions", "color", "pickColor", "suggestionsName", "hoverName",
        "parameterHintsName", "colorPickerName", "problemName", "dismissDiagnostic", "findPlaceholder",
        "replacePlaceholder", "replaceButton", "replaceAllButton", "findShowReplaceDescription",
        "findHideReplaceDescription", "findPreviousMatchDescription", "findNextMatchDescription",
        "findCloseDescription", "findMatchCaseDescription", "findWholeWordDescription", "findRegexDescription",
        "findInSelection", "findPreserveCase", "findSearchAllFiles", "cancel", "apply", "goToLineTitle",
        "goToLineLabel", "goToLineConfirm", "renameTitle", "renameNewNameLabel", "renameConfirm", "toolbarUndo",
        "toolbarRedo", "toolbarMoveLeft", "toolbarMoveRight", "goToSymbolPlaceholder", "noSymbols",
        "noMatchingSymbols", "diffAcceptChange", "diffRevertChange", "diffNextChange", "diffPreviousChange",
        "diffViewerName", "diffViewerClose", "diffLineAdded", "diffLineRemoved", "diffLineUnchanged",
        "commandPalettePlaceholder", "noMatchingCommands", "readOnlyMessage", "commandShowCommandPalette",
        "commandUndo", "commandRedo", "commandToggleComment", "commandAddLineComment", "commandRemoveLineComment",
        "commandBlockComment", "commandTriggerSuggest", "commandShowHover", "commandNextProblem",
        "commandPreviousProblem", "commandFind", "commandReplace", "commandFindNext", "commandFindPrevious",
        "commandSearchWorkspace", "commandNextChange", "commandPreviousChange", "commandRevertChange",
        "commandShowAccessibleDiffViewer", "commandGoToLine", "commandGoToSymbol", "commandJumpToBracket",
        "commandFoldAll", "commandUnfoldAll", "commandFold", "commandUnfold", "commandExpandSelection",
        "commandShrinkSelection", "commandSelectLine", "commandSelectAllOccurrences", "commandAddNextOccurrence",
        "commandSkipOccurrence", "commandChangeAllOccurrences", "commandCursorUndo", "commandCursorsAtLineEnds",
        "commandAddCursorAbove", "commandAddCursorBelow", "commandMoveLinesUp", "commandMoveLinesDown",
        "commandCopyLinesUp", "commandCopyLinesDown", "commandDeleteLines", "commandDeleteWordLeft",
        "commandDeleteWordRight", "commandIndent", "commandOutdent", "commandJoinLines", "commandSortLinesAscending",
        "commandSortLinesDescending", "commandUpperCase", "commandLowerCase", "commandTrimTrailingWhitespace",
        "commandInsertLineBelow", "commandInsertLineAbove", "commandShowColorPicker", "commandZoomIn",
        "commandZoomOut", "commandZoomReset", "commandAcceptInlineCompletion", "commandNextInlineCompletion",
        "commandPreviousInlineCompletion", "commandDismissInlineCompletion", "commandToggleTabFocusMode",
        "commandAnnounceLineStatus",
        PROBLEM_COUNT_NONE, PROBLEM_COUNT_SEPARATOR,
    )
    buildMap {
        for (key in texts) put(key, StringKey.Text)
        for (severity in DiagnosticSeverity.entries) put(SEVERITY_NAME + severity.jsonKey, StringKey.Text)
        for (kind in SymbolKind.entries) put(SYMBOL_KIND_LABEL + kind.jsonKey, StringKey.Text)
        put("lineOfLines", wording("line", "lineCount"))
        put("linePosition", wording("line", "column"))
        put("lineAnnouncement", wording("line", "text"))
        put("problemOnLine", wording("severity", "message"))
        put("completionItem.withDetail", wording("label", "detail", "index", "count"))
        put("completionItem.withoutDetail", wording("label", "index", "count"))
        put("diagnosticCounter", wording("message", "current", "total"))
        put("goToLineRange", wording("lineCount"))
        put("renamePrompt", wording("currentName"))
        put("toolbarInsertChar", wording("char"))
        put("diffViewerChange", wording("index", "count"))
        put("diffViewerLine", wording("kind", "line", "text"))
        for (key in listOf("foldedLines", "referencesCount", "diffUnchangedLines", "diffMoreDeletedLines")) put(key, count)
        put(PROBLEM_COUNT_ERRORS, StringKey.Plural(setOf("errors")))
        put(PROBLEM_COUNT_WARNINGS, StringKey.Plural(setOf("warnings")))
    }
}

/** A string with `{name}` placeholders, split into text (even indexes) and names (odd ones). */
internal class Wording(private val parts: List<String>) {
    fun fill(values: Array<out Pair<String, Any>>): String = buildString {
        parts.forEachIndexed { index, part ->
            if (index % 2 == 0) append(part) else append(values.first { it.first == part }.second)
        }
    }
}

private val placeholder = Regex("""\{([A-Za-z][A-Za-z0-9]*)}""")

/** [text] split at its placeholders, or null when one of them is not in [slots]. */
private fun wordingOf(text: String, slots: Set<String>): Wording? {
    val parts = mutableListOf<String>()
    var start = 0
    for (match in placeholder.findAll(text)) {
        val name = match.groupValues[1]
        if (name !in slots) return null
        parts += text.substring(start, match.range.first)
        parts += name
        start = match.range.last + 1
    }
    parts += text.substring(start)
    return Wording(parts)
}

/** What a JSON table says, by key, read and checked. */
internal class ParsedEditorStrings(
    val texts: Map<String, String>,
    val wordings: Map<String, Wording>,
    val plurals: Map<String, Map<PluralCategory, Wording>>,
    val unusedKeys: List<String>,
)

private val pluralCategories: Map<String, PluralCategory> by lazy { PluralCategory.entries.associateBy { it.key } }

/** Reads [json], an object in the JSON form; throws [IllegalArgumentException] when it is not one. */
internal fun parseEditorStrings(json: String): ParsedEditorStrings {
    val root = Json.parseToJsonElement(json) as? JsonObject
        ?: throw IllegalArgumentException("Editor strings must be a JSON object")
    val texts = mutableMapOf<String, String>()
    val wordings = mutableMapOf<String, Wording>()
    val plurals = mutableMapOf<String, Map<PluralCategory, Wording>>()
    val unused = mutableListOf<String>()

    fun read(key: String, value: JsonElement) {
        val string = (value as? JsonPrimitive)?.takeIf { it.isString }?.content
        when (val spec = stringKeys[key]) {
            null -> if (value is JsonObject) value.forEach { (child, element) -> read("$key.$child", element) } else unused += key

            StringKey.Text -> if (string != null) texts[key] = string else unused += key

            is StringKey.Wording -> string?.let { wordingOf(it, spec.slots) }?.let { wordings[key] = it } ?: run { unused += key }

            is StringKey.Plural -> when {
                string != null -> wordingOf(string, spec.slots)?.let { plurals[key] = mapOf(PluralCategory.Other to it) }
                    ?: run { unused += key }

                value is JsonObject -> {
                    val forms = mutableMapOf<PluralCategory, Wording>()
                    for ((name, element) in value) {
                        val category = pluralCategories[name]
                        val text = (element as? JsonPrimitive)?.takeIf { it.isString }?.content
                        val wording = if (category != null && text != null) wordingOf(text, spec.slots) else null
                        if (category != null && wording != null) forms[category] = wording else unused += "$key.$name"
                    }
                    if (forms.isNotEmpty()) plurals[key] = forms
                }

                else -> unused += key
            }
        }
    }
    root.forEach { (key, value) -> read(key, value) }
    return ParsedEditorStrings(texts, wordings, plurals, unused)
}

/** [EditorStrings.fromJson]'s work. */
internal fun editorStringsFromJson(json: String, languageTag: String, base: EditorStrings): JsonEditorStrings {
    val parsed = parseEditorStrings(json)
    val rule = pluralRuleFor(languageTag)
    return JsonEditorStrings(
        base = base,
        parsed = parsed,
        plural = rule ?: { PluralCategory.Other },
        unusedKeys = parsed.unusedKeys,
        pluralRulesKnown = rule != null,
    )
}
