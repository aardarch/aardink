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

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerKeyboardModifiers
import androidx.compose.ui.input.pointer.PointerType

/**
 * The parts of the gutter a click tells apart, in `CodeEditorLayout(onGutterClick)` and
 * [EditorPointerTarget.Gutter]: the lane that was hit, whether or not it shows anything on that line.
 *
 * Open: a minor version may add members.
 */
public enum class GutterPart {
    /** The lane of [com.aardarch.aardink.core.GutterGlyph]s, there while a decoration has one. */
    Glyph,

    /** The line's number, and the space around it. */
    LineNumber,

    /** The lane of the triangles that fold and unfold. */
    FoldMarker,

    /** The lane of the dots of [GutterAnnotationKind], for a line's problems. */
    Annotation,
}

/**
 * Something the pointer did over the editor's gutter, text or widgets, given to
 * `CodeEditorLayout(onPointerEvent)` before the editor acts on it.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @property kind What happened.
 * @property target What the pointer was over.
 * @property position Where, in pixels from the top left corner of the `CodeEditorLayout`.
 * @property type What pointed: a mouse, a finger, a stylus.
 * @property buttons The mouse buttons that were down.
 * @property modifiers The modifier keys that were held.
 * @property clicks For a [Kind.Press], 1 for a single click, 2 for a double one, 3 for a triple one; 0 for the others.
 */
@Immutable
public data class EditorPointerEvent(
    val kind: Kind,
    val target: EditorPointerTarget,
    val position: Offset,
    val type: PointerType,
    val buttons: PointerButtons,
    val modifiers: PointerKeyboardModifiers,
    val clicks: Int = 0,
) {
    /**
     * What a pointer did.
     *
     * Open: a minor version may add members.
     */
    public enum class Kind {
        /**
         * A mouse button other than the secondary one went down, or a finger tapped. A tap is told as the
         * finger lifts, so one that goes on to scroll is no press.
         */
        Press,

        /**
         * The mouse moved, or what is under it did. At most one is told a frame, the last, and the editor
         * looks up what is under the pointer only while the host listens.
         */
        Move,

        /** The mouse left the gutter, the text and the widgets. The target is [EditorPointerTarget.None]. */
        Leave,

        /** The secondary mouse button went down, which opens the context menu over the text. */
        ContextMenu,
    }
}

/**
 * What an [EditorPointerEvent] was over. Lines are counted from 0.
 *
 * Open: a minor version may add kinds, so a `when` over it needs an `else`.
 */
@Immutable
public sealed class EditorPointerTarget {
    /**
     * The text.
     *
     * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
     *
     * @property offset The place in the document a click there puts the caret.
     * @property line The line that is on.
     * @property beyondText Past the end of the line, or below the last one.
     */
    public data class Text(val offset: Int, val line: Int, val beyondText: Boolean = false) : EditorPointerTarget()

    /**
     * The gutter.
     *
     * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
     *
     * @property line The line beside it.
     * @property part The lane, or null for the one that shows changed lines.
     */
    public data class Gutter(val line: Int, val part: GutterPart?) : EditorPointerTarget()

    /**
     * Characters that a decoration of the host's covers: the one that starts last, of several.
     *
     * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
     *
     * @property decoration The decoration, its range where the text has it now.
     * @property offset The place in the document a click there puts the caret.
     * @property line The line that is on.
     */
    public data class Decoration(val decoration: com.aardarch.aardink.core.Decoration, val offset: Int, val line: Int) :
        EditorPointerTarget()

    /**
     * A view zone or a widget of [EditorWidgets].
     *
     * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
     *
     * @property widget The one, as it was returned when it was added.
     */
    public data class Widget(val widget: EditorWidget) : EditorPointerTarget()

    /** None of these: beside a view zone in the gutter, or below its last line. */
    public data object None : EditorPointerTarget()
}

/**
 * A paste, given to `CodeEditorLayout(onPaste)` after it was made, as Monaco's `onDidPaste`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @property text The text as the clipboard had it. Its line endings in the document are the document's.
 * @property ranges The characters it became, as document offsets, first to last (inclusive): one range for
 *   each caret, in document order.
 */
@Immutable
public data class PasteEvent(val text: String, val ranges: List<IntRange>)
