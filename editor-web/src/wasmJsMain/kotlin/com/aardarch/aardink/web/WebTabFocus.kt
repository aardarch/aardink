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

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.SoftwareKeyboardController
import com.aardarch.aardink.ui.KeyChord
import kotlinx.browser.document
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.FocusEvent
import org.w3c.dom.events.KeyboardEvent

/**
 * Has Tab move between [viewport]'s editor and the rest of the page, which Compose does not do: its
 * hidden input keeps every Tab from the browser, its own focus goes round inside the canvas, and a Tab
 * from the page stops at the canvas, which is no text field. [owner] holds the viewport, and [keyboard] is
 * Compose's there. Called once Compose has put its element in it.
 */
internal fun moveFocusByTab(owner: AardinkEditorHandle, viewport: HTMLElement, keyboard: SoftwareKeyboardController?) {
    val compose = viewport.firstElementChild as? HTMLElement ?: return
    val focused = { owner.diff?.focusedSide() ?: owner }

    // On the way down, ahead of Compose's input, and on Compose's element, so after the page's own
    // listeners on the viewport: a key they take does not get here.
    compose.addEventListener("keydown", { event -> leaveByTab(focused(), compose, event as KeyboardEvent) }, true)

    // The window losing the focus and getting it back is not the user coming to the editor by Tab.
    var windowLeft = false
    compose.addEventListener("focusout", { windowLeft = !document.hasFocus() })
    // Compose's own moves between its canvas and its input stay in its shadow tree, unheard here.
    compose.addEventListener("focusin", { event ->
        val back = windowLeft
        windowLeft = false
        if (back || owner.disposed.value || !reachedByKeyboard(event as FocusEvent)) return@addEventListener
        // Compose keeps its input for the text it had the focus in while focus is elsewhere in the page.
        // Showing the keyboard gives the input the focus back with its selection, which a plain focus()
        // puts at the start.
        if (keyboard != null && hasTextInput(event)) keyboard.show() else AardinkWeb.focus(focused())
    })
}

/**
 * Lets the browser move focus on from the editor when [event] is a Tab that leaves the text. The browser
 * goes on from wherever focus is, so it is put on a marker beside [compose] first. The page's own nodes
 * over the text come after the marker, so a field in a view zone is next.
 */
private fun leaveByTab(handle: AardinkEditorHandle, compose: HTMLElement, event: KeyboardEvent) {
    if (event.key != "Tab" || event.ctrlKey || event.altKey || event.metaKey || event.isComposing) return
    if (!AardinkWeb.textHasKeys(handle)) return
    // From one side of a diff editor to the other is a move inside Compose.
    val diff = handle.diff
    if (diff != null && handle === (if (event.shiftKey) diff.modified else diff.original)) return
    // A key the page bound is the page's.
    val chord = KeyChord(Key.Tab, shift = event.shiftKey)
    if (handle.pendingHostChord != null || handle.hostActions.any { action -> action.keybindings.any { it.first() == chord } }) return
    if (!handle.state.value.leaveByTab()) return

    event.stopPropagation()
    val marker = (document.createElement("span") as HTMLElement).apply {
        tabIndex = -1
        setAttribute("aria-hidden", "true")
        style.position = "absolute"
        style.outline = "none"
    }
    compose.parentNode?.insertBefore(marker, if (event.shiftKey) compose else compose.nextSibling)
    focusWithoutScrolling(marker)
    // The browser moves focus once the event is done.
    afterThisTask { marker.remove() }
}

/** Whether [event] is the keyboard's focus landing on Compose's canvas, not a click's. */
private fun reachedByKeyboard(event: FocusEvent): Boolean = js(
    "(event.composedPath()[0] instanceof HTMLCanvasElement && event.composedPath()[0].matches(':focus-visible'))",
)

/** Whether Compose has its hidden input beside the canvas [event] landed on. */
private fun hasTextInput(event: FocusEvent): Boolean = js(
    "(event.composedPath()[0].getRootNode().querySelector('.compose-backing-field') !== null)",
)

private fun focusWithoutScrolling(element: HTMLElement): Unit = js("element.focus({ preventScroll: true })")
