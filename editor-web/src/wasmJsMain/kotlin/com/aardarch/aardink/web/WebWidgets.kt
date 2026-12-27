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
@file:OptIn(ExperimentalWasmJsInterop::class)

package com.aardarch.aardink.web

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CodeEditorState
import com.aardarch.aardink.core.Decoration
import com.aardarch.aardink.core.DecorationStyle
import com.aardarch.aardink.core.GutterGlyph
import com.aardarch.aardink.ui.ContentWidgetPlacement
import com.aardarch.aardink.ui.EditorPointerTarget
import com.aardarch.aardink.ui.EditorWidget
import com.aardarch.aardink.ui.EditorWidgets
import com.aardarch.aardink.ui.GutterPart
import com.aardarch.aardink.ui.LocalEditorTypography
import kotlinx.browser.document
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.w3c.dom.HTMLElement
import org.w3c.dom.Node
import org.w3c.dom.events.EventTarget

/**
 * The page's own nodes in one editor: Monaco's view zones, content, overlay and glyph margin widgets, and
 * the elements of `glyphMarginClassName`. Each is an element over the canvas. The editor keeps the room for
 * a zone or widget with an empty composable in [widgets], and the element is put over that as it is placed,
 * in the same frame.
 */
internal class WebWidgets(private val handle: AardinkEditorHandle) {

    /** What the layout shows: the room each node takes. */
    val widgets = EditorWidgets().also { it.onPlaced = ::placeGlyphs }

    private abstract class Slot(val node: HTMLElement) {
        /** Its room in [widgets], while a layout shows the model. */
        var room: EditorWidget? = null
    }

    private class Zone(node: HTMLElement, var afterLine: Int, height: Double?, lines: Double) : Slot(node) {
        var height by mutableStateOf(height)
        var lines by mutableStateOf(lines)
    }

    /** A widget as large as its [node], which the browser measures. */
    private open class Widget(node: HTMLElement) : Slot(node) {
        var size by mutableStateOf(DpSize.Zero)
        var stopMeasuring: JsAny? = null
    }

    private class Content(node: HTMLElement, var line: Int, var column: Int, var placement: String) : Widget(node)

    private class Overlay(node: HTMLElement, val corner: String) : Widget(node)

    /** Every node, by its kind and id. */
    private val slots = LinkedHashMap<String, Slot>()
    private val glyphWidgets = LinkedHashMap<String, WebGlyph>()

    /** The elements for `glyphMarginClassName`, used again as lines come and go. */
    private val classGlyphs = ArrayList<HTMLElement>()

    /** The state a layout shows now, its zones and widgets among them; null before there is one. */
    private var shownState: CodeEditorState? = null
    private var density = 1f
    private var nextZone = 1
    private val glyphOwner = "aardink.glyphs.${nextOwner++}"

    private var root: HTMLElement? = null

    /** The nodes over the text, those beside it, and those over both. The first two are cut where the text is. */
    private val textLayer by lazy { layer() }
    private val gutterLayer by lazy { layer() }
    private val overlayLayer by lazy { layer() }

    private fun layer(): HTMLElement {
        val root = root ?: element().also {
            it.setAttribute("data-aardink-widgets", "")
            it.fill()
            root = it
            handle.viewportElement?.appendChild(it)
        }
        return element().also {
            it.fill()
            root.appendChild(it)
        }
    }

    private fun element() = document.createElement("div") as HTMLElement

    /** Over the canvas, letting the mouse through between the nodes. Not `hidden`, which typing in a node could scroll. */
    private fun HTMLElement.fill() {
        style.position = "absolute"
        style.setProperty("inset", "0")
        style.setProperty("overflow", "clip")
        style.setProperty("pointer-events", "none")
        style.setProperty("z-index", "1")
    }

    /** Whether [target] is one of the page's nodes, or in one. */
    fun holds(target: EventTarget?): Boolean = target != null && root?.contains(target as? Node) == true

    // ── What the page adds ───────────────────────────────────────────────────

