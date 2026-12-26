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

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Constraints
import com.aardarch.aardink.ui.CursorStyle

/**
 * The text area of the editor's own renderer: scrolls with wheel, touch and fling, selects with
 * the pointer, and draws [EditorView.frame] with [decorations] around the text. Carets are drawn
 * on a layer of their own, so their blinking redraws nothing else.
 *
 * [inputModifier] is where focus, keys and text input attach; [overlay] holds what floats over the
 * text (selection handles, the context menu).
 */
@Composable
internal fun EditorViewport(
    view: EditorView,
    pointer: EditorPointerHandler,
    decorations: () -> EditorDecorations,
    carets: () -> List<TextRange>,
    colors: EditorColors,
    caretStyle: CursorStyle = CursorStyle.Line,
    /** How strongly the carets show, read while drawing them: the blink's place. */
    caretAlpha: () -> Float = { 1f },
    softWrap: Boolean,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val overscroll = rememberOverscrollEffect()
    Box(
        modifier = modifier
            .clipToBounds()
            .then(inputModifier)
            .scrollable(view.scroll.vertical, Orientation.Vertical, overscrollEffect = overscroll, reverseDirection = true)
            .scrollable(view.scroll.horizontal, Orientation.Horizontal, enabled = !softWrap, reverseDirection = true)
            .pointerInput(pointer) { editorPointerInput(pointer) }
            .overscroll(overscroll)
            .drawBehind { drawEditorContent(view.frame, decorations(), colors) },
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer()
                .drawBehind {
                    val alpha = caretAlpha()
                    if (alpha > 0f) drawCarets(view.frame, carets(), colors.caret.copy(alpha = colors.caret.alpha * alpha), caretStyle)
                },
        )
        overlay()
    }
}

/**
 * Lays out the gutter, the text area, the minimap and the scrollbars side by side, and runs
 * [EditorView.prepare] for the text area's size in between. Doing it in this layout pass, before
 * anything draws, is what keeps the gutter's line numbers and the text in step: both draw from the
 * frame it produces.
 */
@Composable
internal fun EditorBody(
    view: EditorView,
    gutter: @Composable () -> Unit,
    viewport: @Composable () -> Unit,
    scrollbars: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    minimap: @Composable () -> Unit = {},
    overviewRuler: @Composable () -> Unit = {},
    /** The view's zones ([EditorZoneLayer]), over the text and beside it in the tree; null without any. */
    zones: (@Composable () -> Unit)? = null,
) {
    val contents = listOf(gutter, viewport, scrollbars, minimap, overviewRuler, zones ?: {})
    Layout(contents = contents, modifier = modifier) { measurables, constraints ->
        val (gutterMeasurables, viewportMeasurables, scrollbarMeasurables, minimapMeasurables) = measurables
        val rulerMeasurables = measurables[4]
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
        val boundedHeight = constraints.hasBoundedHeight
        // The gutter and the minimap size themselves; their intrinsic widths say how wide.
        val gutterWidth = (gutterMeasurables.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0).coerceAtMost(width)
        val minimapWidth = (minimapMeasurables.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0)
            .coerceAtMost((width - gutterWidth).coerceAtLeast(0))
        val rulerWidth = (rulerMeasurables.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0)
            .coerceAtMost((width - gutterWidth - minimapWidth).coerceAtLeast(0))
        val viewportWidth = (width - gutterWidth - minimapWidth - rulerWidth).coerceAtLeast(0)
        val height = if (boundedHeight) {
            constraints.maxHeight
        } else {
            // Unbounded (inside a host's own scrolling column): as tall as the text.
            view.prepare(viewportWidth, 0)
            view.scroll.contentHeight.toInt().coerceAtLeast(constraints.minHeight)
        }
        val fixed = Constraints.fixed(viewportWidth, height)
        // With zones their layer prepares the view, as it measures those the lines on screen have; and
        // then only it runs again for a scroll. First: everything else shows the frame it leaves.
        val zoneLayers = measurables[5].map { it.measure(fixed) }
        if (zoneLayers.isEmpty()) view.prepare(viewportWidth, height)
        val viewports = viewportMeasurables.map { it.measure(fixed) }
        // The vertical scrollbar at the far right, as in VS Code: over the minimap's edge when there is one.
        // Over the overview ruler too, as VS Code's scrollbar is drawn over its ruler.
        val bars = scrollbarMeasurables.map { it.measure(Constraints.fixed(viewportWidth + minimapWidth + rulerWidth, height)) }
        val rulers = rulerMeasurables.map { it.measure(Constraints.fixed(rulerWidth, height)) }
        val gutters = gutterMeasurables.map { it.measure(Constraints.fixed(gutterWidth, height)) }
        val minimaps = minimapMeasurables.map { it.measure(Constraints.fixed(minimapWidth, height)) }
        layout(width, height) {
            gutters.forEach { it.place(0, 0) }
            viewports.forEach { it.place(gutterWidth, 0) }
            zoneLayers.forEach { it.place(gutterWidth, 0) }
            minimaps.forEach { it.place(gutterWidth + viewportWidth, 0) }
            rulers.forEach { it.place(gutterWidth + viewportWidth + minimapWidth, 0) }
            bars.forEach { it.place(gutterWidth, 0) }
        }
    }
}
