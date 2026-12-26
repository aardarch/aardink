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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The zones a host shows, for the spike and its tests alone: where `CodeEditorLayout(widgets)` is to be
 * once the ledger (docs/AARDINK_ROADMAP.md §22) is approved. Null shows none, and costs nothing.
 */
internal val LocalSpikeZones = staticCompositionLocalOf<SpikeZones?> { null }

/** Zones a host has added, held for the view that shows them. */
internal class SpikeZones(private val initial: (EditorView) -> List<ViewZone> = { emptyList() }) {
    var view: EditorView? = null
        private set

    fun attach(view: EditorView) {
        this.view = view
        view.zones.add(view.state.document, initial(view))
    }

    fun detach(view: EditorView) {
        if (this.view === view) this.view = null
    }
}

/**
 * The zones on screen, over the text and beside it in the tree: not under the text's input node, so a
 * zone's keys, input method and semantics are its own. It prepares the view ([EditorView.prepare]),
 * composing and measuring only the zones of the lines that are laid out.
 *
 * The zone with the focus stays composed while it is scrolled away, or typing would go nowhere. When
 * it goes for good, [onFocusLost] gives the focus back to the text.
 */
@Composable
internal fun EditorZoneLayer(view: EditorView, onFocusLost: () -> Unit, modifier: Modifier = Modifier) {
    SubcomposeLayout(modifier.clipToBounds().testTag(ZONE_LAYER_TAG)) { constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val placeables = LinkedHashMap<ViewZone, List<Placeable>>()
        val measure: (ViewZone) -> Int = { zone ->
            // A zone is composed once a pass, however often the pass goes over its line.
            val measured = placeables.getOrPut(zone) {
                val own = if (zone.height != null) Constraints.fixed(width, zone.height) else Constraints(width, width)
                subcompose(zone) { ZoneSlot(view, zone, onFocusLost) }.map { it.measure(own) }
            }
            measured.maxOfOrNull { it.height } ?: 0
        }
        view.prepare(width, height, measure)
        val focused = view.zones.focused
        if (focused != null && focused !in placeables && focused in view.zones) {
            val _ = measure(focused)
        }
        val scrollY = view.scroll.scrollY
        layout(width, height) {
            for ((zone, placed) in placeables) {
                // Off screen, or in a closed fold: kept, and out of sight.
                val shown = !view.lineMap.isHidden(zone.line)
                val y = if (shown) (view.zoneTop(zone) - scrollY).roundToInt() else -height - (placed.maxOfOrNull { it.height } ?: 0)
                placed.forEach { it.place(0, y) }
            }
        }
    }
}

@Composable
private fun ZoneSlot(view: EditorView, zone: ViewZone, onFocusLost: () -> Unit) {
    val scope = rememberCoroutineScope()
    DisposableEffect(zone) {
        onDispose {
            if (view.zones.focused === zone) {
                view.zones.focused = null
                onFocusLost()
            }
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .onFocusChanged {
                if (it.hasFocus) {
                    view.zones.focused = zone
                } else if (view.zones.focused === zone) {
                    // A moment later: when the zone goes, its field loses the focus first, and this scope
                    // goes with the zone, so that onDispose still finds that it had it.
                    scope.launch { if (view.zones.focused === zone) view.zones.focused = null }
                }
            }
            // The wheel over a zone scrolls the editor, as over its gutter.
            .scrollable(view.scroll.vertical, Orientation.Vertical, reverseDirection = true),
    ) { zone.content() }
}

internal const val ZONE_LAYER_TAG = "aardink-spike-zones"
