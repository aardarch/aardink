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

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.GlyphMark
import com.aardarch.aardink.core.LineDiffKind
import com.aardarch.aardink.core.LineMark
import com.aardarch.aardink.ui.ANNOTATION_LANE_WIDTH
import com.aardarch.aardink.ui.DIFF_ACTION_WIDTH
import com.aardarch.aardink.ui.DIFF_LANE_WIDTH
import com.aardarch.aardink.ui.DiffColors
import com.aardarch.aardink.ui.EditorDefaults
import com.aardarch.aardink.ui.EditorPointerTarget
import com.aardarch.aardink.ui.EditorTestTags
import com.aardarch.aardink.ui.FOLD_LANE_WIDTH
import com.aardarch.aardink.ui.GLYPH_LANE_WIDTH
import com.aardarch.aardink.ui.GLYPH_SIZE
import com.aardarch.aardink.ui.GutterAnnotationKind
import com.aardarch.aardink.ui.GutterPart
import com.aardarch.aardink.ui.LineNumberStyle
import com.aardarch.aardink.ui.LocalEditorTypography
import com.aardarch.aardink.ui.drawAnnotationDot
import com.aardarch.aardink.ui.drawFoldTriangle
import com.aardarch.aardink.ui.rememberGutterWidth
import kotlin.math.abs
import kotlin.math.min

/** What the gutter shows per line, and what tapping it does. */
internal class GutterContent(
    val annotations: Map<Int, GutterAnnotationKind>,
    val foldableLines: Set<Int>,
    /**
     * Keeps the fold lane before any ranges arrive, so the text does not narrow (and rewrap)
     * when the first ones do.
     */
    val reserveFoldLane: Boolean,
    val diffAnnotations: Map<Int, LineDiffKind>,
    /** Lines with lines deleted just above them; the line count for after the last line. */
    val deletedAbove: Set<Int> = emptySet(),
    /** The lane's colours. */
    val diffColors: DiffColors = DiffColors.Default,
    /**
     * Keeps the diff lane while there is a baseline, so the text does not shift sideways when the
     * first line changes or when a save clears the last bar.
     */
    val reserveDiffLane: Boolean,
    /** Keeps the diagnostic lane while diagnostics can arrive, so the text does not shift as they come and go. */
    val reserveAnnotationLane: Boolean,
    val showLineNumbers: Boolean,
    val onToggleFold: (Int) -> Unit,
    /** How lines are numbered; [caretLine] is read only for the styles that count from it. */
    val lineNumbers: LineNumberStyle = LineNumberStyle.Absolute,
    /** The primary caret's line, read while drawing. */
    val caretLine: () -> Int = { 0 },
    val onAnnotationTap: (Int) -> Unit,
    /** The host's decorations with a gutter colour: a bar at the text edge on each line they mark. */
    val decorationMarks: List<LineMark> = emptyList(),
    /** A tap on a line's number: selects the line, as in VS Code. */
    val onLineNumberTap: (Int) -> Unit = {},
    /** The lines whose diff lane offers an arrow (revert or accept), with [onDiffAction] to run it; null for none. */
    val diffActionLines: Set<Int> = emptySet(),
    val onDiffAction: ((Int) -> Unit)? = null,
    /** The host's decorations with a glyph, in a lane at the left edge while there are any. */
    val glyphs: List<GlyphMark> = emptyList(),
    /** Keeps that lane while there are none. */
    val reserveGlyphLane: Boolean = false,
    /** A click on a line, told to the host first: true when it took it. */
    val onClick: ((line: Int, part: GutterPart) -> Boolean)? = null,
)

/** Where the gutter's lanes end, from its left edge, in pixels: glyphs, changed lines, folds, problems, then the numbers. */
private class GutterLanes(val glyphs: Float, val diff: Float, val folds: Float, val annotations: Float) {
    /** The lane at [x]; null over the changed lines. */
    fun partAt(x: Float): GutterPart? = when {
        x < glyphs -> GutterPart.Glyph
        x < diff -> null
        x < folds -> GutterPart.FoldMarker
        x < annotations -> GutterPart.Annotation
        else -> GutterPart.LineNumber
    }
}

