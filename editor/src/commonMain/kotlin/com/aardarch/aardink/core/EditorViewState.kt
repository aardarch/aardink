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

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextRange
import com.aardarch.aardink.ExperimentalAardinkApi

/**
 * Where a document was being looked at, as Monaco's `ICodeEditorViewState`: what
 * [CodeEditorState.saveViewState] returns and [CodeEditorState.restoreViewState] puts back, so a
 * host that shows several documents in one layout can bring each back as it was left.
 *
 * The scroll is kept as a line and how far into it the view had scrolled, not as a pixel offset, so
 * it comes back to the same text after a change of width, wrap or font size. The text, the undo
 * history and the find panel are not in it: the first two stay with the state, the third with the layout.
 *
 * @param selections The selections, the primary one first.
 * @param firstVisibleLine The 0-based line at the top of the view.
 * @param firstLineOffset How far, in pixels, the view had scrolled past the top of [firstVisibleLine].
 * @param scrollLeft The horizontal scroll, in pixels.
 * @param foldedLines The first lines of the folded ranges, in order.
 */
@ExperimentalAardinkApi
@Immutable
public data class EditorViewState(
    val selections: List<TextRange>,
    val firstVisibleLine: Int = 0,
    val firstLineOffset: Float = 0f,
    val scrollLeft: Float = 0f,
    val foldedLines: List<Int> = emptyList(),
)

/** The part of a view state that only a layout can apply or report: the scroll and the folds. */
internal class ViewPosition(val firstVisibleLine: Int, val firstLineOffset: Float, val scrollLeft: Float, val foldedLines: List<Int>)

/** What a layout showing a state lends it, so the state can save and restore what only the layout holds. */
internal interface ViewPositionHost {
    fun position(): ViewPosition

    fun restore(position: ViewPosition)
}
