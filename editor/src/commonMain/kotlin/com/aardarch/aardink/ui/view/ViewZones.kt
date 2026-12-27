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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.text.DocumentChange
import com.aardarch.aardink.ui.ContentWidgetPlacement
import com.aardarch.aardink.ui.EditorWidget

/** A host's composable shown by an editor ([com.aardarch.aardink.ui.EditorWidgets]). */
internal sealed class ViewAnchor(val content: @Composable () -> Unit) {
    /** What the host has of it. */
    var widget: EditorWidget? = null
}

/** One that stands at a place in the text and moves with it. */
internal sealed class TextAnchor(var offset: Int, content: @Composable () -> Unit) : ViewAnchor(content) {
    /** The line [offset] is on, kept with it. */
    var line: Int = 0

    fun placeIn(document: CodeDocument) {
        offset = offset.coerceIn(0, document.length)
        line = document.offsetToLineCol(offset).first
    }

    /**
     * Moves with the text. One whose text is deleted stays where that text was. Text inserted right at
     * its place leaves it, so Enter at the end of a line keeps it there, except at the start of a line,
     * where the line itself moves.
     */
    fun follow(change: DocumentChange) {
        when {
            offset < change.offset -> Unit

            offset == change.offset && (change.insertedLength == 0 || change.startColumn > 0) -> Unit

            offset < change.offset + change.deletedLength -> {
                offset = change.offset
                line = change.startLine
            }

            else -> {
                offset += change.insertedLength - change.deletedLength
                line += change.lineDelta
            }
        }
    }
}

/** Over the text at [offset]. */
internal class ContentAnchor(offset: Int, val placement: ContentWidgetPlacement, content: @Composable () -> Unit) :
    TextAnchor(offset, content)

/** Over the text in a corner of the view, wherever it is scrolled. */
internal class OverlayAnchor(val corner: Alignment, content: @Composable () -> Unit) : ViewAnchor(content)

/** In a row of its own above or below a line. It is as high as [height] says, or as its content measures. */
internal class ViewZone(
    offset: Int,
    val above: Boolean,
    /** The host's height in pixels, or null to measure [content]. */
    height: Int?,
    content: @Composable () -> Unit,
) : TextAnchor(offset, content) {
    var height: Int? = height
        private set

    /** The host's height, or unspecified to measure [content]. */
    var dp: Dp = Dp.Unspecified

    /** Works [height] out from [dp] for the density of the view it is to be shown in. */
    fun resolveHeight(density: Density) {
        height = if (dp.isSpecified) with(density) { dp.roundToPx() }.coerceAtLeast(0) else null
    }

    /** What the content measured when it was last on screen; negative until then. */
    var measured: Int = -1

    /** What the zone is counted as before it has been on screen: [ViewZones.estimate] when it was added. */
    var estimate: Int = 0

    /** The pixels the row map counts for this zone. */
    val shownHeight: Int get() = height ?: if (measured >= 0) measured else estimate
}

/** The zones of one view, in order of the lines they are on, and its widgets. They follow their text through edits. */
internal class ViewZones(private val onChanged: () -> Unit) {

    private val sorted = ArrayList<ViewZone>()

    /** Those over the text, in the order they were added. */
    val floating = ArrayList<ContentAnchor>()

    /** Those in the corners of the view, in the order they were added. */
    var overlays: List<OverlayAnchor> by mutableStateOf(emptyList())
        private set

    /** Told when a whole new text has taken the place of what the zones and widgets were on. */
    var onReset: () -> Unit = {}

    /** Counts zones and widgets coming and going, for the layout pass to read. */
    var version by mutableIntStateOf(0)
        private set

    /** The zone or widget that has the keyboard focus, which stays composed off screen. */
    var focused: ViewAnchor? by mutableStateOf(null)

    val isEmpty: Boolean get() = sorted.isEmpty()

    val size: Int get() = sorted.size

    /** The height a zone is counted as until its content has been measured. */
    var estimate: Int = DEFAULT_ESTIMATE

    fun add(document: CodeDocument, anchors: List<ViewAnchor>) {
        if (anchors.isEmpty()) return
        val zones = ArrayList<ViewZone>()
        for (anchor in anchors) {
            if (anchor is TextAnchor) anchor.placeIn(document)
            when (anchor) {
                is ViewZone -> zones += anchor.also { it.estimate = estimate }
                is ContentAnchor -> floating += anchor
                is OverlayAnchor -> overlays += anchor
            }
        }
        // Zones on one side of a line stay in the order they were added, either way.
        if (zones.size == 1) {
            sorted.add(placeOf(zones[0]), zones[0])
        } else if (zones.isNotEmpty()) {
            sorted.addAll(zones)
            sorted.sortWith(ORDER)
        }
        version++
        if (zones.isNotEmpty()) onChanged()
    }

    /** Behind every zone that [ORDER] does not put after [zone]. */
    private fun placeOf(zone: ViewZone): Int {
        var lo = 0
        var hi = sorted.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (ORDER.compare(sorted[mid], zone) <= 0) lo = mid + 1 else hi = mid
        }
        return lo
    }

    operator fun contains(anchor: ViewAnchor): Boolean = when (anchor) {
        is ViewZone -> anchor in sorted
        is ContentAnchor -> anchor in floating
        is OverlayAnchor -> anchor in overlays
    }

    fun remove(anchor: ViewAnchor) = removeAll(listOf(anchor))

    fun removeAll(anchors: List<ViewAnchor>) {
        val gone = anchors.toSet()
        val zonesGone = sorted.removeAll { it in gone }
        val floatingGone = floating.removeAll { it in gone }
        if (overlays.any { it in gone }) overlays = overlays.filterNot { it in gone }
        if (zonesGone || floatingGone) version++
        if (zonesGone) onChanged()
    }

    /** [line]'s zones: those above it, then those below. */
    fun on(line: Int, document: CodeDocument): List<ViewZone> {
        if (sorted.isEmpty() || line >= document.lineCount) return emptyList()
        val first = firstFrom(line)
        var end = first
        while (end < sorted.size && sorted[end].line == line) end++
        return if (end == first) emptyList() else sorted.subList(first, end)
    }

    /** Calls [action] with each line that has zones and the pixels they take above and below it. */
    fun forEachLine(document: CodeDocument, action: (line: Int, above: Int, below: Int) -> Unit) {
        var i = 0
        while (i < sorted.size) {
            val line = sorted[i].line
            var above = 0
            var below = 0
            while (i < sorted.size && sorted[i].line == line) {
                if (sorted[i].above) above += sorted[i].shownHeight else below += sorted[i].shownHeight
                i++
            }
            if (line < document.lineCount) action(line, above, below)
        }
    }

    /** Moves the zones and widgets with their text ([TextAnchor.follow]); a whole new text drops them. */
    fun onDocumentChange(change: DocumentChange) {
        if (sorted.isEmpty() && floating.isEmpty()) return
        if (change.isReset) {
            // As a decoration's place, a zone's means nothing in a whole new text.
            sorted.clear()
            floating.clear()
            version++
            onReset()
            return
        }
        for (widget in floating) widget.follow(change)
        for (i in firstFrom(change.startLine) until sorted.size) sorted[i].follow(change)
        if (change.lineDelta != 0) sorted.sortWith(ORDER)
    }

    private fun firstFrom(line: Int): Int {
        var lo = 0
        var hi = sorted.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (sorted[mid].line < line) lo = mid + 1 else hi = mid
        }
        return lo
    }

    private companion object {
        const val DEFAULT_ESTIMATE = 20

        val ORDER = compareBy<ViewZone>({ it.line }, { !it.above })
    }
}
