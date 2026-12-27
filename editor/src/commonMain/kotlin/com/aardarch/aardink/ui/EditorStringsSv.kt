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

/** Swedish, for `sv` and so for `sv-SE` and `sv-FI`. Counts follow Swedish's plural rule, which is English's. */
internal object EditorStringsSv : EditorStrings() {
    private val plural = pluralRuleFor("sv")!!

    /** [one] where Swedish counts [count] as one, [other] for the rest. */
    private fun counted(count: Int, one: String, other: String): String = if (plural(count) == PluralCategory.One) one else other

    override val cut: String = "Klipp ut"
    override val copy: String = "Kopiera"
    override val paste: String = "Klistra in"
    override val selectAll: String = "Markera allt"

    override val editorName: String = "Kodredigerare"
    override fun lineOfLines(line: Int, lineCount: Int): String = "Rad $line av $lineCount"

    override val tabFocusModeOn: String = "Tabb flyttar fokus"
    override val tabFocusModeOff: String = "Tabb infogar en tabb"
    override fun linePosition(line: Int, column: Int): String = "Rad $line, kolumn $column"
    override fun lineAnnouncement(line: Int, text: String): String = "Rad $line: $text"
    override val blankLine: String = "tom"
    override fun foldedLines(count: Int): String = counted(count, "hopfälld, $count rad", "hopfälld, $count rader")
    override fun severityName(severity: DiagnosticSeverity): String = when (severity) {
        DiagnosticSeverity.Error -> "fel"
        DiagnosticSeverity.Warning -> "varning"
        DiagnosticSeverity.Info -> "information"
        DiagnosticSeverity.Hint -> "tips"
    }
    override fun problemCount(errors: Int, warnings: Int): String {
        if (errors == 0 && warnings == 0) return "Inga problem"
        val parts = buildList {
            if (errors > 0) add("$errors fel")
            if (warnings > 0) add(counted(warnings, "$warnings varning", "$warnings varningar"))
        }
        return parts.joinToString(", ")
    }
    override fun completionItem(label: String, detail: String?, index: Int, count: Int): String =
        listOfNotNull(label, detail?.takeIf { it.isNotBlank() }).joinToString(", ") + ", $index av $count"

    override val info: String = "Info"
    override val format: String = "Formatera"
    override val formatDocument: String = "Formatera dokument"
    override val formatSelection: String = "Formatera markering"
    override val goToDefinition: String = "Gå till definition"
    override val findReferences: String = "Hitta referenser"
    override val renameSymbol: String = "Byt namn på symbol"
    override val quickFix: String = "Snabbkorrigering"
    override val quickFixMenu: String = "Snabbkorrigering…"
    override val quickFixesAndActions: String = "Snabbkorrigeringar och åtgärder"
    override val color: String = "Färg"
    override val pickColor: String = "Välj färg…"

    override val suggestionsName: String = "Förslag"
    override val hoverName: String = "Hovringsinformation"
    override val parameterHintsName: String = "Parametertips"
    override val colorPickerName: String = "Färgväljare"
    override val problemName: String = "Problem"

    override val dismissDiagnostic: String = "Stäng diagnostik"
    override fun diagnosticCounter(message: String, current: Int, total: Int): String = "$message  ($current av $total)"

    override val findPlaceholder: String = "Sök"
    override val replacePlaceholder: String = "Ersätt"
    override val replaceButton: String = "Ersätt"
    override val replaceAllButton: String = "Alla"
    override val findShowReplaceDescription: String = "Visa ersätt"
    override val findHideReplaceDescription: String = "Dölj ersätt"
    override val findPreviousMatchDescription: String = "Föregående träff"
    override val findNextMatchDescription: String = "Nästa träff"
    override val findCloseDescription: String = "Stäng sök och ersätt"
    override val findMatchCaseDescription: String = "Matcha versaler och gemener"
    override val findWholeWordDescription: String = "Matcha hela ord"
    override val findRegexDescription: String = "Använd reguljärt uttryck"
    override val findInSelection: String = "I markering"
    override val findPreserveCase: String = "Bevara versaler"
    override val findSearchAllFiles: String = "Sök i alla filer"

