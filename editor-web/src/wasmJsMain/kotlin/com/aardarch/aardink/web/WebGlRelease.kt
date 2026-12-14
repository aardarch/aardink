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
// Skiko's WebGL contexts are registered in its Emscripten `GL` object, which is internal, and
// Skiko never deletes one (W-1). This file alone reaches it, as ComposeWindowDisposal.kt reaches
// Compose's window. It can go once Skiko deletes a context when its window is disposed.
@file:OptIn(ExperimentalWasmJsInterop::class)
@file:Suppress("INVISIBLE_REFERENCE", "INVISIBLE_MEMBER")

package com.aardarch.aardink.web

import org.jetbrains.skiko.GL
import org.w3c.dom.Element

/**
 * Gives back the WebGL context of each canvas in [element], a viewport whose Compose window has
 * been disposed, and deletes Skiko's registration of it.
 *
 * - A browser keeps only so many contexts active at once (16 in Chrome) before it drops the
 *   oldest, so a page that mounts and disposes editors would run out.
 * - Skiko keeps each context it made in `GL.contexts` for as long as the page lives, and with it
 *   the canvas, and through that the editor's whole Compose window: about 300 KB per disposed
 *   editor.
 *
 * The canvas is in a shadow root, which a selector of [element] does not reach into. Asking a
 * canvas for the kind of context it already has returns that one.
 */
// GL is Skiko's Emscripten object, an external interface not declared as JsAny: the cast is the
// way to hand it to JS, and nothing checks it.
@Suppress("UNCHECKED_CAST_TO_EXTERNAL_INTERFACE")
internal fun releaseWebGlContexts(element: Element) {
    releaseWebGlContexts(element, GL as JsAny)
}

private fun releaseWebGlContexts(element: Element, registry: JsAny): Unit = js(
    """{
    const roots = [element];
    while (roots.length > 0) {
        const root = roots.pop();
        for (const node of root.querySelectorAll('*')) {
            if (node.shadowRoot) roots.push(node.shadowRoot);
            if (node.tagName !== 'CANVAS') continue;
            const gl = node.getContext('webgl2') || node.getContext('webgl');
            const lose = gl && gl.getExtension('WEBGL_lose_context');
            if (lose && !gl.isContextLost()) lose.loseContext();
            const registered = node.GLctxObject;
            if (registered && registry.contexts[registered.handle] === registered) {
                registry.deleteContext(registered.handle);
            }
        }
    }
}""",
)
