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
import com.aardarch.aardink.ExperimentalAardinkApi
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.EditorCommand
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
public open class EditorStrings {
    // ── Clipboard and selection, in the touch toolbar and the context menu ──────────────────────

    public open val cut: String = "Cut"
    public open val copy: String = "Copy"
    public open val paste: String = "Paste"
    public open val selectAll: String = "Select All"

    // ── The text ────────────────────────────────────────────────────────────────────────────────

    /** What a screen reader calls the editor. */
    public open val editorName: String = "Code editor"

    /** Where the caret is, as a screen reader says it: [line] is 1-based, of [lineCount] lines. */
    public open fun lineOfLines(line: Int, lineCount: Int): String = "Line $line of $lineCount"

    // ── The screen-reader mode's announcements ──────────────────────────────────────────────────

    /** Announced when tab focus mode comes on: Tab now moves focus out of the editor. */
    public open val tabFocusModeOn: String = "Tab moves focus"

    /** Announced when tab focus mode goes off: Tab indents again. */
    public open val tabFocusModeOff: String = "Tab inserts a tab"

    /** Where the caret is, for `EditorCommand.AnnounceLineStatus`: [line] and [column] are 1-based. */
    public open fun linePosition(line: Int, column: Int): String = "Line $line, column $column"

    /** A line the caret jumped to, announced with its [text] ([blankLine] when it has none); [line] is 1-based. */
    public open fun lineAnnouncement(line: Int, text: String): String = "Line $line: $text"

    /** What a line with no text is called. */
    public open val blankLine: String = "blank"

    /** The caret's line starts a fold that hides [count] lines. */
    public open fun foldedLines(count: Int): String = if (count == 1) "folded, 1 line" else "folded, $count lines"

    /** A problem's kind, as said before its message. */
    public open fun severityName(severity: DiagnosticSeverity): String = when (severity) {
        DiagnosticSeverity.Error -> "error"
        DiagnosticSeverity.Warning -> "warning"
        DiagnosticSeverity.Info -> "info"
        DiagnosticSeverity.Hint -> "hint"
    }

    /** A problem on the caret's line. */
    public open fun problemOnLine(severity: DiagnosticSeverity, message: String): String = "${severityName(severity)}: $message"

    /** The document's problems, announced when the number changes. */
    public open fun problemCount(errors: Int, warnings: Int): String {
        if (errors == 0 && warnings == 0) return "No problems"
        val parts = buildList {
            if (errors > 0) add(if (errors == 1) "1 error" else "$errors errors")
            if (warnings > 0) add(if (warnings == 1) "1 warning" else "$warnings warnings")
        }
        return parts.joinToString(", ")
    }

    /** The selected completion: its [label], its [detail] when it has one, and its place, [index] (1-based) of [count]. */
    public open fun completionItem(label: String, detail: String?, index: Int, count: Int): String =
        listOfNotNull(label, detail?.takeIf { it.isNotBlank() }).joinToString(", ") + ", $index of $count"

    // ── Language actions, in the touch toolbar, the context menu and the hover card ─────────────

    /** The touch toolbar's item that shows the documentation of the symbol at the caret. */
    public open val info: String = "Info"

    /** The touch toolbar's item that formats the document or the selection. */
    public open val format: String = "Format"
    public open val formatDocument: String = "Format Document"
    public open val formatSelection: String = "Format Selection"
    public open val goToDefinition: String = "Go to Definition"
    public open val findReferences: String = "Find References"

    /** The context menu's item that opens the rename dialog. */
    public open val renameSymbol: String = "Rename Symbol"

    /** A button that shows the fixes for the problem at the caret (the touch toolbar's, a problem's tooltip's). */
    public open val quickFix: String = "Quick Fix"

    /** A menu item or link that opens the list of fixes and actions (the context menu's, the hover card's). */
    public open val quickFixMenu: String = "Quick Fix…"

    /** The title of the list of fixes and actions. */
    public open val quickFixesAndActions: String = "Quick Fixes & Actions"

    /** The touch toolbar's item that opens the color picker on a color in the text. */
    public open val color: String = "Color"

