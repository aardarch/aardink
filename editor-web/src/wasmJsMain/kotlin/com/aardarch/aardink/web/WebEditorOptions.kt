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

import com.aardarch.aardink.InternalAardinkApi
import kotlinx.serialization.Serializable

/**
 * Editor settings a web host can change at any time through [AardinkWeb.updateOptions] or
 * [AardinkWeb.patchOptions]. Serializable so the JavaScript side can pass them as JSON.
 *
 * @property language A [com.aardarch.aardink.languages.LanguageDefinition.id] in the registry
 *   passed to [AardinkWeb.mount]; an unknown id falls back to `plaintext`.
 * @property theme A key in the theme map passed to [AardinkWeb.mount] (by default
 *   [AardinkWeb.builtInThemes]); an unknown key falls back to `vscode-dark`.
 * @property fontSize In CSS pixels. Line height scales with it at the editor's default 20:14 ratio.
 * @property wordWrap Long lines wrap at the edge of the view, or at [wordWrapColumn] if that comes
 *   first. Off by default, as Monaco's (on before 0.10).
 * @property minimap A picture of the whole text at the side, with a slider over what is shown.
 * @property stickyScroll Keeps the first lines of the blocks the top of the view is inside pinned
 *   at the top.
 * @property bracketPairColorization Colours brackets by how deeply they are nested.
 * @property highlightCurrentLine Highlights the line of each caret.
 * @property tabSize The width of an indent, in spaces.
 * @property insertSpaces Tab indents with [tabSize] spaces rather than a tab character.
 * @property renderWhitespace Which spaces and tabs are drawn, as Monaco's option: `none`,
 *   `boundary`, `selection` (the default), `trailing` or `all`. Anything else counts as `selection`.
 * @property quickSuggestions Typing a letter in code opens the completion list, as Monaco's
 *   `quickSuggestions`; off by default, as in 0.6.
 * @property overviewRuler The overview ruler at the right edge; Monaco's `overviewRulerLanes`
 *   above 0. Off by default.
 * @property occurrencesHighlight The other occurrences of the symbol at the caret, highlighted.
 * @property linkedEditing Typing a tag name changes its partner, as Monaco's `linkedEditing`.
 * @property colorDecorators Colour swatches under the colours in the text, with a picker.
 * @property breadcrumbs The path of symbols at the caret, in a row above the text.
 * @property fontLigatures The font's ligatures; on by default.
 * @property semanticHighlighting What the language service's `semanticTokens` say, coloured over
 *   the syntax's. Off by default. Those come from a language server, with no JS provider for them.
 * @property inlayHints What `provideInlayHints` or a language server says, shown among the
 *   characters of the lines around the view. Off by default, and nothing is asked for while off.
 * @property codeLens What `provideCodeLenses` or a language server says, in a row above its lines,
 *   each a click or a tap away from what it does. Off by default, where Monaco's is on, and nothing
 *   is asked for while off.
 * @property formatOnType Typing one of a provider's `autoFormatTriggerCharacters`, or a language
 *   server's, asks for edits that tidy the text around it, as Monaco's `formatOnType`. Off by
 *   default, as Monaco's.
 * @property lineNumbers Monaco's `lineNumbers`: `on`, `off`, `relative` (distance from the caret's
 *   line) or `interval` (every tenth, and the caret's). Anything else is `on`. `off` hides them as
 *   [showLineNumbers] `false` does.
 * @property rulers Columns with a vertical line, as Monaco's `rulers`.
 * @property indentGuides A faint line down each level of indentation, the caret's block's
 *   stronger; Monaco's `guides.indentation`. Off by default, where Monaco's is on.
 * @property bracketPairGuides A line from each bracket to its partner, coloured by depth; Monaco's
 *   `guides.bracketPairs`. Off by default.
 * @property cursorStyle Monaco's `cursorStyle`: `line`, `block`, `underline`, `line-thin`,
 *   `block-outline` or `underline-thin`. Anything else is `line`.
 * @property cursorBlinking Monaco's `cursorBlinking`: `blink`, `smooth` (`phase` and `expand` are
 *   `smooth` too) or `solid`. Anything else is `blink`.
 * @property smoothScrolling The editor's own scrolls (to the caret, Page Up and Down) animate.
 * @property scrollBeyondLastLine The last line can scroll up to the top of the view. Off by default,
 *   where Monaco's is on.
 * @property wrappingIndent How wrapped rows are indented: `none`, `same`, `indent` or `deepIndent`,
 *   as Monaco's. Anything else is `none`, the default (Monaco's is `same`).
 * @property wordWrapColumn With [wordWrap], lines wrap at this column or the edge, whichever comes
 *   first: Monaco's `bounded`. Null wraps at the edge.
 * @property cursorSurroundingLines Lines kept visible above and below the caret as it moves.
 * @property dragAndDrop A selection dragged with the mouse moves (Ctrl, or Alt on macOS, copies).
 *   Off by default, where Monaco's is on.
 * @property fontFamily Monaco's `fontFamily`, a CSS font list: the first name in it that
 *   [AardinkWeb.registerFont] registered is the editor's font. Null, or no registered name in it,
 *   is the bundled JetBrains Mono. A font the page has only in CSS is not seen: the editor draws on
 *   a canvas, with the fonts it was given.
 * @property hoverDelay Milliseconds the mouse rests before the hover card shows; Monaco's
 *   `hover.delay`. 500 by default, where Monaco's is 300.
 * @property hoverHidingDelay Milliseconds the hover card outlasts a mouse that moved off; Monaco's
 *   `hover.hidingDelay`.
 * @property accessibilitySupport Monaco's `accessibilitySupport`: `"on"` turns the screen-reader
 *   mode on (announcements through a live region, the caret line's status in the text's semantics),
 *   `"off"` and `"auto"`, the default, leave it off: a browser does not tell a page that a reader runs.
 * @property tabFocusMode Monaco's `tabFocusMode`: Tab and Shift+Tab move focus out of the editor
 *   instead of indenting. `editor.action.toggleTabFocusMode` (Ctrl+M) switches it.
 * @property ariaLabel Monaco's `ariaLabel`: what a screen reader calls the editor, in place of
 *   "Code editor".
 * @property locale The language of the editor's own strings, as a BCP 47 tag (`"pt-BR"`, `"sv"`):
 *   strings registered for it by `registerStrings`, else the editor's own by
 *   `EditorStrings.forLanguageTag`, by the tag, then the tag without its last subtag. `null`, the
 *   default, is US English. The browser's language is not read: a page that wants it passes
 *   `navigator.language`. [ariaLabel] still names the editor.
 * @property glyphMargin Keeps the gutter's lane for glyphs, as Monaco's `glyphMargin`. Off by default,
 *   where Monaco's is on: the lane is then there while something is in it.
 * @property placeholder Shown while the text is empty, as Monaco's `placeholder`.
 * @property readOnlyMessage Shown at the caret when a key is refused in a read-only editor, as Monaco's
 *   `readOnlyMessage`. Null is the editor's own message, and `""` none.
 */
