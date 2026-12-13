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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.CompletionItem
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.DiagnosticSeverity
import com.aardarch.aardink.core.FoldState
import com.aardarch.aardink.platform.rememberScreenReaderRunning
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlin.math.abs

/**
 * What the editor says to a screen reader that it would not hear otherwise, through one polite live
 * region ([AnnouncementRegion]): a reader speaks the region's text each time it changes.
 */
internal class EditorAnnouncer {
    /** The text of the live region; empty until the first announcement. */
    var text by mutableStateOf("")
        private set

    private var alternate = false

    /** Says [message]. The same words twice are said twice: the second differs by a space a reader does not say. */
    fun announce(message: String) {
        if (message.isBlank()) return
        alternate = !alternate
        text = if (alternate) message else "$message "
    }
}

/** The live region [announcer] speaks through: one pixel, drawn as nothing, in the layout's tree. */
@Composable
internal fun AnnouncementRegion(announcer: EditorAnnouncer) {
    // Read here: the semantics block is not observed, and a new text must rebuild it.
    val text = announcer.text
    Box(
        Modifier
            .size(1.dp)
            .testTag(EditorTestTags.ANNOUNCEMENTS)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                if (text.isNotEmpty()) contentDescription = text
            },
    )
}

/**
 * A popup's semantics: its [name], which a reader says when it appears, and, for one that takes the
 * focus ([dialog]: the symbol picker, the color picker), that it is a dialog. The rest leave the focus
 * in the text and are said by name only.
 */
internal fun Modifier.popupSemantics(name: String, dialog: Boolean = false): Modifier = semantics {
    paneTitle = name
    if (dialog) dialog()
}

/** A list of [count] rows, one column. */
internal fun Modifier.listSemantics(count: Int): Modifier = semantics { collectionInfo = CollectionInfo(count, 1) }

/** Row [index] of a list, and whether it is the [selected] one, as the arrows move it. */
internal fun Modifier.listRowSemantics(index: Int, selected: Boolean): Modifier = semantics {
    collectionItemInfo = CollectionItemInfo(index, 1, 0, 1)
    this.selected = selected
}

/** Whether the screen-reader mode is on for [support], asking the platform for [AccessibilitySupport.Auto]. */
@Composable
internal fun rememberScreenReaderMode(support: AccessibilitySupport): Boolean {
    val running by rememberScreenReaderRunning()
    return when (support) {
        AccessibilitySupport.On -> true
        AccessibilitySupport.Off -> false
        AccessibilitySupport.Auto -> running
    }
}

/**
 * What the gutter shows on [line], as words: the fold it starts if folded, then its problems, worst
 * first (hints left out, as the gutter leaves them out). Empty when it shows nothing.
 */
internal fun lineStatus(
    strings: EditorStrings,
    state: CodeEditorState,
    foldState: FoldState?,
    diagnostics: List<Diagnostic>,
    line: Int,
): List<String> {
    val document = state.document
    if (line !in 0 until document.lineCount) return emptyList()
    val start = document.lineStart(line)
    val end = document.lineEnd(line)
    return buildList {
        if (foldState?.isFolded(line) == true) foldState.rangeAt(line)?.let { add(strings.foldedLines(it.lineCount - 1)) }
        diagnostics
            .filter { it.severity != DiagnosticSeverity.Hint && it.range.first <= end && it.range.last + 1 >= start }
            .sortedBy { it.severity }
            .forEach { add(strings.problemOnLine(it.severity, it.message)) }
    }
}

/** A line the caret arrived at, said with its text and what the gutter shows there. */
internal fun lineAnnouncement(
    strings: EditorStrings,
    state: CodeEditorState,
    foldState: FoldState?,
    diagnostics: List<Diagnostic>,
    line: Int,
): String {
    val text = state.document.lineText(line).toString().trim().ifEmpty { strings.blankLine }
    return (listOf(strings.lineAnnouncement(line + 1, text)) + lineStatus(strings, state, foldState, diagnostics, line)).joinToString(", ")
}

/** [EditorCommand.AnnounceLineStatus]: the caret's line and column, then what the gutter shows there. */
internal fun caretStatus(strings: EditorStrings, state: CodeEditorState, foldState: FoldState?, diagnostics: List<Diagnostic>): String {
    val (line, column) = state.document.offsetToLineCol(state.selection.end)
    return (
        listOf(
            strings.linePosition(line + 1, column + 1),
        ) + lineStatus(strings, state, foldState, diagnostics, line)
        ).joinToString(", ")
}

/**
 * The screen-reader mode's announcements, while [enabled]: a caret that jumps more than a line without
 * an edit (Go to Line, F8, a definition, Page Down) says the line it arrived at; the number of
 * problems, a second after it last changed; the selected completion while the list is up.
 */
@Composable
internal fun ScreenReaderAnnouncements(
    enabled: Boolean,
    announcer: EditorAnnouncer,
    strings: EditorStrings,
    state: CodeEditorState,
    foldState: FoldState?,
    diagnostics: State<List<Diagnostic>>,
    completion: () -> Pair<CompletionItem, Pair<Int, Int>>?,
) {
    if (!enabled) return
    LaunchedEffect(announcer, state, strings, foldState) {
        var lastLine = -1
        var lastVersion = -1
        snapshotFlow { state.document.offsetToLineCol(state.selection.end).first to state.textVersion }.collect { (line, version) ->
            if (lastLine >= 0 && version == lastVersion && abs(line - lastLine) > 1) {
                announcer.announce(lineAnnouncement(strings, state, foldState, diagnostics.value, line))
            }
            lastLine = line
            lastVersion = version
        }
    }
    LaunchedEffect(announcer, strings) {
        snapshotFlow {
            val shown = diagnostics.value
            shown.count { it.severity == DiagnosticSeverity.Error } to shown.count { it.severity == DiagnosticSeverity.Warning }
        }
            .distinctUntilChanged()
            .drop(1)
            .collectLatest { (errors, warnings) ->
                delay(PROBLEM_COUNT_SETTLE_MS)
                announcer.announce(strings.problemCount(errors, warnings))
            }
    }
    LaunchedEffect(announcer, strings) {
        snapshotFlow { completion() }.distinctUntilChanged().collect { selected ->
            val (item, place) = selected ?: return@collect
            announcer.announce(strings.completionItem(item.label, item.detail, place.first, place.second))
        }
    }
}

/** How long the number of problems must hold still before it is said: a service sends them in bursts. */
private const val PROBLEM_COUNT_SETTLE_MS = 1000L
