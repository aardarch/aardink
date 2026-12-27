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

import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.SoftwareKeyboardController
import com.aardarch.aardink.ui.KeyChord
import kotlinx.browser.document
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.FocusEvent
import org.w3c.dom.events.KeyboardEvent
import org.w3c.dom.pointerevents.PointerEvent

/**
 * Keeps Compose's focus in [viewport] and the page's as one, which Compose does not do.
 *
 * Tab moves between the editor and the rest of the page: Compose's hidden input keeps every Tab from the
 * browser, its own focus goes round inside the canvas, and a Tab from the page stops at the canvas, which
 * is no text field.
 *
 * When focus goes elsewhere in the page, Compose's is cleared. It would go on as if focused: no blur
 * reported, a focus() that does nothing, the page's paste taken, and focus pulled back by the next change
 * to the text.
 *
 * [owner] holds the viewport. [focusManager] and [keyboard] are Compose's there, and [content] is on the
 * focus group around all it shows. Called once Compose has put its element in the viewport.
 */
internal fun followPageFocus(
    owner: AardinkEditorHandle,
    viewport: HTMLElement,
    focusManager: FocusManager,
    content: FocusRequester,
    keyboard: SoftwareKeyboardController?,
) {
    val compose = viewport.firstElementChild as? HTMLElement ?: return
    val focused = { owner.diff?.focusedSide() ?: owner }
    val clear = {
        if (!owner.disposed.value) {
            // For a Tab back in: the text, a side of a diff, or the find field.
            val _ = content.saveFocusedChild()
            focusManager.clearFocus()
        }
    }
    keepFocusFromCanvas(compose)
    var leavingByTab = false

    // On the way down, ahead of Compose's input, and on Compose's element, so after the page's own
    // listeners on the viewport: a key they take does not get here.
    compose.addEventListener("keydown", { event ->
        leavingByTab = true
        val left = leaveByTab(focused(), compose, event as KeyboardEvent)
        leavingByTab = false
        // Clearing takes the input the key went to out of the page, so not before the browser has acted on it.
        if (left) afterThisTask { if (!compose.matches(":focus-within")) clear() }
    }, true)

    // The window losing the focus and getting it back is not the user coming to the editor by Tab.
    var windowLeft = false
    compose.addEventListener("focusout", { event ->
        windowLeft = !document.hasFocus()
        if (windowLeft || leavingByTab) return@addEventListener
        val left = composedTarget(event)
        // Not at once: Compose also takes its input out of the page while it has the focus, to open the command
        // palette for one, and cannot be called back from in there. That input is gone after it, and one the
        // user left is not. Before the next frame, so that a focus() the page calls next is not undone.
        afterThisEvent { if (left.isConnected && !compose.matches(":focus-within")) clear() }
    })
    var byMouse = false
    compose.addEventListener("pointerdown", { event -> byMouse = (event as PointerEvent).pointerType == "mouse" }, true)
    // Compose's own moves between its canvas and its input stay in its shadow tree, unheard here.
    compose.addEventListener("focusin", { event ->
        val back = windowLeft
        windowLeft = false
        val mouse = byMouse
        byMouse = false
        if (back || owner.disposed.value || !onCanvas(event as FocusEvent)) return@addEventListener
        if (reachedByKeyboard(event)) {
            when {
                // A field in a popup, the command palette's, is not in the cleared content, and keeps its input.
                // Showing the keyboard gives that the focus back with its selection.
                keyboard != null && hasTextInput(event) -> keyboard.show()

                // Compose has it already: focusEditorElement().
                content.saveFocusedChild() -> Unit

                !content.restoreFocusedChild() -> AardinkWeb.focus(focused())
            }
        } else if (mouse && !content.saveFocusedChild()) {
            // A click where nothing takes the focus, on a scrollbar, is back in the text too. Not a touch, which
            // would bring up the on-screen keyboard.
            val _ = content.restoreFocusedChild()
        }
    })
}

/**
 * Lets the browser move focus on from the editor when [event] is a Tab that leaves the text. The browser
 * goes on from wherever focus is, so it is put on a marker beside [compose] first. The page's own nodes
 * over the text come after the marker, so a field in a view zone is next. Returns whether it leaves.
 */
private fun leaveByTab(handle: AardinkEditorHandle, compose: HTMLElement, event: KeyboardEvent): Boolean {
    if (event.key != "Tab" || event.ctrlKey || event.altKey || event.metaKey || event.isComposing) return false
    if (!AardinkWeb.textHasKeys(handle)) return false
    // From one side of a diff editor to the other is a move inside Compose.
    val diff = handle.diff
    if (diff != null && handle === (if (event.shiftKey) diff.modified else diff.original)) return false
    // A key the page bound is the page's.
    val chord = KeyChord(Key.Tab, shift = event.shiftKey)
    if (handle.pendingHostChord != null || handle.hostActions.any { action -> action.keybindings.any { it.first() == chord } }) return false
    if (!handle.state.value.leaveByTab()) return false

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
    return true
}

/** What [event] happened to, in Compose's shadow tree. */
private fun composedTarget(event: Event): HTMLElement = js("event.composedPath()[0]")

/** Runs [block] once the running script is done, before the browser does anything else. */
private fun afterThisEvent(block: () -> Unit): Unit = js("queueMicrotask(block)")

private fun onCanvas(event: FocusEvent): Boolean = js("(event.composedPath()[0] instanceof HTMLCanvasElement)")

/** Whether the keyboard brought the focus to the canvas [event] landed on, and not a click. */
private fun reachedByKeyboard(event: FocusEvent): Boolean = js("(event.composedPath()[0].matches(':focus-visible'))")

/** Whether Compose has its hidden input beside the canvas [event] landed on. */
private fun hasTextInput(event: FocusEvent): Boolean = js(
    "(event.composedPath()[0].getRootNode().querySelector('.compose-backing-field') !== null)",
)

private fun focusWithoutScrolling(element: HTMLElement): Unit = js("element.focus({ preventScroll: true })")

/**
 * Gives [handle]'s editor the page's focus when Compose has given the text its own but opened no input for it,
 * as for a read-only one.
 */
internal fun focusEditorElement(handle: AardinkEditorHandle) {
    val compose = AardinkWeb.elementOf(handle)?.firstElementChild as? HTMLElement ?: return
    if (!compose.matches(":focus-within")) canvasOf(compose)?.let(::focusCanvas)
}

/**
 * Has the canvas in [compose] take the focus from Compose only while it is in there. Compose focuses the
 * canvas each time it closes its input, some time after the text lost the focus, which would take it from
 * where the user has gone.
 */
private fun keepFocusFromCanvas(compose: HTMLElement) {
    canvasOf(compose)?.let { canvas -> refuseFocusFromOutside(canvas, compose) }
}

private fun refuseFocusFromOutside(canvas: HTMLElement, compose: HTMLElement): Unit = js(
    """{
        canvas.focus = (options) => {
            if (compose.matches(':focus-within')) HTMLElement.prototype.focus.call(canvas, options);
        };
    }""",
)

private fun focusCanvas(canvas: HTMLElement): Unit = js("HTMLElement.prototype.focus.call(canvas, { preventScroll: true })")

/** Compose's canvas, in the shadow tree of an element in [compose]. */
private fun canvasOf(compose: HTMLElement): HTMLElement? = js(
    "(Array.from(compose.children).find((child) => child.shadowRoot)?.shadowRoot.querySelector('canvas') ?? null)",
)
