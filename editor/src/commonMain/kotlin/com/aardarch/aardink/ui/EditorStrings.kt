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

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.SymbolKind

/**
 * Every string the editor shows or says itself, in US English: the labels of its menus, dialogs and
 * panels, and what a screen reader hears. A language service's text (completions, diagnostics,
 * hovers, code actions) and a host's own items are not here: they are shown as they come.
 *
 * A string with a number or a name in it is a function, so a wording in another language can
 * follow its own grammar. To change any of them, subclass and override only those; the rest stay
 * English, and a string added in a later version reaches the subclass in English rather than
 * breaking it:
 * ```kotlin
 * object MyStrings : EditorStrings() {
 *     override val color = "Colour"
 *     override fun referencesCount(count: Int) = if (count == 1) "1 use" else "$count uses"
 * }
 *
 * CompositionLocalProvider(LocalEditorStrings provides MyStrings) {
 *     CodeEditorLayout(state)
 * }
 * ```
 * The editor has a few languages of its own, found by [forLanguageTag], and each of them is such a
 * subclass of the US English base. It never chooses one by itself: without a provider it is [Default].
 */
open class EditorStrings {
    // ── Clipboard and selection, in the touch toolbar and the context menu ──────────────────────

    open val cut: String = "Cut"
    open val copy: String = "Copy"
    open val paste: String = "Paste"
    open val selectAll: String = "Select All"

    // ── The text ────────────────────────────────────────────────────────────────────────────────

    /** What a screen reader calls the editor. */
    open val editorName: String = "Code editor"

    /** Where the caret is, as a screen reader says it: [line] is 1-based, of [lineCount] lines. */
    open fun lineOfLines(line: Int, lineCount: Int): String = "Line $line of $lineCount"

    // ── The screen-reader mode's announcements ──────────────────────────────────────────────────

    /** Announced when tab focus mode comes on: Tab now moves focus out of the editor. */
    open val tabFocusModeOn: String = "Tab moves focus"

    /** Announced when tab focus mode goes off: Tab indents again. */
    open val tabFocusModeOff: String = "Tab inserts a tab"

    /** Where the caret is, for `EditorCommand.AnnounceLineStatus`: [line] and [column] are 1-based. */
    open fun linePosition(line: Int, column: Int): String = "Line $line, column $column"

    /** A line the caret jumped to, announced with its [text] ([blankLine] when it has none); [line] is 1-based. */
    open fun lineAnnouncement(line: Int, text: String): String = "Line $line: $text"

    /** What a line with no text is called. */
    open val blankLine: String = "blank"

    /** The caret's line starts a fold that hides [count] lines. */
    open fun foldedLines(count: Int): String = if (count == 1) "folded, 1 line" else "folded, $count lines"

    /** A problem's kind, as said before its message. */
    open fun severityName(severity: DiagnosticSeverity): String = when (severity) {
        DiagnosticSeverity.Error -> "error"
        DiagnosticSeverity.Warning -> "warning"
        DiagnosticSeverity.Info -> "info"
        DiagnosticSeverity.Hint -> "hint"
    }

    /** A problem on the caret's line. */
    open fun problemOnLine(severity: DiagnosticSeverity, message: String): String = "${severityName(severity)}: $message"

    /** The document's problems, announced when the number changes. */
    open fun problemCount(errors: Int, warnings: Int): String {
        if (errors == 0 && warnings == 0) return "No problems"
        val parts = buildList {
            if (errors > 0) add(if (errors == 1) "1 error" else "$errors errors")
            if (warnings > 0) add(if (warnings == 1) "1 warning" else "$warnings warnings")
        }
        return parts.joinToString(", ")
    }

    /** The selected completion: its [label], its [detail] when it has one, and its place, [index] (1-based) of [count]. */
    open fun completionItem(label: String, detail: String?, index: Int, count: Int): String =
        listOfNotNull(label, detail?.takeIf { it.isNotBlank() }).joinToString(", ") + ", $index of $count"

    // ── Language actions, in the touch toolbar, the context menu and the hover card ─────────────

    /** The touch toolbar's item that shows the documentation of the symbol at the caret. */
    open val info: String = "Info"

    /** The touch toolbar's item that formats the document or the selection. */
    open val format: String = "Format"
    open val formatDocument: String = "Format Document"
    open val formatSelection: String = "Format Selection"
    open val goToDefinition: String = "Go to Definition"
    open val findReferences: String = "Find References"

    /** The context menu's item that opens the rename dialog. */
    open val renameSymbol: String = "Rename Symbol"

    /** A button that shows the fixes for the problem at the caret (the touch toolbar's, a problem's tooltip's). */
    open val quickFix: String = "Quick Fix"

