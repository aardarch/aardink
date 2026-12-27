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
package com.aardarch.aardink.ui.view

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.em
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.FoldRange
import com.aardarch.aardink.core.FoldState
import com.aardarch.aardink.core.TokenStore
import com.aardarch.aardink.core.TokenType
import com.aardarch.aardink.core.text.DocumentChange
import com.aardarch.aardink.core.text.DocumentChangeListener
import com.aardarch.aardink.ui.WrappingIndent
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** The pixel sizes the view is built from. */
@Immutable
internal data class EditorMetrics(
    val lineHeight: Float,
    val charWidth: Float,
    val paddingTop: Float,
    val paddingBottom: Float,
    val paddingStart: Float,
    val paddingEnd: Float,
) {
    companion object {
        val Zero = EditorMetrics(1f, 1f, 0f, 0f, 0f, 0f)
    }
}

/**
 * Everything a line's layout depends on besides its text and tokens: how text is measured and
 * styled, the colours tokens get, and whether lines wrap. A different value empties the layout
 * cache and rebuilds the row map.
 */
@Immutable
internal data class ViewStyle(
    val measurer: TextMeasurer,
    val textStyle: TextStyle,
    /** What a token of a type is drawn with (colour and font style), or null for plain text. */
    val tokenStyle: (TokenType) -> SpanStyle?,
    val placeholderStyle: SpanStyle,
    val metrics: EditorMetrics,
    val softWrap: Boolean,
    /** Bracket colours by nesting depth, repeating; null leaves brackets their token colour. */
    val bracketStyles: List<SpanStyle>? = null,
    /** Columns between tab stops: a tab is as wide as the columns up to the next one. */
    val tabSize: Int = 4,
    /** A column's width in em of the text's font size, for a tab's width; 0 leaves tabs as the font draws them. */
    val columnWidthEm: Float = 0f,
    /**
     * Whether a wrapped line's indentation is laid out as invisible glyphs ([INDENT_GLYPH]) rather
     * than spaces, so the first word stays on the first row. Only for a font that draws the
     * glyph as wide as a space: a monospace one.
     */
    val joinIndentation: Boolean = false,
    /** Room below the last line to scroll it to the top of the view. */
    val scrollBeyondLastLine: Boolean = false,
    /** Lines kept between a revealed caret and the view's edge; 0 for one. */
    val cursorSurroundingLines: Int = 0,
    /** A reveal that moves the view by more than half a line animates, through [EditorView.smoothScroll]. */
    val smoothScrolling: Boolean = false,
    /** The language service's colours show over the syntax's, when the document has any: another view may have asked for them. */
    val semanticHighlighting: Boolean = true,
    /** Where a wrapped line's later rows start; only with [softWrap] and a monospaced font ([columnWidthEm] above 0). */
    val wrappingIndent: WrappingIndent = WrappingIndent.None,
    /** Wrap at this column, or the view's edge if that comes first; null for the edge. */
    val wordWrapColumn: Int? = null,
)

/** Where a smooth reveal is to scroll to; a new one for every reveal, so the same target animates again. */
internal class SmoothScroll(val y: Float)

/**
 * What a wrapped line's leading spaces and tabs are measured as. Android's line breaker starts
 * a word after any white space, and a placeholder is a break opportunity, so a first word that
 * does not fit after the indentation would be moved to the next row, leaving a row of nothing
 * but indentation. A tilde is a letter to the breaker, neutral to bidi as a space is, in every
 * font, and drawn transparent; a tab is one of them with letter spacing for its other columns.
 */
internal const val INDENT_GLYPH = '~'

/** One line on screen: its layout, and where it starts in the document and in the content. */
@Immutable
internal class VisibleLine(
    val line: Int,
    /** Document offset of the line's first character. */
    val start: Int,
    /** Characters on the line, without its line break. */
    val length: Int,
    /** Characters laid out: [length], cut at [EditorView.MAX_RENDERED_LINE_CHARS]. */
    val shownLength: Int,
    /** Content y of the line's first row. */
    val top: Float,
    val layout: LineLayout,
    /** The fold that starts on this line and is closed, drawn as a placeholder after the text. */
    val fold: FoldRange?,
    /** The [shownLength] characters as the document has them; the layout's text may stand in for some. */
    val text: String,
) {
    val end: Int get() = start + length
}

/**
 * What the last layout pass put on screen. The gutter, the text and the caret overlay all draw
 * from the same frame, so they cannot disagree about where a line is.
 */
@Immutable
internal class ViewFrame(
    val lines: List<VisibleLine>,
    val scrollX: Float,
    val scrollY: Float,
    val width: Int,
    val height: Int,
    val metrics: EditorMetrics,
    val lineCount: Int,
) {
    /** The visible line for document [line], or null when it is not on screen. */
    fun find(line: Int): VisibleLine? {
        var lo = 0
        var hi = lines.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val candidate = lines[mid].line
            when {
                candidate < line -> lo = mid + 1
                candidate > line -> hi = mid - 1
                else -> return lines[mid]
            }
        }
        return null
    }

    /** Viewport x of the start of every line's text. */
    val textLeft: Float get() = metrics.paddingStart - scrollX

    companion object {
        val Empty = ViewFrame(emptyList(), 0f, 0f, 0, 0, EditorMetrics.Zero, 0)
    }
}

/** Where a point in the viewport falls in the document. */
internal class ViewHit(
    val offset: Int,
    val line: Int,
    val onFoldPlaceholder: Boolean,
    /** The injected text under the point; [offset] is then the column it is at. */
    val injection: Injection? = null,
    /** Past the end of its row, or below the last line. */
    val beyondText: Boolean = false,
)

/**
 * The closed folds, ready for the questions the view asks per line: is it hidden, and does a fold
 * start here. Nested folds inside a closed one, and folds that no longer fit the document, are
 * dropped, as the text-field renderer did.
 */
internal class FoldLayout private constructor(private val folds: List<FoldRange>) {

    val isEmpty: Boolean get() = folds.isEmpty()

    /** Whether [line] is inside a closed fold (its first line stays visible). */
    fun isHidden(line: Int): Boolean {
        val index = lastStartingAtOrBefore(line)
        return index >= 0 && line > folds[index].startLine && line <= folds[index].endLine
    }

    /** The closed fold whose first line is [line]. */
    fun startingAt(line: Int): FoldRange? {
        val index = lastStartingAtOrBefore(line)
        return if (index >= 0 && folds[index].startLine == line) folds[index] else null
    }

    /** The next line down from [line], itself not hidden, that is not hidden. */
    fun shownAfter(line: Int): Int = (startingAt(line)?.endLine ?: line) + 1

    /** The next line up from [line], itself not hidden, that is not hidden, or the first line. */
    fun shownBefore(line: Int): Int {
        val above = (line - 1).coerceAtLeast(0)
        return if (isHidden(above)) folds[lastStartingAtOrBefore(above)].startLine else above
    }