    /** The hover card's link that opens the color picker. */
    public open val pickColor: String = "Pick color…"

    // ── What the popups are called, for a screen reader ─────────────────────────────────────────

    /** The completion list, and the strip of completions on a touch screen. */
    public open val suggestionsName: String = "Suggestions"

    /** The hover card: documentation, problems, a decoration's message. */
    public open val hoverName: String = "Hover"

    /** The signature help over a call's arguments. */
    public open val parameterHintsName: String = "Parameter hints"

    /** The color picker. */
    public open val colorPickerName: String = "Color picker"

    /** A problem's tooltip, from a tap on the gutter or F8. */
    public open val problemName: String = "Problem"

    // ── Problems ────────────────────────────────────────────────────────────────────────────────

    /** What dismissing a problem's tooltip is called, for its close button and its text. */
    public open val dismissDiagnostic: String = "Dismiss diagnostic"

    /** A problem's tooltip when there are several at the caret: [current] (1-based) of [total]. */
    public open fun diagnosticCounter(message: String, current: Int, total: Int): String = "$message  ($current of $total)"

    // ── Find and replace ────────────────────────────────────────────────────────────────────────

    public open val findPlaceholder: String = "Find"
    public open val replacePlaceholder: String = "Replace"
    public open val replaceButton: String = "Replace"
    public open val replaceAllButton: String = "All"
    public open val findShowReplaceDescription: String = "Show replace"
    public open val findHideReplaceDescription: String = "Hide replace"
    public open val findPreviousMatchDescription: String = "Previous match"
    public open val findNextMatchDescription: String = "Next match"
    public open val findCloseDescription: String = "Close find and replace"
    public open val findMatchCaseDescription: String = "Match case"
    public open val findWholeWordDescription: String = "Match whole word"
    public open val findRegexDescription: String = "Use regular expression"
    public open val findInSelection: String = "In selection"
    public open val findPreserveCase: String = "Preserve case"
    public open val findSearchAllFiles: String = "Search all files"

    // ── Dialogs ─────────────────────────────────────────────────────────────────────────────────

    public open val cancel: String = "Cancel"
    public open val apply: String = "Apply"
    public open val goToLineTitle: String = "Go to line"
    public open val goToLineLabel: String = "Line number"

    /** The lines the go-to-line dialog takes, under its field. */
    public open fun goToLineRange(lineCount: Int): String = "1 – $lineCount"
    public open val goToLineConfirm: String = "Go"
    public open val renameTitle: String = "Rename Symbol"
    public open fun renamePrompt(currentName: String): String = "Enter new name for '$currentName':"
    public open val renameNewNameLabel: String = "New name"
    public open val renameConfirm: String = "Rename"

    // ── The keyboard toolbar ────────────────────────────────────────────────────────────────────

    public open val toolbarUndo: String = "Undo"
    public open val toolbarRedo: String = "Redo"
    public open val toolbarMoveLeft: String = "Move cursor left"
    public open val toolbarMoveRight: String = "Move cursor right"

    /** A key of the toolbar that types [char]. */
    public open fun toolbarInsertChar(char: String): String = "Insert $char"

    // ── Symbols and references ──────────────────────────────────────────────────────────────────

    public open val goToSymbolPlaceholder: String = "Go to symbol"
    public open val noSymbols: String = "No symbols"
    public open val noMatchingSymbols: String = "No matching symbols"