    /** A menu item or link that opens the list of fixes and actions (the context menu's, the hover card's). */
    open val quickFixMenu: String = "Quick Fix…"

    /** The title of the list of fixes and actions. */
    open val quickFixesAndActions: String = "Quick Fixes & Actions"

    /** The touch toolbar's item that opens the color picker on a color in the text. */
    open val color: String = "Color"

    /** The hover card's link that opens the color picker. */
    open val pickColor: String = "Pick color…"

    // ── What the popups are called, for a screen reader ─────────────────────────────────────────

    /** The completion list, and the strip of completions on a touch screen. */
    open val suggestionsName: String = "Suggestions"

    /** The hover card: documentation, problems, a decoration's message. */
    open val hoverName: String = "Hover"

    /** The signature help over a call's arguments. */
    open val parameterHintsName: String = "Parameter hints"

    /** The color picker. */
    open val colorPickerName: String = "Color picker"

    /** A problem's tooltip, from a tap on the gutter or F8. */
    open val problemName: String = "Problem"

    // ── Problems ────────────────────────────────────────────────────────────────────────────────

    /** What dismissing a problem's tooltip is called, for its close button and its text. */
    open val dismissDiagnostic: String = "Dismiss diagnostic"

    /** A problem's tooltip when there are several at the caret: [current] (1-based) of [total]. */
    open fun diagnosticCounter(message: String, current: Int, total: Int): String = "$message  ($current of $total)"

    // ── Find and replace ────────────────────────────────────────────────────────────────────────

    open val findPlaceholder: String = "Find"
    open val replacePlaceholder: String = "Replace"
    open val replaceButton: String = "Replace"
    open val replaceAllButton: String = "All"
    open val findShowReplaceDescription: String = "Show replace"
    open val findHideReplaceDescription: String = "Hide replace"
    open val findPreviousMatchDescription: String = "Previous match"
    open val findNextMatchDescription: String = "Next match"
    open val findCloseDescription: String = "Close find and replace"
    open val findMatchCaseDescription: String = "Match case"
    open val findWholeWordDescription: String = "Match whole word"
    open val findRegexDescription: String = "Use regular expression"
    open val findInSelection: String = "In selection"
    open val findPreserveCase: String = "Preserve case"
    open val findSearchAllFiles: String = "Search all files"

    // ── Dialogs ─────────────────────────────────────────────────────────────────────────────────

    open val cancel: String = "Cancel"
    open val apply: String = "Apply"
    open val goToLineTitle: String = "Go to line"
    open val goToLineLabel: String = "Line number"

    /** The lines the go-to-line dialog takes, under its field. */
    open fun goToLineRange(lineCount: Int): String = "1 – $lineCount"
    open val goToLineConfirm: String = "Go"
    open val renameTitle: String = "Rename Symbol"
    open fun renamePrompt(currentName: String): String = "Enter new name for '$currentName':"
    open val renameNewNameLabel: String = "New name"
    open val renameConfirm: String = "Rename"

    // ── The keyboard toolbar ────────────────────────────────────────────────────────────────────

    open val toolbarUndo: String = "Undo"
    open val toolbarRedo: String = "Redo"
    open val toolbarMoveLeft: String = "Move cursor left"
    open val toolbarMoveRight: String = "Move cursor right"

    /** A key of the toolbar that types [char]. */
    open fun toolbarInsertChar(char: String): String = "Insert $char"

    // ── Symbols and references ──────────────────────────────────────────────────────────────────

    open val goToSymbolPlaceholder: String = "Go to symbol"
    open val noSymbols: String = "No symbols"
    open val noMatchingSymbols: String = "No matching symbols"

    /** A short name for a symbol's kind, beside its name in the symbol picker. */
    open fun symbolKindLabel(kind: SymbolKind): String = when (kind) {
        SymbolKind.Class -> "class"
        SymbolKind.Method -> "method"
        SymbolKind.Function -> "fun"
        SymbolKind.Constructor -> "ctor"
        SymbolKind.Property -> "prop"
        SymbolKind.Field -> "field"
        SymbolKind.Variable -> "var"
        SymbolKind.Constant -> "const"
        SymbolKind.Interface -> "interface"
        SymbolKind.Enum -> "enum"
        SymbolKind.EnumMember -> "member"
        SymbolKind.Object -> "object"
        SymbolKind.Array -> "array"
        SymbolKind.Key -> "key"
        SymbolKind.Module -> "module"
        SymbolKind.Namespace -> "namespace"
        SymbolKind.Package -> "package"
        else -> kind.name.lowercase()
    }

    /** The title of the references peek. */
    open fun referencesCount(count: Int): String = if (count == 1) "1 reference" else "$count references"

