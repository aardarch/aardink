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

# Migrating from Aardink 0.16 to 0.17

0.17 lets a host draw in the editor and hear from it: view zones, widgets, glyphs in the gutter, pointer,
key and paste events, a command palette, and one document in two editors. It removes what 0.16
deprecated. [AARDINK_ROADMAP.md](AARDINK_ROADMAP.md) has the API ledger in §22.

## At a glance

| Change | Who it reaches | What to do |
| --- | --- | --- |
| `HoverDocPopup`, `SignatureHelpPopup`, `CodeActionMenu` and `EditorAttributionBadge` are removed | Code that shows one | Copy its source from 0.16: [Removed composables](#removed-composables) |
| The aliases under `languages.internal` are removed | Code that has not changed its imports since 0.15 | Import from `languages.builtin`: [Built-in languages](#built-in-languages) |
| F1 and Ctrl/Cmd+Shift+P open a command palette | Apps and pages with something of their own on those keys | Bind the key yourself: [The command palette](#the-command-palette) |
| Keys that were fixed are in `EditorKeyBindings.Default` | Code that lists or filters that table | Nothing, unless a test counts it: [Keys that moved](#keys-that-moved) |
| A read-only editor says why a key did nothing | Every read-only editor | Set `readOnlyMessage` to your own words, or to `""` for none: [Read-only editors](#read-only-editors) |
| Web: a model that another editor shows can be shown again | Pages that caught the error | Remove the `catch`: [Two editors on one model](#two-editors-on-one-model) |
| Web: some actions' labels changed, and follow `locale` | Pages that show or compare `getAction(id).label` | Compare ids: [Action labels](#action-labels) |
| `EditorCommand`, `EditorOptions`, `DecorationStyle` and `CodeEditorLayout` grew | Code that passes their parameters by position, or a `when` over `EditorCommand` with no `else` | Name the arguments, add the `else`: [What grew](#what-grew) |

## Removed composables

`CodeEditorLayout` shows popups of its own, and these four did not match them. If you show one yourself,
copy its source from the
[`v0.16.0` tag](https://github.com/aardarch/aardink/tree/v0.16.0/editor/src/commonMain/kotlin/com/aardarch/aardink/ui).

## Built-in languages

```kotlin
// Until 0.16
import com.aardarch.aardink.languages.internal.kotlin.KotlinTokenizer

// 0.17
import com.aardarch.aardink.languages.builtin.KotlinTokenizer
```

[MIGRATION_0.16.md](MIGRATION_0.16.md#built-in-languages) lists all 17.

## The command palette

F1 and Ctrl/Cmd+Shift+P list every command that can run now, with its key. To keep a key for yourself,
bind it: a host's bindings come before the editor's.

```kotlin
EditorOptions(
    keyBindings = listOf(
        EditorKeyBinding(KeyChord(Key.F1), EditorCommand.ShowHover),
    ),
)
```

For a key that runs something of your own, take it in `CodeEditorLayout(onEditorKeyEvent)`, which hears of a
key before the editor does. On the web, use `editor.addCommand('F1', showHelp)`.

Your own entries go in the palette with `CodeEditorLayout(commandPaletteItems)`. On the web, the actions of
`addAction` are in it from this version on.

Firefox opens a private window on Ctrl+Shift+P, so tell its users about F1.

## Keys that moved

Moving, copying and deleting lines, deleting a word, adding a caret above or below, adding the next
occurrence, selecting all, and finding the next and previous match were fixed keys. They are now commands in
`EditorKeyBindings.Default`, so you can bind them to other keys. The keys themselves are the same.

One detail differs: Ctrl/Cmd+D is now always the editor's, also when there is no next occurrence to add.

## Read-only editors

Typing, deleting or pasting in a read-only editor now shows a message at the caret, and announces it in the
screen-reader mode. The words are `EditorStrings.readOnlyMessage`; `EditorOptions(readOnlyMessage = …)` gives
one editor its own, and `""` shows none. On the web the option has the same name.

## Two editors on one model

```ts
// 0.16: threw, as `left` shows the model
// 0.17: both show it, with one text and one undo history
const right = await createEditor(container, undefined, { model: left.getModel() });
```

`editor.setModel(model)` does the same. It still throws for a disposed model.

## Action labels

`getAction(id).label` comes from the table the palette uses, in the editor's `locale`. In English, these
changed:

| Id | 0.16 | 0.17 |
| --- | --- | --- |
| `editor.action.quickFix` | Quick Fix... | Quick Fix… |
| `editor.action.goToReferences` | Go to References | Find References |
| `editor.action.referenceSearch.trigger` | Peek References | Find References |
| `workbench.action.findInFiles` | Search: Find in Files | Find in Files |
| `editor.action.gotoLine` | Go to Line/Column... | Go to Line… |
| `editor.action.quickOutline` | Go to Symbol... | Go to Symbol… |
| `editor.action.selectHighlights` | Select All Occurrences of Find Match | Select All Occurrences |
| `editor.action.moveSelectionToNextFindMatch` | Move Last Selection to Next Find Match | Move Last Selection to Next Occurrence |
| A diff editor's next and previous difference | Go to Next Difference, Go to Previous Difference | Go to Next Change, Go to Previous Change |

## What grew

New parameters have defaults and come last. Code that names its arguments compiles as it is.

- `CodeEditorLayout`: `commandPaletteItems`, `widgets`, `onGutterClick`, `onPointerEvent`,
  `onEditorKeyEvent`, `onPaste`.
- `EditorOptions`: `placeholder`, `readOnlyMessage`.
- `DecorationStyle`: `gutterGlyph`.
- `EditorCommand`: `MoveLines`, `CopyLines`, `DeleteLines`, `DeleteWord`, `AddCursor`, `AddNextOccurrence`,
  `SelectAll`, `Indent`, `Outdent`, `FindNext`, `FindPrevious`, `ShowCommandPalette`.
- `EditorStrings`: `commandLabel(command)`, a property for each command's label, the palette's own strings
  and `readOnlyMessage`. A table of your own shows these in English until you add them;
  [`docs/i18n/en-US.json`](i18n/en-US.json) has them all.

Libraries built against 0.16 must be rebuilt, as for any minor version.

## New: a host's own content

View zones, widgets and split views are [experimental](API_STABILITY.md), so they need an opt-in.

```kotlin
@OptIn(ExperimentalAardinkApi::class)
@Composable
fun Review(state: CodeEditorState) {
    val widgets = rememberEditorWidgets()
    LaunchedEffect(state) {
        // Rows of its own below the line, as high as the content.
        widgets.addViewZone(state.document.lineStart(11)) { CommentThread() }
    }
    CodeEditorLayout(state = state, widgets = widgets)
}
```

`addContentWidget` puts a composable over the text at an offset, and `addOverlayWidget` in a corner. Each
returns an `EditorWidget`, whose `remove()` takes it away.

A second editor on the same document:

```kotlin
val second = remember(state) { state.createView() }
DisposableEffect(second) { onDispose { second.closeView() } }
Row {
    CodeEditorLayout(state = state, foldState = remember { FoldState() }, modifier = Modifier.weight(1f))
    CodeEditorLayout(state = second, foldState = remember { FoldState() }, modifier = Modifier.weight(1f))
}
```

A breakpoint in the gutter is a decoration, so it moves with its line:

```kotlin
state.setDecorations("breakpoints", listOf(Decoration(range, DecorationStyle(gutterGlyph = GutterGlyph(icon)))))
CodeEditorLayout(
    state = state,
    // Lines count from 0. True keeps the click from the editor.
    onGutterClick = { line, part -> (part == GutterPart.Glyph).also { if (it) toggleBreakpoint(line) } },
)
```

[WEB_INTEGRATION.md](WEB_INTEGRATION.md#your-own-elements-in-the-editor) has the same for the web.

### What they do not do yet

- The diff editor takes no zones or widgets.
- `CodeEditorState.loadText` drops zones and content widgets, as it drops decorations. On the web they stay after
  `setValue`, and zones go when `setModel` shows another model.
- Edits made while no layout shows the document are not followed, so a zone may then be on the wrong line.
- Only Tab, in tab focus mode, moves the focus from the text into a zone. A click always does.
- Typing in a zone that is scrolled out of view does not scroll back to it.
- The minimap's slider counts rows, not pixels, so tall zones put it slightly off.
- An editor as tall as its text estimates a zone's height until the zone has been measured.
