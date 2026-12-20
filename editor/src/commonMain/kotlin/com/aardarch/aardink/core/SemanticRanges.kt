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
package com.aardarch.aardink.core

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * One occurrence of the symbol at the caret, as LSP's `DocumentHighlight`: what
 * [LanguageService.documentHighlights] returns, and what the editor highlights while the caret
 * rests on a symbol ([com.aardarch.aardink.ui.EditorOptions.occurrencesHighlight]).
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @property range The occurrence, as document offsets, first to last character (inclusive).
 * @property kind Whether it reads or writes the symbol, or neither.
 */
@Immutable
public data class DocumentHighlight(val range: IntRange, val kind: DocumentHighlightKind = DocumentHighlightKind.Text)

/**
 * LSP's `DocumentHighlightKind`.
 *
 * Closed: no member is added without a deprecation cycle.
 */
public enum class DocumentHighlightKind {
    /** A textual occurrence. */
    Text,

    /** A read of the symbol. */
    Read,

    /** A write to it. */
    Write,
}

/**
 * A range the selection can grow to, and the larger one around it, as LSP's `SelectionRange`:
 * Shift+Alt+Right selects [range], then [parent]'s, and so on outwards.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Immutable
public data class SelectionRange(val range: IntRange, val parent: SelectionRange? = null)

/**
 * Ranges that always hold the same text, as LSP's `LinkedEditingRanges`: an XML element's name in
 * its opening and its closing tag. With [com.aardarch.aardink.ui.EditorOptions.linkedEditing], an
 * edit inside one is made in all of them.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @property ranges The ranges, as document offsets, first to last character (inclusive); empty
 *   ranges (`at until at`) for a name not typed yet.
 */
@Immutable
public data class LinkedEditingRanges(val ranges: List<IntRange>)

/**
 * A link in the document, as LSP's `DocumentLink`: a URL, or a reference the language service
 * resolves (an `<include component="…">`). Ctrl+click (Cmd+click on macOS) opens it through
 * [com.aardarch.aardink.ui.CodeEditorLayout]'s `onOpenLink`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @property range The link's text, first to last character (inclusive).
 * @property target What it opens: a URL, or whatever the host's `onOpenLink` understands. Not blank:
 *   a blank target is kept for a link whose target is not known yet.
 */
@Immutable
public data class DocumentLink(val range: IntRange, val target: String)

/** Finds plain URLs in text, for links no language service reports. */
internal object UrlDetector {
    private val URL = Regex("""https?://[^\s"'<>()\[\]{}`]+""")

    /** The URL in [line] that holds [column] (or ends just before it), as `start until end` in the line; null for none. */
    fun urlAt(line: CharSequence, column: Int): IntRange? {
        for (match in URL.findAll(line)) {
            var end = match.range.last + 1
            while (end > match.range.first && line[end - 1] in TRAILING) end--
            if (column >= match.range.first && column <= end) return match.range.first until end
        }
        return null
    }

    /** Where the URL starting at [start] in [text] ends (exclusive), or null when none starts there. */
    fun urlEnd(text: CharSequence, start: Int): Int? {
        val match = URL.matchAt(text, start) ?: return null
        var end = match.range.last + 1
        while (end > start && text[end - 1] in TRAILING) end--
        return end
    }

    private const val TRAILING = ".,;:!?"
}

/**
 * A colour written in the document, as LSP's `ColorInformation`: what
 * [LanguageService.documentColors] returns. With
 * [com.aardarch.aardink.ui.EditorOptions.colorDecorators] the editor draws it as a swatch under
 * its text, and its picker changes it through [LanguageService.colorPresentations].
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @property range The text that writes the colour, first to last character (inclusive).
 * @property color The colour it means.
 */
@Immutable
public data class ColorInfo(val range: IntRange, val color: Color)

/**
 * One way to write a colour, as LSP's `ColorPresentation`: [label] is the text, and [textEdit],
 * when given, the edit that writes it (otherwise [label] replaces the colour's range).
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Immutable
public data class ColorPresentation(val label: String, val textEdit: TextEdit? = null)

/**
 * Where the view of a [CodeEditorState] is, as the
 * [CodeEditorLayout][com.aardarch.aardink.ui.CodeEditorLayout] showing it reports it: what Monaco's
 * `getScrollTop`, `getVisibleRanges` and `onDidScrollChange` read. Lengths are in dp.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @property scrollTop How far the text is scrolled down.
 * @property scrollLeft How far it is scrolled sideways.
 * @property firstVisibleLine The first document line on screen, 0-based.
 * @property lastVisibleLine The last, 0-based.
 * @property height The height of the text area.
 * @property contentHeight The height of all the text, as far as it is known (wrapped lines not laid
 *   out yet are estimated).
 */
@Immutable
public data class ViewportInfo(
    val scrollTop: Float = 0f,
    val scrollLeft: Float = 0f,
    val firstVisibleLine: Int = 0,
    val lastVisibleLine: Int = 0,
    val height: Float = 0f,
    val contentHeight: Float = 0f,
)
