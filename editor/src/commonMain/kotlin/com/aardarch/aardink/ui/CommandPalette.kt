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

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.aardarch.aardink.core.CompletionFilter
import com.aardarch.aardink.core.EditorCommand

/** One entry of the command palette: a command of the editor's or an item of the host's, and its keys. */
internal class PaletteRow(val label: String, val keys: String?, val item: EditorMenuItem)

/** Every command the palette can offer. A command with a parameter is here once for each value it lists. */
internal val paletteCommands: List<EditorCommand> = listOf(
    EditorCommand.Undo, EditorCommand.Redo, EditorCommand.SelectAll,
    EditorCommand.ToggleComment, EditorCommand.AddLineComment, EditorCommand.RemoveLineComment, EditorCommand.BlockComment,
    EditorCommand.Format, EditorCommand.FormatSelection, EditorCommand.TriggerSuggest, EditorCommand.ShowHover,
    EditorCommand.ShowCodeActions, EditorCommand.Rename, EditorCommand.GoToDefinition, EditorCommand.FindReferences,
    EditorCommand.NextProblem, EditorCommand.PreviousProblem,
    EditorCommand.ShowFind, EditorCommand.ShowReplace, EditorCommand.FindNext, EditorCommand.FindPrevious, EditorCommand.SearchWorkspace,
    EditorCommand.NextChange, EditorCommand.PreviousChange, EditorCommand.RevertChange, EditorCommand.ShowAccessibleDiffViewer,
    EditorCommand.GoToLine, EditorCommand.GoToSymbol, EditorCommand.JumpToBracket,
    EditorCommand.FoldAll, EditorCommand.UnfoldAll, EditorCommand.Fold, EditorCommand.Unfold,
    EditorCommand.ExpandSelection, EditorCommand.ShrinkSelection, EditorCommand.SelectLine,
    EditorCommand.SelectAllOccurrences, EditorCommand.AddNextOccurrence, EditorCommand.SkipOccurrence, EditorCommand.ChangeAllOccurrences,
    EditorCommand.CursorUndo, EditorCommand.CursorsAtLineEnds,
    EditorCommand.AddCursor(
        below = false,
    ),
    EditorCommand.AddCursor(below = true),
    EditorCommand.MoveLines(down = false), EditorCommand.MoveLines(down = true),
    EditorCommand.CopyLines(down = false), EditorCommand.CopyLines(down = true),
    EditorCommand.DeleteLines, EditorCommand.DeleteWord(forward = false), EditorCommand.DeleteWord(forward = true),
    EditorCommand.Indent, EditorCommand.Outdent, EditorCommand.JoinLines,
    EditorCommand.SortLines(descending = false), EditorCommand.SortLines(descending = true),
    EditorCommand.UpperCase, EditorCommand.LowerCase, EditorCommand.TrimTrailingWhitespace,
    EditorCommand.InsertLineBelow, EditorCommand.InsertLineAbove, EditorCommand.ShowColorPicker,
    EditorCommand.ZoomIn, EditorCommand.ZoomOut, EditorCommand.ZoomReset,
    EditorCommand.AcceptInlineCompletion, EditorCommand.DismissInlineCompletion,
    EditorCommand.CycleInlineCompletion(forward = true), EditorCommand.CycleInlineCompletion(forward = false),
    EditorCommand.ToggleTabFocusMode, EditorCommand.AnnounceLineStatus,
)

/**
 * What the palette lists: the editor's commands and [items] that [canRun], in order of their labels,
 * each with the keys [keysOf] gives its command.
 */
internal fun paletteRows(
    strings: EditorStrings,
    items: List<EditorMenuItem>,
    canRun: (EditorMenuItem) -> Boolean,
    keysOf: (EditorCommand) -> String?,
): List<PaletteRow> {
    val own = paletteCommands.mapNotNull { command -> strings.commandLabel(command)?.let { EditorMenuItem(it, command) } }
    return (own + items).filter(canRun)
        .map { PaletteRow(it.label, it.command?.let(keysOf), it) }
        .sortedBy { it.label.lowercase() }
}

/** The command palette (F1, Ctrl/Cmd+Shift+P): a [PickerCard] of [rows], filtered by label as the symbol picker is by name. */
@Composable
internal fun CommandPaletteCard(
    rows: List<PaletteRow>,
    onPick: (EditorMenuItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalEditorStrings.current
    PickerCard(
        source = rows,
        filter = { query -> query.trim().let { typed -> rows.filter { CompletionFilter.matches(typed, it.label) } } },
        placeholder = strings.commandPalettePlaceholder,
        emptyText = strings.noMatchingCommands,
        onPick = { onPick(it.item) },
        onDismiss = onDismiss,
        fieldTag = EditorTestTags.COMMAND_PALETTE_FIELD,
        modifier = modifier.testTag(EditorTestTags.COMMAND_PALETTE),
        text = { it.label },
        detail = { it.keys },
        detailAtEnd = true,
    )
}
