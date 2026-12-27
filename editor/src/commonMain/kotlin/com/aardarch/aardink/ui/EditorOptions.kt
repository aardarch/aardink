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
package com.aardarch.aardink.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.TextUnit
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.core.LineEnding

/**
 * How [CodeEditorLayout] looks and behaves. One object instead of a parameter per switch, so a new
 * switch does not change the composable's signature; change one with `copy`.
 *
 * The defaults follow VS Code's, except where a phone screen argues otherwise (noted per option).
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @property readOnly The text can be selected, searched and copied, but not changed.
 * @property softWrap Long lines wrap at the editor's width instead of scrolling sideways.
 * @property showGutter The column left of the text with line numbers, fold triangles, diagnostic
 *   dots and diff bars. The four switches after it pick its lanes.
 * @property showLineNumbers Line numbers in the gutter.
 * @property showFoldMarkers Fold triangles in the gutter.
 * @property showDiagnosticAnnotations A dot per line with a diagnostic, in the gutter.
 * @property showDiffMarkers A bar per line changed since the diff baseline, in the gutter.
 * @property highlightCurrentLine The caret's line gets `EditorTheme.lineHighlight` behind it while
 *   nothing is selected.
 * @property matchBrackets A box around the bracket that matches the one at the caret.
 * @property bracketPairColorization Brackets coloured by nesting depth, from
 *   `EditorTheme.bracketPairColors`.
 * @property stickyScroll The first lines of the blocks the top line is inside stay pinned at the
 *   top while scrolling. Off by default: on a phone the pinned lines take room the code needs.
 * @property showMinimap A zoomed-out map of the whole document at the right edge. Off by default.
 * @property tabSize Columns a tab and an indentation step are wide.
 * @property insertSpaces Tab and indentation insert spaces ([tabSize] of them) rather than a tab.
 * @property renderWhitespace Which spaces and tabs are drawn, as faint dots and arrows in
 *   `EditorTheme.whitespaceColor`. VS Code's default: those inside a selection.
 * @property quickSuggestions Typing a letter in code (not in a string or a comment) opens the
 *   completion list when the language service has items, as Monaco's `quickSuggestions`. Off by
 *   default, as in 0.6: the list opens on trigger characters and Ctrl+Space, and letters refresh it.
 * @property eol The line ending Enter, typing and pasting insert. Null, the default, keeps the
 *   document's own ([com.aardarch.aardink.core.CodeDocument.eol], from its first line break), so a
 *   CR LF file stays CR LF. The text already in the document is never converted.
 * @property breadcrumbs A row above the text with the path of document symbols the caret is in
 *   (`html › body › div`), from the language service's `documentSymbols`; a tap on one selects
 *   it. Off by default.
 * @property overviewRuler A narrow strip at the right edge that maps the whole document: marks
 *   where its diagnostics, find matches, selections, changed lines and the host's decorations
 *   (their `overviewRulerColor`) are; a click scrolls there. The scrollbar is drawn over it, as in
 *   VS Code. Off by default.
 * @property occurrencesHighlight While the caret rests on a symbol, its other occurrences are
 *   highlighted: those the language service's `documentHighlights` gives, or else the other
 *   occurrences of the word as a whole word. Off by default.
 * @property linkedEditing Typing in a range the language service links to others (an XML or HTML
 *   element's name, in its opening and closing tags) changes them all, as VS Code's
 *   `editor.linkedEditing`. Off by default.
 * @property colorDecorators The colours the language service finds in the text (`documentColors`:
 *   hex colours in the built-in XML, JSON, TOML and CSS) get a swatch, a bar in the colour under
 *   their text. Its picker opens from the hover, the touch menu, or
 *   [EditorCommand.ShowColorPicker][com.aardarch.aardink.core.EditorCommand.ShowColorPicker] with
 *   the caret in the colour, and writes the new colour back. Off by default.
 * @property keyBindings The host's keys for commands, before the editor's own
 *   ([EditorKeyBindings.Default]): a binding here wins over one of the editor's for the same keys,
 *   and one with a null command removes the editor's. Moving Select All Occurrences to
 *   Ctrl+Shift+D and freeing Ctrl+L, say:
 *   `listOf(EditorKeyBinding(KeyChord(Key.D, ctrlCmd = true, shift = true), EditorCommand.SelectAllOccurrences),
 *   EditorKeyBinding(KeyChord(Key.L, ctrlCmd = true), null))`. These bind the editor's commands;
 *   a host's own actions (Ctrl+S to save) belong in its own key handling.
 * @property fontSize The text's size, over [LocalEditorTypography]'s; unspecified, the default,
 *   keeps the typography's. With `CodeEditorLayout(onFontSizeChange)` the host owns it: zooming
 *   asks for a new size there.
 * @property lineHeight The height of a row of text; unspecified, the default, scales the
 *   typography's with [fontSize].
 * @property pinchToZoom Two fingers pinching the text, Ctrl+wheel (Cmd+wheel on macOS), Ctrl+=,
 *   Ctrl+- and Ctrl+0 change the font size, from 6 to 72 sp. Without `onFontSizeChange` the
 *   editor keeps the size itself. Off by default; with `onFontSizeChange` given, zooming is on
 *   whatever this says.
 * @property fontLigatures The font's ligatures (`->` drawn as one arrow, in fonts that have them).
 *   On by default, as text has always been drawn; off draws every character on its own.
 * @property semanticHighlighting What the language service's `semanticTokens` say about the text is
 *   coloured over its syntax colours, and asked for after each pause in typing. A token the theme
 *   has no colour for keeps its syntax colour. Off by default, and nothing is asked for while off.
 * @property inlayHints The language service's `inlayHints` are shown among the characters, in faint
 *   text that is not part of the document, for the lines around the view: asked for after each
 *   pause in typing, and in scrolling past them. Off by default, and nothing is asked for while off.
 * @property codeLens The language service's `codeLenses` are shown in a row above their lines, each
 *   a click or a tap away from what it does, and asked for after each pause in typing. The row is
 *   not part of the document: a caret passes over it. Off by default, and nothing is asked for
 *   while off.
 * @property formatOnType Typing one of the language service's `formatOnTypeCharacters` (a `}`, a
 *   `;`, Enter) with a single caret asks its `formatOnType` to tidy the text around it, as VS
 *   Code's `editor.formatOnType`. The answer is applied as an undo step of its own, so undo takes
 *   it back and keeps what was typed, and only if nothing was typed while it was being worked
 *   out. Off by default, and nothing is asked for while off.
 * @property lineNumbers How the gutter numbers lines, with [showLineNumbers] on, as VS Code's
 *   `editor.lineNumbers`: [LineNumberStyle.Absolute], the default, or counted from the caret's line,
 *   or every tenth line.
 * @property cursorStyle The caret's shape, as VS Code's `editor.cursorStyle`; a line, the default.
 * @property cursorBlinking How the caret blinks while the editor has focus, as VS Code's
 *   `editor.cursorBlinking`; [CursorBlinking.Blink], the default, as it always has.
 * @property indentGuides A faint line down each level of indentation, the one of the block holding
 *   the caret stronger, as VS Code's `editor.guides.indentation` with `highlightActiveIndentation`.
 *   A blank line takes its neighbours' levels. Off by default.
 * @property bracketPairGuides A line down the lines between a bracket pair that opens and closes
 *   on different lines, in the pair's colour from `EditorTheme.bracketPairColors`, as VS Code's
 *   `editor.guides.bracketPairs`. Pairs are found within 500 lines of those on screen. Off by default.
 * @property rulers Columns to draw a vertical line at, as VS Code's `editor.rulers`: `listOf(80, 120)`.
 *   None by default.
 * @property scrollBeyondLastLine The view scrolls on until the last line is at its top, as VS Code's
 *   `editor.scrollBeyondLastLine`. Off by default, where VS Code's is on: the editor has always
 *   stopped at the last line.
 * @property cursorSurroundingLines How many lines the editor keeps between the caret and the top or
 *   bottom of the view when it scrolls to the caret, as VS Code's `editor.cursorSurroundingLines`;
 *   at most half the view. 0, the default, keeps one, as it always has.
 * @property smoothScrolling The scrolls the editor makes itself, to keep the caret in view (arrow
 *   keys, Page Up and Down, Go to Line), are animated, as VS Code's `editor.smoothScrolling`. A
 *   wheel, a touch and a fling scroll as the platform does. Off by default.
 * @property wrappingIndent Where a wrapped line's later rows start, with [softWrap] on, as VS Code's
 *   `editor.wrappingIndent`: at the left edge ([WrappingIndent.None], the default, as the editor has
 *   always wrapped), under the line's text, or one or two indents further in. An indent that would
 *   leave less than half the width for text falls back to none.
 * @property wordWrapColumn With [softWrap] on, lines wrap at this column, or at the edge of the view
 *   if that comes first, as VS Code's `wordWrap: 'bounded'` with `editor.wordWrapColumn`. Null, the
 *   default, wraps at the edge.
 * @property dragAndDrop A selection pressed with the mouse and dragged moves its text to where it is
 *   let go, and Ctrl (Alt on macOS) held at that moment copies it, as VS Code's
 *   `editor.dragAndDrop`; one undo step, with the text selected where it went. A press in a selection
 *   that does not move places the caret, as a click does. Not with touch, nor read-only. Off by
 *   default, where VS Code's is on.
 * @property hoverDelayMs How long the mouse rests on the text before its hover card (diagnostics,
 *   documentation, decorations' messages) shows, as VS Code's `editor.hover.delay`. 500 ms by
 *   default, as it always has been, where VS Code's is 300.
 * @property hoverHidingDelayMs How long the hover card outlasts a mouse that moved off what it is
 *   about, so the mouse can cross to the card for a link or a Quick Fix, as Monaco's
 *   `hover.hidingDelay`. 300 ms by default.
 * @property accessibilitySupport The screen-reader mode, as Monaco's `accessibilitySupport`. With it
 *   on, the editor announces through a polite live region what a reader would not otherwise hear: a
 *   jump to another line, the number of problems when it changes, the selected completion, tab
 *   focus mode; and the text says the gutter's status of the caret's line (folded, a problem).
 *   [AccessibilitySupport.Auto], the default, is on while the platform says a reader runs, which only
 *   Android does (TalkBack's touch exploration); on the desktop and the web it is off unless a host
 *   asks. Off, the semantics are those of 0.13.
 * @property tabFocusMode Tab and Shift+Tab move focus out of the editor instead of indenting, as VS
 *   Code's tab focus mode, so a keyboard is never trapped in it (WCAG 2.1.2).
 *   [EditorCommand.ToggleTabFocusMode] (Ctrl+M, Ctrl+Shift+M on macOS) switches it while the editor
 *   runs; this sets where it starts, and a new value given later replaces the switched one. Off by
 *   default.
 * @property placeholder What an empty document shows in place of text, faintly, as Monaco's
 *   `placeholder`: a hint of what to write. It is not text: nothing selects, copies or reads it.
 *   Null, the default, shows nothing.
 * @property readOnlyMessage What a read-only editor says at the caret when typing, deleting or pasting is
 *   refused, as Monaco's `readOnlyMessage`. Null, the default, says
 *   [EditorStrings.readOnlyMessage]; an empty one says nothing.
 */