    override val cancel: String = "Avbryt"
    override val apply: String = "Verkställ"
    override val goToLineTitle: String = "Gå till rad"
    override val goToLineLabel: String = "Radnummer"
    override fun goToLineRange(lineCount: Int): String = "1 – $lineCount"
    override val goToLineConfirm: String = "Gå"
    override val renameTitle: String = "Byt namn på symbol"
    override fun renamePrompt(currentName: String): String = "Ange ett nytt namn för '$currentName':"
    override val renameNewNameLabel: String = "Nytt namn"
    override val renameConfirm: String = "Byt namn"

    override val toolbarUndo: String = "Ångra"
    override val toolbarRedo: String = "Gör om"
    override val toolbarMoveLeft: String = "Flytta markören åt vänster"
    override val toolbarMoveRight: String = "Flytta markören åt höger"
    override fun toolbarInsertChar(char: String): String = "Infoga $char"

    override val goToSymbolPlaceholder: String = "Gå till symbol"
    override val noSymbols: String = "Inga symboler"
    override val noMatchingSymbols: String = "Inga matchande symboler"
    override fun symbolKindLabel(kind: SymbolKind): String = when (kind) {
        SymbolKind.File -> "fil"
        SymbolKind.Module -> "modul"
        SymbolKind.Namespace -> "namnrymd"
        SymbolKind.Package -> "paket"
        SymbolKind.Class -> "klass"
        SymbolKind.Method -> "metod"
        SymbolKind.Property -> "egenskap"
        SymbolKind.Field -> "fält"
        SymbolKind.Constructor -> "konstruktor"
        SymbolKind.Enum -> "enum"
        SymbolKind.Interface -> "gränssnitt"
        SymbolKind.Function -> "funktion"
        SymbolKind.Variable -> "variabel"
        SymbolKind.Constant -> "konstant"
        SymbolKind.String -> "sträng"
        SymbolKind.Number -> "tal"
        SymbolKind.Boolean -> "boolesk"
        SymbolKind.Array -> "vektor"
        SymbolKind.Object -> "objekt"
        SymbolKind.Key -> "nyckel"
        SymbolKind.Null -> "null"
        SymbolKind.EnumMember -> "medlem"
        SymbolKind.Struct -> "struct"
        SymbolKind.Event -> "händelse"
        SymbolKind.Operator -> "operator"
        SymbolKind.TypeParameter -> "typparameter"
    }
    override fun referencesCount(count: Int): String = counted(count, "$count referens", "$count referenser")

    override val diffAcceptChange: String = "Godkänn ändring"
    override val diffRevertChange: String = "Återställ ändring"
    override val diffNextChange: String = "Nästa ändring"
    override val diffPreviousChange: String = "Föregående ändring"
    override val diffViewerName: String = "Tillgänglig diffvisare"
    override val diffViewerClose: String = "Stäng tillgänglig diffvisare"
    override fun diffViewerChange(index: Int, count: Int): String = "Ändring $index av $count"
    override val diffLineAdded: String = "tillagd"
    override val diffLineRemoved: String = "borttagen"
    override val diffLineUnchanged: String = "oförändrad"
    override fun diffViewerLine(kind: String, line: Int, text: String): String = "$kind, rad $line: $text"
    override fun diffUnchangedLines(count: Int): String = counted(count, "$count oförändrad rad", "$count oförändrade rader")
    override fun diffMoreDeletedLines(count: Int): String = counted(count, "$count borttagen rad till", "$count borttagna rader till")