/** The line beside [y] of the gutter, or -1 beside a zone or below the text. */
private fun ViewFrame.lineBeside(y: Float, sticky: List<StickyLine>): Int {
    sticky.firstOrNull { y >= it.top && y < it.top + metrics.lineHeight }?.let { return it.line }
    val hit = lines.lastOrNull { it.top - scrollY <= y } ?: return -1
    return if (y < hit.top - scrollY + hit.layout.lineCount * metrics.lineHeight) hit.line else -1
}

/**
 * The line-number gutter of the editor's own renderer: the lanes of the text-field one (diff bar,
 * fold triangle, diagnostic dot, line number), drawn for the lines of [EditorView.frame] only. It
 * scrolls with the text because it reads the same frame, and a wheel or drag over it scrolls the
 * editor.
 */
@Composable
internal fun EditorGutterView(
    view: EditorView,
    lineCount: Int,
    background: Color,
    foreground: Color,
    /** A diagnostic dot's colour by severity: the theme's, as the squiggles use. */
    severityColor: (GutterAnnotationKind) -> Color,
    content: GutterContent,
    modifier: Modifier = Modifier,
    sticky: () -> List<StickyLine> = { emptyList() },
    pointerEvents: EditorPointerEvents? = null,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val typography = LocalEditorTypography.current
    val textStyle = remember(foreground, typography) {
        TextStyle(
            fontFamily = typography.fontFamily,
            fontSize = typography.fontSize,
            lineHeight = typography.lineHeight,
            color = foreground,
        )
    }
    val hasDiffLane = content.reserveDiffLane || content.diffAnnotations.isNotEmpty() || content.deletedAbove.isNotEmpty()
    val hasDiffActions = hasDiffLane && content.onDiffAction != null
    val hasFoldLane = content.reserveFoldLane || content.foldableLines.isNotEmpty()
    val hasAnnotationLane = content.reserveAnnotationLane || content.annotations.isNotEmpty()
    val hasGlyphLane = content.reserveGlyphLane || content.glyphs.isNotEmpty()
    val width = rememberGutterWidth(
        lineCount,
        hasDiffLane,
        hasDiffActions,
        hasFoldLane,
        hasAnnotationLane,
        content.showLineNumbers,
        density,
        measurer,
        textStyle,
        hasGlyphLane = hasGlyphLane,
    )
    val glyphLane = with(density) { if (hasGlyphLane) GLYPH_LANE_WIDTH.toPx() else 0f }
    val barWidth = with(density) { if (hasDiffLane) DIFF_LANE_WIDTH.toPx() else 0f }
    // Where the lane of changed lines ends.
    val diffLane = glyphLane + barWidth + with(density) { if (hasDiffActions) DIFF_ACTION_WIDTH.toPx() else 0f }
    val foldLane = with(density) { if (hasFoldLane) FOLD_LANE_WIDTH.toPx() else 0f }
    val annotationLane = with(density) { if (hasAnnotationLane) ANNOTATION_LANE_WIDTH.toPx() else 0f }
    val lanes = GutterLanes(glyphLane, diffLane, diffLane + foldLane, diffLane + foldLane + annotationLane)
    val padding = with(density) { EditorDefaults.gutterPaddingHorizontal.toPx() }
    // Line numbers are laid out once per label and style, not once per frame.
    val numbers = remember(textStyle, measurer) { HashMap<String, TextLayoutResult>() }
    val current = rememberUpdatedState(content)
    val currentSticky = rememberUpdatedState(sticky)

    Box(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .background(background)
            .clipToBounds()
            .testTag(EditorTestTags.GUTTER)
            .then(
                if (pointerEvents == null) {
                    Modifier
                } else {
                    Modifier.hostPointer(pointerEvents) { position ->
                        val line = view.frame.lineBeside(position.y, sticky())
                        if (line < 0) EditorPointerTarget.None else EditorPointerTarget.Gutter(line, lanes.partAt(position.x))
                    }
                },
            )
            .scrollable(view.scroll.vertical, Orientation.Vertical, reverseDirection = true)
            .pointerInput(view, glyphLane, diffLane, foldLane, annotationLane) {
                detectTapGestures { position ->
                    val frame = view.frame
                    val tapped = current.value
                    val pinned = currentSticky.value()
                    val beside = frame.lineBeside(position.y, pinned)
                    val part = lanes.partAt(position.x)
                    if (beside >= 0 && part != null && tapped.onClick?.invoke(beside, part) == true) return@detectTapGestures
                    if (pinned.any { it.line == beside && position.y < it.top + frame.metrics.lineHeight }) {
                        // Only its number shows there, over the lanes of the line below it.
                        if (tapped.showLineNumbers) tapped.onLineNumberTap(beside)
                        return@detectTapGestures
                    }
                    val hit = frame.lines.lastOrNull { it.top - frame.scrollY <= position.y } ?: return@detectTapGestures
                    // Beside a zone: below the last line is the last line, as it has always been.
                    if (beside < 0 && hit.line < lineCount - 1) return@detectTapGestures
                    when {
                        // Only on the row the arrow is drawn on: the line's first row of text, not the
                        // deleted or filler rows above it, which a tap must not revert.
                        tapped.onDiffAction != null && position.x in glyphLane..diffLane && hit.line in tapped.diffActionLines &&
                            (position.y - (hit.top - frame.scrollY + hit.layout.textRow * frame.metrics.lineHeight)).let {
                                it >= 0f && it < frame.metrics.lineHeight
                            } ->
                            tapped.onDiffAction(hit.line)

                        position.x in diffLane..diffLane + foldLane && hit.line in tapped.foldableLines -> tapped.onToggleFold(hit.line)

                        position.x in diffLane + foldLane..diffLane + foldLane + annotationLane && hit.line in tapped.annotations ->
                            tapped.onAnnotationTap(hit.line)

                        position.x > diffLane + foldLane + annotationLane && tapped.showLineNumbers -> tapped.onLineNumberTap(hit.line)
                    }
                }
            }
            .drawBehind {
                val frame = view.frame
                val lineHeight = frame.metrics.lineHeight
                val folds = view.foldLayout
                val shown = current.value
                // The marks that reach the lines on screen, found once per frame.
                val firstShown = frame.lines.firstOrNull()?.line ?: 0
                val lastShown = frame.lines.lastOrNull()?.line ?: -1
                val marks = shown.decorationMarks.filter { it.lastLine >= firstShown && it.firstLine <= lastShown }
                val glyphs = shown.glyphs.filter { it.lastLine >= firstShown && it.firstLine <= lastShown }
                val glyphSize = min(GLYPH_SIZE.toPx(), lineHeight)
                val markWidth = GUTTER_MARK_WIDTH.toPx()
                for (line in frame.lines) {
                    // The line's own rows: its number and marks stay off rows injected above it.
                    val top = line.top - frame.scrollY + line.layout.textRow * lineHeight
                    val rowsHeight = line.layout.textRows * lineHeight
                    val diff = shown.diffAnnotations[line.line]
                    if (diff != null && diff != LineDiffKind.Deleted && barWidth > 0f) {
                        drawRect(
                            color = if (diff == LineDiffKind.Added) shown.diffColors.gutterAdded else shown.diffColors.gutterModified,
                            topLeft = Offset(glyphLane, top + 1f),
                            size = Size(barWidth, rowsHeight - 2f),
                        )
                    }
                    if (barWidth > 0f && shown.deletedAbove.isNotEmpty()) {
                        // A wedge on the edge the deleted lines were at: above the line, or below the last.
                        if (line.line in shown.deletedAbove) drawDeletedWedge(shown.diffColors.gutterDeleted, glyphLane, top, barWidth)
                        if (line.line == lineCount - 1 && lineCount in shown.deletedAbove) {
                            drawDeletedWedge(shown.diffColors.gutterDeleted, glyphLane, top + rowsHeight, barWidth)
                        }
                    }
                    glyphs.lastOrNull { line.line in it.firstLine..it.lastLine }?.let { mark ->
                        translate((glyphLane - glyphSize) / 2f, top + (lineHeight - glyphSize) / 2f) {
                            with(mark.glyph.painter) {
                                draw(
                                    Size(glyphSize, glyphSize),
                                    colorFilter = mark.glyph.tint.takeIf { it.isSpecified }?.let { ColorFilter.tint(it) },
                                )
                            }
                        }
                    }
                    if (diffLane > glyphLane + barWidth && line.line in shown.diffActionLines) {
                        drawFoldTriangle(
                            (glyphLane + barWidth + diffLane) / 2f,
                            top + lineHeight / 2f,
                            expanded = false,
                            color = foreground,
                        )
                    }
                    marks.lastOrNull { line.line in it.firstLine..it.lastLine }?.let { mark ->
                        drawRect(mark.color, Offset(size.width - markWidth, top), Size(markWidth, rowsHeight))
                    }
                    val label = if (shown.showLineNumbers) lineLabel(line.line, shown) else ""
                    if (label.isNotEmpty()) {
                        if (numbers.size > MAX_CACHED_NUMBERS) numbers.clear()
                        val number = numbers.getOrPut(label) { measurer.measure(label, textStyle) }
                        drawText(
                            number,
                            topLeft = Offset(
                                size.width - padding - number.size.width,
                                top + (lineHeight - number.size.height) / 2f,
                            ),
                        )
                    }
                    if (foldLane > 0f && line.line in shown.foldableLines) {
                        drawFoldTriangle(
                            centerX = diffLane + foldLane / 2f,
                            centerY = top + lineHeight / 2f,
                            expanded = folds.startingAt(line.line) == null,
                            color = foreground,
                        )
                    }
                    val annotation = shown.annotations[line.line]
                    if (annotation != null && annotationLane > 0f) {
                        drawAnnotationDot(
                            severityColor(annotation),
                            centerX = diffLane + foldLane + annotationLane / 2f,
                            centerY =
                            top + lineHeight / 2f,
                        )
                    }
                }
                // Sticky scroll's lines, with their numbers, over the rows at the top.
                for (stuck in sticky().asReversed()) {
                    drawRect(background, Offset(0f, stuck.top), Size(size.width, lineHeight))
                    val stuckLabel = if (shown.showLineNumbers) lineLabel(stuck.line, shown) else ""
                    if (stuckLabel.isNotEmpty()) {
                        val number = numbers.getOrPut(stuckLabel) { measurer.measure(stuckLabel, textStyle) }
                        drawText(
                            number,
                            topLeft = Offset(
                                size.width - padding - number.size.width,
                                stuck.top + (lineHeight - number.size.height) / 2f,
                            ),
                        )
                    }
                }
            },
    )
}