@Immutable
public data class EditorOptions(
    val readOnly: Boolean = false,
    val softWrap: Boolean = false,
    val showGutter: Boolean = true,
    val showLineNumbers: Boolean = true,
    val showFoldMarkers: Boolean = true,
    val showDiagnosticAnnotations: Boolean = true,
    val showDiffMarkers: Boolean = true,
    val highlightCurrentLine: Boolean = true,
    val matchBrackets: Boolean = true,
    val bracketPairColorization: Boolean = true,
    val stickyScroll: Boolean = false,
    val showMinimap: Boolean = false,
    val tabSize: Int = 4,
    val insertSpaces: Boolean = true,
    val renderWhitespace: RenderWhitespace = RenderWhitespace.Selection,
    val eol: LineEnding? = null,
    val quickSuggestions: Boolean = false,
    val breadcrumbs: Boolean = false,
    val overviewRuler: Boolean = false,
    val occurrencesHighlight: Boolean = false,
    val linkedEditing: Boolean = false,
    val colorDecorators: Boolean = false,
    val keyBindings: List<EditorKeyBinding> = emptyList(),
    val fontSize: TextUnit = TextUnit.Unspecified,
    val lineHeight: TextUnit = TextUnit.Unspecified,
    val pinchToZoom: Boolean = false,
    val fontLigatures: Boolean = true,
    val semanticHighlighting: Boolean = false,
    val inlayHints: Boolean = false,
    val codeLens: Boolean = false,
    val formatOnType: Boolean = false,
    val lineNumbers: LineNumberStyle = LineNumberStyle.Absolute,
    val cursorStyle: CursorStyle = CursorStyle.Line,
    val cursorBlinking: CursorBlinking = CursorBlinking.Blink,
    val indentGuides: Boolean = false,
    val bracketPairGuides: Boolean = false,
    val rulers: List<Int> = emptyList(),
    val scrollBeyondLastLine: Boolean = false,
    val cursorSurroundingLines: Int = 0,
    val smoothScrolling: Boolean = false,
    val wrappingIndent: WrappingIndent = WrappingIndent.None,
    val wordWrapColumn: Int? = null,
    val dragAndDrop: Boolean = false,
    val hoverDelayMs: Long = 500,
    val hoverHidingDelayMs: Long = 300,
    val accessibilitySupport: AccessibilitySupport = AccessibilitySupport.Auto,
    val tabFocusMode: Boolean = false,
    val placeholder: String? = null,
    val readOnlyMessage: String? = null,
) {
    init {
        require(tabSize in 1..16) { "tabSize must be 1..16, was $tabSize" }
        require(wordWrapColumn == null || wordWrapColumn > 0) { "wordWrapColumn must be positive, was $wordWrapColumn" }
        require(cursorSurroundingLines >= 0) { "cursorSurroundingLines must not be negative, was $cursorSurroundingLines" }
        require(hoverDelayMs >= 0) { "hoverDelayMs must not be negative, was $hoverDelayMs" }
        require(hoverHidingDelayMs >= 0) { "hoverHidingDelayMs must not be negative, was $hoverHidingDelayMs" }
    }
}

