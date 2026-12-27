# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

<!-- Release workflow:
  Day-to-day:
    Add entries under [Unreleased] in your PR. You can run ./update-changelog.ps1
    on main to auto-classify commits since the last tag into the right sections.

  Cutting a release:
    1. ./create-release.ps1            # bumps gradle.properties VERSION_NAME,
                                       # cuts [Unreleased] -> [X.Y.Z] - YYYY-MM-DD,
                                       # commits, and creates an annotated tag.
    2. git show vX.Y.Z                 # review the staged commit and tag.
    3. ./release.ps1                   # pushes main + tag, triggering CI publish.

  CI (.github/workflows/release.yml) verifies the tag matches VERSION_NAME, publishes
  to Maven Central, then extracts this matching ## [X.Y.Z] section to create the
  GitHub Release. It will fail if no matching section exists. -->

<!-- Commit prefix → Changelog heading (1:1 mapping)

  feat:        → Added        New features
  refactor:    → Changed      Changes to existing functionality
  deprecated:  → Deprecated   Soon-to-be removed features
  removed:     → Removed      Now removed features
  fix:         → Fixed        Bug fixes
  security:    → Security     Vulnerability fixes
  chore:       → (omitted)    Maintenance, tooling, config
  docs:        → (omitted)    Documentation-only changes

  Append ! for breaking changes: feat!:, fix!:, removed!: etc. -->

## [Unreleased]

### Added

- View zones, content widgets and overlay widgets: a host's composables in rows between the lines, over the text at an offset, or in a corner (`EditorWidgets`, `rememberEditorWidgets()`, `CodeEditorLayout(widgets)`). Experimental. In the npm package: `changeViewZones`, `addContentWidget`, `addOverlayWidget` and `addGlyphMarginWidget`, with DOM elements.
- Icons in the gutter: `DecorationStyle.gutterGlyph`, and `glyphMarginClassName` and `glyphMargin` on the web. `CodeEditorLayout(onGutterClick)` hears of a click on one, on a line number, on a fold marker or on a problem's dot, and can take it.
- `CodeEditorLayout(onPointerEvent)`, `onEditorKeyEvent` and `onPaste`: what the pointer is over, each key before the editor acts on it, and where a paste landed. On the web: `onMouseDown`, `onMouseMove`, `onMouseLeave`, `onContextMenu`, `onKeyDown`, `onKeyUp`, `onDidPaste` and `getTargetAtClientPoint`.
- A command palette, on F1 and Ctrl/Cmd+Shift+P, with every command that can run and its key. `CodeEditorLayout(commandPaletteItems)` adds a host's own; on the web, the actions of `addAction` are in it. Firefox keeps Ctrl+Shift+P for itself, so use F1 there.
- Commands for what only keys did: `EditorCommand.MoveLines`, `CopyLines`, `DeleteLines`, `DeleteWord`, `AddCursor`, `AddNextOccurrence`, `SelectAll`, `Indent`, `Outdent`, `FindNext` and `FindPrevious`, with Monaco's ids on the web. Their keys are in `EditorKeyBindings.Default`, so a host can change them; Tab and Shift+Tab stay fixed.
- `EditorStrings.commandLabel(command)` and a string for each command. The Brazilian Portuguese and Swedish ones have not been read by a native speaker yet.
- Split views: `CodeEditorState.createView()` gives a second editor on the same document, with selections, scroll position and folds of its own, and `closeView()` ends it. Experimental.
- `EditorOptions.placeholder`, shown while the text is empty, and `EditorOptions.readOnlyMessage`. The web has both options.

### Changed

- **Breaking:** F1 and Ctrl/Cmd+Shift+P open the command palette, where they were the host's or the browser's. [docs/MIGRATION_0.17.md](docs/MIGRATION_0.17.md) says how to keep one for yourself.
- Typing, deleting or pasting in a read-only editor shows a message at the caret. An empty `readOnlyMessage` shows none.
- Ctrl/Cmd+D is always the editor's, also when there is no next occurrence.
- Web: `setModel` and `createEditor` take a model that another editor shows, where they threw.
- Web: the labels of `getAction` follow the editor's `locale`, and some English ones changed.

### Removed

- **Breaking:** `HoverDocPopup`, `SignatureHelpPopup`, `CodeActionMenu` and `EditorAttributionBadge`, deprecated in 0.16.
- **Breaking:** the names of the built-in tokenizers, services and folding providers under `com.aardarch.aardink.languages.internal`, deprecated in 0.16. Import them from `languages.builtin`.

### Fixed

- The completion list no longer opens on a space in a comment, whatever the language service's trigger characters are.
- Kotlin: a space does not open the completion list, and nothing is offered in a comment.
- `quickSuggestions` keeps the list closed in a comment or a string that is being written. It opened at the end of one, until the highlighting caught up.
- A completion answer that arrives after the list was closed by typing on, deleting or pasting does not open it again.
- Web: with `tabFocusMode`, or after Ctrl+M, Tab and Shift+Tab leave the editor for the rest of the page. The focus stayed in the editor.
- Web: Tab into the editor goes to its text, at the caret. It stopped at the canvas, where typing did nothing until the text had been focused once.
- Web: when the focus goes to another field of the page, the editor lets go of it: `onDidBlurEditorText` is called, and `focus()` brings it back. The editor went on as if focused, and could take the focus from the field when its text or options changed.
- Web: `focus()` gives a read-only editor the page's focus, and on one side of a diff editor goes to that side. It could go to the other side.
- Web: a click on the scrollbar of an editor without the focus gives it to the text. Typing did nothing until the text was clicked.

## [0.16.0] - 2026-12-21

### Added

- [`docs/API_STABILITY.md`](docs/API_STABILITY.md): what is stable from one version to the next, and how long a deprecated symbol stays.
- `@ExperimentalAardinkApi` and `@InternalAardinkApi`, opt-in annotations for what is not covered by that promise.
- Web: `highlightCurrentLine` and `overviewRuler` are in the typings; the editor already read them.

### Changed

- **Breaking:** the diff editor's API, `InlineCompletion` and `InlineCompletionProvider`'s method, `EditorViewState` with `saveViewState` and `restoreViewState`, and `EditorStrings.fromJson` with `JsonEditorStrings` are experimental: using them needs `@OptIn(ExperimentalAardinkApi::class)`. In the npm typings their counterparts are tagged `@experimental`.
- **Breaking:** `EditorDispatchers`, `RegexTokenizer`, `BaseLanguageService`, `TagValidator` and the Kotlin API of `aardink-editor-web` are marked `@InternalAardinkApi`. A copy of the web export template needs the template's new opt-in line.
- **Breaking:** `LspLanguageService.typeDefinition`, `implementation` and `declaration` are experimental too: a later version makes them members of `LanguageService`.
- **Breaking:** also `@InternalAardinkApi`: `CodeEditorState`'s `pendingNavigation`, `clearNavigation`, `pendingRename`, `clearRename`, `externalEditVersion` and `scheduleTokenization`; `CodeDocument`'s `insert`, `delete` and `replaceAll`; `LspMessage` and `LspError`. [docs/MIGRATION_0.16.md](docs/MIGRATION_0.16.md) names what to use for each.
- The built-in tokenizers, language services and folding providers are in `com.aardarch.aardink.languages.builtin`.
- Web: the typings tag as `@experimental` each URI that is a string where Monaco's is a `Uri` (`model.uri`, `onDidChangeModel`'s event, an editor opener's `resource`) and the selection event's `reason`. Two inline types have names, `AardinkModelChangedEvent` and `AardinkEditorOpener`.
- `checkAbiAgainstRelease` also fails on a member a host overrides that gains a parameter, on a stable symbol newly marked or deprecated as an error, and on an export or a member gone from the npm typings.

### Deprecated

- `HoverDocPopup`, `SignatureHelpPopup`, `CodeActionMenu` and `EditorAttributionBadge`, which the editor does not show. They are removed in 0.17.
- The names of those types under `com.aardarch.aardink.languages.internal`. They are aliases for this version and are removed in 0.17.

### Removed

- `Diagnostic`'s constructor with a `lineNumber`, deprecated since 0.7. Use `Diagnostic(range, message, severity, source)`, and `lineIn(document)` for the line.

## [0.15.0] - 2026-12-15

### Added

- `EditorStrings.forLanguageTag(tag)` and `EditorStrings.availableLanguageTags`. These give the
  editor's own languages for a BCP 47 tag. An unknown tag falls back to the tag without its last
  subtag, and so on, and then to US English. It never returns null; case and `_` for `-` do not
  matter. The editor still never picks a language by itself: a host provides one through
  `LocalEditorStrings`. Guide: `docs/I18N.md`.
- British English, for `en-GB`, `en-AU`, `en-IE`, `en-NZ` and `en-ZA`: "Colour", "Pick colour…" and
  "Colour picker".