/** How wide a decoration's bar at the gutter's text edge is. */
private val GUTTER_MARK_WIDTH = 3.dp

/** Line-number layouts kept at once: a few screens of them. */
private const val MAX_CACHED_NUMBERS = 512

/** What [line] (0-based) is numbered in the gutter, as [content]'s style has it; empty for none. */
internal fun lineLabel(line: Int, content: GutterContent): String = when (content.lineNumbers) {
    LineNumberStyle.Absolute -> (line + 1).toString()

    LineNumberStyle.Relative -> {
        val caret = content.caretLine()
        if (line == caret) (line + 1).toString() else abs(line - caret).toString()
    }

    LineNumberStyle.Interval ->
        if (line == content.caretLine() || (line + 1) % LINE_NUMBER_INTERVAL == 0) (line + 1).toString() else ""
}

/** [LineNumberStyle.Interval]'s step, VS Code's. */
private const val LINE_NUMBER_INTERVAL = 10

/** The lane's mark for deleted lines: a wedge pointing into the text, centred on the edge at [y]. */
private fun DrawScope.drawDeletedWedge(color: Color, x: Float, y: Float, lane: Float) {
    val half = lane * 1.25f
    val path = Path().apply {
        moveTo(x, y - half)
        lineTo(x + lane * 2f, y)
        lineTo(x, y + half)
        close()
    }
    drawPath(path, color)
}