    /** A short name for a symbol's kind, beside its name in the symbol picker. */
    public open fun symbolKindLabel(kind: SymbolKind): String = when (kind) {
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
    public open fun referencesCount(count: Int): String = if (count == 1) "1 reference" else "$count references"

    // ── The diff editor ─────────────────────────────────────────────────────────────────────────

    public open val diffAcceptChange: String = "Accept change"
    public open val diffRevertChange: String = "Revert change"
    public open val diffNextChange: String = "Next change"
    public open val diffPreviousChange: String = "Previous change"

    /** The accessible diff viewer, as a reader names it. */
    public open val diffViewerName: String = "Accessible diff viewer"

    /** The accessible diff viewer's close button. */
    public open val diffViewerClose: String = "Close accessible diff viewer"

    /** Which change the accessible diff viewer shows: [index] (1-based) of [count]. */
    public open fun diffViewerChange(index: Int, count: Int): String = "Change $index of $count"

    /** What a line of the accessible diff viewer is: added, removed or unchanged. */
    public open val diffLineAdded: String = "added"
    public open val diffLineRemoved: String = "removed"
    public open val diffLineUnchanged: String = "unchanged"

    /**
     * A line of the accessible diff viewer, as a reader says it: its [kind] ([diffLineAdded] and the
     * others), its [line] (1-based; the original's for a removed line) and its [text] ([blankLine] when empty).
     */
    public open fun diffViewerLine(kind: String, line: Int, text: String): String = "$kind, line $line: $text"

    /** A folded run of unchanged lines. */
    public open fun diffUnchangedLines(count: Int): String = if (count == 1) "1 unchanged line" else "$count unchanged lines"

    /** The row under an inline diff's deleted lines when more were deleted than it shows. */
    public open fun diffMoreDeletedLines(count: Int): String = if (count == 1) "1 more deleted line" else "$count more deleted lines"

    // ── Commands, in the command palette ────────────────────────────────────────────────────────

    /** What the command palette is called, and its field says while it is empty. */
    public open val commandPalettePlaceholder: String = "Type a command"
    public open val noMatchingCommands: String = "No matching commands"

    public open val commandShowCommandPalette: String = "Command Palette"
    public open val commandUndo: String = "Undo"
    public open val commandRedo: String = "Redo"
    public open val commandToggleComment: String = "Toggle Line Comment"
    public open val commandAddLineComment: String = "Add Line Comment"
    public open val commandRemoveLineComment: String = "Remove Line Comment"
    public open val commandBlockComment: String = "Toggle Block Comment"
    public open val commandTriggerSuggest: String = "Trigger Suggest"
    public open val commandShowHover: String = "Show Hover"
    public open val commandNextProblem: String = "Go to Next Problem"
    public open val commandPreviousProblem: String = "Go to Previous Problem"
    public open val commandFind: String = "Find"
    public open val commandReplace: String = "Replace"
    public open val commandFindNext: String = "Find Next"
    public open val commandFindPrevious: String = "Find Previous"
    public open val commandSearchWorkspace: String = "Find in Files"
    public open val commandNextChange: String = "Go to Next Change"
    public open val commandPreviousChange: String = "Go to Previous Change"
    public open val commandRevertChange: String = "Revert Change"
    public open val commandShowAccessibleDiffViewer: String = "Open Accessible Diff Viewer"
    public open val commandGoToLine: String = "Go to Line…"
    public open val commandGoToSymbol: String = "Go to Symbol…"
    public open val commandJumpToBracket: String = "Go to Bracket"
    public open val commandFoldAll: String = "Fold All"
    public open val commandUnfoldAll: String = "Unfold All"
    public open val commandFold: String = "Fold"
    public open val commandUnfold: String = "Unfold"
    public open val commandExpandSelection: String = "Expand Selection"
    public open val commandShrinkSelection: String = "Shrink Selection"
    public open val commandSelectLine: String = "Expand Line Selection"
    public open val commandSelectAllOccurrences: String = "Select All Occurrences"
    public open val commandAddNextOccurrence: String = "Add Selection to Next Occurrence"
    public open val commandSkipOccurrence: String = "Move Last Selection to Next Occurrence"
    public open val commandChangeAllOccurrences: String = "Change All Occurrences"
    public open val commandCursorUndo: String = "Cursor Undo"
    public open val commandCursorsAtLineEnds: String = "Add Cursors to Line Ends"
    public open val commandAddCursorAbove: String = "Add Cursor Above"
    public open val commandAddCursorBelow: String = "Add Cursor Below"
    public open val commandMoveLinesUp: String = "Move Line Up"
    public open val commandMoveLinesDown: String = "Move Line Down"
    public open val commandCopyLinesUp: String = "Copy Line Up"
    public open val commandCopyLinesDown: String = "Copy Line Down"
    public open val commandDeleteLines: String = "Delete Line"
    public open val commandDeleteWordLeft: String = "Delete Word Left"
    public open val commandDeleteWordRight: String = "Delete Word Right"
    public open val commandIndent: String = "Indent Line"
    public open val commandOutdent: String = "Outdent Line"
    public open val commandJoinLines: String = "Join Lines"
    public open val commandSortLinesAscending: String = "Sort Lines Ascending"
    public open val commandSortLinesDescending: String = "Sort Lines Descending"
    public open val commandUpperCase: String = "Transform to Uppercase"
    public open val commandLowerCase: String = "Transform to Lowercase"
    public open val commandTrimTrailingWhitespace: String = "Trim Trailing Whitespace"
    public open val commandInsertLineBelow: String = "Insert Line Below"
    public open val commandInsertLineAbove: String = "Insert Line Above"
    public open val commandShowColorPicker: String = "Show Color Picker"
    public open val commandZoomIn: String = "Zoom In"
    public open val commandZoomOut: String = "Zoom Out"
    public open val commandZoomReset: String = "Reset Zoom"
    public open val commandAcceptInlineCompletion: String = "Accept Inline Suggestion"
    public open val commandNextInlineCompletion: String = "Show Next Inline Suggestion"
    public open val commandPreviousInlineCompletion: String = "Show Previous Inline Suggestion"
    public open val commandDismissInlineCompletion: String = "Hide Inline Suggestion"
    public open val commandToggleTabFocusMode: String = "Toggle Tab Key Moves Focus"
    public open val commandAnnounceLineStatus: String = "Announce Line Status"

    /**
     * What [command] is called in the command palette: one of the labels above, or a menu's own label for it.
     * Null for a command that needs an argument no palette can ask for ([EditorCommand.InsertSnippet],
     * [EditorCommand.FoldLevel], [EditorCommand.ScrollLines], [EditorCommand.ScrollTo], [EditorCommand.Reveal]).
     * To change a label, override its property.
     */
    public fun commandLabel(command: EditorCommand): String? = when (command) {
        EditorCommand.ShowCommandPalette -> commandShowCommandPalette

        EditorCommand.Undo -> commandUndo

        EditorCommand.Redo -> commandRedo

        EditorCommand.ToggleComment -> commandToggleComment

        EditorCommand.AddLineComment -> commandAddLineComment

        EditorCommand.RemoveLineComment -> commandRemoveLineComment

        EditorCommand.BlockComment -> commandBlockComment

        EditorCommand.TriggerSuggest -> commandTriggerSuggest

        EditorCommand.ShowHover -> commandShowHover

        EditorCommand.NextProblem -> commandNextProblem

        EditorCommand.PreviousProblem -> commandPreviousProblem

        EditorCommand.ShowFind -> commandFind

        EditorCommand.ShowReplace -> commandReplace

        EditorCommand.FindNext -> commandFindNext

        EditorCommand.FindPrevious -> commandFindPrevious

        EditorCommand.SearchWorkspace -> commandSearchWorkspace

        EditorCommand.NextChange -> commandNextChange

        EditorCommand.PreviousChange -> commandPreviousChange

        EditorCommand.RevertChange -> commandRevertChange

        EditorCommand.ShowAccessibleDiffViewer -> commandShowAccessibleDiffViewer

        EditorCommand.GoToLine -> commandGoToLine

        EditorCommand.GoToSymbol -> commandGoToSymbol

        EditorCommand.JumpToBracket -> commandJumpToBracket

        EditorCommand.FoldAll -> commandFoldAll

        EditorCommand.UnfoldAll -> commandUnfoldAll

        EditorCommand.Fold -> commandFold

        EditorCommand.Unfold -> commandUnfold

        EditorCommand.ExpandSelection -> commandExpandSelection

        EditorCommand.ShrinkSelection -> commandShrinkSelection

        EditorCommand.SelectLine -> commandSelectLine

        EditorCommand.SelectAllOccurrences -> commandSelectAllOccurrences

        EditorCommand.AddNextOccurrence -> commandAddNextOccurrence

        EditorCommand.SkipOccurrence -> commandSkipOccurrence

        EditorCommand.ChangeAllOccurrences -> commandChangeAllOccurrences

        EditorCommand.CursorUndo -> commandCursorUndo

        EditorCommand.CursorsAtLineEnds -> commandCursorsAtLineEnds

        EditorCommand.DeleteLines -> commandDeleteLines

        EditorCommand.Indent -> commandIndent

        EditorCommand.Outdent -> commandOutdent

        EditorCommand.JoinLines -> commandJoinLines

        EditorCommand.UpperCase -> commandUpperCase

        EditorCommand.LowerCase -> commandLowerCase

        EditorCommand.TrimTrailingWhitespace -> commandTrimTrailingWhitespace

        EditorCommand.InsertLineBelow -> commandInsertLineBelow

        EditorCommand.InsertLineAbove -> commandInsertLineAbove

        EditorCommand.ShowColorPicker -> commandShowColorPicker

        EditorCommand.ZoomIn -> commandZoomIn

        EditorCommand.ZoomOut -> commandZoomOut

        EditorCommand.ZoomReset -> commandZoomReset

        EditorCommand.AcceptInlineCompletion -> commandAcceptInlineCompletion

        EditorCommand.DismissInlineCompletion -> commandDismissInlineCompletion

        EditorCommand.ToggleTabFocusMode -> commandToggleTabFocusMode

        EditorCommand.AnnounceLineStatus -> commandAnnounceLineStatus

        EditorCommand.SelectAll -> selectAll

        EditorCommand.Format -> formatDocument

        EditorCommand.FormatSelection -> formatSelection

        EditorCommand.GoToDefinition -> goToDefinition

        EditorCommand.FindReferences -> findReferences

        EditorCommand.Rename -> renameSymbol

        EditorCommand.ShowCodeActions -> quickFixMenu

        is EditorCommand.AddCursor -> if (command.below) commandAddCursorBelow else commandAddCursorAbove

        is EditorCommand.MoveLines -> if (command.down) commandMoveLinesDown else commandMoveLinesUp

        is EditorCommand.CopyLines -> if (command.down) commandCopyLinesDown else commandCopyLinesUp

        is EditorCommand.DeleteWord -> if (command.forward) commandDeleteWordRight else commandDeleteWordLeft

        is EditorCommand.SortLines -> if (command.descending) commandSortLinesDescending else commandSortLinesAscending

        is EditorCommand.CycleInlineCompletion -> if (command.forward) commandNextInlineCompletion else commandPreviousInlineCompletion

        is EditorCommand.InsertSnippet, is EditorCommand.FoldLevel, is EditorCommand.ScrollLines, is EditorCommand.ScrollTo,
        is EditorCommand.Reveal,
        -> null
    }

    // ── A read-only editor ──────────────────────────────────────────────────────────────────────

    /** Shown at the caret, and announced, when a key, a cut or a paste is refused because the editor is read-only. */
    public open val readOnlyMessage: String = "Cannot edit in read-only editor"
    public companion object {
        /** US English: what [LocalEditorStrings] gives when nothing provides another. */
        public val Default: EditorStrings = EditorStrings()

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
        public fun forLanguageTag(tag: String): EditorStrings = editorLanguageFor(tag) ?: Default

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
        @ExperimentalAardinkApi
        public fun fromJson(json: String, languageTag: String, base: EditorStrings = Default): JsonEditorStrings =
            editorStringsFromJson(json, languageTag, base)

        /** The tags [forLanguageTag] knows by name, US English's among them. Any tag below one of them is found too. */
        public val availableLanguageTags: List<String> get() = editorLanguages.keys.toList()
    }
}

/**
 * The [EditorStrings] the editor below shows and says. Never null: [EditorStrings.Default], US
 * English, unless a host provides another, as [LocalEditorTheme] gives a theme.
 */
public val LocalEditorStrings: ProvidableCompositionLocal<EditorStrings> = staticCompositionLocalOf { EditorStrings.Default }