    private fun lastStartingAtOrBefore(line: Int): Int {
        var lo = 0
        var hi = folds.size - 1
        var found = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (folds[mid].startLine <= line) {
                found = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return found
    }

    override fun equals(other: Any?): Boolean = other is FoldLayout && other.folds == folds

    override fun hashCode(): Int = folds.hashCode()

    companion object {
        val None = FoldLayout(emptyList())

        fun of(folded: List<FoldRange>, lineCount: Int): FoldLayout {
            if (folded.isEmpty()) return None
            val kept = ArrayList<FoldRange>(folded.size)
            for (fold in folded.sortedBy { it.startLine }) {
                val end = fold.endLine.coerceAtMost(lineCount - 1)
                if (fold.startLine < 0 || end <= fold.startLine) continue
                val previous = kept.lastOrNull()
                if (previous != null && fold.startLine <= previous.endLine) continue
                kept.add(if (end == fold.endLine) fold else fold.copy(endLine = end))
            }
            return if (kept.isEmpty()) None else FoldLayout(kept)
        }
    }
}

/**
 * The editor's view of its document: which rows each line takes ([lineMap]), where the view is
 * scrolled to ([scroll]), and the laid-out lines on screen ([frame]).
 *
 * [prepare] runs in the layout pass: it lays out just the lines on screen (from a cache of recent
 * ones), corrects wrapped row counts as it goes, and keeps what is on screen in place when rows
 * above it change. Nothing here walks the whole document per frame or per keystroke; only a change
 * of folds, wrap width or style rebuilds the row map, in O(lines).
 *
 * Listens to the document while [attach]ed, to keep the row map and the folds in step with edits.
 */
@Stable
internal class EditorView(val state: CodeEditorState) : DocumentChangeListener {

    val scroll = EditorScrollController()

    internal val lineMap = VisualLineMap()

    private val layouts = LineLayoutCache<LineLayout>()

    private val document get() = state.document

    private var styleState by mutableStateOf<ViewStyle?>(null)

    /** How lines are measured and styled; set from composition. Read by the layout pass. */
    var style: ViewStyle?
        get() = styleState
        set(value) {
            if (value == styleState) return
            styleState = value
            inline.tabColumns = if (value != null && value.columnWidthEm > 0f) value.tabSize else 0
            layouts.clear()
            structureDirty = true
        }

    /** The host's fold state; its closed folds hide lines. */
    var foldState: FoldState? = null

    /** Counts changes to what [injections] answers, for what is kept by row. */
    var injectionVersion by mutableIntStateOf(0)
        private set

    /**
     * What a line shows besides its text, asked for per line and on demand, so it must answer
     * from a lookup; null when nothing is ever injected. Setting it rebuilds the row map; when
     * only some lines change, say which with [injectionsChanged].
     */
    var injections: ((Int) -> LineInjections?)? = null
        set(value) {
            if (value === field) return
            field = value
            structureDirty = true
            injectionVersion++
        }

    /** The decorations' text and colours, the inlay hints and the code lenses, which [injections] answers from once there are any. */
    val inline = InlineContent(state, ::inlineChanged)

    private val inlineSourceChanged: () -> Unit = inline::changed
    private val ghostChanged: (List<Int>) -> Unit = ::inlineChanged

    /** The host's composables in rows of their own between lines; none costs nothing. */
    val zones = ViewZones(::zonesChanged)

    /** A click on injected text with an [Injection.id], on a line. */
    var onInjectionClick: ((line: Int, injection: Injection) -> Unit)? = inline::clicked

    private var folds = FoldLayout.None
    private var wrapWidth = 0
    private var structureDirty = true
    private var maxLineChars = 0
    private var widestMeasured = 0f
    private var contentWidth = 0f

    // What stays in place when rows above it change: a line, and how far into it the view starts.
    private var anchorLine = 0
    private var anchorOffset = 0f
    private var restoreAnchor = false

    private var revealTarget = -1
    private var revealCenter = false
    private var revealRequests by mutableIntStateOf(0)

    /** A horizontal scroll to put back in the next layout pass, from [restoreTop]; NaN for none. */
    private var restoredScrollX = Float.NaN

    /** The line at the top of the view and how far into it the view has scrolled, as of the last layout pass (or [restoreTop]). */
    val topLine: Int get() = anchorLine

    /** See [topLine]. */
    val topLineOffset: Float get() = anchorOffset

    /**
     * Scrolls so that [line] is at the top, [offset] pixels into it, and the view [scrollX] across,
     * in the next layout pass: a saved view state put back. Folds and wrap are those of that pass, so
     * this lands on the same text whatever the width.
     */
    fun restoreTop(line: Int, offset: Float, scrollX: Float) {
        anchorLine = line.coerceAtLeast(0)
        // Negative inside a zone above the line.
        anchorOffset = offset
        restoreAnchor = true
        restoredScrollX = scrollX.coerceAtLeast(0f)
        revealTarget = -1
        smoothScroll = null
        revealRequests++
    }

    /** What the last layout pass put on screen. */
    var frame by mutableStateOf(ViewFrame.Empty)
        private set

    fun attach() {
        document.addChangeListener(this)
        state.inlineListeners += inlineSourceChanged
        state.ghostListeners += ghostChanged
        state.diffListeners += ghostChanged
        inline.changed()
        // A diff may have published its rows before this view was there to be told.
        if (state.diffRows.isNotEmpty()) inlineChanged(state.diffRows.keys.sorted())
        structureDirty = true
    }

    fun detach() {
        document.removeChangeListener(this)
        state.inlineListeners -= inlineSourceChanged
        state.ghostListeners -= ghostChanged
        state.diffListeners -= ghostChanged
    }

    /**
     * What [inline] answers for [lines] changed. A view with nothing inline has no [injections], and
     * so costs what one without the feature does, until the first thing to show arrives. That leaves
     * the row map as it is, unlike setting [injections] to anything else: every other line still
     * answers nothing, and a rebuild would lose the rows measured so far for estimates.
     */
    private fun inlineChanged(lines: List<Int>) {
        if (injections == null) {
            if (inline.isEmpty) return
            val rowsStand = !structureDirty
            injections = inline.lookup
            if (rowsStand) structureDirty = false
        }
        injectionsChanged(lines)
    }

    /** Zones came or went, and the row map has yet to count their pixels: once for them all, in the next layout pass. */
    private var zonesDirty = false

    private fun zonesChanged() {
        zonesDirty = true
    }

    /** The zones' pixels by line, after the row map was rebuilt or spliced. */
    private fun refillZones() {
        zonesDirty = false
        lineMap.resetExtra(!zones.isEmpty) { set -> zones.forEachLine(document, set) }
    }

    /** The folds the view is showing, for the gutter. */
    val foldLayout: FoldLayout get() = folds

