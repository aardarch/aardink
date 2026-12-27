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

    override val commandPalettePlaceholder: String = "Digite um comando"
    override val noMatchingCommands: String = "Nenhum comando correspondente"
    override val readOnlyMessage: String = "Não é possível editar no editor somente leitura"
    override val commandShowCommandPalette: String = "Paleta de comandos"
    override val commandUndo: String = "Desfazer"
    override val commandRedo: String = "Refazer"
    override val commandToggleComment: String = "Alternar comentário de linha"
    override val commandAddLineComment: String = "Adicionar comentário de linha"
    override val commandRemoveLineComment: String = "Remover comentário de linha"
    override val commandBlockComment: String = "Alternar comentário de bloco"
    override val commandTriggerSuggest: String = "Mostrar sugestões"
    override val commandShowHover: String = "Mostrar informações do símbolo"
    override val commandNextProblem: String = "Ir para o próximo problema"
    override val commandPreviousProblem: String = "Ir para o problema anterior"
    override val commandFind: String = "Buscar"
    override val commandReplace: String = "Substituir"
    override val commandFindNext: String = "Buscar próxima"
    override val commandFindPrevious: String = "Buscar anterior"
    override val commandSearchWorkspace: String = "Buscar nos arquivos"
    override val commandNextChange: String = "Ir para a próxima alteração"
    override val commandPreviousChange: String = "Ir para a alteração anterior"
    override val commandRevertChange: String = "Reverter alteração"
    override val commandShowAccessibleDiffViewer: String = "Abrir o visualizador de diferenças acessível"
    override val commandGoToLine: String = "Ir para a linha…"
    override val commandGoToSymbol: String = "Ir para símbolo…"
    override val commandJumpToBracket: String = "Ir para o colchete correspondente"
    override val commandFoldAll: String = "Recolher tudo"
    override val commandUnfoldAll: String = "Expandir tudo"
    override val commandFold: String = "Recolher"
    override val commandUnfold: String = "Expandir"
    override val commandExpandSelection: String = "Expandir seleção"
    override val commandShrinkSelection: String = "Reduzir seleção"
    override val commandSelectLine: String = "Expandir seleção de linha"
    override val commandSelectAllOccurrences: String = "Selecionar todas as ocorrências"
    override val commandAddNextOccurrence: String = "Adicionar seleção à próxima ocorrência"
    override val commandSkipOccurrence: String = "Mover última seleção para a próxima ocorrência"
    override val commandChangeAllOccurrences: String = "Alterar todas as ocorrências"
    override val commandCursorUndo: String = "Desfazer movimento do cursor"
    override val commandCursorsAtLineEnds: String = "Adicionar cursores ao fim das linhas"
    override val commandAddCursorAbove: String = "Adicionar cursor acima"
    override val commandAddCursorBelow: String = "Adicionar cursor abaixo"
    override val commandMoveLinesUp: String = "Mover linha para cima"
    override val commandMoveLinesDown: String = "Mover linha para baixo"
    override val commandCopyLinesUp: String = "Copiar linha para cima"
    override val commandCopyLinesDown: String = "Copiar linha para baixo"
    override val commandDeleteLines: String = "Excluir linha"
    override val commandDeleteWordLeft: String = "Excluir palavra à esquerda"
    override val commandDeleteWordRight: String = "Excluir palavra à direita"
    override val commandIndent: String = "Aumentar recuo"
    override val commandOutdent: String = "Diminuir recuo"
    override val commandJoinLines: String = "Unir linhas"
    override val commandSortLinesAscending: String = "Classificar linhas em ordem crescente"
    override val commandSortLinesDescending: String = "Classificar linhas em ordem decrescente"
    override val commandUpperCase: String = "Transformar em maiúsculas"
    override val commandLowerCase: String = "Transformar em minúsculas"
    override val commandTrimTrailingWhitespace: String = "Remover espaços em branco no fim das linhas"
    override val commandInsertLineBelow: String = "Inserir linha abaixo"
    override val commandInsertLineAbove: String = "Inserir linha acima"
    override val commandShowColorPicker: String = "Mostrar seletor de cores"
    override val commandZoomIn: String = "Ampliar"
    override val commandZoomOut: String = "Reduzir"
    override val commandZoomReset: String = "Redefinir zoom"
    override val commandAcceptInlineCompletion: String = "Aceitar sugestão embutida"
    override val commandNextInlineCompletion: String = "Mostrar próxima sugestão embutida"
    override val commandPreviousInlineCompletion: String = "Mostrar sugestão embutida anterior"
    override val commandDismissInlineCompletion: String = "Ocultar sugestão embutida"
    override val commandToggleTabFocusMode: String = "Alternar o Tab para mover o foco"
    override val commandAnnounceLineStatus: String = "Anunciar o estado da linha"
}
