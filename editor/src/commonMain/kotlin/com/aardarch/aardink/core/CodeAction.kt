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
 * A quick fix or refactoring action produced by a [LanguageService].
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @param title Human-readable label shown in the quick fix menu.
 * @param kind Category of action (quick fix, refactoring, organise imports).
 * @param edits List of text edits to apply atomically to the document.
 * @param isPreferred True if this action is the primary/default fix.
 * @param onApply What else choosing the action does, after [edits] are applied: a command a
 *   language server runs, or edits to other files that a host makes. Run in the layout's
 *   coroutine scope, on the UI thread, once the action is chosen; a failure costs the rest of the
 *   action, not the editor. An action with no [edits] and no [onApply] does nothing. Null by
 *   default.
 */
public data class CodeAction(
    val title: String,
    val kind: CodeActionKind = CodeActionKind.QuickFix,
    val edits: List<TextEdit> = emptyList(),
    val isPreferred: Boolean = false,
    val onApply: (suspend () -> Unit)? = null,
)

/**
 * What sort of change a [CodeAction] makes.
 *
 * Open: a minor version may add a member, so write an `else` in a `when` over it.
 */
public enum class CodeActionKind {
    QuickFix,
    Refactor,
    SourceOrganizeImports,
}