/**
 * The screen-reader mode, [EditorOptions.accessibilitySupport]; Monaco's `accessibilitySupport` values.
 *
 * Closed: no member is added without a deprecation cycle.
 */
public enum class AccessibilitySupport {
    /** On while the platform says a screen reader runs: on Android, while TalkBack explores by touch. */
    Auto,

    /** On, whether or not a reader runs. */
    On,

    /** Off: the semantics are those of a sighted user's editor. */
    Off,
}

/**
 * How [EditorOptions.lineNumbers] numbers the gutter's lines; VS Code's `editor.lineNumbers` values.
 *
 * Closed: no member is added without a deprecation cycle.
 */
public enum class LineNumberStyle {
    /** Each line's own number. */
    Absolute,

    /** The caret's line its own number, every other line how far it is from it. */
    Relative,

    /** Every tenth line's number, and the caret's line's. */
    Interval,
}

/**
 * The caret's shape, [EditorOptions.cursorStyle]; VS Code's `editor.cursorStyle` values.
 *
 * Closed: no member is added without a deprecation cycle.
 */
public enum class CursorStyle {
    /** A bar 2 dp wide in front of the character. */
    Line,

    /** The character's box, filled at half strength so the character shows through. */
    Block,

    /** A bar 2 dp high under the character. */
    Underline,