    override fun onDocumentChange(change: DocumentChange) {
        // First: the rows below are estimated from what it answers.
        inline.onDocumentChange()
        zones.onDocumentChange(change)
        if (change.lineDelta != 0 && !change.isReset) {
            foldState?.onLinesChanged(change.startLine, change.removedLines, change.addedLines)
            folds = FoldLayout.of(foldState?.foldedRanges().orEmpty(), document.lineCount)
        }
        restoreAnchor = true
        if (change.isReset || lineMap.lineCount == 0 || structureDirty) {
            structureDirty = true
            return
        }
        // The text above the anchor changed line count: the anchor line moves with its text.
        if (change.startLine < anchorLine) {
            anchorLine = if (anchorLine <= change.startLine + change.removedLines) change.startLine else anchorLine + change.lineDelta
        }
        if (change.lineDelta == 0) {
            // A line on screen gets its measured row count in the next layout pass.
            if ((style?.softWrap == true || injections != null) && frame.find(change.startLine) == null) {
                lineMap.setRows(change.startLine, estimateRows(change.startLine))
            }
        } else {
            lineMap.splice(change.startLine, change.removedLines, change.addedLines) { estimateRows(it) }
            if (!zones.isEmpty || zonesDirty) refillZones()
        }
        for (line in change.startLine..(change.startLine + change.addedLines).coerceAtMost(document.lineCount - 1)) {
            maxLineChars = max(maxLineChars, lineLength(line))
        }
    }

    /**
     * What [injections] answers for lines [firstLine] to [lastLine] changed. Their rows are
     * estimated without laying them out, and what is on screen stays where it is. A line on
     * screen is left to the next layout pass, which measures it: an estimate there would move
     * the text for a frame.
     *
     * The scroll position moves with the rows here and now, from where it is now: an answer often
     * lands between a scroll and its layout pass, or just before the next tick of a fling, and
     * neither should be undone by what the last pass saw.
     */
    fun injectionsChanged(firstLine: Int = 0, lastLine: Int = document.lineCount - 1) = injectionsChanged(firstLine..lastLine)

    /** As above, for [lines] that need not be next to each other. With none, only what is on screen is laid out again. */
    fun injectionsChanged(lines: Iterable<Int>) {
        injectionVersion++
        if (structureDirty || lineMap.lineCount == 0) return
        val metrics = style?.metrics ?: return
        val keepInPlace = !restoreAnchor
        if (keepInPlace) captureAnchor(scroll.scrollY, metrics)
        // A scroll since the last pass has left its frame: what that showed will not be measured.
        val measured = if (frame.scrollY == scroll.scrollY) frame else ViewFrame.Empty
        for (line in lines) {
            if (line in 0 until lineMap.lineCount && measured.find(line) == null) lineMap.setRows(line, estimateRows(line))
        }
        if (keepInPlace) {
            scroll.contentHeight = rowsHeight(metrics)
            scroll.placeY(anchorY(metrics))
        }
    }

    /** Counts [line]'s rows from its layout now, for a move that cannot wait for the layout pass to do so. */
    fun measureRows(line: Int) {
        if (style != null && line in 0 until lineMap.lineCount) lineMap.setRows(line, layoutFor(line).lineCount)
    }

    /**
     * Scrolls [offset] into view in the next layout pass: the least distance, or with [center] to
     * the middle of the view when it is not on screen already.
     */
    fun requestReveal(offset: Int, center: Boolean = false) {
        revealTarget = offset
        revealCenter = center
        revealRequests++
    }

    /** Rows that fit in the viewport. */
    val visibleRows: Int
        get() {
            val lineHeight = style?.metrics?.lineHeight ?: return 1
            return (scroll.viewportHeight / lineHeight).toInt().coerceAtLeast(1)
        }