    fun addZone(node: HTMLElement, afterLine: Int, height: Double?, lines: Double): String {
        val id = "aardink-zone-${nextZone++}"
        add(ZONE + id, Zone(node, afterLine, height, lines), textLayer)
        return id
    }

    fun layoutZone(id: String, afterLine: Int, height: Double?, lines: Double) {
        val zone = slots[ZONE + id] as? Zone ?: return
        zone.height = height
        zone.lines = lines
        if (zone.afterLine == afterLine) return
        zone.afterLine = afterLine
        makeRoom(zone)
    }

    fun setContentWidget(id: String, node: HTMLElement, line: Int, column: Int, placement: String) {
        val known = slots[CONTENT + id] as? Content
        if (known == null || known.node !== node) {
            add(CONTENT + id, Content(node, line, column, placement), textLayer)
            return
        }
        known.line = line
        known.column = column
        known.placement = placement
        makeRoom(known)
    }

    fun setOverlayWidget(id: String, node: HTMLElement, corner: String) {
        node.setAttribute(OVERLAY_ATTRIBUTE, id)
        add(OVERLAY + id, Overlay(node, corner), overlayLayer)
    }

    fun setGlyphWidget(id: String, node: HTMLElement, line: Int) {
        removeGlyphWidget(id)
        node.prepare()
        gutterLayer.appendChild(node)
        glyphWidgets[id] = WebGlyph(node = node, line = line)
        markGlyphWidgets()
    }

    fun removeGlyphWidget(id: String) {
        val glyph = glyphWidgets.remove(id) ?: return
        glyph.node?.remove()
        markGlyphWidgets()
    }

    /** Takes out the node under [key], one of the kinds below and an id. */
    fun remove(key: String) {
        val slot = slots.remove(key) ?: return
        slot.room?.remove()
        (slot as? Widget)?.stopMeasuring?.let(::callStop)
        slot.node.removeAttribute(OVERLAY_ATTRIBUTE)
        slot.node.remove()
    }

    private fun add(key: String, slot: Slot, layer: HTMLElement) {
        remove(key)
        slots[key] = slot
        slot.node.prepare()
        if (slot is Overlay && slot.corner.isEmpty()) slot.node.show(true)
        layer.appendChild(slot.node)
        if (slot is Widget) {
            val node = slot.node
            val measure = { slot.size = DpSize(node.offsetWidth.dp, node.offsetHeight.dp) }
            measure()
            slot.stopMeasuring = followNodeSize(node, measure)
        }
        makeRoom(slot)
    }

    /** Out of sight until it is placed. It takes the mouse, unlike the layer it is on. */
    private fun HTMLElement.prepare() {
        style.position = "absolute"
        style.setProperty("pointer-events", "auto")
        style.setProperty("box-sizing", "border-box")
        show(false)
    }

    // ── Room for them ────────────────────────────────────────────────────────

    /** Has the editor keep room for [slot] where it now says, once a layout shows the model. */
    private fun makeRoom(slot: Slot) {
        slot.room?.remove()
        slot.room = null
        val document = shownState?.document ?: return
        slot.room = when (slot) {
            is Zone -> {
                val line = (slot.afterLine - 1).coerceIn(0, document.lineCount - 1)
                widgets.addViewZone(document.lineStart(line), above = slot.afterLine < 1) { ZoneRoom(slot) }
            }

            is Content -> {
                val placement = when (slot.placement) {
                    "above" -> ContentWidgetPlacement.Above
                    "below" -> ContentWidgetPlacement.Below
                    "exact" -> ContentWidgetPlacement.Exact
                    else -> return
                }
                val line = (slot.line - 1).coerceIn(0, document.lineCount - 1)
                val offset = document.lineColToOffset(line, (slot.column - 1).coerceAtLeast(0))
                widgets.addContentWidget(offset, placement) { WidgetRoom(slot) }
            }

            is Overlay -> {
                val corner = when (slot.corner) {
                    "topRight" -> Alignment.TopEnd
                    "bottomRight" -> Alignment.BottomEnd
                    "topCenter" -> Alignment.TopCenter
                    else -> return
                }
                widgets.addOverlayWidget(corner) { WidgetRoom(slot) }
            }

            else -> return
        }
    }