    /** A bar 1 dp wide in front of the character. */
    LineThin,

    /** The outline of the character's box. */
    BlockOutline,

    /** A bar 1 dp high under the character. */
    UnderlineThin,
}

/**
 * How the caret blinks, [EditorOptions.cursorBlinking]; a subset of VS Code's `editor.cursorBlinking`.
 *
 * Closed: no member is added without a deprecation cycle.
 */
public enum class CursorBlinking {
    /** On and off, half a second each. */
    Blink,

    /** Fading out and in, on the same beat. */
    Smooth,

    /** Never: always shown while the editor has focus. */
    Solid,
}

/**
 * Where a wrapped line's later rows start, [EditorOptions.wrappingIndent]; VS Code's `editor.wrappingIndent` values.
 *
 * Closed: no member is added without a deprecation cycle.
 */
public enum class WrappingIndent {
    /** At the left edge. */
    None,

    /** Under the line's first character. */
    Same,

    /** One indent further in than the line. */
    Indent,

    /** Two indents further in than the line. */
    DeepIndent,
}

/**
 * Which whitespace [EditorOptions.renderWhitespace] draws; the values of VS Code's setting.
 *
 * Closed: no member is added without a deprecation cycle.
 */
public enum class RenderWhitespace {
    /** None. */
    None,

    /** All but a single space between two words. */
    Boundary,

    /** Only inside a selection. */
    Selection,

    /** Only after a line's last non-whitespace character, or all of a blank line's. */
    Trailing,

    /** Every space and tab. */
    All,
}