    /**
     * Lays out the lines on screen for a viewport of [width] × [height] and publishes them as
     * [frame]. Runs in the layout pass; everything it reads that can change (text, tokens, folds,
     * scroll position) makes the pass run again.
     */
    fun prepare(width: Int, height: Int, measureZone: ((ViewZone) -> Int)? = null) {
        val style = style ?: return
        val metrics = style.metrics
        val lineHeight = metrics.lineHeight
        // Reads the pass depends on.
        state.textVersion
        state.tokenVersion
        state.semanticVersion
        revealRequests
        injectionVersion
        zones.version
        val folded = foldState?.foldedRanges().orEmpty()
        var scrollY = scroll.scrollY
        var scrollX = scroll.scrollX
        val lineCount = document.lineCount

        if (scroll.viewportWidth != width) scroll.viewportWidth = width
        if (scroll.viewportHeight != height) scroll.viewportHeight = height

        val wrap = if (style.softWrap) {
            val edge = max(
                (width - metrics.paddingStart - metrics.paddingEnd).toInt(),
                metrics.charWidth.toInt().coerceAtLeast(1),
            )
            val column = style.wordWrapColumn
            if (column == null) edge else min(edge, ceil(column * metrics.charWidth).toInt().coerceAtLeast(1))
        } else {
            0
        }
        if (wrap != wrapWidth) {
            wrapWidth = wrap
            layouts.clear()
            structureDirty = true
        }
        val newFolds = FoldLayout.of(folded, lineCount)
        if (newFolds != folds) {
            folds = newFolds
            structureDirty = true
        }
        if (structureDirty || lineMap.lineCount != lineCount) {
            if (!restoreAnchor) captureAnchor(scrollY, metrics)
            lineMap.reset(lineCount) { estimateRows(it) }
            refillZones()
            maxLineChars = longestLine()
            structureDirty = false
            restoreAnchor = true
        }
        if (zonesDirty) {
            // What is on screen stays where it is: from where it is now, before the map counts them. At the
            // very top it is the top that stays, or a zone added above the first line would be out of sight.
            val atTop = !restoreAnchor && scrollY <= 0f
            if (!restoreAnchor) captureAnchor(scrollY, metrics)
            refillZones()
            restoreAnchor = !atTop
        }
        if (restoreAnchor) {
            scrollY = anchorY(metrics)
            restoreAnchor = false
        }
        var contentHeight = rowsHeight(metrics)
        scroll.contentHeight = contentHeight

        if (revealTarget >= 0) {
            val target = revealTarget.coerceIn(0, document.length)
            revealTarget = -1
            val rect = contentCaretRect(target, metrics)
            val maxY = (contentHeight - height).coerceAtLeast(0f)
            val visible = rect.top >= scrollY && rect.bottom <= scrollY + height
            val revealedY = if (revealCenter && !visible) {
                (rect.center.y - height / 2f).coerceIn(0f, maxY)
            } else {
                val surrounding = lineHeight * style.cursorSurroundingLines.coerceAtLeast(1)
                val margin = surrounding.coerceAtMost(((height - rect.height) / 2f).coerceAtLeast(0f))
                when {
                    rect.top - margin < scrollY -> (rect.top - margin).coerceIn(0f, maxY)
                    rect.bottom + margin > scrollY + height -> (rect.bottom + margin - height).coerceIn(0f, maxY)
                    else -> scrollY
                }
            }
            if (style.smoothScrolling && abs(revealedY - scrollY) > lineHeight / 2f) {
                smoothScroll = SmoothScroll(revealedY)
            } else {
                scrollY = revealedY
            }
            if (!style.softWrap && width > 0) {
                val marginX = (metrics.charWidth * 4).coerceAtMost(width / 3f)
                val left = rect.left - marginX
                val right = rect.right + marginX
                scrollX = when {
                    left < scrollX -> left.coerceAtLeast(0f)
                    right > scrollX + width -> right - width
                    else -> scrollX
                }
            }
        }
        scrollY = scrollY.coerceIn(0f, (contentHeight - height).coerceAtLeast(0f))

        val visible = ArrayList<VisibleLine>()
        if (lineCount > 0 && lineMap.totalRows > 0) {
            var line = lineMap.lineAtY(scrollY - metrics.paddingTop, lineHeight)
            // A zone that turned out lower than counted leaves room above the first line laid out.
            var reach = scrollY
            // The line that was at the top, while it is still on screen: what a zone measured above it adds
            // must not move it, also when a scroll brought the whole zone in at once.
            val pinned = if (zones.isEmpty ||
                scrollY <= 0f
            ) {
                -1
            } else {
                anchorLine.takeIf { contentTop(it, metrics) in scrollY..scrollY + height } ?: -1
            }
            while (line < lineCount) {
                if (lineMap.isHidden(line)) {
                    // Straight past the hidden run: the next row belongs to the next shown line.
                    val next = lineMap.lineAtRow(lineMap.firstRowOf(line))
                    if (next <= line) break
                    line = next
                    continue
                }
                // Where the zones above the line start; its own top without any.
                val boxTop = contentTop(line, metrics) - lineMap.extraAbove(line)
                if (boxTop > scrollY + height) break
                if (!zones.isEmpty && measureZone != null) {
                    scrollY += measureZones(line, boxTop, scrollY, height, pinned, measureZone, metrics)
                    if (scrollY < reach) {
                        reach = scrollY
                        val first = lineMap.lineAtY(scrollY - metrics.paddingTop, lineHeight)
                        if (first < line && visible.none { it.line == first }) {
                            visible.clear()
                            line = first
                            continue
                        }
                    }
                }
                val top = contentTop(line, metrics)
                val text = lineText(line)
                val layout = layoutFor(line, text)
                if (style.softWrap || injections != null) {
                    val delta = lineMap.setRows(line, layout.lineCount)
                    // A line starting above the view that turned out taller or shorter: keep the
                    // rows below it where they were.
                    if (delta != 0 && top < scrollY) scrollY += delta * lineHeight
                }
                if (!style.softWrap) widestMeasured = max(widestMeasured, layout.size.width.toFloat())
                val start = document.lineStart(line)
                val length = lineLength(line)
                visible.add(
                    VisibleLine(line, start, length, min(length, MAX_RENDERED_LINE_CHARS), top, layout, folds.startingAt(line), text),
                )
                line++
            }
            contentHeight = rowsHeight(metrics)
            scroll.contentHeight = contentHeight
        }

        contentWidth = if (style.softWrap) {
            0f
        } else {
            max(
                contentWidth,
                metrics.paddingStart + max(maxLineChars * metrics.charWidth, widestMeasured) + metrics.paddingEnd + metrics.charWidth,
            )
        }
        if (scroll.contentWidth != contentWidth) scroll.contentWidth = contentWidth
        if (!restoredScrollX.isNaN()) {
            scrollX = restoredScrollX
            restoredScrollX = Float.NaN
        }
        scrollX = if (style.softWrap) 0f else scrollX.coerceIn(0f, (contentWidth - width).coerceAtLeast(0f))
        if (scrollY != scroll.scrollY) scroll.placeY(scrollY)
        if (scrollX != scroll.scrollX) scroll.placeX(scrollX)
        captureAnchor(scrollY, metrics)

        if (visible.isNotEmpty()) {
            val range = visible.first().line..visible.last().line
            if (state.visibleLines != range) state.visibleLines = range
        }
        noteMeasuredTextRows(visible)
        frame = ViewFrame(visible, scrollX, scrollY, width, height, metrics, lineCount)
    }

    /**
     * Measures [line]'s zones, whose first starts at [boxTop], and returns how far the view must move
     * for what is below them to stay where it was: a zone that starts above the view, or above the
     * line [pinned] in place, and turned out higher or lower than it was counted.
     */
    private fun measureZones(
        line: Int,
        boxTop: Float,
        scrollY: Float,
        height: Int,
        pinned: Int,
        measure: (ViewZone) -> Int,
        metrics: EditorMetrics,
    ): Float {
        val here = zones.on(line, document)
        if (here.isEmpty()) return 0f
        var shift = 0f
        var above = 0
        var below = 0
        var top = boxTop
        var rowsPassed = false
        for (zone in here) {
            if (!zone.above && !rowsPassed) {
                rowsPassed = true
                top += lineMap.rowsOf(line) * metrics.lineHeight
            }
            val before = zone.shownHeight
            // Only what is on screen: a deleted block leaves all its zones on one line.
            if (top + before >= scrollY + shift && top <= scrollY + shift + height) zone.measured = measure(zone)
            val after = zone.shownHeight
            if (top < scrollY + shift || line < pinned || (line == pinned && zone.above)) shift += after - before
            top += after
            if (zone.above) above += after else below += after
        }
        lineMap.setExtra(line, above, below)
        return shift
    }

    /** Content y of [zone], one of [zones] on a shown line. */
    fun zoneTop(zone: ViewZone, metrics: EditorMetrics = style?.metrics ?: EditorMetrics.Zero): Float {
        val line = zone.line
        var top = contentTop(line, metrics) - lineMap.extraAbove(line)
        var rowsPassed = false
        for (other in zones.on(line, document)) {
            if (!other.above && !rowsPassed) {
                rowsPassed = true
                top = contentTop(line, metrics) + lineMap.rowsOf(line) * metrics.lineHeight
            }
            if (other === zone) break
            top += other.shownHeight
        }
        return top
    }

    /** Moves [textRowsVersion] on when the lines on screen whose text row is not the estimate change. */
    private fun noteMeasuredTextRows(visible: List<VisibleLine>) {
        val lookup = injections
        var measured = NO_ROWS
        if (lookup != null) {
            var count = 0
            for (shown in visible) {
                val injected = lookup(shown.line) ?: continue
                val row = shown.layout.textRow
                if (row == estimatedRowsAbove(injected)) continue
                if (count + 2 > measured.size) measured = measured.copyOf(max(8, measured.size * 2))
                measured[count++] = shown.line
                measured[count++] = row
            }
            if (count < measured.size) measured = measured.copyOf(count)
        }
        if (!measured.contentEquals(measuredTextRows)) {
            measuredTextRows = measured
            textRowsVersion++
        }
    }

    private fun captureAnchor(scrollY: Float, metrics: EditorMetrics) {
        if (lineMap.lineCount == 0 || lineMap.totalRows == 0) {
            // Nothing laid out yet: the first line will start below the top padding.
            anchorLine = 0
            anchorOffset = scrollY - metrics.paddingTop
            return
        }
        anchorLine = lineMap.lineAtY(scrollY - metrics.paddingTop, metrics.lineHeight)
        anchorOffset = scrollY - contentTop(anchorLine, metrics)
    }