    @Composable
    private fun ZoneRoom(zone: Zone) {
        val row = with(LocalDensity.current) { LocalEditorTypography.current.lineHeight.toDp() }
        val height = zone.height?.dp ?: (row * zone.lines.toFloat())
        Box(Modifier.fillMaxWidth().height(height.coerceAtLeast(0.dp)).carrying(zone))
    }

    @Composable
    private fun WidgetRoom(widget: Widget) {
        Box(Modifier.size(widget.size).carrying(widget))
    }

    /** Keeps [slot]'s node over this, and out of sight while there is no such place. */
    @Composable
    private fun Modifier.carrying(slot: Slot): Modifier {
        val room = remember { slot.room }
        DisposableEffect(slot) {
            // The same node may have been given another place by now.
            onDispose { if (slot.room === room || slot.room == null) slot.node.show(false) }
        }
        return onGloballyPositioned { place(slot, it) }
    }

    private fun place(slot: Slot, here: LayoutCoordinates) {
        val at = here.positionInRoot()
        slot.node.moveTo(at.x, at.y)
        if (slot is Zone) {
            slot.node.style.width = px(here.size.width.toFloat())
            slot.node.style.height = px(here.size.height.toFloat())
        }
        slot.node.show(true)
    }

    // ── The gutter ───────────────────────────────────────────────────────────

    /** The glyph widgets as decorations of the document, which keeps them on their lines and the lane open. */
    private fun markGlyphWidgets() {
        val state = shownState ?: return
        if (glyphWidgets.isEmpty() && state.decorations(glyphOwner).isEmpty()) return placeGlyphs()
        val document = state.document
        val kept = state.decorations(glyphOwner).associateBy { it.style.gutterGlyph?.painter }
        state.setDecorations(
            glyphOwner,
            glyphWidgets.values.map { glyph ->
                kept[glyph] ?: run {
                    val start = document.lineStart((glyph.line - 1).coerceIn(0, document.lineCount - 1))
                    Decoration(start until start, DecorationStyle(gutterGlyph = GutterGlyph(glyph)))
                }
            },
        )
        placeGlyphs()
    }

    /** Puts each glyph's node beside its line, and cuts the layers where the text is. */
    fun placeGlyphs() {
        val state = shownState ?: return
        val model = handle.model.value
        if (root == null && model.glyphOwners.isEmpty()) return
        val area = widgets.textArea
        val viewport = handle.viewportElement ?: return
        val below = "calc(100% - ${px(area.bottom)})"
        textLayer.style.setProperty("clip-path", "inset(${px(area.top)} calc(100% - ${px(area.right)}) $below ${px(area.left)})")
        gutterLayer.style.setProperty("clip-path", "inset(${px(area.top)} calc(100% - ${px(area.left)}) $below 0)")
        if (root?.parentNode == null) root?.let { viewport.appendChild(it) }

        val lines = if (handle.options.value.showGutter) widgets.lineTops() else emptyList()
        var used = 0
        val placed = HashSet<WebGlyph>()
        if (lines.isNotEmpty() && (model.glyphOwners.isNotEmpty() || glyphWidgets.isNotEmpty())) {
            val document = state.document
            val from = document.lineStart(lines.first().first.coerceAtMost(document.lineCount - 1))
            val to = document.lineEnd(lines.last().first.coerceAtMost(document.lineCount - 1))
            val marks = (model.glyphOwners + glyphOwner).flatMap(state::decorations)
                .filter { it.range.first <= to && maxOf(it.range.first, it.range.last) >= from }
            for ((line, top, row) in lines) {
                if (line >= document.lineCount) continue
                val start = document.lineStart(line)
                val end = document.lineEnd(line)
                for (mark in marks) {
                    val glyph = mark.style.gutterGlyph?.painter as? WebGlyph ?: continue
                    if (mark.range.first > end || maxOf(mark.range.first, mark.range.last) < start) continue
                    val node = glyph.node ?: classGlyph(used++).also { it.className = glyph.className.orEmpty() }
                    if (glyph.node != null && !placed.add(glyph)) continue
                    node.moveTo(0f, top)
                    node.style.width = "${GLYPH_LANE}px"
                    node.style.height = px(row)
                    node.show(true)
                }
            }
        }
        for (i in used until classGlyphs.size) classGlyphs[i].show(false)
        for (glyph in glyphWidgets.values) if (glyph !in placed) glyph.node?.show(false)
    }

