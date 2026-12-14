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
package com.aardarch.aardink.web

import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.ui.AccessibilitySupport
import com.aardarch.aardink.ui.EditorStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** 0.14's web options: the screen-reader mode, tab focus mode, the editor's name, and their action ids. */
class WebAccessibilityTest {

    @Test
    fun `accessibilitySupport and tabFocusMode reach the editor's options`() {
        val default = editorOptionsOf(AardinkWeb.parseOptions("{}"))
        assertEquals(AccessibilitySupport.Auto, default.accessibilitySupport)
        assertFalse(default.tabFocusMode)
        val options = editorOptionsOf(AardinkWeb.parseOptions("""{ "accessibilitySupport": "on", "tabFocusMode": true }"""))
        assertEquals(AccessibilitySupport.On, options.accessibilitySupport)
        assertTrue(options.tabFocusMode)
        assertEquals(AccessibilitySupport.Off, accessibilitySupportOf("OFF"))
        assertEquals(AccessibilitySupport.Auto, accessibilitySupportOf("sometimes"))
    }

    @Test
    fun `ariaLabel names the editor, and without it the strings are the default`() {
        assertEquals("Query", webStrings(null, "Query").editorName)
        assertEquals("Color", webStrings(null, "Query").color)
        assertSame(EditorStrings.Default, webStrings(null, null))
        assertSame(EditorStrings.Default, webStrings(null, " "))
    }

    @Test
    fun `toggleTabFocusMode is Monaco's id for the command`() {
        assertEquals(EditorCommand.ToggleTabFocusMode, MonacoActions.command("editor.action.toggleTabFocusMode"))
        assertEquals(EditorCommand.NextChange, MonacoActions.command("editor.action.accessibleDiffViewer.next"))
    }
}
