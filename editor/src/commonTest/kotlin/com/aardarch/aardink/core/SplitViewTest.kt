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

package com.aardarch.aardink.core

import androidx.compose.ui.text.TextRange
import com.aardarch.aardink.ExperimentalAardinkApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The 0.17 spike's step V1 (docs/spikes/0.17-host-surfaces.md): two states over one document, without a layout. */
@OptIn(ExperimentalAardinkApi::class)
class SplitViewTest {

    private fun state(text: String) = CodeEditorState(
        initialText = text,
        tokenizeDebounceMs = 0,
        scope = CoroutineScope(Dispatchers.Unconfined),
    ).apply { computeDispatcher = Dispatchers.Unconfined }

    @Test
    fun `an edit in one view shows in the other and its caret stays on its text`() {
        val a = state("one two three")
        val b = a.createView()
        a.selection = TextRange(0)
        b.selection = TextRange(4, 7)
        a.applyInput(0, 0, "zero ")
        assertEquals("zero one two three", b.text)
        assertEquals(TextRange(9, 12), b.selection, "still on 'two'")
        assertEquals(TextRange(5), a.selection)
        b.applyInput(9, 12, "2")
        assertEquals("zero one 2 three", a.text)
        assertEquals(TextRange(5), a.selection)
        assertEquals(a.textVersion, b.textVersion)
    }

    @Test
    fun `undo in either view undoes the last edit wherever it was made and places the carets of the view that asked`() {
        val a = state("one two three")
        val b = a.createView()
        a.selection = TextRange(0)
        b.selection = TextRange(13)
        b.applyInput(13, 13, "!")
        a.applyInput(0, 0, "x")
        assertEquals("xone two three!", a.text)
        assertTrue(b.canUndo)
        b.undo()
        assertEquals("one two three!", a.text)
        assertEquals(TextRange(0), b.selection, "where the undone edit was, though the other view made it")
        assertEquals(TextRange(0), a.selection, "carried through the change")
        b.selection = TextRange(3)
        a.undo()
        assertEquals("one two three", b.text)
        assertEquals(TextRange(13), a.selection)
        assertEquals(TextRange(3), b.selection)
        b.redo()
        assertEquals("one two three!", a.text)
    }

    @Test
    fun `typing in two views at one place is two undo steps`() {
        val a = state("")
        val b = a.createView()
        a.applyInput(0, 0, "a")
        b.selection = TextRange(1)
        b.applyInput(1, 1, "b")
        assertEquals("ab", a.text)
        a.undo()
        assertEquals("a", a.text)
    }

    @Test
    fun `decorations and listeners are the document's and a closed view follows nothing`() {
        val a = state("one two")
        val b = a.createView()
        var heard = 0
        a.addContentListener { heard++ }
        a.setDecorations("host", listOf(Decoration(4..6, DecorationStyle())))
        b.applyInput(0, 0, "x")
        assertEquals(1, heard, "a listener on one hears an edit in the other")
        assertEquals(5..7, b.decorations("host").single().range)
        b.selection = TextRange(8)
        b.closeView()
        a.loadText("")
        assertEquals(TextRange(8), b.selection)
        assertNull(a.undo())
        assertEquals(listOf(a), a.shared.views)
    }

    @Test
    fun `a new text puts every view's caret at the start`() {
        val a = state("one two")
        val b = a.createView()
        b.selection = TextRange(7)
        a.loadText("x")
        assertEquals(TextRange(0), b.selection)
    }
}