    override val commandPalettePlaceholder: String = "Skriv ett kommando"
    override val noMatchingCommands: String = "Inga matchande kommandon"
    override val readOnlyMessage: String = "Det går inte att redigera i en skrivskyddad redigerare"
    override val commandShowCommandPalette: String = "Kommandopalett"
    override val commandUndo: String = "Ångra"
    override val commandRedo: String = "Gör om"
    override val commandToggleComment: String = "Växla radkommentar"
    override val commandAddLineComment: String = "Lägg till radkommentar"
    override val commandRemoveLineComment: String = "Ta bort radkommentar"
    override val commandBlockComment: String = "Växla blockkommentar"
    override val commandTriggerSuggest: String = "Visa förslag"
    override val commandShowHover: String = "Visa hovringsinformation"
    override val commandNextProblem: String = "Gå till nästa problem"
    override val commandPreviousProblem: String = "Gå till föregående problem"
    override val commandFind: String = "Sök"
    override val commandReplace: String = "Ersätt"
    override val commandFindNext: String = "Sök nästa"
    override val commandFindPrevious: String = "Sök föregående"
    override val commandSearchWorkspace: String = "Sök i filer"
    override val commandNextChange: String = "Gå till nästa ändring"
    override val commandPreviousChange: String = "Gå till föregående ändring"
    override val commandRevertChange: String = "Återställ ändring"
    override val commandShowAccessibleDiffViewer: String = "Öppna tillgänglig diffvisare"
    override val commandGoToLine: String = "Gå till rad…"
    override val commandGoToSymbol: String = "Gå till symbol…"
    override val commandJumpToBracket: String = "Gå till matchande parentes"
    override val commandFoldAll: String = "Fäll ihop alla"
    override val commandUnfoldAll: String = "Fäll ut alla"
    override val commandFold: String = "Fäll ihop"
    override val commandUnfold: String = "Fäll ut"
    override val commandExpandSelection: String = "Utöka markering"
    override val commandShrinkSelection: String = "Minska markering"
    override val commandSelectLine: String = "Utöka radmarkering"
    override val commandSelectAllOccurrences: String = "Markera alla förekomster"
    override val commandAddNextOccurrence: String = "Lägg till markering vid nästa förekomst"
    override val commandSkipOccurrence: String = "Flytta senaste markeringen till nästa förekomst"
    override val commandChangeAllOccurrences: String = "Ändra alla förekomster"
    override val commandCursorUndo: String = "Ångra markörflytt"
    override val commandCursorsAtLineEnds: String = "Lägg till markörer i radslut"
    override val commandAddCursorAbove: String = "Lägg till markör ovanför"
    override val commandAddCursorBelow: String = "Lägg till markör nedanför"
    override val commandMoveLinesUp: String = "Flytta rad uppåt"
    override val commandMoveLinesDown: String = "Flytta rad nedåt"
    override val commandCopyLinesUp: String = "Kopiera rad uppåt"
    override val commandCopyLinesDown: String = "Kopiera rad nedåt"
    override val commandDeleteLines: String = "Ta bort rad"
    override val commandDeleteWordLeft: String = "Ta bort ord till vänster"
    override val commandDeleteWordRight: String = "Ta bort ord till höger"
    override val commandIndent: String = "Öka indrag"
    override val commandOutdent: String = "Minska indrag"
    override val commandJoinLines: String = "Slå ihop rader"
    override val commandSortLinesAscending: String = "Sortera rader stigande"
    override val commandSortLinesDescending: String = "Sortera rader fallande"
    override val commandUpperCase: String = "Omvandla till versaler"
    override val commandLowerCase: String = "Omvandla till gemener"
    override val commandTrimTrailingWhitespace: String = "Ta bort avslutande blanksteg"
    override val commandInsertLineBelow: String = "Infoga rad nedanför"
    override val commandInsertLineAbove: String = "Infoga rad ovanför"
    override val commandShowColorPicker: String = "Visa färgväljare"
    override val commandZoomIn: String = "Zooma in"
    override val commandZoomOut: String = "Zooma ut"
    override val commandZoomReset: String = "Återställ zoom"
    override val commandAcceptInlineCompletion: String = "Godkänn infogat förslag"
    override val commandNextInlineCompletion: String = "Visa nästa infogade förslag"
    override val commandPreviousInlineCompletion: String = "Visa föregående infogade förslag"
    override val commandDismissInlineCompletion: String = "Dölj infogat förslag"
    override val commandToggleTabFocusMode: String = "Växla om tabb flyttar fokus"
    override val commandAnnounceLineStatus: String = "Läs upp radens status"
}