@InternalAardinkApi
@Serializable
public data class WebEditorOptions(
    val language: String = "plaintext",
    val theme: String = "vscode-dark",
    val fontSize: Float = 14f,
    val wordWrap: Boolean = false,
    val readOnly: Boolean = false,
    val showGutter: Boolean = true,
    val showLineNumbers: Boolean = true,
    val showFoldMarkers: Boolean = true,
    val minimap: Boolean = false,
    val stickyScroll: Boolean = false,
    val bracketPairColorization: Boolean = true,
    val highlightCurrentLine: Boolean = true,
    val tabSize: Int = 4,
    val insertSpaces: Boolean = true,
    val renderWhitespace: String = "selection",
    val quickSuggestions: Boolean = false,
    val overviewRuler: Boolean = false,
    val occurrencesHighlight: Boolean = false,
    val linkedEditing: Boolean = false,
    val colorDecorators: Boolean = false,
    val breadcrumbs: Boolean = false,
    val fontLigatures: Boolean = true,
    val semanticHighlighting: Boolean = false,
    val inlayHints: Boolean = false,
    val codeLens: Boolean = false,
    val formatOnType: Boolean = false,
    val lineNumbers: String = "on",
    val rulers: List<Int> = emptyList(),
    val indentGuides: Boolean = false,
    val bracketPairGuides: Boolean = false,
    val cursorStyle: String = "line",
    val cursorBlinking: String = "blink",
    val smoothScrolling: Boolean = false,
    val scrollBeyondLastLine: Boolean = false,
    val wrappingIndent: String = "none",
    val wordWrapColumn: Int? = null,
    val cursorSurroundingLines: Int = 0,
    val dragAndDrop: Boolean = false,
    val fontFamily: String? = null,
    val hoverDelay: Int = 500,
    val hoverHidingDelay: Int = 300,
    val accessibilitySupport: String = "auto",
    val tabFocusMode: Boolean = false,
    val ariaLabel: String? = null,
    val locale: String? = null,
    val glyphMargin: Boolean = false,
    val placeholder: String? = null,
    val readOnlyMessage: String? = null,
)