    /** The scroll position that puts the anchor back where it was. */
    private fun anchorY(metrics: EditorMetrics): Float {
        val line = lineMap.visibleLineAtOrBefore(anchorLine.coerceIn(0, lineMap.lineCount - 1))
        return contentTop(line, metrics) + (if (line == anchorLine) anchorOffset else 0f)
    }

    /** The height of every row, with the padding around them. */
    private fun rowsHeight(metrics: EditorMetrics): Float {
        val beyond = if (style?.scrollBeyondLastLine == true) (scroll.viewportHeight - metrics.lineHeight).coerceAtLeast(0f) else 0f
        return metrics.paddingTop + lineMap.totalRows * metrics.lineHeight + lineMap.totalExtra + metrics.paddingBottom + beyond
    }

    /** The last reveal that is to animate rather than jump: set in the layout pass, animated by the body. */
    var smoothScroll by mutableStateOf<SmoothScroll?>(null)
        private set

    /** Content y of [line]'s first row. */
    fun contentTop(line: Int, metrics: EditorMetrics = style?.metrics ?: EditorMetrics.Zero): Float =
        metrics.paddingTop + lineMap.firstRowOf(line) * metrics.lineHeight + lineMap.extraBefore(line)

    /** Content y of [row], a row on screen: where the minimap and the overview ruler scroll to. */
    fun rowTop(row: Int, metrics: EditorMetrics = style?.metrics ?: EditorMetrics.Zero): Float {
        if (lineMap.totalRows == 0) return metrics.paddingTop
        val line = lineMap.lineAtRow(row)
        return contentTop(line, metrics) + (row - lineMap.firstRowOf(line)) * metrics.lineHeight
    }

    /** Content y of the first row of [line]'s text: below the rows injected above it. */
    fun textTop(line: Int, metrics: EditorMetrics = style?.metrics ?: EditorMetrics.Zero): Float {
        val rows = if (injections == null) 0 else layoutFor(line).textRow
        return contentTop(line, metrics) + rows * metrics.lineHeight
    }

    /**
     * The row [line]'s text starts on, below the rows injected above it: as measured for a line on
     * screen, and estimated for any other, as [estimateRows] counts them, without laying it out.
     */
    fun textRowOf(line: Int): Int {
        val first = lineMap.firstRowOf(line)
        val injected = injections?.invoke(line) ?: return first
        return first + (frame.find(line)?.layout?.textRow ?: estimatedRowsAbove(injected))
    }

    /**
     * Counts changes to what [textRowOf] answers without the rows changing: a line whose text
     * starts on another row than estimated, coming on screen or leaving it.
     */
    var textRowsVersion = 0
        private set

    /** The lines on screen whose measured text row is not the estimate, and those rows, in pairs. */
    private var measuredTextRows = NO_ROWS

    /** Rows above the line's text that [injected] takes, a row wider than the view taking more than one. */
    private fun estimatedRowsAbove(injected: LineInjections): Int {
        val style = style
        if (style == null || !style.softWrap || wrapWidth <= 0) return injected.rowsAbove
        return max(injected.rowsAbove, ceil(injected.charsAbove * style.metrics.charWidth / wrapWidth).toInt())
    }

    private fun lineLength(line: Int): Int = document.lineEnd(line) - document.lineStart(line)

    private fun longestLine(): Int {
        var longest = 0
        for (line in 0 until document.lineCount) longest = max(longest, lineLength(line))
        return longest
    }

    private fun estimateRows(line: Int): Int {
        if (folds.isHidden(line)) return 0
        val style = style
        val injected = injections?.invoke(line)
        val added = injected?.addedRows ?: 0
        if (style == null || !style.softWrap || wrapWidth <= 0) return 1 + added
        val placeholder = folds.startingAt(line)?.let { it.placeholder.length + 1 } ?: 0
        val chars = min(lineLength(line), MAX_RENDERED_LINE_CHARS) + placeholder + (injected?.inlineChars ?: 0)
        // A row above that is wider than the view takes more rows than the break that makes it.
        val wrappedAbove = if (injected == null) 0 else estimatedRowsAbove(injected) - injected.rowsAbove
        return max(1, ceil(chars * style.metrics.charWidth / wrapWidth).toInt()) + added + wrappedAbove
    }

    /** The characters of [line] that are laid out: its text, cut at [MAX_RENDERED_LINE_CHARS]. */
    private fun lineText(line: Int): String {
        val start = document.lineStart(line)
        val shown = min(lineLength(line), MAX_RENDERED_LINE_CHARS)
        return document.subSequence(start, start + shown).toString()
    }

    /** [line] laid out, from the cache when nothing it shows has changed. */
    fun layoutFor(line: Int): LineLayout = layoutFor(line, lineText(line))

    private fun layoutFor(line: Int, text: String): LineLayout {
        val style = checkNotNull(style) { "layoutFor before the view has a style" }
        val tokens = if (state.exceedsAnalysisLimit) null else state.tokenStore.lineTokens(line)
        // Nothing here and no layer at all are the same layout: turning the layer on costs none.
        val semantic = if (tokens == null ||
            !style.semanticHighlighting
        ) {
            null
        } else {
            state.semanticStore?.lineTokens(line)?.takeIf { it.size > 0 }
        }
        val fold = folds.startingAt(line)
        // Bracket colours depend on the depth the line starts at: part of what the layout shows.
        val bracketStyles = style.bracketStyles?.takeIf { tokens != null && it.isNotEmpty() }
        val depth = if (bracketStyles != null) state.brackets.depthAtLineStart(line) % bracketStyles.size else -1
        val injected = injections?.invoke(line)
        return layouts.getOrPut(LineLayoutCache.Key(text, tokens, LineDecoration(fold?.placeholder, depth, injected, semantic))) {
            measureLine(style, line, text, tokens, semantic, fold, bracketStyles, depth, injected)
        }
    }

    /** What a line's layout shows besides its text and tokens; [semantic] is by identity, as they are. */
    private data class LineDecoration(
        val placeholder: String?,
        val bracketDepth: Int,
        val injections: LineInjections?,
        val semantic: TokenStore.LineTokens?,
    )

    /**
     * Where [text]'s wrapped rows start, as [ViewStyle.wrappingIndent] says, or null for the left edge:
     * also with no wrapping, a font that is not monospaced, or an indent that would leave less than
     * half the width.
     */
    private fun wrappedRowsIndent(style: ViewStyle, text: String): TextIndent? {
        if (!style.softWrap || style.wrappingIndent == WrappingIndent.None || style.columnWidthEm <= 0f || text.isBlank()) return null
        var columns = 0
        for (c in text) {
            columns = when (c) {
                ' ' -> columns + 1
                '\t' -> (columns / style.tabSize + 1) * style.tabSize
                else -> break
            }
        }
        columns += when (style.wrappingIndent) {
            WrappingIndent.Indent -> style.tabSize
            WrappingIndent.DeepIndent -> 2 * style.tabSize
            else -> 0
        }
        val charWidth = style.metrics.charWidth
        if (columns == 0 || columns * charWidth > wrapWidth / 2f) return null
        return TextIndent(restLine = (columns * style.columnWidthEm).em)
    }

