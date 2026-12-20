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

/**
 * Produces a list of foldable line ranges for a [CodeDocument].
 *
 * Implementations are language-specific: an XML provider stacks open/close tags, a brace-language
 * provider stacks `{`/`}`, etc. Implementations should be pure-function and are called on
 * [com.aardarch.aardink.platform.EditorDispatchers.compute].
 */
public fun interface FoldingProvider {
    public fun foldableRanges(document: CodeDocument): List<FoldRange>

    /**
     * What the editor asks, on the same dispatcher: [foldableRanges], unless the ranges have to be
     * waited for, as a language server's answer has. The editor cancels this when the text changes.
     *
     * Throwing says there is no answer this time, and the editor keeps the ranges it has. An empty
     * list says there is nothing to fold, and opens whatever is folded.
     */
    public suspend fun requestFoldableRanges(document: CodeDocument): List<FoldRange> = foldableRanges(document)
}

/**
 * A single foldable region.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @param startLine 0-based line index where the fold starts (the line shown when collapsed).
 * @param endLine 0-based line index of the last line included in the fold.
 * @param placeholder Text shown in place of the collapsed lines.
 * @param kind What the range is, when it is something particular: a comment, a block of imports,
 *   a region between markers. Null, the default, for an ordinary block.
 */
public data class FoldRange(val startLine: Int, val endLine: Int, val placeholder: String = "…", val kind: FoldKind? = null) {
    val lineCount: Int get() = endLine - startLine + 1
}

/**
 * What a [FoldRange] is, as LSP's `FoldingRangeKind`.
 *
 * Closed: no member is added without a deprecation cycle.
 */
public enum class FoldKind {
    /** A comment. */
    Comment,

    /** A block of imports. */
    Imports,

    /** A region between markers, such as `// #region` and `// #endregion`. */
    Region,
}

/** Fallback used when no language-specific provider is configured. */
public val NoOpFoldingProvider: FoldingProvider = FoldingProvider { emptyList() }
