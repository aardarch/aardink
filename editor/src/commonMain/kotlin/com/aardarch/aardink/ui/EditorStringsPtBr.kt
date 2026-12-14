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

/**
 * Brazilian Portuguese, for `pt` and `pt-BR`. The menus, dialogs, find and replace, the toolbar,
 * symbols and the diff editor's buttons are naitangs's translation from pull request #57; what 0.14
 * added after it (what a screen reader hears, the popups' names, the accessible diff viewer) was
 * translated with 0.15. Counts follow Portuguese's plural rule, in which 0 is singular as 1 is.
 */
internal object EditorStringsPtBr : EditorStrings() {
    private val plural = pluralRuleFor("pt-BR")!!

    /** [one] where Portuguese counts [count] as one, [other] for the rest. */
    private fun counted(count: Int, one: String, other: String): String = if (plural(count) == PluralCategory.One) one else other

    override val cut: String = "Recortar"
    override val copy: String = "Copiar"
    override val paste: String = "Colar"
    override val selectAll: String = "Selecionar tudo"

    override val editorName: String = "Editor de código"
    override fun lineOfLines(line: Int, lineCount: Int): String = "Linha $line de $lineCount"

    override val tabFocusModeOn: String = "Tab move o foco"
    override val tabFocusModeOff: String = "Tab insere uma tabulação"
    override fun linePosition(line: Int, column: Int): String = "Linha $line, coluna $column"
    override fun lineAnnouncement(line: Int, text: String): String = "Linha $line: $text"
    override val blankLine: String = "em branco"
    override fun foldedLines(count: Int): String = counted(count, "recolhida, $count linha", "recolhida, $count linhas")
    override fun severityName(severity: DiagnosticSeverity): String = when (severity) {
        DiagnosticSeverity.Error -> "erro"
        DiagnosticSeverity.Warning -> "aviso"
        DiagnosticSeverity.Info -> "informação"
        DiagnosticSeverity.Hint -> "dica"
    }
    override fun problemCount(errors: Int, warnings: Int): String {
        if (errors == 0 && warnings == 0) return "Nenhum problema"
        val parts = buildList {
            if (errors > 0) add(counted(errors, "$errors erro", "$errors erros"))
            if (warnings > 0) add(counted(warnings, "$warnings aviso", "$warnings avisos"))
        }
        return parts.joinToString(", ")
    }
    override fun completionItem(label: String, detail: String?, index: Int, count: Int): String =
        listOfNotNull(label, detail?.takeIf { it.isNotBlank() }).joinToString(", ") + ", $index de $count"

    override val info: String = "Informações"
    override val format: String = "Formatar"
    override val formatDocument: String = "Formatar documento"
    override val formatSelection: String = "Formatar seleção"
    override val goToDefinition: String = "Ir para definição"
    override val findReferences: String = "Encontrar referências"
    override val renameSymbol: String = "Renomear símbolo"
    override val quickFix: String = "Correção rápida"
    override val quickFixMenu: String = "Correção rápida…"
    override val quickFixesAndActions: String = "Correções rápidas e ações"
    override val color: String = "Cor"
    override val pickColor: String = "Escolher cor…"

    override val suggestionsName: String = "Sugestões"
    override val hoverName: String = "Informações ao passar o cursor"
    override val parameterHintsName: String = "Dicas de parâmetros"
    override val colorPickerName: String = "Seletor de cores"
    override val problemName: String = "Problema"

    override val dismissDiagnostic: String = "Dispensar diagnóstico"
    override fun diagnosticCounter(message: String, current: Int, total: Int): String = "$message  ($current de $total)"