    private fun measureLine(
        style: ViewStyle,
        line: Int,
        text: String,
        tokens: TokenStore.LineTokens?,
        semantic: TokenStore.LineTokens?,
        fold: FoldRange?,
        bracketStyles: List<SpanStyle>?,
        startDepth: Int,
        injected: LineInjections?,
    ): LineLayout {
        val builder = AnnotatedString.Builder(text.length + 4)
        val indent = if (style.softWrap && style.joinIndentation) indentationLength(text) else 0
        val shownInjections = injected?.fitted(text, indent, MAX_RENDERED_LINE_CHARS)
        val map = if (shownInjections == null || shownInjections.items.isEmpty()) {
            OffsetMap.Identity
        } else {
            OffsetMap.of(shownInjections, text.length)
        }
        var appended = 0
        shownInjections?.items?.forEach { injection ->
            appendText(builder, text, appended, injection.column, indent)
            appended = injection.column
            // Backgrounds are left out: the view paints them itself ([LineLayout.forEachTextBackground]).
            val injectedStyle = injection.style?.withoutBackground()
            if (injectedStyle != null) builder.pushStyle(injectedStyle)
            val at = builder.length
            builder.append(injection.text)
            for (span in injection.spans) {
                val from = (at + span.start).coerceAtMost(builder.length)
                builder.addStyle(span.style.withoutBackground(), from, (at + span.end).coerceIn(from, builder.length))
            }
            if (injectedStyle != null) builder.pop()
        }
        appendText(builder, text, appended, text.length, indent)
        if (tokens != null) {
            for (i in 0 until tokens.size) {
                val spanStyle = style.tokenStyle(tokens.types[i]) ?: continue
                val from = tokens.start(i).coerceIn(0, text.length)
                val to = tokens.end(i).coerceIn(from, text.length)
                if (to > from) builder.addColumnStyle(map, spanStyle, from, to)
            }
        }
        if (semantic != null && tokens != null) builder.addSemanticStyles(map, style, semantic, tokens, text)
        val colors = shownInjections?.colors.orEmpty()
        val bracketColumns = if (colors.isEmpty()) null else ArrayList<Int>()
        if (bracketStyles != null) {
            // A pair shares a colour: an opening bracket takes the colour of the depth it opens,
            // its closing one the colour of the depth it closes. Only the depth modulo the
            // palette matters, so that is all the key and this count keep.
            val colours = bracketStyles.size
            var depth = startDepth
            state.brackets.forEachBracket(line) { column, open ->
                if (column >= text.length) return@forEachBracket
                bracketColumns?.add(column)
                if (open) {
                    builder.addColumnStyle(map, bracketStyles[depth], column, column + 1)
                    depth = (depth + 1) % colours
                } else {
                    depth = (depth - 1).mod(colours)
                    builder.addColumnStyle(map, bracketStyles[depth], column, column + 1)
                }
            }
        }
        if (colors.isNotEmpty()) builder.addInlineColors(map, colors, text.length, indent, spanStarts(tokens, semantic, bracketColumns))
        if (fold != null) {
            builder.pushStyle(style.placeholderStyle)
            builder.append(" ")
            builder.append(fold.placeholder)
            builder.pop()
        }
        // Last, over any token that covers the indentation: the glyphs must not be seen.
        val column = if (indent > 0) hideIndentation(builder, text, indent, style, map.charIndex(0)) else 0
        val result = style.measurer.measure(
            text = builder.toAnnotatedString(),
            style = wrappedRowsIndent(style, text)?.let { style.textStyle.copy(textIndent = it) } ?: style.textStyle,
            softWrap = style.softWrap,
            constraints = if (style.softWrap) Constraints(maxWidth = wrapWidth) else Constraints(),
            placeholders = tabStops(text, style, indent, column, map),
            skipCache = true,
        )
        return LineLayout(result, map)
    }

    /** Characters [from, to) of [text], the first [indent] of which are laid out as hidden glyphs. */
    private fun appendText(builder: AnnotatedString.Builder, text: String, from: Int, to: Int, indent: Int) {
        val glyphs = min(indent, to)
        for (i in from until glyphs) builder.append(INDENT_GLYPH)
        val start = max(from, glyphs)
        if (to > start) builder.append(text, start, to)
    }

    /**
     * What [style] gives each run of [semantic], over the spans [syntax] already added on a line
     * reading [text]. Where spans overlap, Skia's text takes the one that starts last, and only
     * between spans that start together the one added last. So a run is cut at each syntax run
     * that starts inside it: every piece starts with the syntax span under it, and comes after it.
     */
    private fun AnnotatedString.Builder.addSemanticStyles(
        map: OffsetMap,
        style: ViewStyle,
        semantic: TokenStore.LineTokens,
        syntax: TokenStore.LineTokens,
        text: String,
    ) {
        var next = 0
        for (i in 0 until semantic.size) {
            val spanStyle = style.tokenStyle(semantic.types[i]) ?: continue
            var from = semantic.start(i).coerceIn(0, text.length)
            val to = semantic.end(i).coerceIn(from, text.length)
            while (next < syntax.size && syntax.start(next) < to) {
                val cut = syntax.start(next++)
                if (cut > from) {
                    addColumnStyle(map, spanStyle, from, cut)
                    from = cut
                }
            }
            if (to > from) addColumnStyle(map, spanStyle, from, to)
        }
    }

    /** Where every span the line already has starts, in order. */
    private fun spanStarts(tokens: TokenStore.LineTokens?, semantic: TokenStore.LineTokens?, brackets: List<Int>?): List<Int> {
        val starts = ArrayList<Int>(brackets.orEmpty())
        if (tokens != null) for (i in 0 until tokens.size) starts += tokens.start(i)
        if (semantic != null) for (i in 0 until semantic.size) starts += semantic.start(i)
        starts.sort()
        return starts
    }

    /**
     * Each of [colors] over the text of a line [length] long, over every span there is: cut at each
     * of [spanStarts], for the reason [addSemanticStyles] gives. Not over the first [indent]
     * columns, whose glyphs must stay hidden.
     */
    private fun AnnotatedString.Builder.addInlineColors(
        map: OffsetMap,
        colors: List<ColumnColor>,
        length: Int,
        indent: Int,
        spanStarts: List<Int>,
    ) {
        for (color in colors) {
            val spanStyle = SpanStyle(color = color.color)
            var from = color.from.coerceIn(indent, length)
            val to = color.to.coerceIn(from, length)
            for (cut in spanStarts) {
                if (cut >= to) break
                if (cut <= from) continue
                addColumnStyle(map, spanStyle, from, cut)
                from = cut
            }
            if (to > from) addColumnStyle(map, spanStyle, from, to)
        }
    }

