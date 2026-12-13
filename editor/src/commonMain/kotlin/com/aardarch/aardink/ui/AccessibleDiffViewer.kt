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

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.DiffEditorState
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.LineChange

/** What a line of the accessible diff viewer is. */
internal enum class DiffLineKind { Added, Removed, Unchanged }

/** A line of the accessible diff viewer: [line] is 0-based, in the original for a removed line and in the modified text otherwise. */
internal data class DiffViewerLine(val kind: DiffLineKind, val line: Int, val text: String)

/**
 * The lines the viewer shows for [change]: the unchanged line before it, its removed lines, its added
 * lines, and the unchanged line after it, as Monaco's viewer lists a change.
 */
internal fun diffViewerLines(change: LineChange, original: CodeDocument, modified: CodeDocument): List<DiffViewerLine> = buildList {
    val before = change.modifiedLines.first - 1
    if (before in 0 until modified.lineCount) add(DiffViewerLine(DiffLineKind.Unchanged, before, modified.lineText(before).toString()))
    for (line in change.originalLines) {
        if (line in 0 until original.lineCount) add(DiffViewerLine(DiffLineKind.Removed, line, original.lineText(line).toString()))
    }
    for (line in change.modifiedLines) {
        if (line in 0 until modified.lineCount) add(DiffViewerLine(DiffLineKind.Added, line, modified.lineText(line).toString()))
    }
    val after = change.modifiedLines.last + 1
    if (after in 0 until modified.lineCount) add(DiffViewerLine(DiffLineKind.Unchanged, after, modified.lineText(after).toString()))
}

/** How a reader hears [line]. */
internal fun EditorStrings.describe(line: DiffViewerLine): String {
    val kind = when (line.kind) {
        DiffLineKind.Added -> diffLineAdded
        DiffLineKind.Removed -> diffLineRemoved
        DiffLineKind.Unchanged -> diffLineUnchanged
    }
    return diffViewerLine(kind, line.line + 1, line.text.trim().ifEmpty { blankLine })
}

/**
 * The accessible diff viewer over a [CodeDiffEditorLayout], while [DiffEditorState.viewerChange] is
 * set ([EditorCommand.ShowAccessibleDiffViewer]). It takes the focus, and says each line it moves to
 * through a live region of its own.
 */