    override val findPlaceholder: String = "Buscar"
    override val replacePlaceholder: String = "Substituir"
    override val replaceButton: String = "Substituir"
    override val replaceAllButton: String = "Substituir tudo"
    override val findShowReplaceDescription: String = "Mostrar substituição"
    override val findHideReplaceDescription: String = "Ocultar substituição"
    override val findPreviousMatchDescription: String = "Ocorrência anterior"
    override val findNextMatchDescription: String = "Próxima ocorrência"
    override val findCloseDescription: String = "Fechar busca e substituição"
    override val findMatchCaseDescription: String = "Diferenciar maiúsculas e minúsculas"
    override val findWholeWordDescription: String = "Palavra inteira"
    override val findRegexDescription: String = "Usar expressão regular"
    override val findInSelection: String = "Na seleção"
    override val findPreserveCase: String = "Preservar maiúsculas/minúsculas"
    override val findSearchAllFiles: String = "Buscar em todos os arquivos"

    override val cancel: String = "Cancelar"
    override val apply: String = "Aplicar"
    override val goToLineTitle: String = "Ir para a linha"
    override val goToLineLabel: String = "Número da linha"
    override fun goToLineRange(lineCount: Int): String = "1 – $lineCount"
    override val goToLineConfirm: String = "Ir"
    override val renameTitle: String = "Renomear símbolo"
    override fun renamePrompt(currentName: String): String = "Digite o novo nome para '$currentName':"
    override val renameNewNameLabel: String = "Novo nome"
    override val renameConfirm: String = "Renomear"

    override val toolbarUndo: String = "Desfazer"
    override val toolbarRedo: String = "Refazer"
    override val toolbarMoveLeft: String = "Mover cursor para a esquerda"
    override val toolbarMoveRight: String = "Mover cursor para a direita"
    override fun toolbarInsertChar(char: String): String = "Inserir $char"

    override val goToSymbolPlaceholder: String = "Ir para símbolo"
    override val noSymbols: String = "Nenhum símbolo"
    override val noMatchingSymbols: String = "Nenhum símbolo correspondente"
    override fun symbolKindLabel(kind: SymbolKind): String = when (kind) {
        SymbolKind.File -> "arquivo"
        SymbolKind.Module -> "módulo"
        SymbolKind.Namespace -> "namespace"
        SymbolKind.Package -> "pacote"
        SymbolKind.Class -> "classe"
        SymbolKind.Method -> "método"
        SymbolKind.Property -> "propriedade"
        SymbolKind.Field -> "campo"
        SymbolKind.Constructor -> "construtor"
        SymbolKind.Enum -> "enum"
        SymbolKind.Interface -> "interface"
        SymbolKind.Function -> "função"
        SymbolKind.Variable -> "variável"
        SymbolKind.Constant -> "constante"
        SymbolKind.String -> "string"
        SymbolKind.Number -> "número"
        SymbolKind.Boolean -> "booleano"
        SymbolKind.Array -> "array"
        SymbolKind.Object -> "objeto"
        SymbolKind.Key -> "chave"
        SymbolKind.Null -> "nulo"
        SymbolKind.EnumMember -> "membro"
        SymbolKind.Struct -> "struct"
        SymbolKind.Event -> "evento"
        SymbolKind.Operator -> "operador"
        SymbolKind.TypeParameter -> "parâmetro de tipo"
    }
    override fun referencesCount(count: Int): String = counted(count, "$count referência", "$count referências")

    override val diffAcceptChange: String = "Aceitar alteração"
    override val diffRevertChange: String = "Reverter alteração"
    override val diffNextChange: String = "Próxima alteração"
    override val diffPreviousChange: String = "Alteração anterior"
    override val diffViewerName: String = "Visualizador de diferenças acessível"
    override val diffViewerClose: String = "Fechar o visualizador de diferenças acessível"
    override fun diffViewerChange(index: Int, count: Int): String = "Alteração $index de $count"
    override val diffLineAdded: String = "adicionada"
    override val diffLineRemoved: String = "removida"
    override val diffLineUnchanged: String = "inalterada"
    override fun diffViewerLine(kind: String, line: Int, text: String): String = "$kind, linha $line: $text"
    override fun diffUnchangedLines(count: Int): String = counted(count, "$count linha sem alteração", "$count linhas sem alteração")
    override fun diffMoreDeletedLines(count: Int): String = counted(count, "mais $count linha excluída", "mais $count linhas excluídas")
}
