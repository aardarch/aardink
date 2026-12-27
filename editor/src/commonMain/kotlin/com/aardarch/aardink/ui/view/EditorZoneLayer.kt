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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.aardarch.aardink.ui.ChromeDirection
import com.aardarch.aardink.ui.ContentWidgetPlacement
import com.aardarch.aardink.ui.EditorPointerTarget
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The zones on screen and the widgets over the text, over the text and beside it in the tree: not under
 * the text's input node, so their keys, input method and semantics are their own. It prepares the view
 * ([EditorView.prepare]), composing and measuring only the zones of the lines that are laid out.
 *
 * The one with the focus stays composed while it is scrolled away, or typing would go nowhere. When it
 * goes for good, [onFocusLost] gives the focus back to the text. The lines [sticky] scroll pins stay in
 * front, for the eye and the mouse both.
 */
@Composable
internal fun EditorZoneLayer(
    view: EditorView,
    pointerEvents: EditorPointerEvents,
    sticky: () -> List<StickyLine>,
    onFocusLost: () -> Unit,
    modifier: Modifier = Modifier,
    onPlaced: () -> Unit = {},
) {
    val clipped = modifier.onPlaced { pointerEvents.textArea = it }.graphicsLayer {
        clip = true
        shape = BelowShape(sticky().maxOfOrNull { it.top + view.frame.metrics.lineHeight } ?: 0f)
    }
    SubcomposeLayout(clipped) { constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val placeables = LinkedHashMap<ViewZone, List<Placeable>>()
        val measure: (ViewZone) -> Int = { zone ->
            // A zone is composed once a pass, however often the pass goes over its line.
            val measured = placeables.getOrPut(zone) {
                val own = zone.height?.let { Constraints.fixed(width, it) } ?: Constraints(width, width)
                subcompose(zone) { WidgetSlot(view, zone, pointerEvents, onFocusLost, Modifier.fillMaxWidth()) }.map { it.measure(own) }
            }
            measured.maxOfOrNull { it.height } ?: 0
        }
        view.prepare(width, height, measure)
        val zones = view.zones
        val focused = zones.focused
        if (focused is ViewZone && focused !in placeables && focused in zones) {
            val _ = measure(focused)
        }
        // The frame just made: reading it here must not have this pass run again for having made it.
        val frame = Snapshot.withoutReadObservation { view.frame }
        val floating = zones.floating.mapNotNull { widget ->
            val shown = frame.find(widget.line) != null
            if (!shown && widget !== focused) return@mapNotNull null
            val own = subcompose(widget) { WidgetSlot(view, widget, pointerEvents, onFocusLost) }
                .map { it.measure(Constraints(maxWidth = width, maxHeight = height)) }
            Triple(widget, shown, own)
        }
        val scrollY = view.scroll.scrollY
        layout(width, height) {
            for ((zone, placed) in placeables) {
                // Off screen, or in a closed fold: kept, and out of sight.
                val shown = !view.lineMap.isHidden(zone.line)
                val y = if (shown) (view.zoneTop(zone) - scrollY).roundToInt() else -height - (placed.maxOfOrNull { it.height } ?: 0)
                placed.forEach { it.place(0, y) }
            }
            for ((widget, shown, placed) in floating) {
                val own = Size((placed.maxOfOrNull { it.width } ?: 0).toFloat(), (placed.maxOfOrNull { it.height } ?: 0).toFloat())
                if (!shown) {
                    placed.forEach { it.place(0, -height - own.height.toInt()) }
                    continue
                }
                val caret = view.caretRect(widget.offset)
                val x = caret.left.coerceIn(0f, (width - own.width).coerceAtLeast(0f))
                placed.forEach { it.place(x.roundToInt(), widget.topBeside(caret, own.height, height).roundToInt()) }
            }
            onPlaced()
        }
    }
}

/** Where a widget [own] pixels high goes at [caret], in a view [height] high. */
private fun ContentAnchor.topBeside(caret: Rect, own: Float, height: Int): Float {
    val above = caret.top - own
    return when (placement) {
        ContentWidgetPlacement.Above -> if (above < 0f && caret.bottom + own <= height) caret.bottom else above
        ContentWidgetPlacement.Below -> if (caret.bottom + own > height && above >= 0f) above else caret.bottom
        ContentWidgetPlacement.Exact -> caret.top
    }
}

/** The widgets in the corners of the view, which stay where they are as it scrolls. */
@Composable
internal fun EditorOverlayWidgets(view: EditorView, pointerEvents: EditorPointerEvents, onFocusLost: () -> Unit) {
    val overlays = view.zones.overlays
    if (overlays.isEmpty()) return
    Box(Modifier.fillMaxSize()) {
        for ((corner, widgets) in overlays.groupBy { it.corner }) {
            Column(Modifier.align(corner)) {
                for (widget in widgets) key(widget) { WidgetSlot(view, widget, pointerEvents, onFocusLost) }
            }
        }
    }
}

@Composable
private fun WidgetSlot(
    view: EditorView,
    anchor: ViewAnchor,
    pointerEvents: EditorPointerEvents,
    onFocusLost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    DisposableEffect(anchor) {
        onDispose {
            if (view.zones.focused === anchor) {
                view.zones.focused = null
                onFocusLost()
            }
        }
    }
    Box(
        modifier
            .onFocusChanged {
                if (it.hasFocus) {
                    view.zones.focused = anchor
                } else if (view.zones.focused === anchor) {
                    // A moment later: when the zone goes, its field loses the focus first, and this scope
                    // goes with the zone, so that onDispose still finds that it had it.
                    scope.launch { if (view.zones.focused === anchor) view.zones.focused = null }
                }
            }
            .hostPointer(pointerEvents) { anchor.widget?.let { EditorPointerTarget.Widget(it) } ?: EditorPointerTarget.None }
            // The wheel over a zone scrolls the editor, as over its gutter.
            .scrollable(view.scroll.vertical, Orientation.Vertical, reverseDirection = true),
    ) { ChromeDirection { anchor.content() } }
}

/** All of a node but its top [top] pixels. */
private class BelowShape(private val top: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(Rect(0f, top.coerceAtMost(size.height), size.width, size.height))

    override fun equals(other: Any?): Boolean = other is BelowShape && other.top == top

    override fun hashCode(): Int = top.hashCode()
}