    /** The [index]th element for a class: the mouse goes through it, to the gutter. */
    private fun classGlyph(index: Int): HTMLElement {
        while (classGlyphs.size <= index) {
            classGlyphs += element().also {
                it.prepare()
                it.style.setProperty("pointer-events", "none")
                gutterLayer.appendChild(it)
            }
        }
        return classGlyphs[index]
    }

    // ── The editor's life ────────────────────────────────────────────────────

    /** A layout shows [state], at [density] pixels to a CSS pixel. */
    fun shown(state: CodeEditorState, density: Float) {
        this.density = density
        shownState = state
        slots.values.forEach(::makeRoom)
        markGlyphWidgets()
    }

    /** The text was replaced as a whole, which takes everything off it: put back by line, as Monaco keeps them. */
    fun textReplaced() {
        if (shownState == null || (slots.isEmpty() && glyphWidgets.isEmpty())) return
        // Once the editor has let go of them.
        val _ = handle.scope.launch {
            if (shownState == null) return@launch
            slots.values.forEach(::makeRoom)
            markGlyphWidgets()
        }
    }

    /** The editor lets go of its model: the zones were that model's, the widgets are the editor's. */
    fun modelGone() {
        val state = shownState
        shownState = null
        slots.keys.filter { it.startsWith(ZONE) }.forEach(::remove)
        for (slot in slots.values) {
            slot.room?.remove()
            slot.room = null
            if (slot is Content) slot.node.show(false)
        }
        if (glyphWidgets.isNotEmpty()) state?.setDecorations(glyphOwner, emptyList())
        for (glyph in glyphWidgets.values) glyph.node?.show(false)
        classGlyphs.forEach { it.show(false) }
    }

    fun dispose() {
        slots.keys.toList().forEach(::remove)
        glyphWidgets.values.forEach { it.node?.remove() }
        glyphWidgets.clear()
        root?.remove()
    }

    // ── What is at a point ───────────────────────────────────────────────────

    /** See [AardinkWeb.targetAtJson]. */
    fun targetJson(x: Double, y: Double): String {
        val viewport = handle.viewportElement?.takeIf { handle.diff == null } ?: return "null"
        if (x < 0 || y < 0 || x >= viewport.clientWidth || y >= viewport.clientHeight) return "null"
        val target = widgets.targetAt(Offset((x * density).toFloat(), (y * density).toFloat()))
        return when (target) {
            is EditorPointerTarget.Text -> textTarget(if (target.beyondText) CONTENT_EMPTY else CONTENT_TEXT, target.offset)

            is EditorPointerTarget.Decoration -> textTarget(CONTENT_TEXT, target.offset)

            is EditorPointerTarget.Gutter -> textTarget(
                when (target.part) {
                    GutterPart.Glyph -> GUTTER_GLYPH_MARGIN
                    GutterPart.LineNumber -> GUTTER_LINE_NUMBERS
                    else -> GUTTER_LINE_DECORATIONS
                },
                handle.state.value.document.lineStart(target.line),
            )

            is EditorPointerTarget.Widget -> widgetTarget(target.widget)

            else -> buildJsonObject { put("type", UNKNOWN) }
        }.toString()
    }

