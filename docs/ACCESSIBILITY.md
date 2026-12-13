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

# Accessibility

What the editor gives assistive technology, and the checks by hand that are run before each release.
The plan is `docs/AARDINK_ROADMAP.md` §9.3.

## What the editor does

- **The text.** One semantics node: an editable text holding the 50 lines on each side of the caret,
  with the selection in it, named by `EditorStrings.editorName` ("Code editor"; `ariaLabel` on the
  web). Its state is "Line N of M".
- **The screen-reader mode**, `EditorOptions.accessibilitySupport` (`accessibilitySupport` on the web).
  `Auto` is on while TalkBack explores by touch, and off on the desktop and the web, which cannot tell a
  reader is running: there the host sets `On`. With the mode on:
  - the text node's state adds what the gutter shows on the caret's line: a fold, the problems there;
  - a polite live region says the line arrived at after a jump of more than a line with no edit (Go to
    Line, F8, a definition, Page Down), with its text and its problems;
  - it says the number of problems a second after it changes, and the selected completion while the
    list is up.
- **Tab focus mode**, `EditorOptions.tabFocusMode`, switched by Ctrl+M (Ctrl+Shift+M on macOS): Tab and
  Shift+Tab move focus out of the editor. The switch is announced in any mode.
- **`EditorCommand.AnnounceLineStatus`**, bound to nothing: says the line, the column, a fold and the
  problems, in any mode.
- **Popups** have names ("Suggestions", "Hover", "Parameter hints", ...). Lists have a count and a
  selected row. The symbol picker and the color picker are dialogs. Focus stays in the text.
- **The accessible diff viewer**, `EditorCommand.ShowAccessibleDiffViewer` (on the web,
  `editor.action.accessibleDiffViewer.next` and `.prev` with the mode on). It lists one change at a time
  as lines, each named added, removed or unchanged, and says each line it moves to. Up and Down move a
  line, F7 and Shift+F7 a change, Enter goes to the line and Escape closes it.
- **High contrast.** `EditorThemes.HighContrastDark` and `HighContrastLight` outline the current line,
  the selection and the find matches.

Every string is in `EditorStrings`; a host overrides any of them through `LocalEditorStrings`.

## Checks by hand

Run each before a release, on the sample app (Android, desktop) or the Vite smoke app (web), and write
the date, the versions and the result in the table at the end. A check not run is named as not run in
the changelog.

### Every platform

1. Move into the editor from the control before it. The reader names it ("Code editor") as an editable
   text and reads the line at the caret.
2. Arrow left and right, up and down, and by word. The reader follows the caret by character, word
   and line, and does not read the whole window again at each key.
3. Type a character, delete one. The reader says what was typed or deleted, once.
4. Go to Line (Ctrl+G) to a line far away. The live region says "Line N: text", once.
5. Fold a block above the caret, put the caret on the fold. Its state says "folded, N lines".
6. Make an error, wait a second. The problem count is said once. F8 to it: the line and the error are said.
7. Ctrl+Space. The list is named "Suggestions" with its count; Down says the selected item; Escape
   closes it and the reader is back in the text.
8. Ctrl+M, then Tab. The switch is announced, and Tab leaves the editor for the next control. Shift+Tab
   comes back. Ctrl+M again: Tab indents.
9. In a diff editor, open the accessible diff viewer. Each line is said with its kind and number; F7
   moves to the next change; Enter goes to the line in the text; Escape closes it.
10. With a high-contrast theme, the current line, the selection and the find matches have outlines.

### Per platform

| Platform | Reader | Notes |
| --- | --- | --- |
| Android | TalkBack | `Auto` turns the mode on with touch exploration; check it is off with TalkBack off |
| Windows desktop | NVDA | Set `accessibilitySupport = On` in the sample |
| Windows, Chrome | NVDA | The Vite smoke app with `accessibilitySupport: 'on'`. Watch questions 2, 3 and 5 of `docs/spikes/0.14-web-accessibility.md`: whether the caret is followed in Compose's input element, and whether an announcement written to a live region's label is spoken |
| macOS desktop | VoiceOver | Ctrl+M is Ctrl+Shift+M |
| macOS, Safari | VoiceOver | As for Chrome |

### Record

| Release | Platform | Reader and version | Date | Result |
| --- | --- | --- | --- | --- |
| 0.14 | Android | TalkBack | | Not run |
| 0.14 | Windows desktop | NVDA | | Not run |
| 0.14 | Windows, Chrome | NVDA | | Not run |
| 0.14 | macOS desktop | VoiceOver | | Not run |
| 0.14 | macOS, Safari | VoiceOver | | Not run |
