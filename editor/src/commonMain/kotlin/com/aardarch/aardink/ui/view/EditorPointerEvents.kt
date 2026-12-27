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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerKeyboardModifiers
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.areAnyPressed
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import com.aardarch.aardink.ui.EditorPointerEvent
import com.aardarch.aardink.ui.EditorPointerTarget
import kotlinx.coroutines.channels.Channel

/**
 * What the pointer does over the gutter, the text and the widgets, told to the host before the editor
 * hears of it (`CodeEditorLayout(onPointerEvent)`). [hostPointer] puts it on each of those; nothing is
 * there while no host listens.
 */
internal class EditorPointerEvents {

    /** The host's callback: true takes a press or a context menu from the editor. */
    var listener: ((EditorPointerEvent) -> Boolean)? = null
        set(value) {
            field = value
            listening = value != null
        }

    /** Whether there is a [listener]. */
    var listening by mutableStateOf(false)
        private set

    /** Whether [targetAt] is asked, with or without a [listener]. */
    var hitTested by mutableStateOf(false)

    /** Everywhere the pointer is watched, or would be. */
    val places = ArrayList<Place>()

    /** Where the text shows, while there are widgets. */
    var textArea: LayoutCoordinates? = null

    /** The layout events are placed in. */
    var root: LayoutCoordinates? = null

    /** The last move that has not been told yet. */
    private val moves = Channel<Waiting>(Channel.CONFLATED)

    /** A node the pointer is watched on. */
    internal class Place(val target: State<(Offset) -> EditorPointerTarget>) {
        var coordinates: LayoutCoordinates? = null
    }

    /** What is at [position] of the [root], or null outside the gutter, the text and the widgets. */
    fun targetAt(position: Offset): EditorPointerTarget? {
        val root = root?.takeIf { it.isAttached } ?: return null
        var found: EditorPointerTarget? = null
        for (place in places) {
            val here = place.coordinates?.takeIf { it.isAttached } ?: continue
            if (!root.localBoundingBoxOf(here).contains(position)) continue
            val target = place.target.value(here.localPositionOf(root, position))
            // A widget is over the text it is on.
            if (found == null || target is EditorPointerTarget.Widget) found = target
        }
        return found
    }

    private class Waiting(
        val kind: EditorPointerEvent.Kind,
        val place: Place,
        val position: Offset,
        val type: PointerType,
        val buttons: PointerButtons,
        val modifiers: PointerKeyboardModifiers,
    )

    /** Tells the host of moves, one a frame at most, looking up what is under each only then. */
    suspend fun tellMoves() {
        while (true) {
            val first = moves.receive()
            withFrameNanos { }
            val _ = tell(moves.tryReceive().getOrNull() ?: first)
        }
    }

    private fun tell(waiting: Waiting, clicks: Int = 0): Boolean {
        val listener = listener ?: return false
        val here = waiting.place.coordinates?.takeIf { it.isAttached } ?: return false
        val root = root?.takeIf { it.isAttached } ?: return false
        val left = waiting.kind == EditorPointerEvent.Kind.Leave
        return listener(
            EditorPointerEvent(
                kind = waiting.kind,
                target = if (left) EditorPointerTarget.None else waiting.place.target.value(waiting.position),
                position = root.localPositionOf(here, waiting.position),
                type = waiting.type,
                buttons = waiting.buttons,
                modifiers = waiting.modifiers,
                clicks = clicks,
            ),
        )
    }

    /** Watches the pointer on [place], before anything on it or in it does: what the host takes is consumed. */
    suspend fun watch(scope: PointerInputScope, place: Place) = scope.awaitPointerEventScope {
        // A finger that is down and has neither moved nor been joined by another: where, and since when.
        var tap: Triple<PointerId, Offset, Long>? = null
        var lastTime = 0L
        var lastPosition = Offset.Zero
        var clicks = 0
        fun count(time: Long, position: Offset): Int {
            val again = time - lastTime <= viewConfiguration.doubleTapTimeoutMillis &&
                (position - lastPosition).getDistance() <= viewConfiguration.touchSlop * 2
            clicks = if (again) clicks % 3 + 1 else 1
            lastTime = time
            lastPosition = position
            return clicks
        }
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull() ?: continue
            val finger = change.type != PointerType.Mouse && !event.buttons.areAnyPressed
            when (event.type) {
                PointerEventType.Press -> if (finger) {
                    tap = if (event.changes.size == 1) Triple(change.id, change.position, change.uptimeMillis) else null
                } else if (change.changedToDown()) {
                    val secondary = event.buttons.isSecondaryPressed
                    val kind = if (secondary) EditorPointerEvent.Kind.ContextMenu else EditorPointerEvent.Kind.Press
                    val counted = if (secondary) 0 else count(change.uptimeMillis, change.position)
                    if (tell(waiting(kind, event, place, change.position, change.type), counted)) change.consume()
                }

                PointerEventType.Release -> {
                    val down = tap
                    tap = null
                    if (finger && down != null && change.id == down.first && change.changedToUp() &&
                        change.uptimeMillis - down.third < viewConfiguration.longPressTimeoutMillis
                    ) {
                        val press = waiting(EditorPointerEvent.Kind.Press, event, place, change.position, change.type)
                        if (tell(press, count(change.uptimeMillis, change.position))) change.consume()
                    }
                }

                PointerEventType.Move, PointerEventType.Enter -> {
                    val down = tap
                    if (down != null && (change.position - down.second).getDistance() > viewConfiguration.touchSlop) tap = null
                    if (change.type == PointerType.Mouse) {
                        moves.trySend(waiting(EditorPointerEvent.Kind.Move, event, place, change.position, change.type))
                    }
                }

                PointerEventType.Exit -> if (change.type == PointerType.Mouse) {
                    // Kept back as a move is: one onto the next part of the editor takes its place.
                    moves.trySend(waiting(EditorPointerEvent.Kind.Leave, event, place, change.position, change.type))
                }

                else -> Unit
            }
        }
    }

    private fun waiting(kind: EditorPointerEvent.Kind, event: PointerEvent, place: Place, position: Offset, type: PointerType) =
        Waiting(kind, place, position, type, event.buttons, event.keyboardModifiers)
}

/** Tells [events] of the pointer here, over what [target] says is at a point of this node. */
@Composable
internal fun Modifier.hostPointer(events: EditorPointerEvents, target: (Offset) -> EditorPointerTarget): Modifier {
    if (!events.listening && !events.hitTested) return this
    val current = rememberUpdatedState(target)
    val place = remember { EditorPointerEvents.Place(current) }
    DisposableEffect(events, place) {
        events.places += place
        onDispose { events.places -= place }
    }
    val placed = onPlaced { place.coordinates = it }
    return if (events.listening) placed.pointerInput(events, place) { events.watch(this, place) } else placed
}

/** What is at [position] of the text area: a pinned line, a decoration of the host's, or the text. */
internal fun EditorView.textTargetAt(position: Offset, sticky: StickyLine?): EditorPointerTarget {
    val document = state.document
    if (sticky != null) return EditorPointerTarget.Text(document.lineStart(sticky.line), sticky.line)
    val hit = offsetAt(position)
    if (!hit.beyondText && hit.injection == null) {
        // The character under the pointer: the caret goes to the side of it that is nearer.
        val character = if (position.x < caretRect(hit.offset).left) hit.offset - 1 else hit.offset
        val decoration = state.hostDecorations.lastOrNull { character in it.range }
        if (decoration != null) return EditorPointerTarget.Decoration(decoration, hit.offset, hit.line)
    }
    return EditorPointerTarget.Text(hit.offset, hit.line, hit.beyondText)
}
