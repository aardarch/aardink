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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.aardarch.aardink.ExperimentalAardinkApi
import com.aardarch.aardink.InternalAardinkApi
import com.aardarch.aardink.core.CodeDocument
import com.aardarch.aardink.ui.view.ContentAnchor
import com.aardarch.aardink.ui.view.EditorPointerEvents
import com.aardarch.aardink.ui.view.EditorView
import com.aardarch.aardink.ui.view.OverlayAnchor
import com.aardarch.aardink.ui.view.StickyLine
import com.aardarch.aardink.ui.view.ViewAnchor
import com.aardarch.aardink.ui.view.ViewZone

/**
 * A host's composables in an editor: in rows of their own between lines, at a place in the text, or in a
 * corner of the view. Remember one ([rememberEditorWidgets]), give it to `CodeEditorLayout(widgets)`, and
 * add to it from an effect or an event.
 *
 * Something added at an offset follows its text through edits, as a decoration does. If that text is
 * deleted it stays where it was, and text typed right at the offset leaves it, except at the start of a
 * line, where the line itself moves. A whole new text (`loadText`) drops it.
 *
 * Only what is on screen is composed, except what holds the focus. What scrolls away loses what it
 * remembered, as an item of a `LazyColumn` does, so keep its state outside it.
 *
 * It belongs to one document in one layout. When the layout shows another state, what was added for the
 * last one is dropped. Two views of a document each need their own, and of two layouts given the same one
 * the last shows it. Edits made while no layout shows the document are not followed.
 */
public class EditorWidgets {

    private val widgets = ArrayList<EditorWidget>()

    /** The view that shows them. */
    internal var view: EditorView? = null
        private set

    private var density: Density? = null

    /** The document [widgets] are for, once a layout has shown them. */
    private var document: CodeDocument? = null

    /**
     * Shows [content] in rows of its own above or below the line [offset] is on, as Monaco's view zones:
     * a comment thread, a preview of a change, an image. The lines below move down.
     *
     * The caret passes over it, and it has no line number. Text fields and buttons in it work as anywhere;
     * with the focus in one, keys go there and not to the text.
     *
     * @param above Above the line rather than below it.
     * @param height How high it is. Left out, as high as [content] measures, whenever that changes.
     */
    @ExperimentalAardinkApi
    public fun addViewZone(
        offset: Int,
        above: Boolean = false,
        height: Dp = Dp.Unspecified,
        content: @Composable () -> Unit,
    ): EditorWidget = add(ViewZone(offset, above, null, content).also { it.dp = height })

    /**
     * Shows [content] over the text at [offset], as Monaco's content widgets. It scrolls with the text and
     * moves none of it. It is kept inside the view from side to side, and hidden while its line is in a
     * closed fold.
     */
    @ExperimentalAardinkApi
    public fun addContentWidget(
        offset: Int,
        placement: ContentWidgetPlacement = ContentWidgetPlacement.Below,
        content: @Composable () -> Unit,
    ): EditorWidget = add(ContentAnchor(offset, placement, content))

    /**
     * Shows [content] over the text in a [corner] of the view, or at the middle of an edge, as Monaco's
     * overlay widgets. It stays there as the text scrolls. Several in one corner are stacked.
     */
    @ExperimentalAardinkApi
    public fun addOverlayWidget(corner: Alignment = Alignment.TopEnd, content: @Composable () -> Unit): EditorWidget =
        add(OverlayAnchor(corner, content))

    private fun add(anchor: ViewAnchor): EditorWidget {
        val widget = EditorWidget(this, anchor)
        anchor.widget = widget
        widget.document = document
        widgets += widget
        show(widget)
        return widget
    }

    /** Whether a menu or dialog of the editor's holds the keyboard over the text. */
    private var isCovered: () -> Boolean = { false }

    /** Whether a key goes to the text: it has the focus, and no menu or dialog of the editor's is open over it. */
    @InternalAardinkApi
    public val textHasKeys: Boolean get() = view?.state?.isFocused == true && !isCovered()

    /** The pointer's targets in the layout that shows them, and the lines sticky scroll pins there. */
    private var pointerEvents: EditorPointerEvents? = null
    private var sticky: () -> List<StickyLine> = { emptyList() }

    /**
     * Keeps the gutter's lane for glyphs while no decoration has one, for a host that draws its own there.
     */
    @InternalAardinkApi
    public var keepsGlyphLane: Boolean by mutableStateOf(false)