- Brazilian Portuguese, for `pt` and `pt-BR` (and so `pt-PT` until there is a table for it).
  - The menus, dialogs, find and replace, the toolbar, the symbols and the diff editor's buttons are
    the translation by naitangs (Naitan) in [#57](https://github.com/aardarch/aardink/pull/57).
  - The strings 0.14 added after #57 were translated for this release, and we ask a native speaker
    to review them. They are what a screen reader hears, the popups' names, the problem counter, the
    accessible diff viewer and the symbol kinds' short names.
- Swedish, for `sv`.
- Counts are worded by CLDR's plural rules for each language: Portuguese words 0 as it words 1.
  The rules are written in Kotlin for the shipped languages and those the guide names, with no new
  dependency.
- `EditorStrings.fromJson(json, languageTag, base)`, which returns a `JsonEditorStrings`.
  - A key for each string, named as the member is. `{name}` placeholders are named as the
    parameters are, and a counted string is an object of CLDR plural categories.
  - `languageTag` picks the plural rules, whatever `base` is. Every key the JSON leaves out is
    `base`'s.
  - It reports `unusedKeys` (unknown keys, wrong types, bad placeholders, unknown categories) and
    `pluralRulesKnown`.
  - `docs/i18n/en-US.json` is US English in this form, to translate from.
- On the web, the `locale` option (a BCP 47 tag, `null` for US English), on the editor and the
  diff editor, changed by `updateOptions`; and `registerStrings(tag, strings)`, a table in the JSON
  form for a tag and the tags below it, returning a disposable. `navigator.language` is not read
  unless the page passes it. `ariaLabel` still names the editor, now over the chosen language.

### Changed

- **Breaking:** under a right-to-left `LocalLayoutDirection` the chrome mirrors and the code stays
  left to right.
  - What mirrors: the find panel, the dialogs, the problem tooltip, the keyboard toolbar, the
    breadcrumbs, the menus and the popups' rows. A completion's documentation pane opens on the left
    of the list.
  - What stays left to right: the text, the gutter, the minimap, the ruler, sticky scroll, a diff's
    two sides and code blocks. Before, each line was laid out as a right-to-left paragraph
    (`fun main() {` drew as `} ()fun main`).
- **Breaking:** every line of code is a left-to-right paragraph, in any host. A line that starts
  with a Hebrew or Arabic letter was a right-to-left one.
- **Breaking:** the replace row moves its buttons under the field when their labels would leave the
  field less than 40 % of the row. Each label is one line, cut with an ellipsis, and a screen reader
  still gets its full text. US English keeps one line at 360 dp; Portuguese stacks there.
- **Breaking:** `WebEditorOptions` gains `locale`; recompile.
- A language service's documentation takes each paragraph's direction from its first letter.

### Bundle

- `aardink-web.wasm` is 1,882,939 bytes gzipped, +0.90 % on 0.14.0's 1,866,084, under the gate's
  1,903,405. That covers the three languages, the plural rules and the JSON form together. Portuguese
  and Swedish are 5,517 bytes of it, about 2.8 KB a full language, so the languages stay in
  `:editor`. Skiko's files did not change.

## [0.14.0] - 2026-12-14

### Added

- `EditorStrings` and `LocalEditorStrings`: every string the editor shows or says, in one table, in
  US English. A host changes any of them by subclassing `EditorStrings`, overriding what it changes,
  and providing it through `LocalEditorStrings`; a string a later version adds reaches the subclass
  in English. The editor never picks a language by itself. The replacement of the literals across
  the UI and the key names come from [#57](https://github.com/aardarch/aardink/pull/57) by
  naitangs (Naitan), whose review shaped the table.
- A screen-reader mode, `EditorOptions.accessibilitySupport` (`Auto`, `On`, `Off`, as Monaco's).
  With it on, the editor speaks through a polite live region: a jump of more than a line (Go to Line,
  F8, a definition, Page Down) says the line it arrived at, its text and its problems; the number of
  problems a second after it changes; the selected completion while the list is up. The text node's
  state adds what the gutter shows on the caret's line: a fold, the problems there. `Auto`, the
  default, is on while TalkBack explores by touch on Android, and off on the desktop and the web,
  which cannot tell; there a host sets `On`.
- Tab focus mode, `EditorOptions.tabFocusMode`, and `EditorCommand.ToggleTabFocusMode` on Ctrl+M
  (Ctrl+Shift+M on macOS), as VS Code's: Tab and Shift+Tab move focus out of the editor instead of
  indenting, so the keyboard is never trapped in it (WCAG 2.1.2). The switch is announced.
- Semantics for the popups: each has a name from `EditorStrings` ("Suggestions", "Hover", "Parameter
  hints", ...); the symbol picker and the color picker are dialogs; the completion list, the references
  peek, the symbol picker and the code actions are lists with a count, and the row the arrows select
  is marked selected. The find panel's "Aa", "ab" and ".*" chips are named for what they do.
- `ChromeColors.lineHighlightBorder`, `selectionBorder`, `findMatchBorder` and `findMatchHighlightBorder`,
  read from VS Code's `editor.lineHighlightBorder`, `editor.selectionHighlightBorder`,
  `editor.findMatchBorder` and `editor.findMatchHighlightBorder`: outlines over the current line, the
  selection and the find matches. As Monaco draws them, the current match's outline is solid and
  thicker and the other matches' dotted, so the current one stands out where the fills are dropped.
- An accessible diff viewer over `CodeDiffEditorLayout`, as Monaco's, opened by
  `EditorCommand.ShowAccessibleDiffViewer` (bound to nothing: F7 stays the next change). It lists one
  change at a time as lines, each named added, removed or unchanged with its line number, and says
  each one it moves to: Up and Down move a line, F7 and Shift+F7 a change, Enter goes to the line,
  Escape closes it and gives the focus back to the text. Buttons for the previous and next change and
  for closing it, and a tap on a line, do the same by touch. The focus leaving it closes it.
- On the web, the options `accessibilitySupport` (`'auto' | 'on' | 'off'`), `tabFocusMode` and
  `ariaLabel` (what a reader calls the editor), and the `trigger` id `editor.action.toggleTabFocusMode`.
  With `accessibilitySupport: 'on'`, `editor.action.accessibleDiffViewer.next` and `.prev` open the
  accessible diff viewer at the next or previous change. `'auto'` is off: a browser does not tell a page
  that a reader runs. A theme's `colors` take the four border keys.
- `EditorCommand.AnnounceLineStatus`, bound to nothing: says the caret's line and column, a fold and
  the problems on its line, in any mode.

### Changed

- **Breaking:** `EditorOptions` gains `accessibilitySupport` and `tabFocusMode`; recompile.
- **Breaking:** `EditorCommand` gains `ToggleTabFocusMode`, `AnnounceLineStatus` and
  `ShowAccessibleDiffViewer`: an exhaustive
  `when` over it no longer compiles.
- **Breaking:** Ctrl+M (Ctrl+Shift+M on macOS) is bound to `ToggleTabFocusMode`. A host that had the
  key removes the binding with `EditorKeyBinding(chord, null)`.
- **Breaking:** `ChromeColors` gains four border colours; recompile.
- **Breaking:** `EditorThemes.HighContrastDark` and `HighContrastLight` outline the current line and
  the find matches where they filled them, and outline the selection over its fill.
- **Breaking:** on the web, `editor.action.accessibleDiffViewer.next` and `.prev` open the viewer when
  `accessibilitySupport` is `'on'`, where they always moved to the change.
- **Breaking:** the two British spellings are American, as the rest of the editor is: "Color" in the
  touch toolbar and "Pick color…" in the hover card. Override `color` and `pickColor` for the old ones.
- The touch toolbar's "Select all" is "Select All", as in the context menu: one string for both.
- An inline diff's row under its deleted lines says "1 more deleted line" for one, not "lines".

### Fixed

- `vite build` of an app using `@aardarch/aardink-web` no longer warns that `node:fs` and
  `node:url` were externalized for browser compatibility: the package's loader keeps only its
  browser branch, not Kotlin's Node, Deno and d8 ones.

### Not checked

- The checks by hand with a screen reader (`docs/ACCESSIBILITY.md`) have not been run on any
  platform: TalkBack on Android, NVDA on the Windows desktop and in Chrome, VoiceOver on the macOS
  desktop and in Safari. The semantics tree is checked by tests on the JVM and in the browser.

## [0.13.0] - 2026-12-13

Several documents behind one editor. See [docs/MIGRATION_0.13.md](docs/MIGRATION_0.13.md).

### Added

- `CodeEditorState.saveViewState()` and `restoreViewState(viewState)`: the selections, the first
  visible line and its offset, the horizontal scroll and the folded lines, in a new `EditorViewState`.
  A restore on a state no layout shows waits until one does; folds whose ranges are not known yet are
  folded when they arrive.
- `CodeEditorState(uri = ...)` names the document. A `Location` with the state's URI is shown in this
  editor, read at its line and column when it has no range; one elsewhere still goes to
  `onNavigateToLocation`.
- On the web, models apart from editors, as Monaco's: `createModel(value, language, uri)`, `getModel`,
  `getModels`, `setModelLanguage`, `setModelMarkers`, `onDidCreateModel`, and an `AardinkModel` with its
  text, language, versions, change and dispose events. `createEditor(container, onChange, { model })`,
  `editor.getModel()`, `setModel(model)`, `onDidChangeModel`, `saveViewState()` and
  `restoreViewState(state)`; the diff editor's `setModel({ original, modified })` and `getModel()`.
  A model shows in one editor at a time.
- `registerEditorOpener`: Go to Definition and references into another file go to the page's openers,
  which can show that file's model.
- `registerLanguage` takes `filenames`, and `createModel` finds a language by the URI's file name or
  extension.
- A language's providers get the model asked about as their last argument. A rename or code action
  with edits to other models applies to all of them, each one undo step, or to none.
- `LspLanguageService.syncedVersion()`: the version of the document the server has once every edit
  so far has gone out. On the web, a server's edit to another model that names an older version is
  refused, all of it.
- A test that one `LspClient` follows several documents, each under its own URI.

### Changed

- **Breaking:** `CodeEditorState` gains a last constructor parameter, `uri`; recompile.
- **Breaking:** `CodeEditorLayout` given another state starts afresh: its popups close and the host's
  `FoldState` unfolds, where both carried over to the new document. Focus stays.
- **Breaking:** on the web, `connectLanguageServer` follows every model of its language, whether an
  editor shows it or not, each under its own URI, and applies a server's edits to other files when each
  is a live model. Markers, decorations and the language belong to the model an editor shows.
- **Breaking:** a wasm module built from the export template must copy the model exports.
- On the web, `setValue`, `replaceValue` and `executeEdits` do nothing on an editor with no model.

## [0.12.1] - 2026-12-03

### Changed

- Compose Multiplatform 1.13.0 and its Material 3 1.13.0 (based on Jetpack Material 3 1.5.0).
  An Android app that uses Aardink now compiles against API 37.1
  (`compileSdk { version = release(37) { minorApiLevel = 1 } }`), as Compose 1.13 requires.
- Compose 1.13's new hidden input on the web would put what is typed on an empty last line before
  its line break; the editor shows that input one line break more, so it does not.
- On the web, an editor whose element leaves the document is torn down, which Compose 1.13 does on
  its own. Do not move a mounted editor's container elsewhere in the page; mount a new one there.

### Fixed

- On the web, a disposed editor is released entirely (W-1): it left about 320 KB behind on
  Compose Multiplatform 1.12, and about 350 KB on 1.13 as released, more with a larger font.
  Skiko kept each editor's WebGL context registered, and with it the editor; and each editor
  made a copy of its font in Skia's memory that was never freed. `dispose()` now deletes the
  registration, and one copy of each font serves every editor. 100 editors mounted and disposed
  leave the JS heap and the wasm memory as they were (`checklist.mjs --gate W-1`, now in CI).
  Mounting an editor per view is fine; reusing one is no longer needed.
- A fast swipe over the text with a finger scrolls and nothing else: it moved the caret to where
  the finger lifted and opened the keyboard when it ended before the long-press timeout (#56). A
  touch, or a stylus that is not writing, that moves past the touch slop is no longer a tap or a
  long press, also where there is nothing to scroll.

## [0.12.0] - 2026-11-23

0.12 adds a diff editor, on Android, the desktop and the web. `docs/MIGRATION_0.12.md` covers the
few changes that can reach an upgrade.

### Added

- `CodeDiffEditorLayout` and `DiffEditorState` (`rememberDiffEditorState`): two editors side by side,
  or one with the deleted lines as rows above, below `renderSideBySideInlineBreakpoint` (900 dp) or
  with `renderSideBySide = false`. Inserted and removed lines and characters are coloured, the two
  sides stay aligned with filler rows, under soft wrap and at any split too, and share one scroll
  position. F7 and Shift+F7 go through the changes; the gutter's arrow and the context menu revert a
  change, or accept it into an editable original, as one undo step. `hideUnchangedRegions` folds long
  runs of unchanged lines on both sides at once. `DiffEditorOptions` takes Monaco's options.
- `TextDiff.compute`: the lines and characters that differ between two texts (Myers's diff, with a
  time limit), as `TextDiffResult`, `LineChange` and `CharChange`.
- On the web, `createDiffEditor(container, options)` with Monaco's diff editor API:
  `getOriginalEditor`, `getModifiedEditor`, `getLineChanges` in Monaco's shape, `onDidUpdateDiff`,
  `goToDiff`, `revertChange`, `updateOptions` and `dispose`; `trigger` takes Monaco's ids for the next
  and previous change. `defineTheme` reads the `diffEditor.*` and `editorGutter.*` keys.
- `EditorCommand.NextChange`, `PreviousChange` and `RevertChange`, run in a diff editor.
- `ChromeColors.diffInsertedLine`, `diffRemovedLine`, `diffInsertedText`, `diffRemovedText`,
  `diffFiller`, `gutterAdded`, `gutterModified` and `gutterDeleted`, read from Monaco's and VS Code's
  keys.
- `CodeEditorLayout(diffProvider)`, and `LineDiffKind.Deleted`: the lane marks deleted lines.
- `LanguageService.semanticTokens(document, range)`: the editor asks for the lines on screen while the
  whole document's answer is on its way. `LspLanguageService` answers it with
  `textDocument/semanticTokens/range`.
- A diff editor page in the Android sample and in the web sample.
- `EditorOptions.hoverDelayMs` (500) and `hoverHidingDelayMs` (300): how long the mouse rests before
  the hover card shows, and how long the card outlasts a mouse that moved off, as VS Code's
  `editor.hover.delay` and Monaco's `hover.hidingDelay` (#46). On the web, Monaco's
  `hover: { delay, hidingDelay }`.

### Changed

- The gutter's diff lane marks the lines a real diff finds, where it compared lines in place: a line
  moved by an insertion above it is no longer marked modified.
- An edit inside a large HTML `<script>` or `<style>` body rescans only its changed lines, where it
  rescanned the whole body: a one-character edit in a 2,000-line script scans 270 characters, not
  112,001.
- Formatting and `replaceValue` work out their minimal edits with the new diff, which needs memory in
  proportion to the texts, not to the square of the changes.

### Fixed

- YAML highlighting (#47): a `#` inside a word, as in `http://x.org/#part`, is no longer a comment;
  in a flow mapping such as `{ type: number, required: true }` each key is a key of its own; and a
  list item's `-` is an operator, no longer part of the key after it. Outside `[...]` and `{...}`,
  commas and brackets are part of a scalar, so `title: Hello, world` is one string.
- On Android with Compose 1.13, an inlay hint's background fills its row again on a line that does
  not wrap, where it covered only the font's height (#54). The editor paints the backgrounds of
  injected text itself now, as the text engine did before, so they no longer change with Compose.

### Known issues

- On the web, giving a diff editor a new original text, or any editor a new value, starts with one
  task of 65 to 100 ms: the first slices of the full highlighting pass, where a rule's first search
  can run far through the text before the pass can yield. The diff itself is a 13 to 14 ms task.
- A diff's character changes are by character: two different lines can share scattered letters,
  where Monaco extends changes to whole words.
- A regex tokenizer's partial pass can miss a string or comment opener that matched nothing until an
  edit more than 256 characters after it closes it. This was already so in JSON, TypeScript and CSS
  documents, and is now so in HTML bodies too.

## [0.11.0] - 2026-11-20

### Added

- Stylus handwriting on Android 14 and later. A stylus stroke over the text of an editable editor
  is handed to the input method (`InputMethodManager.startStylusHandwriting`), as `BasicTextField`
  does: it places the caret where the stroke began, focuses the editor and, when the editor was not
  focused, starts the input session first. Only when the current input method writes and handwriting
  is on (`InputMethodManager.isStylusHandwritingAvailable`, asked per stroke); otherwise a stroke
  scrolls as a finger's does. The `EditorInfo` tells the input method the editor takes
  handwriting (the platform flag on Android 15, androidx.core's extra on 14). Handwriting gestures
  (scribble to delete, and the like) are not supported yet, so the eraser end only taps and scrolls.

### Fixed

- A stylus tip did nothing in the text on Android. It reports no button pressed, and the editor
  took it for a mouse waiting for one. It now taps, long-presses and scrolls as a finger does. With
  a barrel button held it still selects or opens the context menu, as the mouse buttons Compose
  reports for those buttons do.

## [0.10.0] - 2026-11-16

0.10 widens what the editor reads and shows: twelve more built-in languages and configured services
for TypeScript, CSS and Markdown; the view options VS Code users reach for (line number styles, caret
styles, guides, rulers, smooth scrolling, wrapping indent, drag and drop); find in selection and
preserve case; format on type; and the web's providers in Monaco's shapes. It also puts the editor's
speed under gates on the JVM, on Android and for the web's hints, lenses and semantic tokens. Every new
option is off, or does what the editor did before, except `wordWrap` on the web, which is now off as
in Monaco. It breaks source in one place: `EditorCommand` has a new member, so an exhaustive `when`
over it needs a branch. `EditorOptions`, `EditorTheme`, `InlayHint`, `CodeAction`, `InlineCompletion`,
`FindReplaceState`, `LanguageDefinition`, `WebEditorOptions`, `WebLanguageProviders`,
`CodeEditorLayout`, `HoverDocPopup` and `SignatureHelpPopup` gain defaulted parameters, so code
compiled against 0.9 that calls them needs a recompile. A module built from the web export template
needs two new exports. [`docs/MIGRATION_0.10.md`](docs/MIGRATION_0.10.md) has the details.

### Added

- **Languages.** YAML, Properties, INI, Shell, Python, SQL, Java, Groovy (also `.gradle`),
  Dockerfile, Diff, SCSS and LESS, each a grammar and a VS Code language configuration read on first
  use. `LanguageDefinition.fileNames` and `LanguageRegistry.byFileName` find a language by a whole
  name, such as `Dockerfile` or `.bashrc`. TypeScript, CSS and Markdown get services from their
  configurations: Markdown's Enter carries lists and quotes on, CSS formats, and Markdown lines up its
  tables. Kotlin gets hover and signature help for its standard-library catalogue. HTML colours CSS
  in `<style>` and JavaScript (or JSON) in `<script>`, and TypeScript colours regular expression
  literals.
- **View options.** `EditorOptions.lineNumbers` (absolute, relative, interval), `cursorStyle` and
  `cursorBlinking`, `indentGuides`, `bracketPairGuides` and `rulers`, `smoothScrolling`,
  `scrollBeyondLastLine`, `cursorSurroundingLines`, `wrappingIndent` and `wordWrapColumn`, and
  `dragAndDrop`.
- **Themes.** `EditorTheme.chromeColors` for the minimap, scrollbars, guides, rulers, cards, hints,
  lenses and ghost text, and `tokenBackgrounds`; `EditorThemes.HighContrastDark` and
  `HighContrastLight`, every token colour at 7:1 or more.
- **Find.** `FindReplaceState.inSelection` and `preserveCase`, search history in the fields, a
  preview of the replacement, and `EditorCommand.SearchWorkspace` (Ctrl/Cmd+Shift+F) handing the
  search to `CodeEditorLayout`'s `onSearchWorkspace`.
- **Language features.** Format on type (`LanguageService.formatOnType`, from a service, a language
  server or the web); `CodeEditorState.refreshLanguageFeatures()` and a server's `*/refresh`
  requests; `LspLanguageService.willSaveWaitUntil`; `CodeAction.onApply` for actions that run a
  command or reach other files; `InlayHint.tooltip`; `onOpenLink` on `HoverDocPopup` and
  `SignatureHelpPopup`; `InlineCompletion.isSnippet`, so ghost text can be a snippet with tab stops.
  A colour swatch is now drawn before the colour, as inline content.
- **The web.** Providers in Monaco's shapes for definition, references, formatting, signature help,
  code actions, rename, folding, on-type formatting, semantic tokens, completion resolve and code
  lens resolve; Monaco's names for the view options; `registerFont` and `fontFamily`; the `hc-black`
  and `hc-light` themes, with `defineTheme` reading the chrome keys and a rule's `background`;
  `editor.onSearchWorkspace`; every Alt+character key for the host's actions and the editor's
  bindings; and a host's providers, then a server's, then the base language's, in that order.
- **Performance gates.** A wasm bundle ceiling (`tools/vite-smoke/bundle-size.mjs`, the recorded
  gzipped size plus 2%); a JVM gate (`./gradlew :editor:jvmPerfTest`); `:sample`'s baseline profile
  with `profileinstaller`, and an Android gate in CI comparing a change with `main` on one
  emulator; and `perf.mjs --hints` and `--semantic` under `--gate`. `perf.mjs --profile` records a
  CPU profile of the keys.

### Changed

- `wordWrap` on the web is off by default, as in Monaco.
- Monaco's `base: 'hc-black'` and `'hc-light'` fill in from the new high-contrast themes, where
  they took Dark+ and Light+.
- `LspClient` parses each message once, where it parsed every response twice, and on the web parses
  a large one in slices that let the page paint. It asks a server that has them for
  `semanticTokens/full/delta`. On the web, the first answer of 272 KB of semantic tokens now lands
  with no long task and a longest frame of 18.5 ms, where it held the page for about 110 ms.
- The npm package no longer ships `skikod8.mjs` or `js-reexport-symbols.mjs`, which nothing in it
  imported, and an editor in a registered font no longer fetches the bundled one.
- The editor gives up partial highlighting passes for a document only after three slow ones in a
  row, not one.

### Fixed

- A registered or grammar-as-data language's partial highlighting pass read the whole document again
  for its line starts, which, with the single slow pass that used to be enough, made every key
  highlight a large document from the top: about 400 ms a key at 60,000 lines on the web. The same
  file now spends a quarter of the time busy, and hints on the 5,000-line reference document settle in
  30 ms at p95, where they took 84 ms.
- `serverCapabilities` is set after a host's own `initialize` request.

### Known issues

- On the web, a document of 60,000 lines with code lenses still takes about 400 ms to settle after
  a key: its 3,000 lenses are read in one frame once typing pauses. Typing itself is not held up.
- `semanticTokens/range` is not asked for: it needs the lines on screen, which a language service is
  not given. A 0.10 patch adds it.
- TypeScript colours a template literal as one string, `${}` and all, and CSS reads the `.png` in
  `url(x.png)` as a class.

## [0.9.0] - 2026-11-08

0.9 is about everything a language, a language server or an assistant can tell the editor:
documentation in Markdown, the rest of the Language Server Protocol, inlay hints, code lens, semantic
highlighting and ghost text, with grammars that embed one another and VS Code's language
configuration. Every new option is off by default. It breaks source in four places: `EditorCommand`
has new members, so an exhaustive `when` over it needs branches; documentation strings are read as
Markdown; some Monarch grammars parse differently; and a trailing lambda meant for
`CodeEditorLayout`'s `onFontSizeChange` or `WebLanguageProviders`' `documentColors` now goes to a
new last parameter, so it must be named. `EditorOptions`, `DecorationStyle`, `CodeEditorLayout`,
`LspClient`, `DeclarativeTokenizer`, `WebEditorOptions` and `WebLanguageProviders` gain defaulted
parameters, so code compiled against 0.8 that calls them needs a recompile. A `LanguageService` or
`FoldingProvider` compiled against 0.8 runs as it is: their new methods are JVM default methods.
[`docs/MIGRATION_0.9.md`](docs/MIGRATION_0.9.md) has the details.

### Added

- **Markdown in documentation.** Hover, signature help and completion documentation are Markdown:
  paragraphs, headings, lists, emphasis, inline code, links, and code blocks drawn as `CodeBlock`
  draws them, highlighted by the tokenizer `LocalCodeFenceTokenizers` gives for the fence's
  language. Links go to `CodeEditorLayout`'s `onOpenLink`. The hover card stays 300 ms after the
  mouse leaves its symbol, and while the mouse is over it, so its links can be reached.
- **A completion detail pane** beside the list on desktop and web, with the selected item's detail
  and documentation. `LanguageService.resolveCompletion` fills in what the list left out, for the
  pane and on accepting; edits it adds go in after the item, as an undo step of their own.
- **Inlay hints and text inside the line.** `LanguageService.inlayHints` and `InlayHint`, shown with
  `EditorOptions.inlayHints`: asked about the lines around the view after a pause in typing, and
  moved with the text between answers. `DecorationStyle.before`, `after` and `inlineColor` put a
  host's own text before and after a range, and colour it.
- **Code lens.** `LanguageService.codeLenses` and `CodeLens(offset, title, onClick)`, shown with
  `EditorOptions.codeLens` as a row above the line, starting where its text does; several on a line
  share the row, split by ` | `. A blank title means the title is not known yet: the lens keeps its
  row, and the editor asks again when it comes on screen. Rows keep the document's height steady
  through scrolling, and one arriving above the view moves nothing on screen.
- **Semantic highlighting.** `LanguageService.semanticTokens`, drawn over the syntax colours with
  `EditorOptions.semanticHighlighting`, taken in slices of about 8 ms and relaying out only the lines
  they change.
- **Inline completions (ghost text).** An `InlineCompletionProvider` passed to `CodeEditorLayout`
  offers `InlineCompletion`s at the caret after a pause in typing, shown dim in the line, or over
  rows of their own when they run to several lines. Tab accepts, Alt+] and Alt+[ go through what is
  on offer, and Escape dismisses, as `EditorCommand.AcceptInlineCompletion`,
  `CycleInlineCompletion` and `DismissInlineCompletion`, so a phone's buttons can run them too. Text
  the document already has after the caret is not doubled.
- **Language configuration.** `LanguageConfiguration.parse(json)` reads VS Code's
  `language-configuration.json` (comments and trailing commas allowed, JavaScript regexes
  translated, lookbehind refused), and `LanguageDefinition.withConfiguration` gives a grammar-only
  language closing pairs, surrounding a selection, `onEnterRules`, indentation rules, comments and
  folding markers. `LanguageService.surroundingClose` lets any service surround a selection with
  what is typed over it.
- **Grammars:** `switchTo`, `goBack`, `$S0` to `$Sn` and `$#` in guards and `next`, Monarch's full
  guard form (`~`, `!~`, `==`, `!=`, `@`, `!@`), `@brackets` with a top-level `brackets`, `log`
  (accepted and ignored), and `nextEmbedded` with `@pop`, which hands text to another grammar by id
  through `DeclarativeTokenizer(grammar, embedded)`, up to 16 languages deep.
- **`FoldingProvider.requestFoldableRanges`**, a suspend call the editor now asks for folds through,
  so a provider can wait on a server.
- **Language servers** (`aardink-languages-lsp`): `LspLanguageService.attach(state)` keeps a server
  in step edit by edit, with incremental `didChange` where the server takes it, and every request in
  order behind the edits before it; `detach`, `willSave(LspSaveReason)` and `didSave`. Document
  symbols, highlights, selection ranges, linked editing, links, colours, folds (`LspFoldingProvider`),
  `completionItem/resolve`, type definition, implementation and declaration, inlay hints, code lens
  with `workspace/executeCommand`, semantic tokens (`full`), and pull diagnostics. `LspClientHost`
  receives `workspace/applyEdit`, renames that reach other files, `showMessage`,
  `showMessageRequest`, `logMessage` and `$/progress`. `LspClient.shutdown()`,
  `serverCapabilities`, `DefaultClientCapabilities`, `supports(provider)`, and `$/cancelRequest`
  when a request's caller is cancelled. Registrations through `client/registerCapability` count.
- **Web:** `connectLanguageServer(url, languageId)` has a language server on a WebSocket follow
  every editor of a language. `registerInlineCompletionsProvider` with
  `editor.action.inlineSuggest.commit`, `showNext`, `showPrevious` and `hide`. `provideInlayHints`,
  `provideCodeLenses` and `runCodeLensCommand` in `registerLanguage`'s providers, and the
  `inlayHints`, `codeLens` and `semanticHighlighting` options. `before`, `after` and `inlineColor` in
  decorations. `configuration` in `registerLanguage`'s definition, and `nextEmbedded` resolved from
  the registered languages. `editor.onOpenLink(listener)` for every link the editor opens.

### Changed

- **Documentation strings are Markdown:** `HoverDoc.content`, signature and completion
  documentation, `XmlSchema` documentation, and the npm package's hover `contents` and
  `documentation`. A literal `*` or `_` is escaped, and a single newline reads as a space.
  Documentation longer than 10,000 characters is cut, at a line end where one is near, and ends
  with an ellipsis.
- **`EditorCommand`** has `AcceptInlineCompletion`, `CycleInlineCompletion` and
  `DismissInlineCompletion`, and **`EditorKeyBindings.Default`** binds Tab, Escape, Alt+] and Alt+[
  to them. Tab and Escape do what they did whenever no ghost text shows.
- **Grammars:** `$` in a token name, `defaultToken` or `tokenPostfix` is refused at parse, and so
  are a non-string or empty `nextEmbedded`, an `@name` attribute that is only half a regex, and, in a
  grammar with a `@brackets` action, a top-level `brackets` that is a string, holds a bracket whose
  open and close are the same, or has `$` in a bracket's token. A `cases` key starting `~`, `!~`,
  `==`, `!=` or `!@` is that operator, so `$#==$S2` now matches and a key of `==` alone tests for
  the empty string. An `@name` attribute expands as a group, `(?:value)`, as in Monarch, so
  `[@chars]` now holds the group's own characters.
- **The export template:** `aardinkRegisterLanguage` takes one `(method, text, argsJson)`
  dispatcher in place of a callback per provider, so a later provider needs no change to a copy.
  npm users are unaffected.
- **On the web, links open.** Ctrl/Cmd+click on a URL in the text, and a click on a link in a hover,
  signature help or the detail pane, opens `http` and `https` in a new tab with `noopener`, in the
  click itself so a popup blocker lets it through. Anything else does nothing.
- **The web bundle:** `aardink-web.wasm` is 5,537,300 bytes, 1.7 MB gzipped: 486 KB (9.6%) larger
  than 0.8.0's, 145 KB (9.4%) gzipped, whether or not a page uses what is new. The language server
  bridge is 222 KB of that, 63 KB gzipped; `skiko.wasm` did not change. `aardink-editor-web`
  depends on `aardink-languages-lsp`, and its `kotlinx-coroutines-core` dependency is now `api`.
- **On the web, with a language server connected,** a built-in language's answers come after the
  server's, and a registered language's, with the language it extends, before them. A server never
  changes what typing does. Diagnostics it pushes show after the same pause in typing as any
  others, and `revalidate` also reaches the language's own diagnostics shown beside a host's
  markers.
- **Folding** is asked for after a pause in typing, not on each edit. A provider that throws keeps
  the folds there are, rather than opening them.
- `CodeBlock` and code fences tokenize through `tokenizeLines` with an empty `previousTokens`, so a
  snippet leaves no trace in a tokenizer a document also uses.
- With an inline completion provider, Up and Down end ghost text before moving.
- `LspClient` declares `DefaultClientCapabilities` in `initialize` where it declared `{}`, so servers
  send Markdown, snippets and resolvable completions, and may stop pushing diagnostics to a client
  that says it pulls. `LspLanguageService` sends nothing a server did not declare or register, and
  returns empty for it.
- Requests from a server run concurrently, off the loop that reads its messages, and a diagnostics
  listener is called one at a time, not always from that loop. A default `LspClientHost` answers
  `workspace/applyEdit` with `applied: false`, where it answered `MethodNotFound`.
- A second `didOpen` of a document still open sends one whole-text `didChange`, or nothing, instead
  of a second `didOpen`. A rename or code action whose `documentChanges` cannot all be read is
  refused, where the readable part was applied. A server whose positions are not UTF-16 is kept to
  whole-text sync and pushed diagnostics, and the host is told why.

### Fixed

- An `@name` regex attribute holding a backslash or `$` expanded to the wrong regex, since 0.6.
- A grammar's deep `@push` stacks overflowed when compared during an incremental rescan.
- An empty or collapsed decoration stayed at its offset while the text around it moved, against
  its documentation; it now follows the edits.
- `StreamLspTransport.close()` could block behind a read on a hung process, and on Windows closing
  never reached a healthy server's input, so `stop()` could wait until the server exited.
- Typing in a large document with a built-in regex tokenizer (Kotlin, TypeScript, CSS, TOML and
  the others) searched the rest of the document again after every edit, for each rule that matched
  nowhere further on: about 75 ms per edit on the web for a 5,000-line Kotlin file. That made the
  editor give up partial passes for full ones, and each key held the page for about 230 ms. A
  partial pass now takes about 2 ms there, and the time it took to get its turn on the browser
  thread no longer counts as its own.
- On the web, a disposed editor kept its Compose window and WebGL context and still answered the
  page's `resize`. Once more than 16 were left, Chrome dropped the oldest context, and the next
  resize threw where nothing caught it. `dispose()` now disposes the window and gives the context
  back, and an editor disposed before Compose has started it is never started.

### Known issues

- Code lens rows and multi-line ghost text are tested on Android under Robolectric with real text
  layout, not yet on a physical device, nor with Gboard or Samsung Keyboard composing on a line
  with a hint.
- On the web, Alt+character keys other than Alt+] and Alt+[ never reach the editor's bindings,
  including `addCommand('Alt+K')` and the default Shift+Alt+A and Shift+Alt+I; the page has no save
  to send a server `willSave` and `didSave`; and a registered language that extends a built-in one
  keeps that language's formatter and outline ahead of a server's.
- A server's `workspace/*/refresh` for inlay hints, code lens and semantic tokens is not honoured:
  they are asked for again on the editor's own schedule.
- On the web, semantic tokens from a server are asked for the whole document after each edit and
  parsed in one piece, so each answer holds the page for about 70 ms on a 5,000-line file. Code
  lenses are asked about the whole document too, and on a 60,000-line file the editor takes about
  215 ms to settle after a key. Typing at a steady pace still shows within 6 ms. Both are off by
  default.

## [0.8.0] - 2026-11-02

0.8 lets the editor understand the document's structure and lets hosts draw on it. Every new
option is off by default. It breaks source in two places: `FoldRange` gains a `kind`, and
`EditorCommand` has new members, so an exhaustive `when` over it needs a branch for them.
[`docs/MIGRATION_0.8.md`](docs/MIGRATION_0.8.md) has the details.

### Added

- **Document symbols.** `LanguageService.documentSymbols` returns a `DocumentSymbol` tree; the
  built-in XML, HTML, JSON, TOML, Kotlin and Markdown services provide one. `CodeEditorState.symbols`
  holds it, moved with each edit, and `symbolPathAt(offset)` maps the caret to the symbols around
  it. Ctrl+Shift+O opens Go to Symbol, `EditorOptions.breadcrumbs` shows the path at the caret,
  and sticky scroll prefers symbols over fold ranges.
- **Decorations.** `CodeEditorState.setDecorations(owner, list)`: backgrounds, whole lines,
  underlines, borders, gutter bars, minimap and overview-ruler marks, and hover messages, kept on
  their text as it is edited. On the web, `deltaDecorations` and `createDecorationsCollection`.
- **Overview ruler** (`EditorOptions.overviewRuler`): diagnostics, find matches, carets, changed
  lines and decorations along the right edge; a click scrolls there. The minimap marks errors,
  warnings and find matches too.
- **Occurrences** (`occurrencesHighlight`), **expand and shrink selection** (Shift+Alt+Right and
  Left), **linked editing** of tag pairs (`linkedEditing`), and **links** opened with Ctrl+click
  through `CodeEditorLayout(onOpenLink)`.
- **Colour decorators** (`colorDecorators`): a swatch under each colour, and a picker with hue,
  saturation, value, alpha and hex. Built in for hex colours in XML (as Android writes them),
  HTML, JSON, TOML and CSS.
- **Folding:** `FoldKind`, region markers (`FoldingProvider.withRegionMarkers`), an
  `IndentationFoldingProvider`, Ctrl+Shift+[ and ] at the caret, and the Ctrl+K chords: Ctrl+K
  Ctrl+0, Ctrl+J and Ctrl+1 to 5.
- **Keybindings as data:** `KeyChord`, `EditorKeyBinding`, `EditorKeyBindings.Default` and
  `EditorOptions.keyBindings`, and VS Code's remaining keys: join lines, jump to bracket, cursor
  undo, skip occurrence, change all occurrences, carets at line ends, line and block comments,
  insert line above and below, select line, scroll by line, trim trailing whitespace. A click on
  a line number selects the line.
- **Zoom and typography:** `EditorOptions.fontSize`, `lineHeight`, `pinchToZoom` (also Ctrl+wheel
  and Ctrl+= / Ctrl+- / Ctrl+0) and `fontLigatures`; `CodeEditorLayout(onFontSizeChange)`.
  `EditorTheme.fromColorScheme` for Material 3 colours, and `CodeBlock` for read-only code.
- **Web:** `getDocumentSymbols`, `getSymbolPathAt`, `provideDocumentSymbols` and
  `provideDocumentColors`; `getVisibleRanges`, `getScrollTop`, `setScrollTop`, `getScrollHeight`,
  `onDidScrollChange` and `layout`; diagnostics per owner (`setDiagnostics(list, owner)`,
  `setModelMarkers`); two-key chords in `addCommand`; the new options under Monaco's names.

### Changed

- A bound key whose command cannot run now goes on to whatever else takes it, rather than being
  swallowed: a browser's page zoom keeps working in an editor that does not zoom.
- Markdown and CSS have a built-in language service, so the gutter keeps a diagnostics lane for
  them.
- A language registered on the web without `extends` folds by indentation.

## [0.7.1] - 2026-11-01

### Fixed

- **Desktop:** letters, digits and every other typed character were dropped; only keys with a
  binding, such as Enter and Backspace, worked. Compose wraps the AWT `KEY_TYPED` event in its own
  native event, which the editor did not unwrap; it now reads it through `awtEventOrNull` (#37).
- **Android, soft wrap:** a line wrapped onto several rows drew those rows further apart than
  the editor's row height on some phones, so its last row overlapped the next line. The gutter,
  scrolling and hit-testing step rows by the editor's line height, but the text was drawn as one
  paragraph at whatever pitch Android's text engine chose. Every row of a wrapped line, with its
  selection, caret, squiggles and whitespace marks, now sits at the editor's pitch.
- **Android, soft wrap:** an indented line whose first word did not fit after its indentation
  was broken before that word, leaving a first row of nothing but indentation. Android's line
  breaker starts a word after any white space, so under soft wrap the indentation is now laid
  out as invisible glyphs of the same width (a tab as one with letter spacing to its stop); the
  first word stays on the first row and the break falls inside what follows. Only for a
  monospace font, where the glyph is as wide as a space; carets, taps, selections and whitespace
  marks are unchanged.

## [0.7.0] - 2026-10-24

0.7 makes the editor controllable and observable by its host, on a phone as well as with a
keyboard, and turns an XML dialect's vocabulary into a language service. It breaks source in three
places: `LanguageService.smartIndent`, `format` and `formatRange` take `FormattingOptions`
(`smartIndent` returning the indentation as a string), `Diagnostic.lineNumber` is gone, and
`CompletionKind` and `DiagnosticSeverity` have new entries. [`docs/MIGRATION_0.7.md`](docs/MIGRATION_0.7.md)
has every change with a before and after.

### Added

- **Content and selection events.** `CodeEditorState.addContentListener` (and `contentChanges()`,
  a `Flow`) reports every edit as `ContentChange`s: the range replaced, in lines and columns too,
  the text inserted, the document's version and whether it was an edit, an undo, a redo or a new
  text, enough for a language server's incremental sync. `addSelectionListener` reports the
  selections with a `SelectionChangeReason` (keyboard, pointer, edit, undo, redo, flush, API).
  `isFocused` is snapshot state, and `CodeDocument.snapshot()` is public.
- **Commands.** `CodeEditorState.execute(EditorCommand)` runs what a key or a menu would: undo,
  redo, toggle comment, select all occurrences, insert a snippet, format the document or the
  selection, open completions, show hover, quick fixes, rename, go to definition, find
  references, next and previous problem, find, replace, go to line, fold all, unfold all, fold a
  level, and reveal an offset without moving the caret. `canExecute` and `availableCommands`
  (snapshot state) enable a host's buttons.
- **Host items in the touch chrome.** `CodeEditorLayout(keyboardToolbarItems = …)` adds
  characters and actions (`KeyboardToolbarItem.Character`, `KeyboardToolbarItem.Action` with an
  icon or a label, running an `EditorCommand` or a click) after the language's own characters;
  `touchMenuItems` and `contextMenuItems` (`EditorMenuItem`) add to the touch menu and the
  right-click menu. The touch menu offers Format and Quick Fix when a language service can, and
  scrolls sideways when it does not fit.
- **Diagnostics** carry a `code` and its `codeDescription`, `tags` (unnecessary code is drawn
  faded, deprecated code struck through), `relatedInformation`, and a `Hint` severity, drawn as
  three dots under its start with no gutter dot. A range may run over several lines. Resting the
  mouse on a squiggle shows its message, source and code above the hover documentation, with a
  Quick Fix button; tapping one on a touch screen opens its banner. **F8** and **Shift+F8** select
  the next and previous problem and show it in the banner with its place in the list; Escape
  closes it.
- **The completion list is arranged by the editor.** Items are ordered by `sortPriority`, keeping
  the service's order among equals. A service that answers `completionsAreIncomplete = false` is
  asked once per word and the editor narrows its list as the word grows, by `filterText`, as VS
  Code filters. `EditorOptions.quickSuggestions` opens the list on letters typed in code.
  `CompletionItem.detail` is shown beside the label; `commitCharacters` accept the selected item
  when typed. `CompletionKind` has Monaco's kinds too.
- **Language composition in Kotlin.** `CompositeLanguageService(primary, fallback)` and
  `LanguageDefinition.extending(base, overlay)` put a dialect's service over a base language's:
  completions merged, diagnostics both, hover, definition and auto-close from the dialect else the
  base, indentation and formatting from the base when the dialect has none, as the web's
  `extends` does.
- **XML from a schema.** `XmlSchema` describes a dialect's elements, attributes, values, nesting,
  required attributes and documentation, read from JSON with `XmlSchema.parse`;
  `XmlSchemaLanguageService` turns it into completions (elements by what the element at the caret
  may hold, inserted with their required attributes and a choice of their values; attributes;
  values), hover documentation, and checks for unknown elements and attributes, elements out of
  place, values not among an attribute's and required attributes left out, over the built-in XML
  language's well-formedness checks, closing tags, indentation and formatting.
- **Monaco theme data in Kotlin.** `EditorThemeParser.fromMonacoJson` reads `defineTheme`'s
  `{ base, inherit, rules, colors }`, so one theme file serves the web editor and a Kotlin one.
- **Formatting options.** `FormattingOptions(tabSize, insertSpaces)` is what the editor passes to
  `smartIndent`, `format` and `formatRange`, with helpers (`indentOf`, `indentWidth`,
  `indentAfter`, `indentUnit`) that measure indentation in columns and write it as spaces or tabs.
- **Line endings.** `CodeDocument.eol` (`LineEnding.LF` or `CRLF`, from the text's first line
  break) is what Enter, typing and pasting insert, or `EditorOptions.eol` when set, so editing a
  CR LF file no longer mixes in LF.
- **Keys:** F2 renames (also in the right-click menu), Ctrl/Cmd+. shows the quick fixes at the
  caret (also in the menus), F3 and Shift+F3 go to the next and previous find match, Alt+Enter
  selects every match, and Ctrl+F and Ctrl+H take a selection on one line as the query, selected
  in the find field so typing replaces it.
- **Web:** `onDidChangeContent`'s event has `changes`, in Monaco's `IModelContentChange` shape;
  `onDidChangeCursorSelection`, `onDidFocusEditorText` and `onDidBlurEditorText`; `getPosition`
  and `setPosition`; `revealLine`, `revealLineInCenter`, `revealRange` and
  `revealRangeInCenter`; `trigger` with Monaco's action ids; `addCommand` (`'CtrlCmd+S'` or
  Monaco's `KeyMod | KeyCode`), `addAction` (with keybindings and a right-click menu entry) and
  `getAction`; the `quickSuggestions` option; completion answers with `incomplete: false`, items
  with `detail` and `commitCharacters`, Monaco's kind names and numbers; diagnostics with
  `endLineNumber`, `source`, `code`, `tags`, `relatedInformation` and `hint`, and Monaco's marker
  shape accepted as it is; `registerLanguage({ schema })` for an XML dialect.
- **Language servers:** formatting sends the editor's tab size; diagnostics keep their code, its
  description, tags and related information, and severity 4 is a hint; completions keep their
  kind, `detail` and `commitCharacters`, are ordered by `sortText`, and a complete list is asked
  for once per word.

### Changed

- **Breaking:** `LanguageService.smartIndent(document, lineIndex, options)` returns a `String`;
  `format` and `formatRange` take `FormattingOptions`. The built-in formatters and Enter
  indentation follow `EditorOptions.tabSize` and `insertSpaces`, tabs included, instead of four
  spaces.
- **Breaking:** `Diagnostic` has no `lineNumber`; `lineIn(document)` works it out. The 0.6
  constructor still compiles, deprecated.
- **Breaking:** `CompletionKind` and `DiagnosticSeverity` have new entries.
- **Web, export template:** `AardinkWeb.onContentChange`'s callback takes the changes as a fourth
  argument.
- The built-in XML language's completions come from a default `XmlSchema` (the same Android
  elements, attributes and values as before).

### Fixed

- A gutter dot showed the least severe of its line's diagnostics; it shows the most severe.
- On the web, a reported diagnostic running over several lines ended at the end of its first.

## [0.6.3] - 2026-10-22

### Fixed

- **Web:** F8 typed a `w` while the editor's canvas had the focus, and the other function keys,
  Insert, a numpad key without NumLock and a dead key typed a character too. Compose gives such a
  key the code of the physical key as its character, which the editor took for typing; a
  character equal to its key's code is now typed only for a letter, a digit or a space on its own
  key.
- Find's regex replacement was inserted as written, so `$1` stayed `$1`. In regex mode it now
  reads VS Code's syntax: `$0` or `$&` for the match, `$1` to `$99` for groups, `$$` for a dollar
  sign, and `\n`, `\t` and `\\`. Replace and Replace All leave out a match the text no longer has
  instead of replacing the text now at its place.
- An accessibility service's "set text" replaced the whole document with the 101 lines around
  the caret it is shown, so in a longer document every other line was lost. It now replaces only
  those lines, and of them only what changed.
- The KDoc of `AardinkWeb.updateOptions` and `docs/WEB_INTEGRATION.md` said changing the language
  starts a new undo history; the text, the selection and the undo history are all kept.

### Changed

- Compose Multiplatform 1.12.2.

## [0.6.2] - 2026-10-12

### Fixed

- On Android, when a host put its own bars below `CodeEditorLayout`, the keyboard toolbar
  floated above the soft keyboard with a gap the height of those bars, because the editor
  padded itself by the whole keyboard height. It now pads only by the part of the keyboard
  that covers it, so the toolbar sits right on the keyboard.

## [0.6.1] - 2026-10-04

### Fixed

- The XML formatter left a tag spread over several lines out of the depth, but its closing tag
  still closed a level, so every line after it sat one level too far left. Depth now counts every
  line's tags, and a multi-line tag is re-indented as a block, keeping its continuation lines'
  alignment and leaving lines inside an attribute value alone.
- `EditorThemeParser` and the web's `registerTheme` ignored a theme's `editorError.foreground`,
  `editorWarning.foreground` and `editorInfo.foreground`, so squiggles always took the default
  colours. They now take the theme's, and fall back to the base theme's when unset.
- The gutter's diagnostic dots were drawn in `GutterAnnotationKind`'s fixed palette; they now use
  the theme's `errorColor`, `warningColor` and `infoColor`, as the squiggles do.
- The text shifted sideways as the gutter's diff and diagnostic lanes appeared and disappeared
  (on the first edit, after a save cleared the last diff bar, or as diagnostics came and went).
  The lanes now stay while there is a saved baseline or a source of diagnostics.

## [0.6.0] - 2026-10-03

0.6.0 replaces the editor's text field with a renderer and text input of its own on every
platform, so typing costs the same in any size of document, and builds a wave of features on it:
multiple cursors, column selection, a minimap, sticky scroll, bracket-pair colours, go to
definition, references and format. The web editor is on npm, and takes languages and themes
registered from JavaScript. The public API breaks where it assumed one whole-document text field;
[`docs/MIGRATION_0.6.md`](docs/MIGRATION_0.6.md) lists every change with a before and after.

### Added

- **The editor's own renderer, on every platform.** `CodeEditorLayout` no longer wraps a
  `BasicTextField` holding the whole document: it lays out and draws only the lines on screen, from
  a cache of recently drawn ones, and takes its own text input. Keys follow VS Code's bindings
  (Cmd on macOS); input methods compose and auto-correct as in a text field, the web's seeing a
  window of text around the caret instead of the whole document; the clipboard goes through
  Compose's `Clipboard`, or on the web through the browser's clipboard events, which need no
  permission. Mouse: click, Shift+click, Alt+click for another caret, double and triple click,
  drag, and a right-click menu. Touch: tap, long press, selection handles with the platform's text
  toolbar, and Android's magnifier. On the web's 5,000-line reference document the editor settles
  about 70 ms after mounting (3.2 s in 0.5) and 8 to 10 ms after a keystroke (3.7 s), and loses
  no keys at any typing speed (15 to 29 of 30 at 10 keys a second). See `docs/MIGRATION_0.6.md`.
- `EditorOptions`, passed as `CodeEditorLayout(options = …)`: read-only, soft wrap and the gutter
  switches, plus `highlightCurrentLine`, `matchBrackets`, `bracketPairColorization`,
  `stickyScroll`, `showMinimap`, `tabSize`, `insertSpaces` and `renderWhitespace`.
- Whitespace drawn as VS Code draws it: `EditorOptions.renderWhitespace` (`RenderWhitespace`:
  `None`, `Boundary`, `Selection`, `Trailing`, `All`; `Selection` by default, as in VS Code) shows
  spaces as dots and tabs as arrows in `EditorTheme.whitespaceColor` (read from a VS Code theme's
  `editorWhitespace.foreground`; the text colour, faint, when unset). Tabs are now as wide as the
  columns to the next tab stop of `tabSize`, instead of about one character.
- Snippet completions, as Monaco's `InsertAsSnippet`: a `CompletionItem` with `isSnippet` inserts
  `insertText` in VS Code's snippet syntax (`$1`, `${1:placeholder}`, `${1|one,two|}`, `$0`,
  `$TM_SELECTED_TEXT` and the other `TM_` variables) and selects its first tab stop. Tab and
  Shift+Tab step through the stops, a stop written twice is edited at both places, a choice offers
  its options in the completion list, and Escape, the final stop or a caret moved elsewhere ends
  it. Its lines follow the indentation of the line they land on unless `keepWhitespace` is set.
  The built-in Kotlin, XML, TOML and JSON completions use them (an XML attribute leaves the caret
  between its quotes), and a language server's snippets (`insertTextFormat` 2) are filled in
  instead of stripped. On the web, `insertTextRules` (`CompletionItemInsertTextRule`).
- Token colours by Monaco's token names: `TokenType.scope` gives every type a dotted name
  (`keyword`, `comment`, `delimiter`, ...), and a type without its own entry in
  `EditorTheme.tokenColors` takes the entry of the longest prefix of its name that has one, so
  `comment.doc` takes `comment`'s colour unless the theme gives it its own. `NamedTokenType` moved
  to `:editor` (`com.aardarch.aardink.core`) for this. The built-in languages name more: KDoc and
  JSDoc are `comment.doc`, `if`/`return`/`throw` and the other control keywords `keyword.flow`,
  escapes in strings `string.escape`, and numbers `number.hex`, `number.binary` and
  `number.float`; the VS Code themes colour `keyword.flow`, `string.escape` and `regexp` as Dark+
  and Light+ do.
- Bold, italic, underline and strikethrough in themes: `EditorTheme.tokenFontStyles`
  (`TokenFontStyle`), found by name as colours are, and read from a VS Code theme's `fontStyle`
  or a Monaco rule's.
- Multiple selections: `CodeEditorState.selections` and `setSelections` (the first is the primary
  one, as in Monaco), and a settable `selection`. Ctrl/Cmd+D adds the next occurrence, Ctrl+Shift+L
  selects them all, Alt+click and Ctrl+Alt+Up/Down add carets (Alt+click on a caret removes it,
  Alt+drag adds a selection), and typing, deleting, pasting, commenting and moving lines work at
  every one, each as one undo step that brings every selection back.
- Column (box) selection, as in VS Code: Shift+Alt+click or Shift+Alt+drag from the caret, a
  middle-button drag from where it starts, or Ctrl+Shift+Alt+arrows and PageUp/PageDown
  (Cmd+Shift+Option on macOS). Rows are the ones on screen, so wrapped rows count and folded lines
  do not; a row whose text ends before the box is left out.
- An input method composing with several carets composes at the primary one and, when the
  composition ends, puts the result at every other caret in the same undo step; an input method's
  own backspace and corrections of the word before the caret happen at every caret too.
- Line commands with VS Code's keys: toggle comment (Ctrl/Cmd+/), move lines (Alt+Up/Down), copy
  lines (Shift+Alt+Up/Down), delete lines (Ctrl/Cmd+Shift+K). Tab and Shift+Tab work on every
  selection. `CommentSyntax` and `IncrementalTokenizer.commentSyntax` say how a language comments;
  the built-in languages fill it in.
- A Monaco-style undo surface: `canUndo`, `canRedo`, `pushUndoStop()`, `alternativeVersionId`
  (compare it with the value stored at save time to know whether the document is dirty) and
  `lastChangeKind` (`EditChangeKind.Edit`, `Undo`, `Redo`, `Flush`).
- Find and replace: `FindReplaceState.show(replace)` and `replaceMode`, Ctrl+H opens the panel in
  replace mode, and the panel has a toggle for the replace row. Searches stop at
  `EditorLimits.maxFindMatches` (10,000, shown as "10000+"), run in chunks on the web, and a new
  query cancels one still running.
- Editor chrome, each switchable in `EditorOptions`: the caret's line is highlighted in
  `EditorTheme.lineHighlight`; the bracket pair the caret touches is boxed; and brackets are
  coloured by nesting depth from the new `EditorTheme.bracketPairColors` (VS Code's colours by
  default; `EditorThemeParser` reads `editorBracketHighlight.foreground1` to `6`). Brackets in
  strings and comments are left alone. Tab and Shift+Tab indent by `tabSize` spaces, or by a tab
  without `insertSpaces`.
- Sticky scroll (`EditorOptions.stickyScroll`): the first lines of the blocks the top of the view
  is inside (up to five, from the folding provider's ranges) stay pinned at the top, each pushed
  up as its block ends; a click scrolls to it.
- A minimap (`EditorOptions.showMinimap`): the whole text in small at the side, as blocks in its
  token colours, with a slider over what is shown; a press jumps there and dragging scrolls. It
  adds under half a millisecond per frame while scrolling 5,000 lines on the web.
- Popups where the work is. With a hardware keyboard, completions open as a list at the caret
  (Ctrl+Space asks for them; the arrows move through them, Enter or Tab takes one, Escape closes
  it); touch devices keep the strip above the keyboard. Signature help sits above the caret,
  quick fixes at their diagnostic, and all of them flip to the other side of the line or move
  sideways to stay inside the window. Hover documentation (`LanguageService.hoverDoc`, which the
  editor never showed before) appears when the mouse rests on a symbol for half a second, and
  from the touch menu's "Info".
- Go to definition, references and format, which language services offered but the editor never
  used. F12 or Ctrl/Cmd+click goes to the definition of the symbol there (holding Ctrl/Cmd
  underlines a symbol that has one); a definition in another file goes to the new
  `CodeEditorLayout(onNavigateToLocation)` for the host to open. Shift+F12 lists the references at
  the caret, to step through with the arrows and open with Enter or a click. Shift+Alt+F formats
  the selection (`formatRange`) or the whole document (`format`), changing only the lines that
  differ, as one undo step, so carets and folds elsewhere stay put. The right-click menu has all
  three. The mouse pointer is a text cursor over the text.
- Diagnostics without a host. `CodeEditorLayout(diagnostics = null)`, the default, asks the
  language service 500 ms after the editor appears and after each pause in typing, drops any
  answer for text that has changed since it asked, and reports each list through the new
  `onDiagnosticsChange`. On the web the built-in languages' checks pause for frames as they go.
  While the text is edited, every diagnostic (the host's too) moves along with the text it marks
  instead of staying at its old offset until the next list.
- Grammars as data: `DeclarativeGrammar.parse(json)` reads a subset of Monaco's Monarch (states,
  rules of regex, action and next state, `cases`, capture groups each with an action of its own,
  `include`, `@rematch`, `defaultToken`, `ignoreCase`, `tokenPostfix`, `@name` regex attributes),
  and `DeclarativeTokenizer(grammar)` highlights with it, a line at a time and incrementally.
  Lookbehind is refused when the grammar is read, with where it is. Tokens get a
  `NamedTokenType(name)`, dotted as in Monaco (`tag.mylang`, `comment.doc`); the bare names
  `comment` and `string` get the editor's own types, and any name with a `comment` or `string`
  part is a comment or a string to the editor (no bracket colours inside it). A Monarch grammar
  exported from Monaco reads unchanged.
- `CodeEditorState.tokensForLine(line)`: the syntax tokens of one line, replacing the removed
  `tokenCache`.
- `CodeEditorState.tokenizer` is settable: switching the language of an open document keeps its
  text, selection and undo history. On the web, `updateOptions({ language })` now does this too.
- The keyboard toolbar types through the typing rules, as a key does: its `(` gets a `)`.
- **Web:** `@aardarch/aardink-web` is published to npm with every release, through npm trusted
  publishing with provenance: `pnpm add @aardarch/aardink-web`. Pre-release versions go to the
  `next` dist-tag.
- **Web:** languages and themes of your own without building a wasm executable.
  `registerLanguage` takes a Monarch grammar (with `extends: "xml"` to keep a built-in language's
  service) and JavaScript functions for completions, hover and diagnostics, answered at once or
  with a Promise; `defineTheme` / `registerTheme` take Monaco's theme data or VS Code theme JSON,
  whose colours and font styles reach token names by dotted prefix (`tag.mylang`, then `tag`). In
  Kotlin, `AardinkWeb.registerLanguage` with `WebLanguageProviders`, and `registerTheme`.
- **Web:** more of Monaco's editor API: `getSelections` / `setSelections`, `canUndo`, `canRedo`,
  `pushUndoStop`, `getAlternativeVersionId`, `format()`, `focus()`, `setBaseline(text)` for the
  diff lane, a second `onDidChangeContent` argument (`{ versionId, isUndoing, isRedoing, isFlush }`),
  the options `tabSize`, `insertSpaces`, `renderLineHighlight`, `renderWhitespace`, `bracketPairColorization`,
  `minimap` and `stickyScroll` (in Monaco's `{ enabled }` shape or as booleans), and
  `tokenize(text, languageId)` for debugging a grammar.
- **Web:** the language's own diagnostics show until the host calls `setDiagnostics`;
  `setDiagnostics(null)` goes back to them, and `AardinkWeb.onDiagnosticsChange` (in the npm
  package, `onDidChangeDiagnostics`) reports them in the same Monaco-marker shape.
- **Web:** a new editor waits up to half a second for its bundled font instead of flashing another
  font first, and `preloadAardink()` fetches the font early (`AardinkWeb.preloadFont()`).
  `dispose()` takes the editor's element out of the page (the editor now mounts into an element of
  its own inside the container), which from Compose Multiplatform 1.13 releases it entirely.
- `CodeEditorState.revalidate()` collects the language service's diagnostics again at once,
  without waiting for an edit, for when what they depend on outside the text has changed.
- **Web:** more control for a registered language's completions. `triggerCharacters` on the
  providers (as on Monaco's completion provider) open the list when typed, besides those of the
  language it `extends`. `inheritCompletions: false` in the definition leaves out that language's
  completions while keeping its diagnostics and folding, and an answer of Monaco's
  `{ suggestions }` shape with `exclusive: true` leaves them out for one request. Items take
  Monaco's `filterText`, `sortText` and `range` (the exact text an item replaces, so a provider
  no longer has to work around the characters the editor's guess stops at), the kinds
  `transform` and `colorRef` (or Monaco's `function` and `color`), and `documentation` as
  Monaco's `{ value }`. A hover's `example` is shown as code below it.
- **Web:** `revalidate()` (`AardinkWeb.revalidate`) collects the language's own diagnostics again
  at once, for when what a registered language's `provideDiagnostics` depends on outside the text
  has changed.
- `CodeEditorState.executeEdits(edits, selectionsAfter)` and `replaceText(newText)` apply edits, or
  a whole new text, as one undo step that keeps the history (unlike `loadText`), each edit reduced
  to the characters it really changes so carets, folds and diagnostics in unchanged text stay put.
  Overlapping edits are refused.
- **Web:** undoable programmatic edits. `replaceValue(text)` replaces the whole text as one undo
  step that keeps the history, unlike `setValue`, so an assistant's rewrite can be undone without
  losing the user's history; Monaco's `executeEdits(source, edits, endCursorState)` applies ranges
  the same way, and returns `false` in a read-only editor. Both reach `onDidChangeContent` with
  `isFlush: false` and a new `versionId`, and `undo()` returns `getAlternativeVersionId()` to its
  earlier value. In Kotlin, `AardinkWeb.replaceValue` and `executeEdits` with `WebEdit` and
  `WebRange`.

### Changed

- **Breaking:** `CodeEditorLayout`'s `readOnly`, `softWrap` and `show*` parameters are now fields
  of `options: EditorOptions`, and `diagnostics` is nullable: `null`, the default, collects them
  from the language service.
- **Breaking:** `CodeDocument` implements `CharSequence` and keeps its text in a gap buffer with a
  line index updated edit by edit, so a keystroke costs the size of the edit instead of a copy
  and a rescan of the whole document (10,000 keystrokes into 2 MB take ~20 ms on the JVM).
  `text` is built once per edit and shared.
- **Incremental tokenization.** The built-in tokenizers remember their last scan and, after an
  edit, rescan only from just before the change until the scan is back in step with the old one,
  so a keystroke in a large file costs a few lines instead of the whole document. On the web a
  large document now gets its visible lines highlighted first. `tokenizeLines` of a built-in
  tokenizer returns only the lines it rescanned, and recognises its own previous result as
  `previousTokens`; see `IncrementalTokenizer.tokenizeLines`. A wrapper that post-processes the
  list keeps working, with full scans.
- The first highlighting pass over a new document or language starts at once instead of after the
  typing debounce, and on the web a large document's pass runs in slices of about 8 ms, so frames
  keep coming while it works.
- Language services and folding providers receive a read-only snapshot of the document, taken
  when the request was made, instead of the live document that a service running on the compute
  dispatcher could see change mid-request.
- Undo groups edits as Monaco does: a run of typing until the caret moves, the kind of edit
  changes or a space follows a word (so undo removes a word at a time), backspaces together, and
  every other edit on its own. Undo and redo restore the selections from before and after the step.
- Replace All is one undo step instead of one per match.
- The find panel shows its replace row only in replace mode.
- A new `CodeEditorState` starts with the caret at the start of the text, as after `loadText`,
  instead of at its end.
- A touch selection gets the editor's own menu (cut, copy, paste, select all, and "Info" with a
  language service) instead of the platform's text toolbar, which cannot take items of an app's
  own.
- Selections are drawn in `EditorTheme.selectionColor` and find matches in
  `EditorTheme.findMatchColor` (the current one stronger), neither of which was used before; a
  find match inside a selection stays visible.
- The diff lane is recomputed 300 ms after the last edit rather than on every keystroke.
- **Web:** `AardinkWeb.mount` uses one shared language registry and theme map by default, which
  `registerLanguage` and `registerTheme` add to.

### Removed

- **Breaking:** `CodeEditorState.textFieldState`, the `annotatedText` parameter of
  `CodeEditorLayout`, `EditorGutter`, `DrawScope.drawSquiggles`, `annotateTokens`, `applyFolding`,
  and `EditorTheme`'s deprecated `fontFamily`, `fontSize` and `lineHeight`. See
  `docs/MIGRATION_0.6.md`.
- **Breaking:** `TokenCache` and `CodeEditorState.tokenCache`. Use
  `CodeEditorState.tokensForLine`.
- **Breaking:** `EditorUndoManager`, its `EditOperation` classes, and `CodeEditorState.undoManager`.
  Use `CodeEditorState.undo()`, `redo()`, `canUndo` and `canRedo`.

### Fixed

- Fast typing lost keys in large documents on the web (about half of them at 10 keys a second
  past 1,000 lines). None are lost now.
- After a line was inserted or removed, lines below it could show the previous line's syntax
  colours until the next tokenization pass, because cached tokens stayed keyed to their old line
  numbers. Colours now move with their text.
- The diff lane marked every line below an inserted line as modified; it now marks just the
  inserted one.
- Squiggles were placed by document offset against the folded layout, so they drifted once
  anything above them was folded; each is now drawn on its own line.
- Closed folds now follow edits above them instead of hiding the wrong lines until the next
  folding pass.
- `EditorThemeParser` gave a built-in type the colour of whichever of its theme's rules came last,
  so a theme with rules for both `keyword` and `keyword.control` could colour every keyword as a
  control keyword. Each type now takes its most general rule, and the more specific ones colour
  the sub-names.
- `EditorThemeParser` read an 8-digit colour as `#AARRGGBB`; VS Code themes write `#RRGGBBAA`,
  so translucent colours such as a line highlight came out wrong. It also reads `#RGB` and
  `#RGBA` now.
- A touch tap in the web editor did nothing once a mouse had been over the page (a hovering mouse
  pointer never lifts, and the tap waited for it).
- The npm package kept a failed load of its WebAssembly module, so after one network error every
  later `createEditor`, `registerLanguage` and `registerTheme` on the page failed too. The next
  call now loads again. Chrome still keeps a module whose download failed until the page is
  reloaded.
- The web editor kept its size when only its container changed (a splitter dragged, a container
  mounted into while `display: none` and shown later), so it was drawn at the old size and clicks
  landed in the wrong place. It now watches its container and follows it.
- The find panel did not take the keyboard focus when it opened, from Ctrl+F, Ctrl+H or the web's
  `showFind()`, so what was typed next went into the document. It now focuses its find field
  (the replace field for Ctrl+H with something already to find). In its fields Enter goes to the
  next match, Shift+Enter to the previous one, and Escape closes the panel and gives the focus
  back to the text.
- On touch screens the completion strip failed when two items had the same kind and label, as a
  web language and the built-in one it `extends` can both offer. Such items now each get their own
  key, and a built-in language no longer repeats a completion the extending language offers.
- XML and HTML offered element and attribute completions inside comments, CDATA sections,
  `<!DOCTYPE …>` and `<?xml …?>`, so Enter in a comment could write `android:name=""` into it.
  They offer none there now, and a `<!--` inside a closed CDATA section (or a `<![CDATA[` inside
  a closed comment) no longer turns them off for the rest of the document.
- The touch chrome the editor draws itself (the keyboard toolbar, the completion strip above
  it, the menu over a touch selection) and the right-click menu took the host's Material colours,
  so on the web, which has no Material theme, they were light over a dark editor. They now follow
  the active `EditorTheme`, built-in or registered: surfaces a shade off its background, text in
  its foreground, accents in its keyword colour. `KeyboardToolbarDefaults.style()` derives its
  defaults from `LocalEditorTheme` accordingly. The rest of the editor's popups and panels do
  too: the completion list at the caret, the hover, signature help, references and code action
  cards, the find/replace panel and its fields, the diagnostic banner (now tinted with the
  theme's error, warning or info colour), the go-to-line and rename dialogs and the attribution
  badge. Text in all of them is kept at 4.5:1 or more on its surface, lightened or darkened where
  a theme's own colour is too dim (Solarized Dark's text, VS Code Dark's keyword blue).

### Known issues

- **Web: a disposed editor is not fully released** (about 320 KB each) on Compose Multiplatform
  1.12. Reuse one editor with `setValue` and `updateOptions` rather than mounting one per view.
  Aardink adopts Compose Multiplatform 1.13, which fixes it, once it is stable.
- **Web: the console shows "Accessing `memory` via `wasmExports` is deprecated"** once, on load.
  Compose Multiplatform's resources library (1.12.1) reads memory the way Kotlin 2.4.20 deprecates
  when it loads the bundled font; it is harmless.
- Some checks need real devices and a person: input methods (CJK, dead keys, Gboard and Samsung
  keyboards), touch selection, the mobile soft keyboard, browser zoom, TalkBack and NVDA. See the
  checklist in `docs/WEB_INTEGRATION.md`.

## [0.6.0-rc3] - 2026-10-01

The third release candidate for 0.6.0, on Maven Central and on npm's `next` tag. For the web: a
failed module load can be retried, the editor follows its container's size, find takes the
keyboard focus, registered languages set their own completion trigger characters and can drop
their base language's completions, completion items take Monaco's `range`, `filterText` and
`sortText`, `revalidate()`, and `replaceValue`/`executeEdits` keep the undo history. Popups,
panels and touch chrome follow the editor theme. Its changes are listed under [0.6.0].

## [0.6.0-rc2] - 2026-10-01

The second release candidate for 0.6.0, on Maven Central and on npm's `next` tag, with
whitespace rendering, snippet completions, and theme colours and font styles by token sub-name.
Its changes are listed under [0.6.0].

## [0.6.0-rc1] - 2026-09-27

A release candidate for 0.6.0, on Maven Central and on npm's `next` tag. Its changes are
listed under [0.6.0].

## [0.5.0] - 2026-09-27

### Added

- Kotlin Multiplatform: `:editor`, `:languages` and `:languages-lsp` now build for JVM
  (desktop) and wasmJs (browser) in addition to Android.
- `CodeEditorState.textFieldState`, the `BasicTextField` interop point for the new
  `TextFieldState` input model.
- `com.aardarch.aardink.platform.EditorDispatchers` — platform-appropriate `compute` and
  `io` dispatchers. `Dispatchers.IO` does not exist on wasmJs.
- `com.aardarch.aardink.platform.PlatformInfo` and
  `KeyboardToolbarPlacement.platformDefault`, so a host can take the toolbar placement and
  modifier-key convention that suit the platform.
- `EditorTypography` and `LocalEditorTypography` — the editor's font family and metrics are
  now provided rather than hardcoded. `:editor` bundles no font; the defaults are unchanged.
- `CodeEditorLayout(onRequestGoToLine = ...)`, hardware-keyboard shortcuts (undo/redo,
  find, replace, go-to-line, Tab/Shift+Tab indent, Escape) and desktop/web scrollbars.
  `CodeEditorState.indentSelection()` / `outdentSelection()`.
- `WebSocketLspTransport` (wasmJs only) — a browser transport for `LspClient`, alongside the
  existing `StreamLspTransport` (JVM/Android) and `ChannelLspTransport` (common).
- Public ABI validation for every library, with committed dumps under `*/api/`.
- `com.aardarch:aardink-editor-web` (wasmJs), a browser bridge that mounts the editor into a DOM
  element behind a flat `AardinkWeb` API (`mount`, `getValue`, `setValue`, `patchOptions`,
  `onChange`, `setDiagnostics`, `dispose`, ...). It bundles JetBrains Mono (SIL OFL 1.1) for
  the font-less browser canvas, and comes with a compiled `@JsExport` template for the app
  module that builds the executable. See `docs/WEB_INTEGRATION.md`.
- `:sample-web`, a browser harness, and the `@aardarch/aardink-web` npm package it builds: the
  editor behind a Monaco-shaped `createEditor(...)` API, checked end to end in a real Vite app
  (`tools/vite-smoke/`). `AardinkWeb.setResourceUrl` lets a bundler serve the bundled font from
  wherever it emitted it.
- `IncrementalTokenizer.tokenizeFullCooperative` and `EditorLimits` — on a single-threaded
  host (wasmJs) documents over 64 KB are tokenized in chunks that yield to the event loop,
  and documents over 2 MB skip highlighting and folding. Both thresholds are configurable;
  Android and JVM tokenize off the UI thread and never consult them. The built-in tokenizers
  implement the chunked pass. The default delegates to `tokenizeFull`, so custom tokenizers
  need no change.

### Changed

- **Packaging.** Each library now publishes a Gradle Module Metadata root plus one artifact
  per target instead of a single `.aar`: `com.aardarch:aardink` resolves to
  `aardink-android`, `aardink-jvm` or `aardink-wasm-js` automatically. Existing Android
  consumers keep writing `implementation("com.aardarch:aardink:<version>")` unchanged — the
  mechanism is the one `kotlinx.coroutines` already relies on. A consumer that pinned the
  `.aar` classifier explicitly would need to stop doing so. Compose itself now arrives through
  Compose Multiplatform 1.12.1, which resolves to the matching AndroidX Compose artifacts on
  Android.
- The editor's text input moved from the deprecated `BasicTextField(TextFieldValue)` +
  `VisualTransformation` to `BasicTextField(TextFieldState)` + `InputTransformation` /
  `OutputTransformation`. `CodeEditorState`'s public surface is unchanged.
- `EditorThemeParser` parses with `kotlinx.serialization` instead of the Android-only
  `org.json`, which makes `:editor` compile as common Kotlin. This adds
  `kotlinx-serialization-json` as `:editor`'s only non-Compose runtime dependency.
- `LspClient` synchronises with a `Mutex` instead of `@Synchronized` / `ConcurrentHashMap` /
  `AtomicLong`, none of which exist in common Kotlin.
- `:languages` no longer applies the Compose compiler plugin — it contains no Compose code.
- The gutter sizes its line-number column by measuring the digits rather than assuming a
  fixed 0.7 em advance. The gutter is slightly narrower at the default font size.

### Known issues

- **Web: typing latency grows with document size.** Comfortable for a few hundred lines,
  noticeably laggy beyond ~1,000 lines of highlighted code (~1 s per keystroke at 5,000
  lines). Compose lays out the whole text field as one paragraph on every change. Measurements
  are in `docs/WEB_INTEGRATION.md#performance`.
- **Web: a disposed editor is not fully released** (~275 KB each), because Compose
  Multiplatform 1.12.1 offers no way to tear down a `ComposeViewport`. Reuse one editor with
  `setValue`/`updateOptions` rather than mounting one per view.
- Several browser checks (IME composition, touch selection, mobile soft keyboard, some
  browser shortcuts) have not yet been run on real devices; see the checklist in
  `docs/WEB_INTEGRATION.md`.

### Binary compatibility

- `CodeEditorLayout` gained a trailing defaulted `onRequestGoToLine` parameter. This is
  **source-compatible but not binary-compatible**: the Compose compiler encodes every
  parameter in a composable's JVM signature, so any added parameter changes it and a
  consumer compiled against an earlier build must be recompiled. That is inherent to
  adding a parameter to a `@Composable` and applies to any future one too. Recompiling
  is all that is required; no source change.

### Deprecated

- `applyFolding` — superseded by `EditorOutputTransformation`; kept for hosts that built
  their own field around it.
- `EditorTheme.fontFamily`, `EditorTheme.fontSize` and `EditorTheme.lineHeight` — these were
  never read by the editor. Provide `LocalEditorTypography` instead.

### Fixed

- Pasted or typed text now has CR LF (and a lone CR) normalised to LF. A paste from a Windows
  or browser clipboard used to leave invisible carriage returns in the document, which the caret
  could stop on, and mixed line endings. Text a host passes to `loadText` is still kept verbatim.
- An input pass that changed no text (on the web, every programmatic update of the field is
  echoed back this way) no longer advances `textVersion`. It used to schedule a second
  tokenization and report the change to listeners twice.
- `LspClient` no longer skips connection teardown when the host cancels its scope while the
  receive loop is running, which could leave pending requests waiting forever and the
  transport open.
- `LspClient.addDiagnosticsListener` / `removeDiagnosticsListener` now take effect before
  they return. Under lock contention they could previously be reordered or deferred past the
  notification they were registered for.
- `LspClient.stop()` no longer silently does nothing when its scope has already been
  cancelled.
- `CodeEditorState.loadText` now clears the text field's own undo history *after* syncing the
  field, so a freshly loaded document can no longer be undone back to the previous one.
- Tokenization no longer reads the token cache from a background thread while the main thread
  may be mutating it.
- The built-in regex tokenizers (Kotlin, TypeScript, JSON, TOML, CSS, Markdown) no longer take
  time quadratic in document size. Every rule was searched again from the cursor at every
  token, so a rule with no nearby match rescanned the rest of the document each time; one
  ~105 KB Kotlin file took over a minute on the JVM. Rule matches are now reused until the
  cursor passes them. Tokens are unchanged.
- Kotlin highlighting no longer freezes the browser. Its `class`/`object`/`interface`/`enum`
  declaration-name rule used a lookbehind, which Kotlin/wasm's regex engine evaluates at every
  position: a 3 KB file took about a second, and cost grew quadratically. Declaration names are
  now typed after scanning; 64 KB of Kotlin tokenizes in under 200 ms in the browser. Tokens
  are unchanged except in two contrived cases, a name after an `@fun` annotation or after a
  line comment ending in "fun", which were highlighted as functions and no longer are.

## [0.4.1] - 2026-09-12

### Changed

The Aardink icon in the sample app now styles better

## [0.4.0] - 2026-09-07

### Added

- **TOML Language Support**: Built-in TOML tokenizer (`TomlTokenizer`), folding provider (`TomlFoldingProvider`), and language service (`TomlLanguageService`) supporting Android Version Catalog completions, duplicate key diagnostics, auto-closing, and formatting. Diagnostics, formatting and folding all read the document through one string-and-bracket scanner, so multiline values, inline comments after a table header, quoted keys containing `=`, and brackets or `#` inside a quoted value are treated as the data they are. Table headers are recognised only at the start of a line, so an array value such as `deps = ["a", "b"]` is highlighted as strings rather than as a header.
- **Enhanced XML & HTML Services**: Smart tag auto-closing (`<tag>` -> `</tag>`, `</` tag completion), Android XML element/attribute/value completions, duplicate attribute diagnostics, unescaped `&` warnings, and tag-depth formatting. Formatting re-indents whole-line markup only, leaving text nodes and mixed content verbatim; attribute names are scanned with quote state so `foo=` inside a value is not an attribute; element and attribute names fold case only in HTML mode; a bare `&` inside an XML attribute value is flagged the same way as one in a text node, while HTML tolerates it and treats `<script>` and `<style>` contents as raw text; and a `>` typed in text content no longer auto-closes a tag that was already closed.
- **Enhanced JSON Service**: Auto-closing (`{`, `[`, `"`), value/property completions, duplicate key diagnostics on the decoded key so two escapes naming one member are one member, smart indentation, and 4-space JSON formatting. Completions after a comma follow the innermost container, skipping strings, so an array gets value completions and an object gets property completions, and an opening `[` offers values.
- **Kotlin Language Service**: Built-in `KotlinLanguageService` with syntax error diagnostics, dot completions for stdlib methods (`map`, `filter`, `let`, `apply`), `@` annotation completions (`@Composable`, `@OptIn`, `@Preview`), `@Composable` snippets, auto-closing, and formatting. Character literals, raw strings and nested block comments are recognised as such, so a `'}'`, a brace in a comment, or whitespace inside a `"""` string is never mistaken for structure, and a lone apostrophe in a backtick-quoted name opens no character literal when formatting.
- **Extended LSP Protocol Models & Contract**: `TextEdit`, `Location`, `CodeAction`, `SignatureHelp` data models in `:editor`, and extended `LanguageService` default methods for code actions, definition lookup, references, signature help, range formatting, and rename refactorings. `ParameterInformation.labelRange` lets a provider say where a parameter sits in the signature, so `foo(Int, Int)` highlights the parameter the server meant rather than the first text match. `CompletionItem.additionalEdits` carries edits that belong with a completion but sit elsewhere in the document, so accepting an auto-import completion inserts the symbol and its import in one undo batch. `LanguageService.supportsRename` lets a host tell in advance whether a rename affordance is worth offering, since `prepareRename` and `rename` both default to declining.
- **Atomic Multi-Edit Batch Application**: `CodeEditorState.applyTextEdits()` to apply multi-edit batches in reverse offset order and record them as single undoable operations in `EditorUndoManager`. Edits sharing an offset are applied last-to-first so that, as LSP requires, several inserts at one position appear in the order the batch lists them, and the selection is carried through the batch, so a rename or an import inserted above the caret moves it along instead of leaving it at an offset that now points into unrelated text.
- **LSP Editor UI Components**: Floating `SignatureHelpPopup` for parameter hints, `CodeActionMenu` popup for quick fixes/refactorings, "💡 Quick Fix" button in `AnnotationTooltip`, and `RenameDialog` prompt for symbol renaming. A rename whose edits arrive after the document has changed is discarded rather than applied to offsets that no longer mean what the server measured. The tooltip's dismiss and quick-fix controls are real buttons with accessibility labels and minimum touch targets (as are the find panel's arrow and close buttons), the rename dialog's text field is labelled, and the signature-help popup is taken down when the host detaches the language service. A diagnostic banner and its quick-fix menu are dismissed by any edit, including the fix itself, since the diagnostic's range no longer describes the text; a rename is dropped when the document was replaced while its dialog was open; and a completion list that outlives a keystroke has its provider-supplied ranges re-addressed, so an item accepted before the fresh list arrives still replaces the right span.
- **Rename & Completion Editor Hooks**: `CodeEditorState.requestRename()` opens the rename dialog for the symbol at an offset (resolved through the language service's `prepareRename`, which also decides whether rename is offered at all - a null answer means the symbol cannot be renamed and no dialog opens), so a host app can drive the rename refactoring from its own menu; `CompletionItem.replaceRange` lets a provider state the exact range a completion replaces - used for a language server's `textEdit` / `InsertReplaceEdit` - instead of the editor guessing a token boundary.
- **CSS LSP Sample**: The sample app now demonstrates the external language-server bridge end to end with an in-process CSS language server, including initialization, document synchronization, CSS completions, hover text, and live `!important` diagnostics.
- **External Language Server Bridge Module (`:languages-lsp`)**: New published module `com.aardarch:aardink-languages-lsp` shipping `LspClient` (coroutine JSON-RPC 2.0 client built on kotlinx-serialization, with multi-listener `publishDiagnostics` fan-out, an `initialize`/`initialized` handshake helper, and generic replies to `client/registerCapability`, `window/showMessageRequest` and `workspace/configuration` server requests), `LspTransport` (stdio/socket stream framing, with whole-frame writes serialised across concurrent senders), and `LspLanguageService` — a full `LanguageService` adapter that maps completions, diagnostics, hover, formatting, code actions, definition/references, signature help, prepare-rename and rename onto LSP requests with offset ↔ line/column conversion. Completion trigger characters come from the server's own `completionProvider.triggerCharacters` via `LspLanguageService.triggerCharactersFrom()`, so member completion after `.` works; code actions that pair an edit with a command are omitted rather than applied by halves; and a closed connection stays closed, so a request sent afterwards fails instead of waiting for an answer that cannot arrive. A rename or code action whose workspace edit reaches another file, or creates, renames or deletes one, is declined outright rather than half-applied, and an action the server marked `disabled` is never offered. The transport bounds the frame size it will allocate for, and a stream failure ends the connection instead of escaping the receive loop into the host's uncaught-exception handler. `core.Location` gained optional `line`/`column` fields so a cross-file definition/reference still carries a usable position. `LspRenameSupport` and `LspLanguageService.renameSupportFrom()` carry the server's `renameProvider` capability, so a server without rename support shows no rename command and one without `prepareRename` is not asked for a range it cannot give; any failed write or read, not only an `IOException`, ends the connection, and the transport is closed exactly once; a client whose coroutine scope was cancelled fails requests instead of hanging them; an edit ending on a line past the last one reaches the end of the document, as a whole-file formatting edit intends; and a code-action request forwards only the diagnostics that actually overlap its range, not a neighbour that merely abuts it. The module's only runtime dependencies beyond `:editor` are kotlinx-serialization-json and kotlinx-coroutines-core - it pulls in no Compose of its own.

## [0.3.1] - 2026-08-29

### Fixed

- Use compileDebugKotlin classpath for Dokka fix: keep commit lists as arrays in release scripts fix: update note on binary compatibility validator and enhance LanguageService description

## [0.3.0] - 2026-06-22

### Added

- Add adaptive launcher icons and update themes for Android 12+
- Refactor Dokka configuration and add version management
- Add spotless to sample app, floss files
- Add proper mascot to the sample app

### Fixed

- Rename variable for user input in version prompt for clarity

## [0.2.0] - 2026-05-12

### Added

- Show find and replace functionality in sample editor screen
- Add dokka markdown output

### Changed

- Simplify the sample ui logo/mascot placeholder
- Fix aardink namespace typo

## [0.1.0] - 2026-05-12

### Added

- Initial version 0.1.0 of Aardink
