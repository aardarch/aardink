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

# Migrating from Aardink 0.14 to 0.15

[AARDINK_ROADMAP.md](AARDINK_ROADMAP.md) has the plan for 0.15 in §9.4, the API ledger in §20,
and what was built where it differs in §20.1. [I18N.md](I18N.md) is the guide to languages.

0.15 is about languages. An app that provides no strings and sets no `locale` sees US English, as
in 0.14. Three things can change for it without asking:

- a code line that starts with Hebrew or Arabic letters;
- the replace row, where the buttons' labels are long;
- anything shown under a right-to-left layout direction.

## At a glance

| Change | Who it reaches | What to do |
| --- | --- | --- |
| `WebEditorOptions` gains `locale` | Kotlin code that constructs `WebEditorOptions` | Recompile |
| Under a right-to-left layout direction, the code stays left to right and the chrome mirrors | Hosts that give the editor `LayoutDirection.Rtl`, and their screenshot tests | Record the screenshots again: [Right to left](#right-to-left) |
| Every line of code is a left-to-right paragraph | Text whose lines start with a right-to-left letter, in any host | Nothing, or record such screenshots again: [Lines that start right to left](#lines-that-start-right-to-left) |
| The replace row puts its buttons under the field when their labels leave the field less than 40 % of the row | Hosts with long replace labels (their own, or Portuguese at phone width) | Nothing, or record the screenshots again: [The replace row](#the-replace-row) |
| Documentation paragraphs take their direction from their first letter | Documentation from a language service that starts with a right-to-left letter | Nothing |

New, and breaking nothing:

- `EditorStrings.forLanguageTag`, `availableLanguageTags` and `fromJson`;
- `JsonEditorStrings`;
- British English, Brazilian Portuguese and Swedish;
- on the web, `locale` and `registerStrings`.

## Choosing a language

Nothing changes until a host asks for a language:

```kotlin
CompositionLocalProvider(LocalEditorStrings provides EditorStrings.forLanguageTag(userTag)) {
    CodeEditorLayout(state)
}
```

```js
const editor = await createEditor(container, undefined, { value, locale: navigator.language });
```

A subclass of `EditorStrings` written for 0.14 still works as it is. A host that wrote a table of its
own for British English, Portuguese or Swedish can drop it for the editor's, or keep it. To change a
few strings over one of the editor's languages, see [I18N.md](I18N.md#changing-a-few-strings).

## Right to left

Before 0.15 the editor laid out each line of code as a right-to-left paragraph when the host gave it
`LayoutDirection.Rtl`:

- `fun main() {` drew as `} ()fun main`;
- indents moved;
- a code block's lines went to the right edge.

The code is now left to right in every locale: its text, gutter, minimap, ruler, sticky scroll, a
diff's two sides, and code blocks. The chrome follows the host's direction:

- the find panel, the dialogs, the problem tooltip, the toolbar and the breadcrumbs;
- the context and touch menus;
- the popups' rows. A completion's documentation pane opens on the left of the list.

A screenshot test under `LayoutDirection.Rtl` records its baselines again. A host that wants the
chrome left to right too gives the editor `LayoutDirection.Ltr`.

## Lines that start right to left

A line of code was laid out by its first letter: one that started with Hebrew or Arabic became a
right-to-left paragraph, in any host. Every line is now a left-to-right paragraph, as code editors
show code. Right-to-left text inside the line keeps Unicode's order within it:

- a string literal reads as it did;
- a line such as `שלום = 1` shows as `1 = שלום`.

Screenshot tests of such lines record their baselines again.

## The replace row

The find panel's replace row kept "Replace" and "All" on the field's line whatever their length. A
long label pressed the field to a sliver, or clipped. Now each label is one line, cut with an
ellipsis at half the row, and its full text stays available to a screen reader. When the buttons
would leave the field less than 40 % of the row, they move to a line of their own under the field.

US English keeps one line at a phone's width (360 dp). Portuguese ("Substituir tudo") stacks there.
A UI test that finds the buttons beside the field, with a long label of the host's own, finds them
under it now.

## The web

`locale` is an option of the editor and the diff editor, `null` (US English) by default, changed by
`updateOptions`. `registerStrings(tag, strings)` adds a table in the JSON form for a tag and returns a
disposable ([I18N.md](I18N.md#from-javascript)). Kotlin code that builds `WebEditorOptions` recompiles.
`ariaLabel` still names the editor, now over the chosen language rather than over US English.