    /** [spanStyle] over columns [from, to), leaving injected text between them its own style. */
    private fun AnnotatedString.Builder.addColumnStyle(map: OffsetMap, spanStyle: SpanStyle, from: Int, to: Int) {
        if (map.isIdentity) addStyle(spanStyle, from, to) else map.forEachRun(from, to) { start, end -> addStyle(spanStyle, start, end) }
    }

    /** How many spaces and tabs [text] starts with. */
    private fun indentationLength(text: String): Int {
        var n = 0
        while (n < text.length && (text[n] == ' ' || text[n] == '\t')) n++
        return n
    }

    /**
     * Makes the first [indent] glyphs of [builder] invisible and as wide as the spaces and tabs
     * of [text] they stand for: a run of spaces is one transparent span, a tab one with letter
     * spacing for the columns to its stop. The glyphs start [base] characters into [builder], after
     * any rows above the line. Returns the column after the indentation.
     */
    private fun hideIndentation(builder: AnnotatedString.Builder, text: String, indent: Int, style: ViewStyle, base: Int): Int {
        var column = 0
        var i = 0
        while (i < indent) {
            if (text[i] == '\t') {
                val columns = style.tabSize - column % style.tabSize
                val spacing = ((columns - 1) * style.columnWidthEm).em
                builder.addStyle(SpanStyle(color = Color.Transparent, letterSpacing = spacing), base + i, base + i + 1)
                column += columns
                i++
            } else {
                var end = i + 1
                while (end < indent && text[end] == ' ') end++
                builder.addStyle(HIDDEN, base + i, base + end)
                column += end - i
                i = end
            }
        }
        return column
    }

    /**
     * Every tab of [text] after its first [from] characters as a blank as wide as the columns to
     * the next tab stop, as code editors draw tabs; the font alone would draw one about a
     * character wide. A placeholder covers its own character, so offsets, carets and hit-testing
     * stay as they are. [startColumn] is the column the character at [from] is in, before anything
     * injected there; what [map] injects takes up columns too, and the placeholders are at its
     * positions, not the document's.
     */
    private fun tabStops(
        text: String,
        style: ViewStyle,
        from: Int,
        startColumn: Int,
        map: OffsetMap,
    ): List<AnnotatedString.Range<Placeholder>> {
        if (style.columnWidthEm <= 0f || text.indexOf('\t', from) < 0) return emptyList()
        val stops = ArrayList<AnnotatedString.Range<Placeholder>>()
        var column = startColumn
        for (i in from until text.length) {
            column = map.visualColumnAfter(i, column)
            if (text[i] == '\t') {
                val columns = style.tabSize - column % style.tabSize
                val placeholder = Placeholder((columns * style.columnWidthEm).em, 1.em, PlaceholderVerticalAlign.TextCenter)
                val index = map.charIndex(i)
                stops += AnnotatedString.Range(placeholder, index, index + 1)
                column += columns
            } else {
                column++
            }
        }
        return stops
    }

    // ── Geometry ─────────────────────────────────────────────────────────────

    /** Where [position] (viewport coordinates) falls in the document. */
    fun offsetAt(position: Offset): ViewHit {
        val metrics = style?.metrics ?: return ViewHit(0, 0, false)
        if (document.lineCount == 0 || lineMap.totalRows == 0) return ViewHit(0, 0, false)
        val contentY = position.y + scroll.scrollY - metrics.paddingTop
        val line = lineMap.lineAtY(contentY, metrics.lineHeight)
        val layout = layoutFor(line)
        // On a zone, the nearest row of its line.
        val rowInLine = floor((contentY + metrics.paddingTop - contentTop(line, metrics)) / metrics.lineHeight).toInt()
            .coerceIn(0, layout.lineCount - 1)
        val x = position.x + scroll.scrollX - metrics.paddingStart
        val y = (layout.getLineTop(rowInLine) + layout.getLineBottom(rowInLine)) / 2f
        val column = layout.columnAt(Offset(x, y))
        val shown = min(lineLength(line), MAX_RENDERED_LINE_CHARS)
        // Past the text of the line, in columns: the map keeps a placeholder past it.
        val onPlaceholder = folds.startingAt(line) != null && column > shown
        val beyond = x > layout.getLineRight(rowInLine) ||
            contentY >= lineMap.totalRows * metrics.lineHeight + lineMap.totalExtra
        return ViewHit(document.lineStart(line) + column.coerceAtMost(shown), line, onPlaceholder, layout.injectionAt(x, rowInLine), beyond)
    }

    /** The caret at [offset], in content coordinates. */
    private fun contentCaretRect(offset: Int, metrics: EditorMetrics): Rect {
        val (line, column) = document.offsetToLineCol(offset)
        val shownLine = lineMap.visibleLineAtOrBefore(line)
        val layout = layoutFor(shownLine)
        val shown = min(lineLength(shownLine), MAX_RENDERED_LINE_CHARS)
        // A caret inside a closed fold is drawn at the end of the fold's first line.
        val col = if (shownLine == line) column.coerceAtMost(shown) else shown
        val rect = layout.cursorRect(col)
        val shift = layout.rowShift(layout.rowFor(col), metrics.lineHeight)
        return rect.translate(metrics.paddingStart, contentTop(shownLine, metrics) + shift)
    }

    /** The caret at [offset], in viewport coordinates. */
    fun caretRect(offset: Int): Rect {
        val metrics = style?.metrics ?: return Rect.Zero
        return contentCaretRect(offset, metrics).translate(-scroll.scrollX, -scroll.scrollY)
    }

    /** The x of the caret at [offset], in content coordinates: what vertical movement keeps. */
    fun caretX(offset: Int): Float {
        val metrics = style?.metrics ?: return 0f
        return contentCaretRect(offset, metrics).left - metrics.paddingStart
    }

    /**
     * The offset [rows] rows above (negative) or below [offset], as close as possible to [x] (text
     * coordinates; the caret's own x when null). Rows are what is on screen: wrapped rows count,
     * folded lines do not, and a row no caret can be on is passed over. It lands on the row it
     * reaches, whatever is injected under [x]. Past the first row it goes to the start of the
     * document, past the last to its end.
     */
    fun verticalMove(offset: Int, rows: Int, x: Float? = null): Int {
        if (style == null || lineMap.totalRows == 0) return offset
        val (line, column) = document.offsetToLineCol(offset)
        val shownLine = lineMap.visibleLineAtOrBefore(line)
        val layout = layoutFor(shownLine)
        val shown = min(lineLength(shownLine), MAX_RENDERED_LINE_CHARS)
        val col = if (shownLine == line) column.coerceAtMost(shown) else shown
        val rowInLine = layout.rowFor(col)
        val targetX = x ?: layout.caretX(col)
        val step = if (rows < 0) -1 else 1
        var targetRow = lineMap.firstRowOf(shownLine) + rowInLine + rows
        while (true) {
            if (targetRow < 0) return 0
            if (targetRow >= lineMap.totalRows) return document.length
            val targetLine = lineMap.lineAtRow(targetRow)
            val targetLayout = layoutFor(targetLine)
            val row = (targetRow - lineMap.firstRowOf(targetLine)).coerceIn(0, targetLayout.lineCount - 1)
            if (!targetLayout.hasCaret(row)) {
                targetRow += step
                continue
            }
            val targetShown = min(lineLength(targetLine), MAX_RENDERED_LINE_CHARS)
            return document.lineStart(targetLine) + targetLayout.columnOnRow(targetX, row).coerceAtMost(targetShown)
        }
    }