    // ── The diff editor ─────────────────────────────────────────────────────────────────────────

    open val diffAcceptChange: String = "Accept change"
    open val diffRevertChange: String = "Revert change"
    open val diffNextChange: String = "Next change"
    open val diffPreviousChange: String = "Previous change"

    /** The accessible diff viewer, as a reader names it. */
    open val diffViewerName: String = "Accessible diff viewer"

    /** The accessible diff viewer's close button. */
    open val diffViewerClose: String = "Close accessible diff viewer"

    /** Which change the accessible diff viewer shows: [index] (1-based) of [count]. */
    open fun diffViewerChange(index: Int, count: Int): String = "Change $index of $count"

    /** What a line of the accessible diff viewer is: added, removed or unchanged. */
    open val diffLineAdded: String = "added"
    open val diffLineRemoved: String = "removed"
    open val diffLineUnchanged: String = "unchanged"

    /**
     * A line of the accessible diff viewer, as a reader says it: its [kind] ([diffLineAdded] and the
     * others), its [line] (1-based; the original's for a removed line) and its [text] ([blankLine] when empty).
     */
    open fun diffViewerLine(kind: String, line: Int, text: String): String = "$kind, line $line: $text"

    /** A folded run of unchanged lines. */
    open fun diffUnchangedLines(count: Int): String = if (count == 1) "1 unchanged line" else "$count unchanged lines"

    /** The row under an inline diff's deleted lines when more were deleted than it shows. */
    open fun diffMoreDeletedLines(count: Int): String = if (count == 1) "1 more deleted line" else "$count more deleted lines"

    companion object {
        /** US English: what [LocalEditorStrings] gives when nothing provides another. */
        val Default: EditorStrings = EditorStrings()

        /**
         * The editor's own table for a BCP 47 language [tag], such as `en-GB` or `pt-BR`: the tag
         * itself if the editor has it, else the tag without its last subtag, and so on (`pt-BR-x-y`,
         * `pt-BR`, `pt`), else [Default]. Case does not matter and `_` is read as `-`, so a
         * platform's `en_GB` works as it is. Never null: a language the editor does not have is US
         * English.
         *
         * The editor does not call this itself. A host that wants the user's language asks for it:
         * ```kotlin
         * CompositionLocalProvider(LocalEditorStrings provides EditorStrings.forLanguageTag(tag)) {
         *     CodeEditorLayout(state)
         * }
         * ```
         */
        fun forLanguageTag(tag: String): EditorStrings = editorLanguageFor(tag) ?: Default

        /**
         * A table read from [json], in the JSON form: a key for each member, named as the member is,
         * whose value is the string. Where a member takes arguments, its string names them in braces,
         * as the parameters are named (`"lineOfLines": "Rad {line} av {lineCount}"`); where it counts,
         * the value is an object of CLDR's plural categories (`zero`, `one`, `two`, `few`, `many`,
         * `other`), each a string with `{count}`, and a category left out is worded as `other`. A kind
         * has a key of its own: `severityName.error`, `symbolKindLabel.enumMember`. [problemCount]
         * has four: `problemCount.none`, `problemCount.errors` (with `{errors}`),
         * `problemCount.warnings` (with `{warnings}`) and `problemCount.separator`, which joins them.
         * [completionItem] has two: `completionItem.withDetail` and `completionItem.withoutDetail`.
         * A key with a dot in it may be written as an object instead: `"severityName": {"error": …}`.
         * `docs/i18n/en-US.json` in the repository is [Default] in this form, to start from.
         *
         * Every member the JSON leaves out is [base]'s. [languageTag] says whose plural rules choose
         * among the categories, whatever [base] is: a Russian JSON over US English counts as Russian
         * does. What the table could not take (an unknown key, a placeholder its member does not
         * have) and whether the tag's plural rules are known are on the table that comes back; the
         * rest loads.
         *
         * @throws IllegalArgumentException when [json] is not a JSON object.
         */
        fun fromJson(json: String, languageTag: String, base: EditorStrings = Default): JsonEditorStrings =
            editorStringsFromJson(json, languageTag, base)

        /** The tags [forLanguageTag] knows by name, US English's among them. Any tag below one of them is found too. */
        val availableLanguageTags: List<String> get() = editorLanguages.keys.toList()
    }
}

/**
 * The [EditorStrings] the editor below shows and says. Never null: [EditorStrings.Default], US
 * English, unless a host provides another, as [LocalEditorTheme] gives a theme.
 */
val LocalEditorStrings: ProvidableCompositionLocal<EditorStrings> = staticCompositionLocalOf { EditorStrings.Default }