/**
 * A selection as a web host describes it: Monaco's `Selection`, 1-based. It runs from where it
 * started ([selectionStartLineNumber], [selectionStartColumn]) to where the caret is
 * ([positionLineNumber], [positionColumn]); a caret has both the same.
 */
@InternalAardinkApi
@Serializable
public data class WebSelection(
    val selectionStartLineNumber: Int,
    val selectionStartColumn: Int,
    val positionLineNumber: Int,
    val positionColumn: Int,
)

/** A position as a web host describes it: Monaco's `IPosition`, 1-based. */
@InternalAardinkApi
@Serializable
public data class WebPosition(val lineNumber: Int, val column: Int)

/**
 * A diagnostic as a web host describes it — the shape of a Monaco marker, so hosts moving off
 * Monaco can pass theirs through unchanged, and the shape [AardinkWeb.onDiagnosticsChange]
 * reports the language's own in. Lines and columns are **1-based**, and [endColumn] is
 * **exclusive**. It runs from [line] to [endLineNumber] ([line] when absent); a position past the
 * end of its line is the line's end.
 *
 * @property severity `"error"`, `"warning"`, `"info"` or `"hint"`; anything else is treated as `"info"`.
 * @property code The producer's identifier for this kind of problem, shown after [source].
 * @property codeHref Where [code] is explained (Monaco's `code.target`).
 * @property tags Monaco's `MarkerTag`s: `1` unnecessary (drawn faded), `2` deprecated (struck through).
 */
@InternalAardinkApi
@Serializable
public data class WebDiagnostic(
    val line: Int,
    val startColumn: Int,
    val endColumn: Int,
    val message: String,
    val severity: String = "error",
    val endLineNumber: Int? = null,
    val source: String? = null,
    val code: String? = null,
    val codeHref: String? = null,
    val tags: List<Int>? = null,
    val relatedInformation: List<WebRelatedInformation>? = null,
)

/**
 * Another place that bears on a [WebDiagnostic]: Monaco's `IRelatedInformation`, with its
 * `resource` as a string.
 */
@InternalAardinkApi
@Serializable
public data class WebRelatedInformation(
    val resource: String,
    val message: String,
    val startLineNumber: Int,
    val startColumn: Int,
    val endLineNumber: Int,
    val endColumn: Int,
)

/**
 * A range as a web host describes it: Monaco's `IRange`, 1-based, from [startLineNumber] and
 * [startColumn] to [endLineNumber] and [endColumn], which is **exclusive**. A position past the end
 * of its line is the line's end; one past the last line, the end of the document.
 */
@InternalAardinkApi
@Serializable
public data class WebRange(val startLineNumber: Int, val startColumn: Int, val endLineNumber: Int, val endColumn: Int)

/**
 * An edit as a web host describes it, for [AardinkWeb.executeEdits]: Monaco's
 * `IIdentifiedSingleEditOperation`, replacing [range] with [text]. `null` or `""` deletes the
 * range; an empty range inserts.
 */
@InternalAardinkApi
@Serializable
public data class WebEdit(val range: WebRange, val text: String? = null)

/**
 * A document symbol as a web host describes it: Monaco's `DocumentSymbol`. [kind] is Monaco's
 * `SymbolKind` number (0 `File`, 4 `Class`, 11 `Function`, 17 `Array`, 18 `Object`, 19 `Key`...);
 * [selectionRange], the part that names it, is [range] when absent. The shape of a
 * `provideDocumentSymbols` answer and of `getDocumentSymbols`.
 */
@InternalAardinkApi
@Serializable
public data class WebDocumentSymbol(
    val name: String,
    val kind: Int = 0,
    val range: WebRange,
    val selectionRange: WebRange? = null,
    val detail: String? = null,
    val children: List<WebDocumentSymbol>? = null,
)