    // ── Rows, for column selections ──────────────────────────────────────────

    /** Rows on screen in the whole document: wrapped rows count, folded lines do not. */
    val totalRows: Int get() = lineMap.totalRows

    /**
     * The rows lines [firstLine] to [lastLine] take on screen, from the first to one past the last,
     * without laying any of them out: wrapped rows as estimated until a line is laid out. A folded
     * line takes none, so a mark on one lands on the row after its fold's first line.
     */
    fun rowsOfLines(firstLine: Int, lastLine: Int): Pair<Int, Int> {
        val count = lineMap.lineCount
        if (count == 0) return 0 to 0
        val a = firstLine.coerceIn(0, count - 1)
        val b = lastLine.coerceIn(a, count - 1)
        return lineMap.firstRowOf(a) to lineMap.firstRowOf(b + 1)
    }

    /** Whether a caret or a selection can be on [row] on screen, as none can on injected text. */
    fun isCaretRow(row: Int): Boolean {
        if (injections == null || style == null || lineMap.totalRows == 0) return true
        val (_, layout, rowInLine) = rowLayout(row)
        return layout.hasCaret(rowInLine)
    }

    /** [row], or the nearest row a caret can be on, looking in the direction of [step] first. */
    fun textRowFrom(row: Int, step: Int): Int {
        if (step == 0 || isCaretRow(row)) return row
        var next = row + step
        while (next in 0 until lineMap.totalRows) {
            if (isCaretRow(next)) return next
            next += step
        }
        next = row - step
        while (next in 0 until lineMap.totalRows) {
            if (isCaretRow(next)) return next
            next -= step
        }
        return row
    }

    /** The row on screen the caret at [offset] is on. */
    fun rowOf(offset: Int): Int {
        if (style == null || lineMap.totalRows == 0) return 0
        val (line, column) = document.offsetToLineCol(offset)
        val shownLine = lineMap.visibleLineAtOrBefore(line)
        val layout = layoutFor(shownLine)
        val shown = min(lineLength(shownLine), MAX_RENDERED_LINE_CHARS)
        val col = if (shownLine == line) column.coerceAtMost(shown) else shown
        return lineMap.firstRowOf(shownLine) + layout.rowFor(col)
    }

    /** The row on screen at viewport y [y], clamped to the document's rows. */
    fun rowAt(y: Float): Int {
        val metrics = style?.metrics ?: return 0
        if (lineMap.totalRows == 0) return 0
        val line = lineMap.lineAtY(y + scroll.scrollY - metrics.paddingTop, metrics.lineHeight)
        val rowInLine = floor((y + scroll.scrollY - contentTop(line, metrics)) / metrics.lineHeight).toInt()
        return lineMap.firstRowOf(line) + rowInLine.coerceIn(0, (lineMap.rowsOf(line) - 1).coerceAtLeast(0))
    }

    /**
     * Rows from the caret at [offset] to where it is a view further down, or up for a negative
     * [direction]: a view's height less one row, which zones on the way take their part of.
     */
    fun pageRows(offset: Int, direction: Int): Int {
        val rows = (visibleRows - 1).coerceAtLeast(1)
        if (zones.isEmpty) return rows * direction
        val caret = caretRect(offset)
        val lineHeight = style?.metrics?.lineHeight ?: return rows * direction
        val there = rowAt(caret.center.y + rows * lineHeight * direction) - rowAt(caret.center.y)
        return if (direction < 0) there.coerceAtMost(-1) else there.coerceAtLeast(1)
    }

    /** The height of every row and zone, in pixels, for what maps the whole text onto its own height. */
    val textHeight: Int get() = ((style?.metrics?.lineHeight ?: 0f) * lineMap.totalRows + lineMap.totalExtra).toInt()

    /** [rowsOfLines] in pixels from the top of the first row, zones included. */
    fun extentOfLines(firstLine: Int, lastLine: Int): Pair<Int, Int> {
        val metrics = style?.metrics ?: return 0 to 0
        val (_, end) = rowsOfLines(firstLine, lastLine)
        val count = lineMap.lineCount
        if (count == 0) return 0 to 0
        val from = contentTop(lineMap.visibleLineAtOrBefore(firstLine.coerceIn(0, count - 1)), metrics) - metrics.paddingTop
        val to = if (end >= lineMap.totalRows) textHeight.toFloat() else rowTop(end - 1, metrics) + metrics.lineHeight - metrics.paddingTop
        return from.toInt() to max(from, to).toInt()
    }

    /** Viewport x [x] in text coordinates, as [caretX] and [verticalMove] take it. */
    fun textX(x: Float): Float = x + scroll.scrollX - (style?.metrics?.paddingStart ?: 0f)

    /** The offset on [row] closest to [x] (text coordinates); past the row's end, its end. */
    fun offsetOnRow(row: Int, x: Float): Int {
        if (style == null || lineMap.totalRows == 0) return 0
        val (line, layout, rowInLine) = rowLayout(row)
        val shown = min(lineLength(line), MAX_RENDERED_LINE_CHARS)
        return document.lineStart(line) + layout.columnOnRow(x, rowInLine).coerceAtMost(shown)
    }

    /** Where the text on [row] ends, in text coordinates (a closed fold's placeholder not included). */
    fun rowEndX(row: Int): Float {
        if (style == null || lineMap.totalRows == 0) return 0f
        val (line, layout, rowInLine) = rowLayout(row)
        return layout.rowEndX(rowInLine, min(lineLength(line), MAX_RENDERED_LINE_CHARS))
    }

    private data class RowLayout(val line: Int, val layout: LineLayout, val rowInLine: Int)

    private fun rowLayout(row: Int): RowLayout {
        val target = row.coerceIn(0, lineMap.totalRows - 1)
        val line = lineMap.lineAtRow(target)
        val layout = layoutFor(line)
        return RowLayout(line, layout, (target - lineMap.firstRowOf(line)).coerceIn(0, layout.lineCount - 1))
    }

    companion object {
        /**
         * Characters of one line that are laid out and drawn. A longer line (minified code, a data
         * blob) is cut there, as VS Code does, rather than laid out whole on every change.
         */
        const val MAX_RENDERED_LINE_CHARS = 10_000

        /** The style of an indentation's glyphs: there, but not drawn. */
        private val HIDDEN = SpanStyle(color = Color.Transparent)

        private val NO_ROWS = IntArray(0)
    }
}

/** This style without its background, or itself when it has none, so that most styles are not copied. */
private fun SpanStyle.withoutBackground(): SpanStyle = if (background.isSpecified) copy(background = Color.Unspecified) else this