@Composable
internal fun AccessibleDiffViewer(state: DiffEditorState, modifier: Modifier = Modifier) {
    val index = state.viewerChange ?: return
    val changes = state.changes
    if (changes.isEmpty()) {
        state.viewerChange = null
        return
    }
    val at = index.coerceIn(0, changes.lastIndex)
    val strings = LocalEditorStrings.current
    val lines = remember(changes, at, state.original.textVersion, state.modified.textVersion) {
        diffViewerLines(changes[at], state.original.document, state.modified.document)
    }
    var selected by remember(at) { mutableIntStateOf(0) }
    val announcer = remember { EditorAnnouncer() }
    val focus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(at, changes.size) {
        val first = lines.firstOrNull()?.let { strings.describe(it) }
        announcer.announce(listOfNotNull(strings.diffViewerChange(at + 1, changes.size), first).joinToString(", "))
    }
    LaunchedEffect(selected, lines) { if (selected in lines.indices) listState.animateScrollToItem(selected) }

    fun close() {
        state.viewerChange = null
        state.modified.focusRequests++
    }

    fun move(to: Int) {
        if (lines.isEmpty()) return
        selected = to.coerceIn(0, lines.lastIndex)
        announcer.announce(strings.describe(lines[selected]))
    }

    fun step(by: Int) {
        state.viewerChange = (at + by).mod(changes.size)
    }

    fun go(line: DiffViewerLine) {
        // A removed line is the original's, unless only the modified text is shown (inline, or too
        // narrow for both): then the caret goes where the inline view shows the deleted rows.
        val (side, target) = if (line.kind != DiffLineKind.Removed) {
            state.modified to line.line
        } else if (state.originalView != null) {
            state.original to line.line
        } else {
            state.modified to changes[at].modifiedLines.first
        }
        val offset = side.document.lineStart(target.coerceIn(0, side.document.lineCount - 1))
        side.selection = TextRange(offset)
        side.execute(EditorCommand.Reveal(offset, center = true))
        state.viewerChange = null
        side.focusRequests++
    }

    // The viewer covers the editors: the focus leaving it (Tab, a click elsewhere) closes it, so
    // nothing is typed into an editor it hides. The focus stays where it went.
    var hadFocus by remember { mutableStateOf(false) }

    EditorChromeTheme {
        Surface(
            modifier = modifier
                .testTag(EditorTestTags.DIFF_VIEWER)
                .popupSemantics(strings.diffViewerName, dialog = true)
                .onFocusChanged {
                    if (hadFocus && !it.hasFocus && state.viewerChange != null) state.viewerChange = null
                    hadFocus = it.hasFocus
                }
                .focusRequester(focus)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> true.also { move(selected + 1) }
                        Key.DirectionUp -> true.also { move(selected - 1) }
                        Key.F7 -> true.also { step(if (event.isShiftPressed) -1 else 1) }
                        Key.Enter, Key.NumPadEnter -> true.also { lines.getOrNull(selected)?.let(::go) }
                        Key.Escape -> true.also { close() }
                        else -> false
                    }
                },
            color = MaterialTheme.colorScheme.surface,
        ) {
            Box {
                AnnouncementRegion(announcer)
                Column {
                    // The keys' actions as buttons too, for a reader on a touch screen.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.diffViewerChange(at + 1, changes.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp).weight(1f),
                        )
                        // The glyphs mean nothing to a screen reader; the buttons carry the labels.
                        IconButton(
                            onClick = { step(-1) },
                            modifier = Modifier.semantics { contentDescription = strings.diffPreviousChange },
                        ) {
                            Text("▲", modifier = Modifier.clearAndSetSemantics { })
                        }
                        IconButton(
                            onClick = { step(1) },
                            modifier = Modifier.semantics { contentDescription = strings.diffNextChange },
                        ) {
                            Text("▼", modifier = Modifier.clearAndSetSemantics { })
                        }
                        IconButton(onClick = ::close) {
                            Icon(EditorIcons.Close, contentDescription = strings.diffViewerClose)
                        }
                    }
                    HorizontalDivider()
                    LazyColumn(state = listState, modifier = Modifier.listSemantics(lines.size)) {
                        itemsIndexed(lines) { row, line ->
                            DiffViewerRow(
                                line,
                                row == selected,
                                strings.describe(line),
                                onGo = { go(line) },
                                modifier = Modifier.listRowSemantics(row, row == selected),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiffViewerRow(line: DiffViewerLine, selected: Boolean, description: String, onGo: () -> Unit, modifier: Modifier) {
    val currentGo by rememberUpdatedState(onGo)
    val sign = when (line.kind) {
        DiffLineKind.Added -> "+"
        DiffLineKind.Removed -> "−"
        DiffLineKind.Unchanged -> " "
    }
    val theme = LocalEditorTheme.current
    val colors = remember(theme) { DiffColors.of(theme) }
    val background = when {
        selected -> MaterialTheme.colorScheme.secondaryContainer
        line.kind == DiffLineKind.Added -> colors.insertedLine
        line.kind == DiffLineKind.Removed -> colors.removedLine
        else -> Color.Transparent
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            // A tap, or a reader's double tap, goes to the line, as Enter does. Not a focus stop: the
            // arrows move through the rows.
            .pointerInput(Unit) { detectTapGestures { currentGo() } }
            .clearAndSetSemantics {
                contentDescription = description
                onClick {
                    onGo()
                    true
                }
            }
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val mono = MaterialTheme.typography.bodySmall.copy(fontFamily = LocalEditorTypography.current.fontFamily)
        Text("${line.line + 1}", style = mono, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(40.dp))
        Text(sign, style = mono, color = MaterialTheme.colorScheme.onSurface)
        Text(line.text, style = mono, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