    private fun textTarget(type: Int, offset: Int, detail: JsonObject? = null): JsonObject = buildJsonObject {
        val (line, column) = handle.state.value.document.offsetToLineCol(offset)
        put("type", type)
        put(
            "position",
            buildJsonObject {
                put("lineNumber", line + 1)
                put("column", column + 1)
            },
        )
        put(
            "range",
            buildJsonObject {
                put("startLineNumber", line + 1)
                put("startColumn", column + 1)
                put("endLineNumber", line + 1)
                put("endColumn", column + 1)
            },
        )
        detail?.let { put("detail", it) }
    }

    private fun widgetTarget(widget: EditorWidget): JsonObject {
        val (key, slot) = slots.entries.firstOrNull { it.value.room === widget } ?: return buildJsonObject { put("type", UNKNOWN) }
        val id = key.substringAfter(':')
        return buildJsonObject {
            when (slot) {
                is Zone -> {
                    put("type", CONTENT_VIEW_ZONE)
                    put(
                        "detail",
                        buildJsonObject {
                            put("viewZoneId", id)
                            put("afterLineNumber", slot.afterLine)
                        },
                    )
                }

                else -> {
                    put("type", if (slot is Content) CONTENT_WIDGET else OVERLAY_WIDGET)
                    put("detail", JsonPrimitive(id))
                }
            }
        }
    }

    // ── Elements ─────────────────────────────────────────────────────────────

    /** [pixels] of the canvas as CSS pixels. */
    private fun px(pixels: Float): String = "${pixels / density}px"

    private fun HTMLElement.moveTo(x: Float, y: Float) {
        style.left = px(x)
        style.top = px(y)
    }

    /**
     * Shows this node or takes it out of sight. Not with `display`, as it is still measured, and one that
     * has the focus only turns transparent, or it would lose the focus.
     */
    private fun HTMLElement.show(shown: Boolean) {
        val held = !shown && matches(":focus-within")
        style.visibility = if (shown || held) "visible" else "hidden"
        if (held) {
            style.opacity = "0"
        } else if (style.opacity == "0") {
            style.removeProperty("opacity")
        }
    }

    companion object {
        /** The kinds of node, before an id in [slots]. */
        const val ZONE = "zone:"
        const val CONTENT = "content:"
        const val OVERLAY = "overlay:"

        /** On an overlay widget's node, its id: one placed by its own style has no room in the editor to be found by. */
        private const val OVERLAY_ATTRIBUTE = "data-aardink-overlay-widget"

        /** The width of the gutter's lane for glyphs, in CSS pixels. */
        private const val GLYPH_LANE = 18

        // Monaco's MouseTargetType.
        private const val UNKNOWN = 0
        private const val GUTTER_GLYPH_MARGIN = 2
        private const val GUTTER_LINE_NUMBERS = 3
        private const val GUTTER_LINE_DECORATIONS = 4
        private const val CONTENT_TEXT = 6
        private const val CONTENT_EMPTY = 7
        private const val CONTENT_VIEW_ZONE = 8
        private const val CONTENT_WIDGET = 9
        private const val OVERLAY_WIDGET = 12

        private var nextOwner = 1
    }
}

/**
 * A glyph that the page draws: an element with [className] on each line, or its own [node] on one. On the
 * canvas it is empty, and as a decoration's glyph it keeps the lane open and moves with its line.
 */
internal class WebGlyph(val className: String? = null, val node: HTMLElement? = null, val line: Int = 0) : Painter() {
    override val intrinsicSize: Size get() = Size.Unspecified

    override fun DrawScope.onDraw() = Unit
}

/** Calls [changed] when [node]'s size does. Returns the function that stops. */
private fun followNodeSize(node: HTMLElement, changed: () -> Unit): JsAny = js(
    """{
    const observer = new ResizeObserver(() => changed());
    observer.observe(node);
    return () => observer.disconnect();
}""",
)

private fun callStop(stop: JsAny): Unit = js("stop()")
