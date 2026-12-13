<!--
  Copyright 2026 Aardarch

  Licensed under the Apache License, Version 2.0 (the "License");
  you may not use this file except in compliance with the License.
  You may obtain a copy of the License at

      https://www.apache.org/licenses/LICENSE-2.0

  Unless required by applicable law or agreed to in writing, software
  distributed under the License is distributed on an "AS IS" BASIS,
  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
  See the License for the specific language governing permissions and
  limitations under the License.
-->

# Migrating from Aardink 0.13 to 0.14

[AARDINK_ROADMAP.md](AARDINK_ROADMAP.md) §9.3 has the plan for 0.14, §19 the API ledger and §19.1 what
was built where it differs. [ACCESSIBILITY.md](ACCESSIBILITY.md) says what the editor gives a screen
reader.

0.14 is about accessibility and the string table. An app that sets no new option sees two spellings
change and Ctrl+M bound; with a high-contrast theme, outlines. What can break an upgrade is in the
table, and the sections after it give the details.

## At a glance

| Change | Who it reaches | What to do |
| --- | --- | --- |
| `EditorOptions` gains `accessibilitySupport` and `tabFocusMode`; `ChromeColors` gains four borders | Code compiled against 0.13 | Recompile |
| `EditorCommand` gains `ToggleTabFocusMode`, `AnnounceLineStatus` and `ShowAccessibleDiffViewer` | Hosts with an exhaustive `when` over `EditorCommand` | Add the branches: [New commands](#new-commands) |
| Ctrl+M (Ctrl+Shift+M on macOS) toggles tab focus mode | Hosts and pages that had the key | Unbind it: [Ctrl+M](#ctrlm) |
| The high-contrast themes draw outlines | Hosts using `EditorThemes.HighContrastDark` or `HighContrastLight`, and screenshot tests of them | Record the screenshots again: [High contrast](#high-contrast) |
| "Colour" and "Pick colour…" are "Color" and "Pick color…"; the touch toolbar's "Select all" is "Select All" | Hosts that show the touch toolbar or the hover card's color, and UI tests that find them by text | Find by the new text, or override the strings: [Strings](#strings) |
| `accessibleDiffViewer.next` and `.prev` open the viewer on the web with the mode on | Pages that set `accessibilitySupport: 'on'` and trigger the ids | Nothing, or trigger `workbench.action.compareEditor.nextChange` for the move alone: [The diff viewer on the web](#the-diff-viewer-on-the-web) |
| The text node's state with the mode on | UI tests that read the node with `accessibilitySupport = On` | Expect the line status after "Line N of M": [The text node](#the-text-node) |

## New commands

```kotlin
when (command) {
    // ...
    EditorCommand.ToggleTabFocusMode,
    EditorCommand.AnnounceLineStatus,
    EditorCommand.ShowAccessibleDiffViewer -> state.execute(command)
}
```

`ShowAccessibleDiffViewer` does something only in a `CodeDiffEditorLayout`; `availableCommands` says when.

## Ctrl+M

`EditorKeyBindings.Default` binds Ctrl+M (Ctrl+Shift+M on macOS) to `ToggleTabFocusMode`, as VS Code
and Monaco do. Without a way out by the keyboard the editor is a keyboard trap. A host that needs the
key removes the binding and offers the mode another way, with `EditorOptions(tabFocusMode = true)` or
its own key:

```kotlin
EditorOptions(
    // On macOS the chord is KeyChord(Key.M, winCtrl = true, shift = true).
    keyBindings = listOf(EditorKeyBinding(KeyChord(Key.M, ctrlCmd = true), null)),
)
```

## High contrast

`HighContrastDark` and `HighContrastLight` no longer fill the current line or the find matches: they
outline them, as VS Code's high-contrast themes do, and outline the selection over its fill. A
screenshot test of either records its baselines again. A theme of your own gets outlines by setting
`ChromeColors.lineHighlightBorder`, `selectionBorder`, `findMatchBorder` and `findMatchHighlightBorder`,
or from VS Code theme JSON with `editor.lineHighlightBorder`, `editor.selectionHighlightBorder`,
`editor.findMatchBorder` and `editor.findMatchHighlightBorder`. They are unset by default, and nothing is
drawn then.

## Strings

Every string the editor shows or says is in `EditorStrings`, in US English. To change one, subclass it
and provide it:

```kotlin
object BritishStrings : EditorStrings() {
    override val color = "Colour"
    override val pickColor = "Pick colour…"
}

CompositionLocalProvider(LocalEditorStrings provides BritishStrings) {
    CodeEditorLayout(state = state)
}
```

A string a later version adds reaches the subclass in English. The editor does not read the system's
locale; other languages are 0.15's.

## The diff viewer on the web

In 0.12 and 0.13, `editor.action.accessibleDiffViewer.next` and `.prev` moved to the next and previous
change. With `accessibilitySupport: 'on'` they now also open the accessible diff viewer there, as in
Monaco. With the mode off, the default, they do as before. A page that wants only the move with the mode
on triggers `workbench.action.compareEditor.nextChange` and `.previousChange`, which still move alone.

## The text node

With the mode off, the default on the desktop and the web, the text node's semantics are as in 0.13.
With `accessibilitySupport = AccessibilitySupport.On` its state description is "Line N of M" followed by
what the gutter shows on the caret's line ("folded, 12 lines", "error: …"), joined with commas, and the
layout holds a live region (test tag `EditorTestTags.ANNOUNCEMENTS`).