    /**
     * Called as the lines on screen are placed, before they are drawn, for a host that puts something of
     * its own over them: see [lineTops] and [textArea].
     */
    @InternalAardinkApi
    public var onPlaced: (() -> Unit)? = null

    /**
     * What is at [position], in pixels from the top left corner of the layout; null outside the gutter,
     * the text and the widgets, or while no layout shows these.
     */
    @InternalAardinkApi
    public fun targetAt(position: Offset): EditorPointerTarget? = pointerEvents?.targetAt(position)

    /**
     * Where the text shows, in pixels from the top left corner of the layout, without the lines that
     * sticky scroll pins. The gutter is what is to the left of it. Empty while no layout shows these.
     */
    @InternalAardinkApi
    public val textArea: Rect
        get() {
            val events = pointerEvents ?: return Rect.Zero
            val root = events.root?.takeIf { it.isAttached } ?: return Rect.Zero
            val text = events.textArea?.takeIf { it.isAttached } ?: return Rect.Zero
            val area = root.localBoundingBoxOf(text)
            val pinned = sticky().maxOfOrNull { it.top + (view?.frame?.metrics?.lineHeight ?: 0f) } ?: 0f
            return Rect(area.left, minOf(area.top + pinned, area.bottom), area.right, area.bottom)
        }

    /** The lines on screen, counted from 0, each with where its first row of text starts and how high a row is, as [textArea] has it. */
    @InternalAardinkApi
    public fun lineTops(): List<Triple<Int, Float, Float>> {
        val view = view ?: return emptyList()
        val events = pointerEvents ?: return emptyList()
        val root = events.root?.takeIf { it.isAttached } ?: return emptyList()
        val text = events.textArea?.takeIf { it.isAttached } ?: return emptyList()
        val top = root.localPositionOf(text, Offset.Zero).y
        val frame = view.frame
        val row = frame.metrics.lineHeight
        return frame.lines.map { Triple(it.line, top + it.top - view.scroll.scrollY + it.layout.textRow * row, row) }
    }

    private fun show(widget: EditorWidget) {
        val view = view ?: return
        val anchor = widget.anchor
        if (anchor is ViewZone) density?.let(anchor::resolveHeight)
        view.zones.add(view.state.document, listOf(anchor))
    }

    internal fun remove(widget: EditorWidget) {
        if (widgets.remove(widget)) view?.zones?.remove(widget.anchor)
    }

    /** [view] shows these from now on. */
    internal fun attach(
        view: EditorView,
        density: Density,
        pointerEvents: EditorPointerEvents,
        sticky: () -> List<StickyLine>,
        isCovered: () -> Boolean,
    ) {
        this.isCovered = isCovered
        this.view?.let(::detach)
        val shown = view.state.document
        widgets.removeAll { it.document != null && it.document !== shown }
        document = shown
        this.view = view
        this.density = density
        this.pointerEvents = pointerEvents
        this.sticky = sticky
        pointerEvents.hitTested = true
        for (widget in widgets) {
            widget.document = shown
            val anchor = widget.anchor
            if (anchor is ViewZone) anchor.resolveHeight(density)
        }
        view.zones.onReset = { widgets.removeAll { it.anchor !is OverlayAnchor } }
        view.zones.add(shown, widgets.map { it.anchor })
    }

    internal fun detach(view: EditorView) {
        if (this.view !== view) return
        view.zones.onReset = {}
        view.zones.removeAll(widgets.map { it.anchor })
        pointerEvents?.hitTested = false
        pointerEvents = null
        sticky = { emptyList() }
        this.view = null
    }
}

/** Something shown by [EditorWidgets], to take it away by. */
public class EditorWidget internal constructor(private val owner: EditorWidgets, internal val anchor: ViewAnchor) {

    internal var document: CodeDocument? = null

    /** Takes it out of the editor. If it had the focus, the text gets it. A second call does nothing. */
    @ExperimentalAardinkApi
    public fun remove() {
        owner.remove(this)
    }
}

/**
 * Where [EditorWidgets.addContentWidget] puts a widget, seen from its place in the text.
 *
 * Open: a minor version may add members.
 */
@ExperimentalAardinkApi
public enum class ContentWidgetPlacement {
    /** Above the row, or below it where there is no room above. */
    Above,

    /** Below the row, or above it where there is no room below. */
    Below,

    /** Over the text itself, its top left corner where the caret would be. */
    Exact,
}

/** [EditorWidgets] for this place in the composition. */
@Composable
public fun rememberEditorWidgets(): EditorWidgets = remember { EditorWidgets() }
