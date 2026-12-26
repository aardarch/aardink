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
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.core.text.DocumentChange

/**
 * A host's composable in a row of its own above or below a line: the 0.17 spike's view zone
 * (docs/spikes/0.17-host-surfaces.md). It is as high as [height] says, or as its content measures.
 */
internal class ViewZone(
    var offset: Int,
    val above: Boolean,
    /** The host's height in pixels, or null to measure [content]. */
    val height: Int?,
    val content: @Composable () -> Unit,
) {
    /** The line [offset] is on, kept with it. */
    var line: Int = 0

    /** What the content measured when it was last on screen; negative until then. */
    var measured: Int = -1

    /** What the zone is counted as before it has been on screen: [ViewZones.estimate] when it was added. */
    var estimate: Int = 0

    /** The pixels the row map counts for this zone. */
    val shownHeight: Int get() = height ?: if (measured >= 0) measured else estimate
}

/** The zones of one view, in order of the lines they are on. They follow their text through edits. */
internal class ViewZones(private val onChanged: () -> Unit) {

    private val sorted = ArrayList<ViewZone>()

    /** Counts zones coming and going, for the layout pass to read. */
    var version by mutableIntStateOf(0)
        private set

    /** The zone that has the keyboard focus, which stays composed off screen. */
    var focused: ViewZone? by mutableStateOf(null)

    val isEmpty: Boolean get() = sorted.isEmpty()

    val size: Int get() = sorted.size

    /** The height a zone is counted as until its content has been measured. */
    var estimate: Int = DEFAULT_ESTIMATE

    fun add(document: CodeDocument, zones: List<ViewZone>) {
        for (zone in zones) {
            zone.offset = zone.offset.coerceIn(0, document.length)
            zone.line = document.offsetToLineCol(zone.offset).first
            zone.estimate = estimate
        }
        sorted.addAll(zones)
        // Stable: zones on one side of a line stay in the order they were added.
        sorted.sortWith(ORDER)
        changed()
    }

    operator fun contains(zone: ViewZone): Boolean = zone in sorted

    fun remove(zone: ViewZone) {
        if (sorted.remove(zone)) changed()
    }

    private fun changed() {
        version++
        onChanged()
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

    /**
     * Moves the zones with their text. One whose text is deleted stays where that text was. Text
     * inserted right at a zone's place leaves it, so Enter at the end of a line keeps the zone there,
     * except at the start of a line, where the line itself moves.
     */
    fun onDocumentChange(change: DocumentChange) {
        if (sorted.isEmpty()) return
        if (change.isReset) {
            // As a decoration's place, a zone's means nothing in a whole new text.
            sorted.clear()
            version++
            return
        }
        val end = change.offset + change.deletedLength
        val shift = change.insertedLength - change.deletedLength
        for (i in firstFrom(change.startLine) until sorted.size) {
            val zone = sorted[i]
            when {
                zone.offset < change.offset -> Unit

                zone.offset == change.offset && (change.insertedLength == 0 || change.startColumn > 0) -> Unit

                zone.offset < end -> {
                    zone.offset = change.offset
                    zone.line = change.startLine
                }

                else -> {
                    zone.offset += shift
                    zone.line += change.lineDelta
                }
            }
        }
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
