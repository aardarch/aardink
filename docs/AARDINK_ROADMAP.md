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

# Aardink roadmap

Status: **in progress**, drafted 2026-10-22; the table below is current as of 2026-12-26. Continues
[`AARDINK_0.6_PLAN.md`](AARDINK_0.6_PLAN.md), which stays as the record of 0.6. In §1 to §8, facts
about the code are as of `v0.6.2` (commit `3fbaef6`); §9.1 to §9.4 are as of `v0.11.0`; §9.5 and
§9.7 onward, and §21, are as of `v0.15.0`; §22 is as of `v0.16.0`. There is no 1.0: each release raises the minor (§9).

## Progress

| Version | State | Notes |
| --- | --- | --- |
| 0.6.3 | Released 2026-10-22 | §4 items 1–5: function keys on the web, regex replacement groups, the semantics `setText` window, the `updateOptions` KDoc, CMP 1.12.2. CMP 1.13 waits for its stable release. |
| 0.7 | Released 2026-10-24 (0.7.1 on 2026-11-01) | §5 items 5.1 to 5.10, with the web side of each. Ledger approved 2026-10-22 (§11); what was built where it differs from it, and the symbols the ledger did not name, are in §11.1. `docs/MIGRATION_0.7.md`. JVM 706 tests, browser 648, all green. |
| 0.8 | Released 2026-11-02 | §6 items 6.1 to 6.10, with the web side of each. Ledger approved as a whole 2026-11-01 (§14); what was built where it differs, and the symbols it did not name, are in §14.1. `docs/MIGRATION_0.8.md`. JVM 798 tests, browser 726, all green; pre-push passes. Scope: document symbols, decorations, overview ruler, occurrences, linked editing, links, colour decorators, folding markers, keybindings as data, zoom. |
| 0.9 | Released 2026-11-08 | §7 items 7.1 to 7.4, with the web side of each, except TypeScript regexp literals (to §8.1) and `onTypeFormatting` (to §8.3). Ledger approved as a whole 2026-11-06 (§15), with `onOpenLink` on the web and `DismissInlineCompletion` added 2026-11-07; what was built where it differs, and the symbols it did not name, are in §15.1. `docs/MIGRATION_0.9.md`. The inline-layout spike passed every step (`docs/spikes/0.9-inline-layout.md`). Scope: the rest of LSP and `connectLanguageServer`, Markdown documentation and the detail pane, inlay hints, code lens, semantic tokens, ghost text, embedded grammars and language configuration. The two opt-in performance costs left open after release went to §8.4. |
| 0.10 | Released 2026-11-16 | §8, and what earlier versions left open (§16, "Carried in"): more built-in languages (TypeScript regexp literals among them), web provider parity (with the order of a host, a server and a base language), view options, find extras, format on type, the perf thread. Built on one branch, `feat/0.10`; ledger approved as a whole 2026-11-14 (§16); what was built where it differs is in §16.1. `docs/MIGRATION_0.10.md`. `semanticTokens/range` and the rescan of only an HTML body's changed lines were not built: moved to 0.12 (§9.1). |
| 0.11 | Released 2026-11-20 | Not in the roadmap: stylus handwriting on Android 14 and later, handed to the input method as `BasicTextField` does, and a stylus tip that taps, long-presses and scrolls as a finger does. |
| 0.12 | Released 2026-11-23 (0.12.1 on 2026-12-03); spike 2026-11-22 (`docs/spikes/0.12-diff-rows.md`), ledger approved as a whole 2026-11-22 (§17; as built in §17.1) | §9.1: the diff editor, side by side and inline, with the web's `createDiffEditor`; `semanticTokens/range` and the HTML body rescan carried in. |
| 0.13 | Built on branch `feat/0.13`; ledger approved as a whole 2026-12-13 (§18), with a model refused in a second editor and a server opening every model of its language; as built in §18.1, migration in `docs/MIGRATION_0.13.md`. Released 2026-12-13 | §9.2: models and view state. |
| 0.14 | Released 2026-12-14. Built on branch `feat/0.14` 2026-12-13, merged in #71. Ledger approved as a whole 2026-12-13 (§19), with the differences in §19.1, migration in `docs/MIGRATION_0.14.md`. The web spike is half done (`docs/spikes/0.14-web-accessibility.md`): what a headless browser shows is recorded, what a reader says is not. The checks by hand (`docs/ACCESSIBILITY.md`) have not been run | §9.3: accessibility, and the string table 0.15 was to bring, so that what a screen reader says is never a literal. The table only, in US English: no other language ships in 0.14. |
| 0.15 | Released 2026-12-15. Built on branch `feat/0.15` 2026-12-14, merged in #75. Ledger approved as a whole 2026-12-17 (§20), after the build and the release, with the differences in §20.1; migration in `docs/MIGRATION_0.15.md` | §9.4: i18n on 0.14's string table: `forLanguageTag`, British English, Brazilian Portuguese (#57's text) and Swedish, CLDR plural rules, the JSON form, the web's `locale` and `registerStrings`, right-to-left chrome. |
| 0.16 | Released 2026-12-21. Built on branch `feat/0.16`, merged in #92. Ledger approved as a whole 2026-12-17 (§21), before the build; the two reviews of the symbols, approved 2026-12-20 and 2026-12-21, and what differs, in §21.1; migration in `docs/MIGRATION_0.16.md` | §9.5: the API stability policy: three tiers (stable, `@ExperimentalAardinkApi`, `@InternalAardinkApi`), a deprecation rule, explicit API mode, the dumps checked against the last release, the key table and `index.d.ts` declared stable. No feature. |
| 0.17 | Built on `feat/0.17`, not released. Ledger approved 2026-12-26 (§22), after the spike | §9.8: host surfaces: view zones, content and overlay widgets, gutter glyphs and clicks, pointer and key events with a place, a command palette, one document in two layouts. A spike first. |
| 0.18 | Planned. Feature set accepted 2026-12-17; no ledger yet | §9.9: Monaco's shape on the web: namespaces, `Range` and the other helpers, `registerXxxProvider`, the model's and the editor's missing methods, a base URL for assets. Added beside what is there. |
| 0.19 | Planned. Feature set accepted 2026-12-17; no ledger yet | §9.10: languages: eighteen more grammars, JavaScript and JSX, JSON with comments, a JSON Schema service, words and snippets as completions, the tokenizer fixes of §9.6. |
| 0.20 | Planned. Feature set accepted 2026-12-17; no ledger yet | §9.11: navigation and the rest of LSP: type definition, implementation and declaration, peek definition, workspace symbols, call and type hierarchy, lazy resolves, workspace configuration and folders. |
| 0.21 | Planned. Feature set accepted 2026-12-17; no ledger yet | §9.12: editing and view options: diffs by word and moved code, `detectIndentation`, more commands, Unicode highlighting, minimap and sticky scroll options, rich-text copy. |

## 1. Where 0.6.2 stands

### 1.1 What the editor does

- **Rendering:** only the lines on screen are laid out, from a per-line cache; the web's
  5,000-line gates hold (mount to idle under 400 ms, key to idle p95 under 50 ms, no dropped keys;
  `tools/vite-smoke/perf.mjs`).
- **Editing:** multiple cursors, column selection, VS Code's line commands, undo grouped as Monaco
  does with `alternativeVersionId`, snippets with tab stops, choices and mirrors, find and replace
  (chunked, capped at 10,000 matches).
- **Chrome:** current-line highlight, bracket matching and pair colours, whitespace, a block
  minimap, sticky scroll from fold ranges, a diff lane (added and modified lines against
  `savedText`), squiggles and gutter dots.
- **Language:** `LanguageService` (completions, diagnostics, hover, signature help, code actions,
  definition, references, rename, format and formatRange, smartIndent, autoClose),
  `IncrementalTokenizer`, `FoldingProvider`, `DeclarativeGrammar` (a Monarch subset), nine
  built-in languages, and an LSP bridge (full-text sync, eleven requests).
- **Web:** a Monaco-shaped npm API, languages and themes registered from JavaScript (completions,
  hover and diagnostics providers).
- **Input:** the editor's own IME adapter on every platform, touch handles, a magnifier, the
  keyboard toolbar, a right-click menu.
- **Themes:** six built in, plus VS Code theme JSON (`tokenColors`).

### 1.2 What Monaco has that Aardink lacks

| Area | Monaco / VS Code | Aardink 0.6.2 |
| --- | --- | --- |
| Host events | `onDidChangeModelContent` with ranges, cursor and selection events with a reason, focus and blur, scroll, `onKeyDown` | Version counters only. `CodeDocument.addChangeListener`, `DocumentChange` and `snapshot()` are `internal` (`core/text/DocumentChange.kt:32`, `core/CodeDocument.kt:240`). The web's `onDidChangeCursor` gives a line and column. |
| Commands | `addCommand`, `addAction`, `trigger`, a command palette, customisable keybindings, chords | An internal `EditorKeyBindings` table and `EditorHostActions` callbacks that only `CodeEditorLayout` can supply (`ui/view/EditorController.kt:48`). No chords. F2, Ctrl+., F8, Ctrl+Shift+O, Ctrl+Shift+[ and ], Ctrl+J, Ctrl+L and Shift+Alt+Right are unbound. |
| Decorations | `deltaDecorations`, glyph margin, inline, line and after-content decorations, an overview ruler, view zones, content widgets | Nothing for hosts; no overview ruler. One `EditorDecorations` bag per frame (`ui/view/EditorDrawing.kt:56`). |
| Diagnostics | Multi-line ranges, `code`, `tags`, related information, a Hint severity, several marker owners, F8 navigation | `Diagnostic.range` is already an offset range and the tracker is range-based (`core/DiagnosticsTracker.kt:65`), but the web marshalling is single-line (`AardinkWeb.kt:424`). No code, tags, related information or Hint. No next-problem command. |
| Completions | The editor filters and sorts (`filterText`, `sortText`), 25 kinds, resolve, quick suggestions on letters, inline (ghost text) completions | `:editor` asks the service again on every keystroke and never reads `filterText` or `sortPriority` (`ui/CodeEditorLayout.kt:591`); only `WebLanguageService` filters. Eight XML-centric kinds. Letters only refresh an open list. |
| Navigation | Symbols and outline, breadcrumbs, go to symbol, peek, type and implementation definition, call hierarchy | None. Sticky scroll uses fold ranges. |
| Semantic UI | Occurrence highlight, linked editing of tag pairs, selection ranges, document links, colour decorators, inlay hints, code lens, semantic tokens | None. |
| Folding | Region markers, fold-all keys, LSP folding ranges, folding on indent | Provider ranges only; fold-all exists as `FoldState` methods with no key. |
| Options | Relative line numbers, rulers, indent and bracket guides, cursor style, smooth scrolling, `scrollBeyondLastLine`, wrap column and indent, wheel zoom, ligatures, `fontFamily` on the web | Fifteen `EditorOptions` fields; typography through `LocalEditorTypography` only; none of these. |
| Diff | Side-by-side and inline `DiffEditor`, deleted markers, revert hunk | The gutter lane: added and modified only. |
| Hover and docs | Markdown rendering | Plain text (documented as Markdown, not rendered). |
| Find | Regex `$1` in replacements, find in selection, preserve case, seed from the selection, F3, Alt+Enter | A regex replacement is inserted literally (`ui/CodeEditorLayout.kt:786`). None of the rest. |
| LSP | Incremental sync, cancel, shutdown, didSave, symbols, folding, highlights, colours, links, semantic tokens, inlay hints, code lens, `workspace/applyEdit`, progress, resolve | Full-text sync; eleven requests; a multi-file edit is rejected; formatting always sends `tabSize 4` and spaces (`LspLanguageService.kt:661`). |
| Languages | About 80 languages, language configuration as data, embedded languages | Nine languages. TypeScript, CSS and Markdown have no service, so no auto-close or Enter indentation. The XML completions are hard-coded Android lists (`internal/xml/XmlLanguageService.kt:777`). Monarch lacks `@nextEmbedded` and `brackets`; the only language configuration is `comments`. |
| Models | Several models per editor, `saveViewState` and `restoreViewState`, URIs, an EOL model | One document per state; no view state; `loadText` keeps CRLF while typing normalises it. |
| Accessibility and i18n | A screen-reader mode, an accessible diff, high-contrast themes, localised strings | One semantics node over 50 lines each side of the caret whose `setText` replaces the **whole document** (`ui/view/EditorInputNode.kt:205`, a data-loss risk); no semantics on popups; English only. |
| Web API | `revealLine*`, `getPosition` and `setPosition`, scroll getters, `getVisibleRanges`, `layout`, `getModel`, `fontFamily`, the full `languages.*` provider set | Missing. JavaScript providers are completions, hover and diagnostics only. `wordWrap` defaults to on (Monaco: off). |

### 1.3 Open items from 0.6

- Compose Multiplatform was pinned at 1.12.1; 1.12.2 came out on 2026-10-15. **Done
  2026-12-02:** 1.13.0 (stable 2026-12-01) is adopted, and W-1 is fixed. 1.13 alone did not fix
  it, as expected here: Skiko's `GL.contexts` and a per-window copy of the font kept about 350 KB
  per editor, and `dispose()` now releases both (`docs/WEB_INTEGRATION.md`, W-1).
  `checklist.mjs --gate W-1` fails CI on a leak; it lets garbage collection settle first, since
  one forced GC right after the cycles reported about 14 MB per 50 editors with nothing leaking.
  1.13's web input is a `contenteditable` element (compose-multiplatform-core#3167) that takes
  an edit's place from the browser's caret, which a browser never puts after a final line break:
  `editorImePadsTrailingLineBreak` shows it one more. Not reported upstream yet.
- **Chrome 155 broke the web performance gate**, which failed on `main` from 2026-10-07 to
  2026-10-21. The same 0.6.1 code measured key to idle p95 16 ms on Chrome 154.0.8037.92 and
  232 ms on 155.0.8059.39; `setValueToIdleMs` went from 18 to about 85 ms and the longest task
  grew, while key to change stayed at 3 ms. It reproduces locally on 155.0.8059.86 with the 0.6.2
  code on Compose 1.12.1 and 1.12.2 alike, so it is neither 0.6.3's changes nor the Compose bump.
  About 225 ms is the 150 ms tokenize debounce plus one long frame. Chrome fixed it upstream:
  CI's 156.0.8078.47 measures 15 ms with the same code (2026-10-21, the v0.6.3 run included), so
  the gate is unchanged; a machine still on Chrome 155 fails it locally until Chrome updates. If
  key to idle comes back on a later Chrome, trace the pass that follows the debounce.
- TypeScript regexp literals are not tokenized.
- The KDoc of `AardinkWeb.updateOptions` says a language change starts a fresh undo history; the
  code keeps it.

## 2. (Removed)

This section audited two consumer apps against the 0.6.2 API. What each version builds is
planned below on its own terms.

## 3. Principles and order

Carried over from 0.6:

- SemVer, with versions staying 0.x (there is no 1.0, §9): each release raises the minor and may
  break the API; a patch, kept for a fix that cannot wait, never does. Breaking commits carry `!`.
- Every public symbol lands in the current version's ledger (§11) with updated ABI dumps, and a
  `MIGRATION_0.x.md` entry when it breaks a consumer.
- The performance gates hold on every PR. No new runtime dependencies. `expect`/`actual` only
  under `platform/`. Never `Dispatchers.Default` or `IO` directly. No lookbehind. Never lay out
  the whole document.
- Each minor is one 0.6-style wave of about ten to fifteen PRs; the estimates below are per
  item. Performance runs as a thread through every version (§10).

Order: 0.6.3 (bugs a web host hits today), then 0.7 (host integration and the schema service),
0.8 (symbols, decorations and colours), 0.9 (LSP, ghost text, embedded grammars), 0.10 (languages,
web parity, performance), then from 0.12 one feature set per minor (§9): the diff editor, models
and view state, accessibility, i18n and the API stability policy (0.16), then host surfaces,
Monaco's shape on the web, languages, navigation and the rest of LSP, and editing and view options
(0.17 to 0.21, §9.7 onward).

## 4. 0.6.3: internal fixes, no API change

About five small PRs.

1. Function and navigation keys must not type a character on the web: guard
   `TypedTextDecoder.wasmJs.kt` on `event.key`. The JVM decoder never sees them.
2. A regex replacement expands `$1` to `$9` from the match groups (`ui/CodeEditorLayout.kt:786`).
3. The semantics `setText` edits only the exposed window of 50 lines each side of the caret,
   never the whole document (`ui/view/EditorInputNode.kt:205`).
4. Fix the stale `AardinkWeb.updateOptions` KDoc and the matching comment near line 103.
5. Compose Multiplatform 1.12.2 (the canary is green on it).

Separately, in whichever patch follows the first **stable** CMP 1.13: adopt it, make
`checklist.mjs` W-1 (which already measures the 50-cycle heap) fail on a leak, remove the "reuse one editor" guidance from the README and
`WEB_INTEGRATION.md`, and run the canary with `cmp-version` pinned to the candidate as the
pre-release gate. This is not tied to 0.7. **Done 2026-12-02** (§1.3); the canary had failed
since 2026-10-12 because 1.13 needs compileSdk 37.1, which the libraries now use.

## 5. 0.7: host integration and the shared XML schema

About fourteen PRs. Theme: the editor becomes controllable and observable by its host, on a phone
as well as with a keyboard, and `:languages` gains a schema-driven XML service, so a host need not
write the same XML language service twice, once in Kotlin and once in TypeScript.

### 5.1 Content and selection changes (`:editor`, `:editor-web`; 2 to 3 PRs)

- A public `ContentChange(offset, deletedLength, insertedText, startLine, startColumn,
  oldEndLine, oldEndColumn, version, isReset)`, batched per edit or undo step with its
  `EditChangeKind`. `insertedText` is required: 0.9's LSP incremental sync is built on it.
- `CodeEditorState.addContentListener` and `removeContentListener`, synchronous like the internal
  listeners (editing from inside a listener is forbidden), and `contentChanges():
  Flow<List<ContentChange>>` built with `callbackFlow`, so no dispatcher is involved.
- `CodeDocument.snapshot()` becomes public (it is cached per version).
- A selection listener with every selection and a reason (`Keyboard`, `Mouse`, `Api`, `Undo`),
  and a focus state.
- Web: `onDidChangeContent` gains `changes[]` with ranges; new `onDidChangeCursorSelection`,
  `onDidFocusEditorText`, `onDidBlurEditorText`, `getPosition`, `setPosition`, `revealLine`,
  `revealLineInCenter` and `revealRange`.

### 5.2 Commands (`:editor`, `:editor-web`; 3 PRs)

- A public sealed `EditorCommand`: format, formatSelection, triggerSuggest, showHover,
  showCodeActions, rename, insertSnippet(text), goToDefinition, findReferences, foldAll,
  unfoldAll, foldLevel, toggleComment, nextProblem, previousProblem, showFind, showReplace,
  goToLine, selectAllOccurrences, undo, redo; and `CodeEditorState.execute(command)`.
- Pure text commands run in the state. UI commands are posted as a pending request that
  `CodeEditorLayout` consumes, the pattern `requestRename` and `navigateTo` already use
  (`core/CodeEditorState.kt:230`, `ui/CodeEditorLayout.kt:235`). The layout publishes
  `availableCommands` into the state from its existing `SideEffect` (`ui/CodeEditorLayout.kt:678`),
  so `canExecute` needs no knowledge of services in core. A command runs only while a layout is
  composed, as rename already does.
- The internal enum called `EditorCommand` (`ui/view/EditorKeyBindings.kt:29`) becomes
  `KeyCommand` and maps onto the public commands, so keys and hosts share one path.
- Web: `trigger(source, id)`, `addCommand(keybinding, handler)`, `addAction({ id, label,
  keybindings, contextMenuGroupId, run })` and `getAction(id)`.

### 5.3 Host items in the touch chrome (`:editor`; 1 to 2 PRs)

- `KeyboardToolbarItem.Action(icon, label, command or onClick)` beside the characters.
- `touchMenuItems` and `contextMenuItems` on `CodeEditorLayout`.
- The default touch menu gains Format and Quick Fix when a service offers them.

### 5.4 Diagnostics model (`:editor`, `:editor-web`, `:languages-lsp`; 4 PRs, breaking)

- `Diagnostic` gains `code`, `codeDescription`, `tags` (Unnecessary draws faded, Deprecated
  struck through), `relatedInformation` and a `Hint` severity (a dotted underline; three
  exhaustive `when`s to extend). `lineNumber` becomes a computed property; the tracker already
  maintains it.
- Multi-line ranges already track and draw per line. The web marshalling gets `endLineNumber`,
  and the gutter puts a dot on every spanned line.
- A tooltip on hover or tap of a squiggle. F8 and Shift+F8 cycle problems with an inline peek.
- Web: `setDiagnostics` and `onDidChangeDiagnostics` carry the new fields.

### 5.5 The completion engine in `:editor` (`:editor`, `:editor-web`; 2 to 3 PRs)

- The editor filters (prefix, then fuzzy as VS Code does) and sorts by `sortPriority` and
  `filterText`. This is safe for a service that already pre-filters.
- `LanguageService.completionsAreIncomplete`, default `true`: ask again on every keystroke, as
  today. `false`: ask once per word and filter locally, Monaco's `isIncomplete`.
- A `quickSuggestions` option so letters open the list.
- `CompletionKind` gains Monaco's kinds; the eight existing entries stay. `commitCharacters` and
  `CompletionItem.detail`.
- `WebLanguageService` drops its own filter and maps the host's `{ suggestions, incomplete }`.

### 5.6 Language composition in Kotlin (`:editor`, `:languages`, `:editor-web`; 1 PR)

- `CompositeLanguageService(primary, fallback, inheritCompletions)` in `:editor` core with the
  web's merge rules: completions are the primary's plus the fallback's minus the same kind and
  label, diagnostics merge, hover is primary then fallback, trigger characters unite,
  `supportsRename` is either, everything else comes from the fallback.
- `WebLanguageService` becomes a JSON adapter over it, so the two cannot diverge.
- `LanguageDefinition.extending(base, overlay)` in `:languages`.

### 5.7 The schema-driven XML service (`:languages`, `:editor-web`; 3 PRs)

- `XmlSchema`: elements, attributes, types and enums, required attributes, parent and child
  rules, documentation and snippets, parsed from JSON.
- `XmlSchemaLanguageService(schema, base = XmlLanguageService)`: completions by nesting,
  attributes, enum values and required-attribute snippets; hover documentation; diagnostics for
  unknown elements and attributes, bad enum values and missing required attributes.
- The hard-coded Android lists in `internal/xml/XmlLanguageService.kt:777` become the default
  schema.
- Web: `registerLanguage({ extends: 'xml', schema })`.
- Document symbols and colours for it follow in 0.8, when those interfaces exist.

### 5.8 Themes (`:editor`; 1 PR)

- `EditorThemeParser` reads Monaco `defineTheme` data (`base`, `inherit`, `rules`, `colors`) as
  well as VS Code JSON, so one theme file serves a host's web and Kotlin editors. A rule's `background` is
  honoured.

### 5.9 Keys (`:editor`; 1 PR)

- F2 rename, with a context-menu entry. Ctrl+. quick fix, with a lightbulb in the gutter.
  F3 and Shift+F3. Find seeds from the selection. Alt+Enter selects every match.

### 5.10 Correctness (`:editor`, `:languages`, `:languages-lsp`; 1 to 2 PRs, some breaking)

- `smartIndent` returns an indent string, so tabs come out when `insertSpaces` is false.
- The built-in formatters and `LspLanguageService.format(document, options)` honour `tabSize` and
  `insertSpaces`.
- `loadText` records the line ending: `EditorOptions.eol` and `document.eol`.

## 6. 0.8: structure and decoration

About sixteen PRs. Theme: the editor understands the document's structure and lets hosts draw on
it.

### 6.1 Tracked ranges (`:editor`; 1 PR, first)

- Generalise `DiagnosticsTracker.mapRange` and `mapOffset` (`core/DiagnosticsTracker.kt:68`, `:75`) into
  a `TrackedRanges<T>` document listener that diagnostics, decorations, symbols and colour
  swatches share.

### 6.2 Document symbols (`:editor`, `:languages`, `:editor-web`; 3 PRs)

- `LanguageService.documentSymbols(): List<DocumentSymbol>` with name, kind, range,
  selectionRange and children.
- A Go to Symbol picker (Ctrl+Shift+O), an optional breadcrumbs row, sticky scroll preferring
  symbols over fold ranges, `CodeEditorState.symbolAt(offset)` and `onSymbolAtCaretChange`.
- The built-in XML, HTML, JSON, TOML, Kotlin and Markdown services and the schema service provide
  them. A host can map the caret to an element of its own preview with them.

### 6.3 Decorations (`:editor`, `:editor-web`; 3 PRs)

- A `DecorationSet` on `CodeEditorState`: inline background, underline and border, whole-line
  background, gutter glyph, minimap colour and an overview-ruler lane. Ranges follow edits
  through `TrackedRanges`. All of it fits the existing per-line draw loops.
- Inline `before` and `after` text is **not** in this item: it changes a line's width and
  wrapping, and moves to 0.9 with inlay hints (§7.3).
- Web: `deltaDecorations` and `createDecorationsCollection` with Monaco's option names.

### 6.4 Overview ruler (`:editor`; 2 PRs)

- Beside the scrollbar: diagnostics, find matches, selections, diff and host decorations. The
  minimap shows the same marks.

### 6.5 Semantic helpers (`:editor`, `:languages`; 4 PRs)

- `documentHighlights`: occurrence highlight when the caret rests. The fallback word highlighter
  runs through `FindEngine.findAllCooperatively` on `state.computeDispatcher` under the
  `maxFindMatches` cap, never as a synchronous scan.
- `selectionRanges` with Shift+Alt+Right and Left to expand and shrink the selection; the fallback
  uses brackets, strings, lines and folds.
- `linkedEditingRanges`: an XML or HTML tag pair renames as you type, built in.
- `documentLinks`: URLs, and `<include component="…">` through the service, opened with
  Ctrl+click.

### 6.6 Colour decorators (`:editor`, `:languages`; 2 PRs)

- `LanguageService.documentColors()` draws a swatch before the token; a click opens a colour
  picker popup (hex, HSV, alpha); `colorPresentations` writes back as a `TextEdit`.
- Built in for `#rgb`, `#rgba`, `#rrggbb` and `#rrggbbaa` in CSS, XML, JSON and TOML, and for
  colour-typed schema attributes. A host's service supplies its own colour references.

### 6.7 Folding (`:editor`, `:languages`; 1 PR)

- Region markers as language data, folding on indent as a fallback, Ctrl+Shift+[ and ], and the
  `Ctrl+K Ctrl+0`, `Ctrl+K Ctrl+J` and `Ctrl+K Ctrl+1` to `5` chords (the first chord support).
  `FoldKind` on fold ranges.

### 6.8 Keybindings as data (`:editor`, `:editor-web`; 2 PRs)

- `EditorKeyBindings` becomes a public immutable map the host can copy and override through
  `EditorOptions.keyBindings`.
- The remaining VS Code keys: Ctrl+J join lines, Ctrl+Shift+\ jump to bracket, Ctrl+U cursor
  undo, Ctrl+K Ctrl+D skip occurrence, Ctrl+F2 change all occurrences, Shift+Alt+I carets at line
  ends, sort lines, upper and lower case, trim trailing whitespace, Ctrl+Up and Down scroll,
  Ctrl+K Ctrl+C and Ctrl+U, Shift+Alt+A block comment, Ctrl+Enter and Ctrl+Shift+Enter insert a
  line, Ctrl+L select line, a click on a line number selects it.

### 6.9 Zoom and typography (`:editor`; 2 PRs)

- `EditorOptions.fontSize` and `lineHeight` overrides, `pinchToZoom` with `onFontSizeChange`,
  Ctrl+=, Ctrl+- and Ctrl+wheel, `fontLigatures`.
- `EditorTheme.fromColorScheme(ColorScheme, dark)` for Material 3 dynamic colour.
- `CodeBlock(text, tokenizer, theme)`: a read-only highlighted composable with no input and no
  gutter, for reference screens.

### 6.10 Web (`:editor-web`; 1 PR)

- `getVisibleRanges`, `onDidScrollChange`, `getScrollTop` and `setScrollTop`, `layout()`, and
  diagnostic owners (host, language and others) in the shape of Monaco's `setModelMarkers`.

## 7. 0.9: language depth

About eighteen PRs. Theme: everything a language or an assistant can tell the editor, rendered
where Monaco renders it. This version holds the roadmap's one architectural change, inline content
that changes line layout, and it gets a spike first, as the 0.6 renderer did.

### 7.1 LSP completeness (`:languages-lsp`, `:editor-web`; 8 to 10 PRs)

- Incremental sync from `ContentChange`; `$/cancelRequest` when the coroutine is cancelled;
  `shutdown` and `exit`; `willSave` and `didSave`.
- `documentSymbol`, `foldingRange`, `documentHighlight`, `documentColor` and `colorPresentation`,
  `documentLink`, `selectionRange`, `linkedEditingRange`, `completionItem/resolve`,
  `typeDefinition`, `implementation`, `declaration`. (`onTypeFormatting` moved to §8.3.)
- `workspace/applyEdit` through an `onApplyWorkspaceEdit` host callback, so multi-file renames
  stop being rejected. `$/progress`, `logMessage` and `showMessage` to host callbacks.
  `positionEncoding` negotiation and pull diagnostics.
- The server's capabilities decide which features the editor enables.
- The npm package exposes LSP over WebSocket: `connectLanguageServer(url, languageId)`.
- Semantic tokens, inlay hints and code lens are in §7.3.

### 7.2 Markdown in hover and documentation (`:editor`; 2 PRs)

- An in-house Compose Markdown renderer (headings, code blocks highlighted by the editor's own
  tokenizers, lists, links, emphasis) for `HoverDoc`, completion `documentation` and signature
  help. No third-party renderer: the no-new-dependency rule applies.

### 7.3 The inline-layout spike and inline UI (`:editor`, `:editor-web`; 1 spike + 4 PRs)

- A spike on `VisualLineMap` and `LineLayoutCache` for content that changes a line's width or
  adds rows, kept per line and on demand.
- Then: inline `before` and `after` decorations; inlay hints through `LanguageService.inlayHints`
  and LSP; code lens rows above declarations with host commands; semantic tokens overlaying
  syntax tokens as a `TokenStore` layer; and **inline completions (ghost text)** through an
  `InlineCompletionProvider`, Tab to accept and Alt+] to cycle, with
  `registerInlineCompletionsProvider` on the web. Ghost text is the natural surface for an AI
  assistant in the host.

### 7.4 Monarch and language configuration as data (`:languages`; 3 PRs)

- `@nextEmbedded` and `@pop` embedding of another *declarative* grammar: the tokenizer's `Stack`
  gains an embedded stack and a grammar id, structural equality keeps the incremental rescan
  rule, and a grammar resolver by id is new API. Also `switchTo`, `goBack`, `$S0`, `$#`,
  `brackets` and `log`.
- `LanguageConfiguration` (brackets, autoClosingPairs, surroundingPairs, onEnterRules,
  wordPattern, folding markers, comments, indentationRules) parsed from VS Code's
  `language-configuration.json`, giving every grammar-only language auto-close, surround and
  Enter indentation.
- TypeScript regexp literals by a lookbehind-free heuristic. Not built in 0.9: moved to §8.1.

## 8. 0.10: languages, web parity, performance

About fifteen PRs.

### 8.1 Built-in languages (`:languages`; 1 PR each)

- TypeScript, CSS and Markdown get configuration-driven services, with a CSS formatter and
  Markdown table formatting. Kotlin gets hover and signature help for its static catalogue.
- Grammar-as-data languages with configurations and golden-token tests: YAML, Properties and INI,
  Shell, Python, SQL, Java, Groovy and Gradle, Dockerfile, diff, SCSS and LESS.
- CSS and JavaScript embedded in HTML needs the CSS and TypeScript grammars as data first, so it
  lands here, after §7.4.
- TypeScript regexp literals, moved from §7.4: the scanner's only state is its position, so telling
  `/` after a value from a regexp needs a hook in `RegexTokenizer` that sees the token before, and a
  measurement on wasm of what it adds to each rescan. The `regexp` theme key exists already.

### 8.2 Web provider parity (`:editor-web`; 2 PRs)

- JavaScript providers: `provideDefinition`, `provideReferences`,
  `provideDocumentFormattingEdits`, `provideSignatureHelp`, `provideCodeActions`,
  `provideRenameEdits`, `provideFoldingRanges`. (`provideDocumentSymbols` and
  `provideDocumentColors` came in 0.8; inline completions are §7.3's
  `registerInlineCompletionsProvider`.)
- `fontFamily` through `registerFont(name, url or bytes)`: wasmJs code in `:editor-web`, no
  `expect`.
- Theme keys for the minimap, scrollbar, guides and widgets; high-contrast built-in themes; a
  Monaco rule's `background` drawn (§11.1).
- `wordWrap` defaults to off as in Monaco (breaking on the web only, flagged).
- A host, then a language server, then the base language. In 0.9 a registered language's providers
  and the built-in language it `extends` both answer before a server (§15.1), so a language with
  `extends: 'json'` keeps JSON's formatter and outline ahead of a real server's. A true order needs
  `WebLanguageService`'s completion logic to tell the host's answers from the base language's.
- Alt+character keys on the web. Compose's web input takes any key that makes a character without
  Ctrl or Cmd as typing, so Alt+K in `addCommand`, and the default Shift+Alt+A and Shift+Alt+I, never
  reach the bindings; 0.9 catches only Alt+] and Alt+[ before it. Catch every Alt+character that has
  a binding, leaving AltGr (Ctrl+Alt) to typing.

### 8.3 View options and find extras (`:editor`; 3 PRs)

- Indent guides with the active one highlighted, bracket-pair guides, rulers, relative and
  interval line numbers, cursor style and blinking, smooth scrolling, `scrollBeyondLastLine`,
  `wrappingIndent`, `wordWrapColumn`, `cursorSurroundingLines`, drag and drop of a selection.
- Find in selection, preserve case, a search history, a replace preview, and an
  `onSearchWorkspace` hook for Ctrl+Shift+F.
- Format on type, moved from §7.1: `LanguageService.formatOnType` (suspend) and
  `formatOnTypeCharacters`, `EditorOptions.formatOnType`, off by default, and LSP
  `onTypeFormatting`. `attach` cannot do it alone, because the request needs `tabSize` and
  `insertSpaces` and `CodeEditorState.formattingOptions` is internal.

### 8.4 Performance (all modules; 3 PRs)

- The wasm bundle: measure skiko slimming options, document Brotli, load the font lazily, strip
  unused Compose resources; target under 3 MB gzipped.
- Android: startup measurement and a baseline profile generated in `:sample`
  (`profileinstaller` only in the sample, never in `:editor`).
- JVM and Android performance gates; today only the web is gated.
- A cheaper plain-text-with-find path above the `EditorLimits` size where highlighting turns off.
- Whole-document answers on wasm (§15.1, Still open): parse a large LSP answer in slices, ask for
  semantic tokens less often while typing or through `semanticTokens/delta`, and keep a keystroke's
  code lens cost off the document's size. Then put `perf.mjs --hints` and `--semantic` under
  `--gate`.
- An edit in an HTML `<script>` or `<style>` body rescans only its changed lines: keep each
  block's own scan, which the CSS, TypeScript and JSON tokenizers' caches of four cannot hold
  for them (§16.1, CSS and JS inside HTML; PR #45 review). Not built in 0.10: moved to 0.12
  (§9.1).

## 9. After 0.11: one feature set per minor

There is no 1.0 (decided 2026-11-22). Each release raises the minor, and each minor carries one
feature set, as 0.7 to 0.10 did. What was planned for 1.0 is spread over 0.12 to 0.16 below, the
diff editor first. 0.17 to 0.21 were planned on 2026-12-17, after 0.15, from a new reading of the
code against Monaco (§9.7); they are in §9.8 to §9.12, after the backlog, which keeps its number. A minor's ledger is drafted from its section here when its wave starts and is
approved before any code, as §11, §14, §15 and §16 were.

### 9.1 0.12: diff editor (`:editor`, `:editor-web`; about fifteen PRs)

What exists to build on, as of `v0.11.0`:

- The gutter's diff lane compares the text with the host's `savedText` through
  `SimpleDiffProvider` (`core/SimpleDiffProvider.kt`), which trims the common first and last lines
  and compares the rest line by line in place. It reports `Added` and `Modified` lines only, never
  a deletion, and only on the current side. The layout calls it directly, 300 ms after typing
  stops, so a host cannot supply its own `DiffProvider`, and the lane's green and blue are fixed
  colours (`ui/view/EditorGutterView.kt`), not theme keys.
- A real line diff, Myers's, exists only inside `MinimalEdits` (`core/edit/MinimalEdits.kt`,
  internal), which turns a format or a `replaceValue` into small edits. Past 2,000 line edits it
  gives up and returns one edit over the whole text.
- Rows inside a line's layout exist for code lenses (`Injection.rowAbove` in `ui/view/OffsetMap.kt`,
  `ui/view/InlineContent.kt`), but they carry text only, with no full-width background.
- Decorations already colour whole lines, the gutter and the overview ruler, and
  `CodeEditorState.viewport` reports the scroll. `EditorCommand.ScrollTo(top)` scrolls vertically
  only.

The work:

1. **Computing the diff.** A public diff over two texts in `:editor`, on Myers's algorithm: line
   changes with their line ranges on each side, and the changed characters inside each changed
   pair of lines. Options as Monaco's: `ignoreTrimWhitespace`, `maxComputationTimeMs`, and a size
   past which the answer is one change over the region. It runs on `computeDispatcher`, never
   while a key is handled. `MinimalEdits` then uses the same core.
2. **The gutter lane.** Markers for deleted lines; `DiffProvider` as a `CodeEditorLayout`
   parameter; the lane's colours from the theme (`ChromeColors`, read from Monaco's
   `editorGutter.addedBackground`, `modifiedBackground` and `deletedBackground`). `LineDiffKind`
   gains `Deleted`, which breaks an exhaustive `when` in a consumer.
3. **`CodeDiffEditorLayout(original, modified)`**, two `CodeEditorState`s, side by side or inline:
   - Side by side, the two sides stay line for line through filler rows: a new internal kind of
     injected row, blank and full width, with a background. Vertical and horizontal scrolling are
     shared, which needs a horizontal scroll command (`ScrollTo` with a `left`, or a command of its
     own; the ledger decides). The split can be dragged. The original is read-only unless
     `originalEditable`.
   - Inline, the deleted lines are read-only rows above the modified line, coloured by the
     original's tokens.
   - Below a width (`renderSideBySideInlineBreakpoint`) a side-by-side editor shows inline, so a
     phone gets the inline view.
   - Inserted and removed lines and characters take their backgrounds from the theme (Monaco's
     `diffEditor.insertedTextBackground`, `removedTextBackground`, `insertedLineBackground` and
     `removedLineBackground`), drawn as decorations. Each change has a mark in the overview ruler.
   - `hideUnchangedRegions` folds long unchanged runs, with a few lines of context either side and
     a row that shows them again.
   - The inline view's rows of another document's text inside a line's layout are the risk, as the
     inline layout was in 0.9. A spike (`docs/spikes/0.12-diff-rows.md`) answers it before the
     ledger is approved.
4. **Moving through changes and acting on them.** `EditorCommand.NextChange` and `PreviousChange`,
   bound to F7 and Shift+F7 in `EditorKeyBindings.Default`. Revert a change on the modified side,
   or accept it into the original when the original is editable, from the gutter and the context
   menu, each as one undo step. The host hears of each new diff and can read the current one.
5. **Web.** `createDiffEditor(container, options)` returning an `AardinkDiffEditor`:
   `getOriginalEditor()` and `getModifiedEditor()` (each an `AardinkEditor`),
   `setOriginalValue` and `setModifiedValue` until 0.13's models, `getLineChanges()`,
   `onDidUpdateDiff`, `goToDiff('next' | 'previous')` and `updateOptions` with
   `renderSideBySide`, `ignoreTrimWhitespace`, `originalEditable` and `hideUnchangedRegions`. A
   new template export, `aardinkCreateDiff`, in `Exports.kt` and `ExportsTemplate.kt` alike, which
   breaks template copies.
6. **Tests and samples.** The diff against a brute-force longest common subsequence on random
   texts, whitespace ignored, and the size fallback; Roborazzi scenes for side by side, inline,
   filler rows and folded regions; a diff page in `:sample` and `sample-web`; the smoke test
   drives `createDiffEditor`; `perf.mjs --diff` on the reference document with edits scattered
   through it, gated as the plain run is.
7. **Carried in from 0.10.**
   - `semanticTokens/range`, which needs an `:editor` symbol that gives a service the lines on
     screen (§16.1).
   - An edit in an HTML `<script>` or `<style>` body rescans only its changed lines (§8.4).

### 9.2 0.13: models and view state (`:editor`, `:editor-web`, `:languages-lsp`)

- `saveViewState()` and `restoreViewState()`: scroll, selections and folds.
- Several documents behind one layout (`setModel`), and URIs on documents.
- On the web, `getModel`, `setModel` and `createModel`, and the diff editor's `setModel` in place
  of its two values.
- A location in another file is followed: a definition, reference or rename across files opens the
  document through a host hook, where today it is left out (§16.1).
- `registerLanguage` takes `filenames` on the web, as `LanguageDefinition.fileNames` does in
  Kotlin.
- LSP over several open documents: one client, `didOpen` and `didClose` per model.

### 9.3 0.14: accessibility and the string table (`:editor`, `:editor-web`)

Revised 2026-12-13, after 0.13. The ledger is §19. Released 2026-12-14.

- **The string table first**, moved here from §9.4. Accessibility is mostly new strings: what is
  announced, what a popup is called, the accessible diff viewer. Written as literals in 0.14 and
  taken out in 0.15, each would be written twice. So `EditorStrings` and `LocalEditorStrings` land
  before the rest, with every string the editor shows or says today moved into them. US English
  is the base and the only language in 0.14: the release prepares the strings and translates
  none (decided 2026-12-13). A host can already override any of them. Other languages, the
  variants of English among them, are 0.15's (§9.4).
- **A spike on the web before the ledger is approved**, as 0.9's and 0.12's were. The web editor
  is a canvas in a `ComposeViewport`, and nothing in `:editor-web`, the npm package or the smoke
  test touches accessibility. What Compose 1.13 gives NVDA and VoiceOver of the semantics tree
  decides whether the web's screen-reader mode is the same work as Android's and the desktop's,
  or a DOM mirror of its own (`docs/spikes/0.14-web-accessibility.md`).
- A screen-reader mode (`accessibilitySupport`).
- Tab can leave the editor: a mode in which Tab and Shift+Tab move focus, as Monaco's Ctrl+M.
  Without it the editor is a keyboard trap (WCAG 2.1.2).
- Semantics for the popups, the gutter, diagnostics and folds.
- Live-region announcements: line and column, the problem count, the selected completion.
- An accessible diff viewer for 0.12's diff editor, as Monaco's.
- The high-contrast themes draw the current line, the selection and find matches as outlines
  (§16.1). `DecorationStyle.border` draws a box already; the theme keys are what is missing.
- Checked by tests over the semantics tree, **and by hand with TalkBack, NVDA and VoiceOver**. The
  manual checks have been open since 0.6 (`AARDINK_0.6_PLAN.md`), and a tree test does not hear a
  reader that reads a hundred lines again at every key.
- A performance run with the mode on (`perf.mjs --a11y`), gated as the plain run is: the mode
  changes what is worked out at each key.

### 9.4 0.15: the rest of i18n (`:editor`, `:editor-web`)

Revised 2026-12-13: the table itself moved to 0.14 (§9.3), in US English only. Every language
other than that, and every way of choosing one, is here. After 0.14 (2026-12-14), the ledger is
drafted in §20. Built on `feat/0.15` on 2026-12-14, with Swedish as a third language; what differs
from the ledger is §20.1. Released 2026-12-15; the ledger was approved as a whole on 2026-12-17.

- Finding a language: `EditorStrings.forLanguageTag(tag)`, by BCP 47's fallback (the tag, then the
  tag without its last subtag, then US English), and a `locale` option on the web. The editor
  still does not follow the system's locale unless the host asks.
- British English first, for `en-GB` and `en-AU`: a handful of overrides ("Colour"), and so the
  smallest proof that a language overrides only what it changes before a full translation leans
  on it.
- Brazilian Portuguese, from pull request #57's translation, with the credit §19 sets out; #57 is
  closed when it is in `main`, unless its author has reworked it onto the table by then.
- Where languages live, in `:editor` or in an artifact of their own, is decided by what they cost
  in `aardink-web.wasm`, measured when the second one lands.
- Strings as data: a JSON form of the table with CLDR's plural categories (`zero`, `one`, `two`,
  `few`, `many`, `other`), not `one` and `other` alone, which is wrong for Russian, Polish and
  Arabic. The JSON is loaded with the language tag whose plural rules it follows. On the web,
  strings registered from JavaScript in that form.
- More languages after those, each a set of overrides over the base, and a guide to adding one.
- Right-to-left chrome, and a check of the layouts with longer text: the find panel's row and the
  touch chips are one line and do not wrap.

### 9.5 0.16: API stability policy (all modules)

Revised 2026-12-17, after 0.15. The ledger is in §21, approved 2026-12-17. Released 2026-12-21; what
differs from the ledger is §21.1. What the code had before it is in §21, "What §9.5 found in the code"; in short, nothing in it says which symbols a host can
lean on: no annotation, no explicit visibility, one `@Deprecated` left from 0.7, and a README that
promised a major version for a break that every minor makes.

- **The policy, written down** (`docs/API_STABILITY.md`): what "stable" promises while versions
  stay 0.x, what a minor may still do to a stable symbol, and what a patch may not.
- **Three tiers.** Stable, which is everything not marked; `@ExperimentalAardinkApi`, an opt-in
  for what is not ready; `@InternalAardinkApi`, an opt-in for what is public only because another
  module needs it. Every public symbol is reviewed against the ledgers (§11 to §20) and put in one.
- **A deprecation rule:** one minor of `@Deprecated` before a stable symbol is removed or changes
  its meaning, still within 0.x. The 0.7 `Diagnostic` constructor is the first removal under it.
- **Explicit API mode** in the four libraries, so nothing becomes public by leaving a word out,
  and KDoc on every public symbol.
- **The ABI dumps as the contract:** a check against the last release's dumps that fails on a
  stable symbol that is gone without its minor of deprecation.
- **`EditorKeyBindings.Default` declared stable**, with a test that pins the whole table, so a
  changed default key is a listed break and not an accident.
- **The npm `index.d.ts` declared stable**, with the checks it has never had: that it compiles,
  that it names what `index.js` exports and nothing else, and that every `aardink*` call in
  `index.js` has an export behind it.
- Housekeeping with no API in it, carried from §9.6: the editor's text fields move to
  `TextFieldState` together, if the bundle holds.

### 9.6 Backlog, not in a version

Kept under this number, which earlier sections cite. An item that a version below has taken says
so; the rest are still in no version.

- ~~Compose Multiplatform 1.13, which fixes the W-1 leak, and a W-1 heap check that fails on a
  leak~~: done 2026-12-02 (§1.3).
- On the web, a document of 60,000 lines with code lenses takes about 400 ms to settle after a key
  (§16.1).
- TypeScript colours a template literal as one string, `${}` and all; CSS reads the `.png` in
  `url(x.png)` as a class (§16.1). Taken by 0.19 (§9.10).
- An inlay hint's label parts: their tooltips, commands and locations (§16.1). Taken by 0.20
  (§9.11).
- `signatureHelpTriggerCharacters` is accepted on the web and not used (§16.1). Taken by 0.18
  (§9.9).
- A regex tokenizer's partial pass can miss a string or comment opener that matched nothing until an
  edit more than 256 characters after it closed it; in JSON, TypeScript, CSS and HTML bodies (§17.1).
  Taken by 0.19 (§9.10).
- A diff's character changes are by character, so two different lines can share scattered letters
  (`pr`, `intln(`) and a run across lines takes the next line's indentation; Monaco extends them
  to word boundaries (§17.1). Taken by 0.21 (§9.12).
- A full highlighting pass's first slices can run one task of 65 to 100 ms on the web after
  `setValue` or a new diff original: a regex rule's first search can run far through the text before
  the pacer, which checks the clock every 256 tokens, can yield. Bound each rule's first search, or
  search in windows with the pacer between them (§17.1, `perf.mjs --diff --profile`). Taken by 0.19
  (§9.10).
- One model in two editors at once, for split views over one document: refused in 0.13 (§18), as a
  state has one viewport, one focus flag and one pending navigation. Taken by 0.17 (§9.8).
- The loaders beside the wasm files (`skiko.mjs`, `aardink-web.import-object.mjs`,
  `js-skiko-reexport-symbols.mjs`) are measured and not gated, and Compose 1.13 moved about 32 KB
  gzipped into them (§19, "The bundle before 0.14"). Gate them if they grow again with no Compose
  update behind it.
- The editor's text fields (find and replace, rename, go to line, the colour and symbol pickers) use
  `BasicTextField`/`OutlinedTextField` over a `String` or `TextFieldValue`, which Compose deprecates
  for the `TextFieldState` overloads. Move them all at once: moving only the two pickers put both
  implementations in the web bundle, 63 KB gzipped (3.4%) over its ceiling. The pickers'
  `@Suppress("DEPRECATION")` goes with them. Tried in 0.16 and taken back: all six moved, with every
  test passing, still cost `aardink-web.wasm` 20,764 bytes gzipped (1.1%; §21.1). Try again when
  Compose or Material drops the old implementation.
- `:sample`'s baseline and startup profiles were recorded on 2026-11-15, before Compose 1.13: R8 now
  says about 70 of their `androidx.compose.animation` classes and methods are not found. Harmless,
  and the sample only, but the profile covers less than it did. Record them again on an emulator
  with `:sample:generateBaselineProfile`.
- ~~`docs/WEB_INTEGRATION.md`'s size table is 0.10's~~: written again from the record
  (`tools/vite-smoke/bundle-size.json`) 2026-12-26, as 0.16.0's.
- A language server on the web does not reconnect, and the page hears of its end only on the
  console; `showMessage`, `logMessage` and `$/progress` from a server go nowhere there
  (`docs/WEB_INTEGRATION.md`, "Known limitations"). Taken by 0.20 (§9.11).

### 9.7 Where 0.15 stands

Read from the code at `v0.15.0` on 2026-12-17, as §1.2 was from `v0.6.2`. §1.2's rows are closed
but for what is below; what is new here is what a host meets once those are behind it. Each row
names the version that takes it.

| Area | Monaco / VS Code | Aardink 0.15 | Taken by |
| --- | --- | --- | --- |
| Stability | An API that says what is stable | No opt-in annotation, no explicit API mode, no check of `index.d.ts`; `languages.internal.*` has 20 public types | 0.16 |
| The host draws in the editor | View zones, content widgets, overlay widgets, a glyph margin with clicks | Decorations only: colours, gutter marks, `before` and `after` text. `CodeEditorLayout` has no slot for a host's composable, and injected rows are internal | 0.17 |
| The host hears the editor | `onKeyDown`, `onMouseDown` and `onMouseMove` with a target, `onContextMenu`, `onDidPaste` | Content, selection and focus listeners; `keyBindings`; menu items. No key, pointer or paste event with a place in the text, and a tap on a line number only selects the line | 0.17 |
| Commands | A command palette (F1); every action has a label | No palette. `EditorCommand` has no label; the web keeps one for each Monaco id. Moving, copying and deleting lines, deleting words, adding a cursor above or below, and indenting are keys only, not `EditorCommand`s | 0.17 |
| Split views | One model in several editors | Refused: a state has one viewport, one focus flag, one command handler, and makes its own document | 0.17 |
| An empty or read-only editor | `placeholder`, a "cannot edit" message | Neither | 0.17 |
| The web's shape | `monaco.editor` and `monaco.languages`: `Range`, `Position`, `Selection`, `KeyCode`, `KeyMod`, `MarkerSeverity`; `registerXxxProvider(languageId, provider)` with `(model, position, context, token)` | Twenty flat exports. No helper classes or enums (the numbers are taken); one Monaco-named provider function (`registerInlineCompletionsProvider`), the rest through `registerLanguage`'s bundle with `(text, line, column)`; no cancellation token. Listeners return a function in some places and a disposable in others | 0.18 |
| The web's model | `applyEdits`, `pushEditOperations`, `findMatches`, `getValueInRange`, `getOffsetAt`, `getPositionAt`, `getWordAtPosition`, `getEOL`, `setEOL`, `updateOptions` | Thirteen members: the text, the language, lines, versions, two events. A model is edited only through an editor that shows it, or by `setValue`, which clears its undo | 0.18 |
| The web's editor | `getOption`, `getLayoutInfo`, `getContentHeight`, `getTopForLineNumber`, `getScrolledVisiblePosition`, the `reveal*` family, `setScrollLeft`, `getModelMarkers`, `onDidChangeMarkers`, `setTheme`, `colorize` | 55 methods; options are write-only, two `reveal*` variants in full, no marker read-back, a theme per editor | 0.18 |
| The web's packaging | A base URL for assets, a CSP note | ESM with a bundler's `new URL`; no base URL option for the wasm files, nothing on `wasm-unsafe-eval`, nothing on importing under server-side rendering | 0.18 |
| Languages | About 80 | 21: eight with tokenizers written by hand, twelve as grammars, and plain text. None of C, C++, C#, Go, Rust, PHP, Ruby, Swift, Dart, Lua, PowerShell, GraphQL, Protobuf, HCL, Makefile, Batch, R, Scala. JavaScript and JSX are TypeScript's id and tokens; `.jsonc` is JSON with no comment rule | 0.19 |
| Language services | TypeScript, JSON with JSON Schema, CSS and HTML workers | Kotlin, JSON, TOML, XML and HTML have services, and XML a schema service. TypeScript, Java, Python and the other grammar languages have typing rules only. No JSON Schema | 0.19 (JSON Schema) |
| Completions with no service | Words from the document; snippets registered for a language; `tabCompletion` | None of the three. Snippet transforms (`${1/regex/format/}`) are inserted as written | 0.19 |
| Navigation | Peek definition, go to type definition, implementation and declaration, workspace symbols, call and type hierarchy | The references peek. `LspLanguageService` has `typeDefinition`, `implementation` and `declaration`, which no command reaches. `definition` gives one place | 0.20 |
| LSP | Lazy resolves, workspace folders and configuration, `showDocument`, watched files | `codeAction/resolve`, `inlayHint/resolve` and `documentLink/resolve` are not sent (an unresolved link is dropped, a lazy action does nothing); `workspace/configuration` answers null; no workspace folders, `showDocument`, `workspace/symbol` or watched files | 0.20 |
| JS providers | Every `registerXxxProvider` | Missing: declaration, type definition, implementation, document highlights, links, selection ranges, linked editing, range semantic tokens, colour presentations, inlay hint resolve | 0.20 |
| Diff | Changes by word, moved code, `diffAlgorithm`, `revealFirstDiff`, `splitViewDefaultRatio` | By character; none of the rest | 0.21 |
| What typing does | `detectIndentation`, `autoIndent` modes, `trimAutoWhitespace`, format on paste, `insertFinalNewline` | `tabSize` and `insertSpaces` as given; `smartIndent`; format on type | 0.21 |
| What the text shows | Unicode highlighting, control characters, `stopRenderingLineAfter` | Whitespace only | 0.21 |
| View options | A minimap's side, size and characters; sticky scroll's line limit; scrollbar sizes; `multiCursorModifier`; `padding`, `letterSpacing`, `wordSeparators` | A minimap of blocks, 90 columns wide, on or off; sticky scroll on or off; Alt adds a caret on every platform | 0.21 |
| Clipboard | Copy with syntax highlighting, `emptySelectionClipboard` as an option | Plain text; an empty selection always copies the line | 0.21 |
| Touch | (None: Monaco is not a phone editor) | Handles, a magnifier, the keyboard toolbar, pinch to zoom, stylus. No haptics, no column selection by touch, and Android draws no scrollbar | 0.21 |

Not taken by any version, and said so that nobody plans around them: loading a document in pieces
or from a stream (the document is one gap buffer in memory, and above 2 MiB the web turns
highlighting off); an undo history that outlives the state; a three-way merge editor; notebook
documents; web workers (wasm here has one thread, and the cooperative slices are the answer to
that); bidirectional text inside a line of code, which the platform's layout does as it does.

### 9.8 0.17: host surfaces (`:editor`, `:editor-web`)

The ledger is §22, approved 2026-12-26 after the spike.

Theme: the host draws in the editor and hears from it. This is what a debugger, a review tool or
an assistant's panel needs, and each is built by a host today with decorations and guesswork. It
is the roadmap's second change to line layout after 0.9's, so a spike comes first.

- **A spike before the ledger**, as 0.9's, 0.12's and 0.14's: a host's composable in a row between
  lines, and one anchored at a place in the text, on the rows 0.12's diff already injects
  (`Injection.rowAbove`). The questions are the row's height (a composable is measured, a text row
  is not), what it costs at each scroll, and whether a host's focusable content inside the text
  breaks the one-input-node rule.
- **View zones:** a host's composable in rows above or below a line, kept on its line through
  edits. A zone's height is the host's or measured.
- **Content widgets:** a composable anchored at an offset, placed above or below it as the popups
  are, and scrolled with the text. **Overlay widgets** in a corner of the editor.
- **The gutter:** a lane for the host's glyphs (a breakpoint, a bookmark, a test's result) and a
  click on it, on a line number and on a fold marker, with the line. Today's `gutterColor` is a
  colour with no click.
- **Pointer and key events with a place:** what was hit (text at an offset, the gutter at a line, a
  decoration, a widget, nothing), for press, move and context menu; a key event the host sees
  before the bindings and can take; a paste event with the text and the range it landed in.
- **A command palette** (F1 and Ctrl+Shift+P): every command that can run, with its label from
  `EditorStrings` and its key, filtered as the symbol picker filters. For it, `EditorCommand` gains
  the commands that are keys only today (move, copy and delete lines, delete word, add a cursor
  above and below, indent and outdent, select all), and each command a label.
- **One document in two layouts**, for a split view: a view of a state with its own viewport,
  focus, selections and pending navigation over the same document, undo history, decorations and
  diagnostics. On the web, `setModel` stops refusing a model another editor shows.
- **An empty and a read-only editor:** `placeholder`, and a message at the caret when a key is
  refused.
- **Web:** `changeViewZones`, `addContentWidget`, `addOverlayWidget` and `addGlyphMarginWidget`
  with DOM nodes, which sit over the canvas at the places the editor reports;
  `onMouseDown`, `onMouseMove`, `onMouseLeave`, `onContextMenu`, `onKeyDown`, `onKeyUp` and
  `onDidPaste`; `getTargetAtClientPoint`; `editor.action.quickCommand`.
- **The removals 0.16 announced:** `HoverDocPopup`, `SignatureHelpPopup`, `CodeActionMenu`,
  `EditorAttributionBadge`, and the aliases under `languages.internal` (§21.1).
- **Tests:** Roborazzi scenes for a zone, a widget and the palette; `perf.mjs --zones`, gated as the
  plain run is, since a zone is a row in every scroll.

### 9.9 0.18: Monaco's shape on the web (`:editor-web`, the npm package)

Theme: code written for Monaco runs with its imports changed. 0.6 gave the package Monaco's names
for a small set of calls; ten minors later it is twenty functions that take Monaco's data and none
of Monaco's objects. This minor adds the objects and the names beside what exists, and removes
nothing: under 0.16's policy the flat functions stay, and where a Monaco name does the same thing
both are kept.

- **Namespaces:** `editor` and `languages` exports shaped as `monaco.editor` and
  `monaco.languages`, over the functions there are.
- **Helpers:** `Range`, `Position`, `Selection` and `Uri` as classes with Monaco's methods;
  `KeyCode`, `KeyMod`, `MarkerSeverity`, `MarkerTag`, `languages.CompletionItemKind` and the other
  enums whose numbers the package already reads.
- **Providers by Monaco's names:** `registerCompletionItemProvider(languageId, provider)` and the
  rest, each called with `(model, position, context, token)`, beside `registerLanguage`'s bundle.
  A `CancellationToken` that is cancelled when the editor stops waiting. `provideHover` answering
  Monaco's `{ contents: IMarkdownString[] }` as well as today's shape.
  `signatureHelpTriggerCharacters` read (§9.6).
- **The model:** `applyEdits`, `pushEditOperations`, `pushStackElement`, `getValueInRange`,
  `getOffsetAt`, `getPositionAt`, `getLineMaxColumn`, `getWordAtPosition`,
  `getWordUntilPosition`, `getFullModelRange`, `validatePosition`, `validateRange`, `findMatches`,
  `getEOL` and `setEOL`, `getOptions` and `updateOptions` (a model's own `tabSize`), `undo` and
  `redo`, `onDidChangeLanguage`. An edit to a model no editor shows keeps its undo history.
- **The editor:** `getOption` and `getRawOptions`, `getLayoutInfo`, `getContentHeight` and
  `getContentWidth`, `getTopForLineNumber`, `getScrolledVisiblePosition`, the rest of the `reveal*`
  family (ranges by their whole extent, `NearTop`, `IfOutsideViewport`), `setScrollLeft` and
  `setScrollPosition`, `getSelection` and `setSelection`, `hasTextFocus`,
  `onDidChangeConfiguration`, `onDidChangeModelLanguage`, `onDidLayoutChange`, `onDidDispose`,
  `getLineDecorations` and `getDecorationsInRange`, `getSupportedActions`.
- **Statics:** `getModelMarkers`, `removeAllMarkers`, `onDidChangeMarkers`, `setTheme` (every
  editor that names no theme of its own), `getEditors` and `onDidCreateEditor`, `colorize` and
  `colorizeElement` on `CodeBlock`'s tokenizer path, `registerCommand`, `addKeybindingRules`,
  `registerLinkOpener`, `languages.getLanguages` and `onLanguage`.
- **One kind of handle:** every listener returns a function that also has `dispose`, so both of
  today's forms keep working and neither breaks.
- **Packaging:** a base URL for the wasm files and the font, for a CDN or an asset host;
  `docs/WEB_INTEGRATION.md` on the Content Security Policy the module needs and on importing under
  server-side rendering, each with a smoke test behind the sentence.
- **A migration guide from Monaco** (`docs/FROM_MONACO.md`), written from the table in
  `WEB_INTEGRATION.md`, with what is still not there.
- **Tests:** the smoke test runs a file written against Monaco's typings with the import changed;
  0.16's checks of `index.d.ts` hold the new surface.

Depends on 0.17 for the events and widgets, which arrive there with their Kotlin sides.

### 9.10 0.19: languages (`:languages`, `:editor`, `:editor-web`)

Theme: the languages hosts ask for first, and help in a file that has no service.

- **Grammars as data**, each with a language configuration, folding and token tests, as 0.10's
  twelve: C, C++, C#, Go, Rust, PHP, Ruby, Swift, Dart, Lua, PowerShell, GraphQL, Protobuf, HCL,
  Makefile, Batch, R and Scala. Each is read at its first use, so a page that opens none pays for
  the strings and no more; the bundle is measured after the first six, as 0.15 measured after its
  second language.
- **JavaScript as a language of its own** over TypeScript's tokenizer, and JSX and TSX tags
  coloured as tags. **JSON with comments** as `jsonc`, with a comment rule and diagnostics that
  allow them.
- **A JSON Schema service** (`JsonSchemaLanguageService(schema, base = JsonLanguageService)`), as
  0.7's `XmlSchemaLanguageService` is for XML: completions for properties and enum values, hover
  from `description`, diagnostics for a wrong type, a missing required property and an unknown one
  where the schema closes the object. The subset of JSON Schema is named in the ledger; `$ref`
  inside one document is in it, fetching a schema is not. On the web,
  `registerLanguage({ extends: 'json', jsonSchema })`.
- **Words from the document** as completions where no service answers, found cooperatively under
  a cap as occurrence highlights are; an option, off by default.
- **Snippets as data:** VS Code's snippet JSON registered for a language, offered as completions,
  with `tabCompletion`; snippet transforms.
- **What the tokenizers get wrong** (§9.6): a template literal's `${}` in TypeScript, `url(x.png)`
  in CSS, the opener a partial pass misses more than 256 characters back, and the first search of
  a rule that runs far through the text before the pacer can yield.

### 9.11 0.20: navigation and the rest of LSP (`:editor`, `:languages-lsp`, `:editor-web`)

Theme: everywhere a symbol leads, and the answers a server gives lazily.

- **Go to type definition, implementation and declaration** as `LanguageService` members and
  commands, which `LspLanguageService` already answers and nothing asks.
- **Several places for one definition**, and **peek definition** (Alt+F12) in the references
  peek's panel.
- **Workspace symbols** (Ctrl+T): `workspace/symbol` in a picker, opened through the host as other
  files are.
- **Call hierarchy and type hierarchy**, as a tree in the peek's panel.
- **Lazy answers:** `codeAction/resolve`, `inlayHint/resolve` and `documentLink/resolve`, so an
  action that carries only `data` does something and a link without a target is kept.
- **An inlay hint's label parts** (§9.6): each part's tooltip, command and location.
- **What a server asks of its workspace:** `workspace/configuration` answered by the host through
  `LspClientHost`, `workspaceFolders` at `initialize` and when they change,
  `workspace/didChangeConfiguration`, `window/showDocument`, `workspace/didChangeWatchedFiles`
  for a host that watches.
- **Web:** the JS providers still missing (§9.7), in 0.18's form; a language server that
  reconnects, and whose end, messages and progress the page hears (§9.6).

### 9.12 0.21: editing and view options (`:editor`, `:editor-web`)

Theme: the options and commands a user of VS Code misses, each small, none needing a spike.

- **Diff:** changes extended to word boundaries (§9.6), moved code, `revealFirstDiff`, the split's
  starting ratio.
- **Typing:** `detectIndentation` from the text when it is loaded, `autoIndent` modes,
  `trimAutoWhitespace`, format on paste, `insertFinalNewline` and trimming on a host's save call.
- **Commands:** transpose, duplicate selection, delete to line end, reverse lines, delete duplicate
  lines, title, snake and kebab case, select to bracket, remove brackets, movement by word part;
  a default key for showing the hover (Ctrl+K Ctrl+I).
- **What the text shows:** invisible and ambiguous Unicode characters outlined, control characters
  drawn, a limit past which a very long line stops being laid out.
- **View options:** the minimap's side and width and a slider that shows on hover; sticky scroll's
  line limit; `multiCursorModifier`; `padding`, `letterSpacing` and `wordSeparators`; a scrollbar on
  Android.
- **Clipboard:** copy with the theme's colours as rich text, and `emptySelectionClipboard` as an
  option.
- **Touch:** haptics on a long press and a handle's snap, where the platform has them; column
  selection from the touch menu.

After 0.21 the table in §9.7 is closed, and the next plan starts from a new reading of the code,
as this one did.

## 10. Threads through every version

- The web gates stay, now with `--hints` and `--semantic` too; the JVM gate (`:editor:jvmPerfTest`)
  and the Android gate (CI's `android-perf`, a change against `main` on one emulator) arrived in
  0.10, and the bundle size is recorded per release in `tools/vite-smoke/bundle-size.json` with a
  ceiling of 2% over it. 0.12.1 and 0.13 were released without a new record; 0.13's was made on
  2026-12-13 (§19, "The bundle before 0.14"), and `create-release.ps1` records it from now on, as it
  did for 0.14.0 and 0.15.0 (§21, "The bundle before 0.16").
- Coverage gaps from the audit: golden tokens for TypeScript, CSS, HTML and Markdown; screenshot
  scenes for the popups and the find panel; tests for `RenameDialog`, `GoToLineDialog` and
  `KeyboardToolbarRow`; an LSP server through the web path. All done: the LSP server in 0.9
  (`smoke.mjs` runs `connectLanguageServer` against `loopback-lsp.mjs`), the rest in 0.10 (§16.1;
  the two dialogs are tested on the desktop JVM rather than as scenes).
- Each minor keeps its API ledger in this document (or in a per-version plan once its wave
  starts) and gets a `MIGRATION_0.x.md` only when something breaks. The ledger pointer in
  `AGENTS.md` changes in the same PR as the first 0.7 API change.

## 11. API ledger for 0.7

Every line needs approval before it is written, as in the 0.6 plan's §5. Run
`./gradlew updateAbiAll` and commit the dumps with each one.

### `:editor`, new

| Symbol | Item |
| --- | --- |
| `ContentChange` data class; `CodeEditorState.addContentListener`, `removeContentListener`, `contentChanges()` | §5.1 |
| `CodeDocument.snapshot()` made public | §5.1 |
| `SelectionChangeReason`; `CodeEditorState.addSelectionListener`, `removeSelectionListener`, `isFocused` | §5.1 |
| `EditorCommand` sealed class; `CodeEditorState.execute`, `canExecute`, `availableCommands` | §5.2 |
| `KeyboardToolbarItem.Action`; `CodeEditorLayout(touchMenuItems, contextMenuItems)`; `EditorMenuItem` | §5.3 |
| `DiagnosticTag`, `DiagnosticRelatedInformation`, `CodeDescription`; `DiagnosticSeverity.Hint` | §5.4 |
| `EditorOptions.quickSuggestions`; `LanguageService.completionsAreIncomplete`; `CompletionItem.detail`, `commitCharacters`; new `CompletionKind` entries | §5.5 |
| `CompositeLanguageService` | §5.6 |
| `EditorThemeParser.parseMonaco` (or a format switch on `parse`) | §5.8 |
| `EditorOptions.eol`, `LineEnding`; `CodeDocument.eol` | §5.10 |

### `:editor`, changed (breaking)

| Symbol | Change | Item |
| --- | --- | --- |
| `Diagnostic` | `code`, `codeDescription`, `tags`, `relatedInformation` added with defaults; `lineNumber` becomes a computed property (constructor, `copy` and `componentN` change) | §5.4 |
| `DiagnosticSeverity` | `Hint` added (exhaustive `when`s in consumers break) | §5.4 |
| `LanguageService.smartIndent` | returns `String` instead of a count of spaces | §5.10 |
| `LanguageService.format`, `formatRange` | take a `FormattingOptions(tabSize, insertSpaces)` with a default | §5.10 |

### `:languages`, new

| Symbol | Item |
| --- | --- |
| `LanguageDefinition.extending(base, overlay)` | §5.6 |
| `XmlSchema` and its parser; `XmlSchemaLanguageService` | §5.7 |

### `:editor-web` and the npm package, new

| Symbol | Item |
| --- | --- |
| `onDidChangeContent` `changes[]`; `onDidChangeCursorSelection`; `onDidFocusEditorText`; `onDidBlurEditorText`; `getPosition`; `setPosition`; `revealLine`; `revealLineInCenter`; `revealRange` | §5.1 |
| `trigger`; `addCommand`; `addAction`; `getAction` | §5.2 |
| Diagnostics with `endLineNumber`, `code`, `tags`, `relatedInformation`, severity `Hint` | §5.4 |
| `quickSuggestions` option; completion answers with `incomplete`; items with `detail`, `commitCharacters` | §5.5 |
| `registerLanguage({ schema })` | §5.7 |

### `:languages-lsp`, changed

| Symbol | Change | Item |
| --- | --- | --- |
| `LspLanguageService.format`, `formatRange` | honour `FormattingOptions` | §5.10 |

### 11.1 As built

The 0.7 work follows the ledger above, with these differences and additions, each forced by the
design or found while building it:

| Ledger | Built | Why |
| --- | --- | --- |
| `Diagnostic.lineNumber` a computed property | Removed; `Diagnostic.lineIn(document)`, and the 0.6 constructor kept, deprecated, ignoring the line | A line cannot be computed from a range without the document; the deprecated constructor keeps 0.6 callers compiling |
| `smartIndent` returns `String` | `smartIndent(document, lineIndex, options: FormattingOptions): String` | Tabs or spaces need the editor's options; the same `FormattingOptions` as `format` |
| `FormattingOptions(tabSize, insertSpaces)` | With `indentUnit`, `indentOf`, `indentWidth`, `indentAfter` | So a service turns columns into the editor's whitespace without its own code |
| `EditorThemeParser.parseMonaco` | `EditorThemeParser.fromMonacoJson` | Named as the existing `fromJson`. A rule's `background` is still not drawn: `EditorTheme` has no field for it |
| `KeyboardToolbarItem.Action` | Sealed `KeyboardToolbarItem` with `Character` and `Action`; `CodeEditorLayout(keyboardToolbarItems)`; `KeyboardToolbarRow(items, onAction)` | The items need a way into the layout; a host also adds characters of its own, such as a pipe, a colon and a dollar |
| Commands as pending requests | `execute` hands UI commands to a handler the layout installs while it shows the state | A synchronous result for `execute`'s return value; the same lifetime rule |
| `EditorCommand` members | Also `Reveal(offset, center)` | The web's `revealLine` and `revealRange` reach the view only through `:editor`'s public API |
| Completions filtered by the editor always | Ordered always; filtered only for a service with `completionsAreIncomplete = false` | The web app showed a word-start filter dropping matches a service had chosen; filtering is opt-in with the flag that also stops the re-asking |
| `quickSuggestions` | Off by default | 0.6's behaviour, so an upgrade does not change how phones open the list |
| `WebLanguageService` drops its filter | Keeps it for items with `filterText`, as 0.6 documented; `incomplete: false` turns on the editor's | The npm contract says items without `filterText` are not filtered |
| Diagnostic dots on every line a range spans | One dot, on its first line | As VS Code; a range over a whole file would otherwise fill the gutter |
| — | `XmlSchema.Element`, `.Attribute`, `.Value`; `XmlSchemaLanguageService(schema, base)` | The schema's model, named under it |
| — | `LspDiagnostic.codeDescription`, `tags`, `relatedInformation`; `LspCodeDescription`, `LspDiagnosticRelatedInformation`; `LspCompletionItem.commitCharacters` | The LSP fields the new `Diagnostic` and `CompletionItem` fields come from |
| — | `WebPosition`; `WebDiagnostic.endLineNumber`, `source`, `code`, `codeHref`, `tags`, `relatedInformation`; `WebRelatedInformation`; `WebEditorOptions.quickSuggestions` | The web shapes of the approved web lines |
| — | `AardinkWeb.onSelectionChange`, `onFocusChange`, `getPosition(Json)`, `setPosition`, `trigger`, `canTrigger`, `actionLabel`, `addAction`, `removeAction`, `addCommand`, `revealLine`, `revealPosition`; `onContentChange`'s callback takes the changes | The Kotlin side of the approved npm lines |

Also changed without new API: the gutter dot shows a line's most severe diagnostic (it showed the
least); Escape closes the hover and the diagnostic banner; the find field selects its query when
the panel opens; the built-in XML completions come from a default `XmlSchema`.

## 12. (Removed)

This section listed follow-ups in a consumer's own repositories. A consumer's work is not tracked
here.

## 14. API ledger for 0.8

Drafted from §6 once 0.7 was built, and approved as a whole on 2026-11-01. What was built where
it differs, and the symbols it does not name, go in §14.1.

### `:editor`, new

| Symbol | Item |
| --- | --- |
| `DocumentSymbol(name, kind, range, selectionRange, detail, children)`; `SymbolKind` (LSP's kinds) | §6.2 |
| `LanguageService.documentSymbols(document): List<DocumentSymbol>`, default empty | §6.2 |
| `CodeEditorState.symbols` (snapshot state), `symbolPathAt(offset): List<DocumentSymbol>` | §6.2: the caret-to-preview mapping |
| `EditorCommand.GoToSymbol` (Ctrl+Shift+O); `EditorOptions.breadcrumbs` | §6.2 |
| `Decoration(range, style)`; `DecorationStyle(background, underline, border, wholeLine, gutterColor, minimapColor, overviewRulerColor, hoverMessage)`; `CodeEditorState.setDecorations(owner, list)`, `decorations(owner)`, `clearDecorations(owner)` | §6.3 |
| `EditorOptions.overviewRuler`; `EditorTheme.overviewRulerColors` or keys read by the parser | §6.4 |
| `LanguageService.documentHighlights`, `selectionRanges`, `linkedEditingRanges`, `documentLinks`; `DocumentLink(range, target)`; `CodeEditorLayout(onOpenLink)` | §6.5 |
| `EditorOptions.occurrencesHighlight`, `linkedEditing`; `EditorCommand.ExpandSelection`, `ShrinkSelection` | §6.5 |
| `LanguageService.documentColors`, `colorPresentations`; `ColorInfo(range, color)`; `EditorOptions.colorDecorators` | §6.6 |
| `FoldRange.kind`, `FoldKind`; `EditorCommand.Fold`, `Unfold` at the caret | §6.7 |
| `EditorKeyBinding(chord, command)`, a public `KeyChord`; `EditorOptions.keyBindings` (overrides and additions) | §6.8 |
| `EditorOptions.fontSize`, `lineHeight`, `pinchToZoom`, `fontLigatures`; `CodeEditorLayout(onFontSizeChange)` | §6.9 |
| `EditorTheme.fromColorScheme(ColorScheme, dark)`; `CodeBlock(text, tokenizer, modifier)` | §6.9 |

### `:languages`, new

| Symbol | Item |
| --- | --- |
| Document symbols and links in the built-in XML, HTML, JSON, TOML, Kotlin and Markdown services, and in `XmlSchemaLanguageService` | §6.2, §6.5 |
| Colours for `#rgb`-style values, and `XmlSchema.Attribute.type == "color"` in `XmlSchemaLanguageService` | §6.6 |
| `FoldingRegionMarkers` on `LanguageDefinition`; an indentation folding provider | §6.7 |

### `:editor-web` and the npm package, new

| Symbol | Item |
| --- | --- |
| `deltaDecorations`, `createDecorationsCollection` | §6.3 |
| `getVisibleRanges`, `onDidScrollChange`, `getScrollTop`, `setScrollTop`, `layout` | §6.10 |
| `setDiagnostics(list, owner)`, Monaco's `setModelMarkers` with several owners | §6.10 |
| `provideDocumentSymbols`, `provideDocumentColors` in `registerLanguage`'s providers | §6.2, §6.6 |

### Breaking

| Symbol | Change | Item |
| --- | --- | --- |
| `FoldRange` | gains `kind` (data class signature) | §6.7 |
| `EditorOptions` | gains the fields above (data class signature) | §6.3 to §6.9 |

### 14.1 As built

The 0.8 work follows the ledger above, with these differences and additions, each forced by the
design or found while building it:

| Ledger | Built | Why |
| --- | --- | --- |
| `onSymbolAtCaretChange` (§6.2) | Not built; `symbols` is snapshot state and `symbolPathAt` is read in `snapshotFlow` | One mechanism for every reader; a callback would duplicate it |
| `LanguageService.documentHighlights`, `selectionRanges`, `linkedEditingRanges` | With their return types `DocumentHighlight`, `DocumentHighlightKind`, `SelectionRange`, `LinkedEditingRanges` | LSP's shapes; the ledger named only the methods |
| `colorPresentations` | Returns `ColorPresentation(label, textEdit)` | LSP's shape |
| Colour swatch drawn before the token (§6.6) | A 3 dp bar in the colour under the text; the picker opens from `EditorCommand.ShowColorPicker`, the hover and the touch menu | A swatch before the token changes the line's layout, which §6.3 moves to 0.9 |
| `FoldingRegionMarkers` on `LanguageDefinition` | `FoldingRegionMarkers(start, end)` with presets, and `FoldingProvider.withRegionMarkers`, which the built-in definitions use | A data class cannot wrap its own folding provider; a field the host had to apply would be easy to miss |
| An indentation folding provider | `IndentationFoldingProvider(tabSize)`; the web's registered languages without a base use it | Plain text keeps none, so no existing screen changes |
| `EditorKeyBinding(chord, command)`, `KeyChord` | `KeyChord(key, ctrlCmd, shift, alt, winCtrl)` with `matches` and `parse`; `EditorKeyBinding(chord: List<KeyChord>, command: EditorCommand?)`; `EditorKeyBindings.Default` | Monaco's modifier names, so web and Kotlin bindings read alike; two strokes for chords; a null command removes a binding |
| `EditorKeyBindings` a public map | A list, platform-aware; caret movement, typing, the clipboard, line moves, Ctrl+D, F3, Alt+Enter and Shift+Alt+F stay fixed keys | Only keys that run public commands can be data; the rest have no command to bind |
| `EditorCommand.GoToSymbol`, `ExpandSelection`, `ShrinkSelection`, `Fold`, `Unfold` | Also `ShowColorPicker`, `JoinLines`, `SortLines`, `UpperCase`, `LowerCase`, `TrimTrailingWhitespace`, `JumpToBracket`, `CursorUndo`, `SkipOccurrence`, `ChangeAllOccurrences`, `CursorsAtLineEnds`, `ScrollLines`, `AddLineComment`, `RemoveLineComment`, `BlockComment`, `InsertLineBelow`, `InsertLineAbove`, `SelectLine`, `ZoomIn`, `ZoomOut`, `ZoomReset`, `ScrollTo` | Every bindable key needs a command, and the web reaches the view only through commands |
| — | A bound key whose command cannot run goes on to other handlers | Zoom keys must not take a browser's page zoom from an editor that does not zoom |
| `EditorOptions.overviewRuler`; `EditorTheme.overviewRulerColors` | `OverviewRulerColors(background, border, findMatch, selection, added, modified)`, from `editorOverviewRuler.*`, unspecified colours following the theme | One field on the theme for the whole set |
| `EditorOptions.occurrencesHighlight`, `linkedEditing`, `colorDecorators`, `fontLigatures` | All off by default except `fontLigatures`, which is on as text was drawn | An upgrade changes nothing on screen |
| `EditorTheme.fromColorScheme` | An extension on a new, empty `EditorTheme.Companion` | The function lives with Material 3 in `ui` |
| — | `FoldState.foldLevel`, `foldAt`, `unfoldAt` | The fold commands run on the fold state |
| — | `CodeEditorState.viewport` (`ViewportInfo`, in dp) | The web's scroll and visible-range APIs read the view through the state |
| Decorations' gutter glyph and minimap colour | A bar at the gutter's text edge; a mark at the minimap's edge, over its tiles | No new gutter lane, so the text never shifts; the minimap's tiles are not redrawn |
| `CodeEditorLayout(onOpenLink)` | Ctrl/Cmd+click opens a link before trying go to definition; plain URLs are found by the editor | Links need no service for URLs |
| — | Markdown and CSS get built-in (internal) services, for headings and colours | Symbols and colours come from a service |
| — | `WebDocumentSymbol`; `WebLanguageProviders.documentSymbols`, `documentColors`; `AardinkWeb.getDocumentSymbolsJson`, `getSymbolPathAtJson`, `setDecorationsJson`, `getDecorationRangesJson`, `setDiagnosticsForOwner(Json)`, `getVisibleRangesJson`, `getScrollTop`, `setScrollTop`, `getScrollHeight`, `onScrollChange`, `layout`; `WebEditorOptions.overviewRuler`, `occurrencesHighlight`, `linkedEditing`, `colorDecorators`, `breadcrumbs`, `fontLigatures` | The Kotlin side of the approved npm lines, and the web's reads of symbols, without which the caret-to-preview mapping does not reach the web |
| `setDiagnostics(list, owner)` | Owners' lists are shown with the language's own, which the web bridge collects while owners are set; owner `language` replaces them | Monaco's `setModelMarkers` model |
| — | npm `getDocumentSymbols`, `getSymbolPathAt`, `getScrollHeight`, `setModelMarkers`; two-key chords in `addCommand` and `addAction` | As above; the host's chords take their first key from the editor's own |

Also changed without new API: linked editing ends at a space or any character that is not part
of a name, and does not follow an input method's composition; the built-in XML service reads and
writes colours alpha first (`#AARRGGBB`), as Android does, and colours element text that is a
colour; the minimap marks errors, warnings and find matches.

The web performance gate's key-to-idle p95 measures about 265 ms on this machine's Chrome
156.0.8078.74, for v0.7.1 (261 ms) and for 0.8 (267 ms) alike: a local Chrome effect like the
Chrome 155 one in §1.3, not 0.8's. Every other measurement meets its target.

## 15. API ledger for 0.9

Drafted from §7 against commit `2d1186f`, and approved as a whole on 2026-11-06. What is built
where it differs, and the symbols it does not name, go in §15.1 as the work lands. Lines
under §7.3 depend on the inline-layout spike (`docs/spikes/0.9-inline-layout.md`): a part the spike
rules out moves to 0.10 and its line is struck here.

### Choices behind the ledger

| Choice | Decision | Why |
| --- | --- | --- |
| How 0.9 lands | One `feat/0.9` branch and one PR, as 0.8 | Agreed 2026-11-06 |
| Completion documentation (§7.2) | A detail pane beside the list for the selected item, on desktop and web; phones keep the one-line label | Agreed 2026-11-06. The list has one ellipsized line today, so Markdown needs a surface |
| Web provider callbacks | `aardinkRegisterLanguage` takes one `(method, text, argsJson)` dispatcher | Agreed 2026-11-06. Positional callbacks break template consumers with each provider, and §8.2 adds more |
| `$S0` and `$#` | In guards and `next`; rejected in token names with a clear error | Token names are resolved once at parse, and `tokenNames` promises every name a grammar can produce |
| `language-configuration.json` | Read as JSONC, through `allowComments` and `allowTrailingComma` | VS Code's files use both, and the JSON library already has them |
| `ExperimentalAardinkApi` | Stays in the API stability minor (§9.5) | A 0.x minor already allows a break, and the marker would be one more symbol |
| `positionEncoding` | Declares UTF-16 only | `ContentChange` columns are UTF-16; every server must accept it |
| Server capabilities (§7.1) | Decided inside `LspLanguageService`: an unsupported request returns empty without being sent. No new `supportsX` flags in `:editor` | An empty answer already turns a passive feature off. Commands stay listed, as they do for built-in services, except Rename, which keeps its `supportsRename` gate: `LspLanguageService.supportsRename` follows `LspClient.serverCapabilities` when the host passed no `serverRenameSupport` |
| `onEnterRules` actions | Honoured through `smartIndent`: `none`, `indent`, `outdent`, `appendText` and `removeText`. `indentOutdent` adds no second line: the closer stays at the opener's indentation with the caret before it, as the built-in services do today | `smartIndent` inserts one string with the caret after it, so it cannot put the caret between two lines. A new Enter hook is not worth it for 0.9 |
| `wordPattern` | Left out of `LanguageConfiguration` | Nothing would read it |

### `:editor`, new

| Symbol | Item |
| --- | --- |
| `LanguageService.inlayHints(document, range): List<InlayHint>`, default empty; `InlayHint(offset, label)` | §7.3 |
| `LanguageService.codeLenses(document): List<CodeLens>`, default empty; `CodeLens(offset, title, onClick)` | §7.3 |
| `LanguageService.semanticTokens(document): List<Token>`, default empty | §7.3 |
| `DecorationStyle.before`, `after`, `inlineColor` | §7.3 |
| `fun interface InlineCompletionProvider`; `InlineCompletion(text, range)`; `CodeEditorLayout(inlineCompletionProvider)` | §7.3 |
| `EditorCommand.AcceptInlineCompletion`, `CycleInlineCompletion(forward)`, `DismissInlineCompletion` | §7.3: a soft keyboard has no Tab or Escape. Escape reaches dismissal as an `EditorKeyBindings` entry |
| `EditorOptions.inlayHints`, `codeLens`, `semanticHighlighting`, all off by default | §7.3 |
| `LocalCodeFenceTokenizers`, a `(languageId) -> IncrementalTokenizer?` CompositionLocal, default `{ null }` | §7.2 |
| `LanguageService.resolveCompletion(item): CompletionItem`, default `item` | §7.1 |
| `FoldingProvider.requestFoldableRanges(document)`, a default suspend method calling `foldableRanges` | §7.1: a server's answer cannot be awaited in a synchronous call |
| `LanguageService.surroundingClose(typed): String?`, default null | §7.4: `:editor` has no surround feature, and `autoClose` runs after the selection is gone |

Each new `LanguageService` method also gets a merge rule on `CompositeLanguageService`. The
Markdown renderer and the detail pane are internal.

### `:languages`, new

| Symbol | Item |
| --- | --- |
| `DeclarativeTokenizer(grammar, embedded: (String) -> DeclarativeGrammar? = { null })` | §7.4 |
| Grammar data, with no new symbols: `nextEmbedded`, `switchTo`, `goBack`, `$S` and `$#` in guards and `next`, `@brackets`, `log` | §7.4 |
| `LanguageConfiguration` with its rule types, and `LanguageConfiguration.parse(json)`, which refuses lookbehind | §7.4 |
| `LanguageDefinition.withConfiguration(configuration)` | §7.4 |

### `:languages-lsp`, new

| Symbol | Item |
| --- | --- |
| `LspClient.serverCapabilities`, `shutdown()`; `DefaultClientCapabilities` | §7.1 |
| `LspClientHost`, with defaulted `applyWorkspaceEdit`, `showMessageRequest`, `showMessage`, `logMessage`, `progress`; `LspClient(host)` | §7.1 |
| `LspLanguageService.attach(state)`, `detach()`, `willSave(reason)`, `didSave(document)`, `supports(provider: String)`, where `provider` is a `ServerCapabilities` member name such as `renameProvider` | §7.1 |
| `LspLanguageService.typeDefinition`, `implementation`, `declaration` | §7.1: for a host's own menu items, with no new commands |
| `LspFoldingProvider(service)` | §7.1 |
| Overrides of `documentSymbols`, `documentHighlights`, `selectionRanges`, `linkedEditingRanges`, `documentLinks`, `documentColors`, `colorPresentations`, and of the new `inlayHints`, `codeLenses`, `semanticTokens`, `resolveCompletion` | §7.1, §7.3 |

New wire types stay internal unless a public signature needs them.

### `:editor-web` and the npm package, new

| Symbol | Item |
| --- | --- |
| `connectLanguageServer(url, languageId)`, returning a disposable; `AardinkWeb.connectLanguageServer`; a dependency on `:languages-lsp` | §7.1 |
| `registerInlineCompletionsProvider(languageId, provider)` | §7.3 |
| `editor.action.inlineSuggest.commit`, `showNext`, `showPrevious` and `hide` in `trigger` and `getAction`, for `AcceptInlineCompletion`, `CycleInlineCompletion` and `DismissInlineCompletion` | §7.3: the web reaches commands only through action ids |
| `provideInlayHints(text, range)`, `provideCodeLenses(text)`, `runCodeLensCommand(id, args)` in `registerLanguage`'s providers, answering Monaco's shapes `AardinkInlayHint { position, label }` and `AardinkCodeLens { range, command: { id, title, arguments? } }`; `WebLanguageProviders.inlayHints`, `codeLenses`, `runCodeLensCommand` | §7.3: a click comes back through the provider, because an answer is JSON and a language's service has no editor handle |
| `before`, `after` (Monaco's `{ content }`) and `inlineColor` (a CSS hex colour, in place of Monaco's `inlineClassName`) in `AardinkDecorationOptions`, for `deltaDecorations` and `createDecorationsCollection` | §7.3 |
| `WebEditorOptions.inlayHints`, `codeLens`, `semanticHighlighting` | §7.3 |
| `configuration` in `registerLanguage`'s definition; `nextEmbedded` resolved from registered grammars | §7.4 |
| `editor.onOpenLink(listener)`, returning a disposable; `AardinkWeb.onOpenLink`; `aardinkOnOpenLink` in the template. A listener gets every target; with none, `http` and `https` links open in a new tab with `noopener`, and other schemes do nothing | §7.2: added and approved 2026-11-07. Markdown links in hover and signature cards need somewhere to go, and hover text can come from a server, so the default never opens a `javascript:` URL |

### Breaking

| Symbol | Change | Item |
| --- | --- | --- |
| `aardinkRegisterLanguage` | Positional callbacks become one dispatcher; a wasm module built from the template copies the new version, npm users are unaffected | §7.1 |
| `DecorationStyle`, `EditorOptions`, `WebEditorOptions` | Gain fields (data class signatures) | §7.3 |
| `CodeEditorLayout`, `LspClient`, `DeclarativeTokenizer`, `WebLanguageProviders` | Gain a defaulted parameter (recompile) | §7.1, §7.3, §7.4 |
| `EditorCommand` | Gains members (an exhaustive `when` needs a branch) | §7.3 |
| Grammar parser | `$` in a token name is rejected; `$#==$S2`-style guards, a literal regex today, start matching | §7.4 |

### Not in 0.9

- Non-UTF-16 position encodings; `semanticTokens/delta` and `/range`; label parts and tooltips on
  inlay hints; `willSaveWaitUntil`.
- A Monaco theme rule's `background` (§11.1): `EditorTheme` has no field for it. Moved to §8.2.
- JS providers for `semanticTokens` and `resolveCompletion`: on the web these come through
  `connectLanguageServer` only, and a JS host gives `documentation` with the item. No built-in
  `inlayHints`, `codeLenses`, `semanticTokens` or `resolveCompletion`: each is tested through its
  `LspLanguageService` override, and `inlayHints` and `codeLenses` also through their web
  providers. §13's rule of a built-in and a web provider per method is waived for these in 0.9.
- `onTypeFormatting`, moved to §8.3: it needs three more `:editor` symbols.
- If the wave overruns, in this order: TypeScript regexp literals to §8.1, pull diagnostics,
  `goBack`, then multi-line ghost text and code lens.

### Notes for the build

These need no public symbol, and are kept here so they are not worked out twice:

- `resolveCompletion` reads the document through `attach`, or the last `didOpen` and `didChange`.
  The server's raw item, with its `data`, stays in an internal table beside the returned item.
- `connectLanguageServer` builds one `LspLanguageService` per editor, with a generated document URI.
- An LSP lens's `onClick` sends `workspace/executeCommand` through `LspClient.sendRequest`.
- A feature registered through `client/registerCapability`, or a server whose capabilities are
  unknown, counts as supported, as `serverRenameSupport = null` does today.
- Kotlin symbols behind an npm line, and types behind `LspClientHost`, go in §15.1 as they land,
  as §11.1 and §14.1 did.

### 15.1 As built

The 0.9 work follows the ledger above, with these differences and additions, each forced by the
design or found while building it. Everything not listed is internal: the Markdown renderer, the
detail pane, `LineLayout` and `OffsetMap`, the inline content behind hints, lenses and ghost text,
the semantic token store, the LSP sync queue and wire types. The klib dumps also gain compiler
`$stableprop` entries for some internal classes, and `ComposableSingletons` lambdas are renamed;
neither is API.

#### `:editor`

| Ledger | Built | Why |
| --- | --- | --- |
| `LanguageService.resolveCompletion(item)` | Asked for the item the detail pane shows, and on accepting an item with no `additionalEdits`. Edits the answer adds are about the text at the call, and go in after the item as an undo step of their own, unless the text has moved on. `CompositeLanguageService`: the primary's when it changes the item, else the fallback's | A server places edits in the text it was asked about, which accepting has changed |
| `FoldingProvider.requestFoldableRanges(document)` | Throwing means no answer this time and the editor keeps its ranges; an empty list opens every fold. Asked after a 200 ms pause in typing. `withRegionMarkers` forwards it | A server's `ContentModified` during typing would otherwise open every fold. The contract is in the KDoc only, with no symbol for it |
| `LanguageService.inlayHints(document, range)` | `range` is whole lines: the view and a screen of rows either side, asked 300 ms after typing pauses, and again when scrolling leaves it or a fold opens or closes. A closed fold hiding more than a screen parts it into runs, one call each, at most 8 | Scrolling inside the window asks nothing, and hidden lines are not asked about |
| `InlayHint(offset, label)` | One row: a line break or control character shows as a space. Drawn faint, with a faint background, from the theme's text colour; `EditorTheme` has no field for it | Monaco's hints are single-line too |
| `CompositeLanguageService` rule for `inlayHints` | Both, less any of the fallback's at an offset the primary has one at. The primary's show after 1 s if the fallback has not answered | A server that is starting or stuck would otherwise hold a host's hints back |
| `CodeLens(offset, title, onClick)` | `onClick: () -> Unit = {}`. A blank `title` means not known yet: the lens keeps its row, cannot be clicked, and the editor asks `codeLenses` again when it comes on screen (agreed 2026-11-07). Rows start at the line's indentation, at most 40 columns, with tabs to their stops, and are cut at 1,000 characters. A press on a lens takes no focus and opens no keyboard | `EditorMenuItem`'s shape. The blank title keeps every lens's row from the first answer, so the height is steady while titles resolve near the view, as in VS Code |
| `CompositeLanguageService` rule for `codeLenses` | Both, less any of the fallback's with the same offset and title, shown without waiting for ever on the fallback | As for hints |
| `LanguageService.semanticTokens(document)` | Drawn in line layouts only: the minimap, `tokensForLine` and `tokenVersion` stay the syntax's. An empty or failed answer clears the layer. Bracket colours stay over semantic ones. Composite: the primary's, or the fallback's when the primary has none | An empty list is all the return type can say |
| `DecorationStyle.before`, `after`, `inlineColor` | `inlineColor` colours the range's own characters and its `before` and `after`; without it they are faint (the text colour at 0.6 alpha). The caret goes in front of a hint and of `before`, behind `after` on a range that is not empty | Read from the ledger's "in place of Monaco's `inlineClassName`". Injected text must not read as document text |
| `fun interface InlineCompletionProvider` | `suspend fun provideInlineCompletions(document: CodeDocument, cursorOffset: Int): List<InlineCompletion>`. Cancellation stands in for Monaco's token; Monaco's context argument is left out | The context would be one more public type |
| `InlineCompletion(text, range)` | `range: IntRange? = null`. Without a range, the word at the caret to the line's end as in Monaco, then the rest of the line alone, then a plain insertion at the caret, where Monaco shows nothing. Text the document already has at the caret shows nothing. Accepting inserts only what shows, and leaves the caret at the end of what it added | An assistant often knows only what comes next, and a bracket after the caret is not doubled |
| `EditorCommand.AcceptInlineCompletion`, `CycleInlineCompletion(forward)` | `forward = true` by default. Tab, Alt+] and Alt+[ in `EditorKeyBindings.Default`; a binding whose command cannot run leaves its key alone, so Tab indents when no ghost text shows | Keys as data, as 0.8's |
| `EditorCommand.DismissInlineCompletion` | Added to the ledger 2026-11-07, after review. Escape is its default binding. A null binding of Escape takes the editor's Escape away whole, as in 0.8; another dismiss key is bound beside Escape. Run by key it closes an open list first and does not reveal the caret | A soft keyboard has no Escape, and a host's button needs a command |
| `LocalCodeFenceTokenizers` | `ProvidableCompositionLocal<(String) -> IncrementalTokenizer?>`, in `ui/CodeBlock.kt`. An untagged fence takes the state's tokenizer. Fences use `tokenizeLines` with an empty `previousTokens`, so they never enter a tokenizer's scan cache | The ledger named the type only |
| `LanguageService.surroundingClose(typed)` | Composite: the primary's, or else the fallback's | |
| `CodeEditorLayout(onOpenLink)` | Its default is now a no-op the layout recognises: with it, links in documentation show as text. The public `HoverDocPopup` and `SignatureHelpPopup` take no handler, so their links are text | A link that looks live and does nothing is worse than text |

Also changed without new API: the hover card stays 300 ms after the mouse leaves and while it is
over the card; folding is asked after a pause in typing; an empty or collapsed decoration follows
edits, as its KDoc said; with an inline completion provider, Up and Down end ghost text before
moving; `estimateRows` counts a wrapped lens row before the line is laid out.

#### `:languages`

| Ledger | Built | Why |
| --- | --- | --- |
| `LanguageConfiguration` with its rule types | `LanguageConfiguration(comments, brackets, autoClosingPairs, surroundingPairs, onEnterRules, indentationRules, foldingMarkers)`, with nested `CharacterPair(open, close)`, `AutoClosingPair(open, close, notInString, notInComment)`, `OnEnterRule(action, beforeText, afterText, previousLineText)`, `EnterAction(indent, appendText, removeText)`, `IndentAction` (`None`, `Indent`, `Outdent`, `IndentOutdent`) and `IndentationRules(increase, decrease, indentNextLine, unIndentedLine)` | The ledger left the rule types unnamed |
| `IndentAction.IndentOutdent` | Adds no second line: the closer stays at the opener's indentation with the caret before it, and `appendText` is ignored | As §15's choice: `smartIndent` cannot put the caret between two lines |
| `wordPattern` | Left out, as decided; `colorizedBracketPairs` is also ignored | Nothing reads them |
| `LanguageConfiguration.parse(json)` | JSONC; JavaScript regexes translated, `\p{...}` kept, only the `i` flag honoured, lookbehind refused. Enter tries `onEnterRules`, then `brackets`, then `indentationRules`, then the language's own service, then keeps the line's indentation; a rule that decides is final. A rule's regex skips lines over 256 characters. Closing pairs know strings and comments from a scan of the caret's line, and `autoCloseBefore` is not read | Julia's `increaseIndentPattern` took 1.4 s on a 512-character line on wasm; the cost is roughly cubic |
| `LanguageDefinition.withConfiguration` | The configuration decides over the language's service for Enter, closing and surround; completions are the service's. On the web it sits under the JS providers | A language with no `extends` lost Enter indentation under its providers |
| `DeclarativeTokenizer(grammar, embedded)` | As named. `DeclarativeGrammar.tokenNames` is the grammar's own, never what it embeds | Embedded grammars are known by id only until tokenizing |
| Grammar data | `$` is refused in `defaultToken` and `tokenPostfix` as well as token names, and in a bracket's token only in a grammar with a `@brackets` action, which is the only one that reads `brackets`. A non-string or empty `nextEmbedded` is refused. `@name` attributes expand as `(?:value)` | Names are fixed when the grammar is read; a `brackets` key nothing uses stays an ordinary key, as in 0.8 |
| TypeScript regexp literals (§7.4) | Not built; moved to §8.1, first on the overrun list | The scanner's only state is its position, so a rule cannot see the token before; it needs a hook in `RegexTokenizer` and a measurement on wasm |

**Monarch, where this differs from Monaco.** Checked against Monaco's `monarchCompile`,
`monarchCommon` and `monarchLexer` sources:

- A state named in `next` or `switchTo` that does not exist at run time leaves the stack as it is,
  where Monarch throws, since typed text can make the name anything. A literal unknown state in
  `switchTo` is refused at parse.
- `@brackets` on text that is no bracket gets the default token; Monarch throws. `brackets` is read
  only for a `@brackets` action; Monarch validates it always.
- `goBack` never goes back past the start of the match, and is refused in a capture group's action.
- A `!~` guard with a substitution is negated, which Monarch's dynamic branch loses. A guard's
  regex is wrapped as `^(?:...)$`, so an alternation tests all of it. Text filled into a guard's
  regex is escaped. `==` and `!=` compare case-insensitively under `ignoreCase`.
- Not supported: `$1`-style groups in guards, `next` and `nextEmbedded`, `$Sn` in a rule's regex,
  `$@attr`, and `@@`. They stay literal text. An unknown `@name` in a regex stays literal, where
  Monarch throws. A rule's third element still applies to array and `cases` actions, which Monarch
  drops.
- Embedding: an unknown id stays on the parent's rules; `@pop` outside an embedded grammar does
  nothing, and a state with no leaving rule stays embedded to the end, where Monarch throws. While
  embedded, only the parent's leaving rules run, and one whose whole-match `cases` do not leave for
  that match is looked past. A rule whose capture groups can leave counts as leaving for any match;
  if its groups then do not leave, the parent reads that text and the embedded language carries on
  after it in the state it was in. A group's `nextEmbedded` takes effect after the whole match, and
  its id reads the group's text and the state at that group. Languages nest up to 16 deep
  (`MAX_EMBEDDING_DEPTH`, internal), past which an id counts as unknown, so a grammar can embed
  itself. If every level closes on the same text, the outermost searches first and one closer leaves
  them all. Ids match exactly: Monaco's MIME-style ids are not resolved.

#### `:languages-lsp`

| Ledger | Built | Why |
| --- | --- | --- |
| `LspClientHost` | `suspend fun applyWorkspaceEdit(edit: LspWorkspaceEdit, label: String?): Boolean = false`; `suspend fun showMessageRequest(type: Int, message: String, actions: List<String>): String? = null`; `fun showMessage(type: Int, message: String)`; `fun logMessage(type: Int, message: String)`; `fun progress(token: JsonElement, value: JsonElement)` | LSP's `MessageType` as an `Int` and actions by title, so no new public types. `window/workDoneProgress/create` is acknowledged with no host member; the token first reaches the host in `progress` |
| `LspClient(host)` | `LspClient(transport, scope, host: LspClientHost = NoLspClientHost)`, the default internal. Server requests run concurrently as children of the receive loop; a host callback that throws gets a `-32603` reply. Diagnostics reach listeners one at a time, under their own lock, not always from the receive loop | A suspending host callback inside the loop would block every answer |
| `LspClient.shutdown()` | Sends `shutdown` and `exit` on the client's scope, at most 5 s for the answer and 11 s in all; a server that stopped reading is closed without `exit` | A blocking write that ignores cancellation must not hang the caller |
| `DefaultClientCapabilities` | A top-level `JsonObject` (JVM facade `LspClientCapabilitiesKt`), `dynamicRegistration: false` throughout. Declares Markdown for hover, signature help and documentation, completion resolve, `textDocument.diagnostic`, semantic tokens with `multilineTokenSupport`, `augmentsSyntaxTokens` and no overlapping tokens, folding `collapsedText`, and UTF-16 positions only. No `refreshSupport` for inlay hints, code lens or semantic tokens | Nothing in `:editor` can tell the editor to ask again without a new symbol |
| `LspLanguageService.willSave(reason)` | `enum class LspSaveReason { Manual, AfterDelay, FocusOut }`, with its wire value internal | Not named by the ledger; an enum, as `LspRenameSupport` is, so no invalid reason reaches the wire |
| `attach(state)`, `detach()` | Not suspend: called after `initialize`, on the thread that edits the state, so no edit falls between reading the text and listening. A private mirror of the text, updated from each batch, is what whole-text sync reads, never `document.text` off the editing thread. `textDocumentSync` decides what `attach`, `willSave` and `didSave` send, with registrations for sync merged in (their `documentSelector` is not read). A host's own `didOpen` and `didChange` go as in 0.8 and throw while attached; a second `didOpen` of an open document becomes a whole-text `didChange`, or nothing. Whole-text sync waits 400 ms, and any request, save or close flushes at once. A lone CR, or an edit splitting a CR LF, sends whole text until it is gone | `CodeDocument.text` is an unsynchronised read of the gap buffer |
| Every request in order behind the edits | All of `LspLanguageService`'s requests go through the same queue as the edits | A completion typed after `.` could overtake its own `didChange` |
| `supports(provider)` | Unknown capabilities count as supported. `supports("textDocumentSync")` reads the number form and `did*` registrations; an empty `{}` is false | |
| `typeDefinition`, `implementation`, `declaration` | `suspend fun (document: CodeDocument, offset: Int): List<Location>`, every target | A host's menu needs all of them, unlike `definition`'s one |
| `LspFoldingProvider(service)` | Waits for the document to open, then throws on a server error or a null answer, so the editor keeps its folds; `ContentModified`-style errors are retried after 1, 2 and 4 s. A server that will not fold, or `[]`, is empty. Its synchronous `foldableRanges` is always empty | A request sent before the handshake would fail, and an empty answer would open every fold |
| Overrides of the existing features | A flat `SymbolInformation` answer is nested by range, other files dropped. Links with no target are left out (`documentLink/resolve` is not used). Colour presentations with `additionalTextEdits` are left out. Selection ranges whose count differs from the offsets give none | What `:editor`'s types can carry |
| `resolveCompletion` | Matches the item by instance, or a copy differing only in `replaceRange` and `additionalEdits` when exactly one offered item fits. Merges `documentation`, `detail` and `additionalTextEdits`. Gated on `resolveProvider`, a registration without the flag counting | The editor re-addresses items as the user types |
| `semanticTokens` | `textDocument/semanticTokens/full` only. With capabilities unknown nothing is sent, unlike the note above: there is no legend to decode with. It waits for the document to open, and gives up with nothing sent if the handshake fails or the connection ends. Token types become theme names: `namespace`, `class`, `enum`, `interface`, `struct`, `typeParameter` go under `type.`, `parameter`, `property`, `enumMember`, `event` under `variable.`, `method`, `macro` under `function.`, `modifier` is `keyword.modifier` and `decorator` `annotation.decorator`; modifiers follow in legend order. Out-of-range tokens are dropped; malformed data empties the answer. The decode runs in 8 ms slices | A theme colours `type` and `variable` already; a Monaco rule named `class` does not match `type.class` |
| `inlayHints` | `paddingLeft` and `paddingRight` become a space. Label parts' tooltips, locations and commands are not read, and `inlayHint/resolve` is not used | |
| `codeLenses` | A lens is blank until `codeLens/resolve` answers, and only lenses within a screen of the view are resolved, read through the attached state's public `viewport` (all of them, 16 at once, with no state or no layout yet). Resolves get 500 ms, then blank lenses are returned and the rest cancelled; asking again about the same text waits for the first resolve without limit. Kept answers are compared by text | `CodeDocument.version` is internal. A slow resolve must not cost a host's lenses, which show after 1 s |
| An LSP lens's `onClick` sends `workspace/executeCommand` | Only for a command the server lists in `executeCommandProvider` or registered, or when capabilities are unknown. Other commands are its client's own, and that lens only reads. A registration counts as resolving lenses only with `resolveProvider: true` | Narrower than the note above: VS Code's "show references" is not the server's to run |
| Pull diagnostics | Driven by `LspLanguageService`, 400 ms after `didOpen` or any `didChange`; a newer edit cancels the pull in flight. With capabilities unknown it pulls until the first `MethodNotFound`. `previousResultId`, `unchanged` reports, `relatedDocuments` and `workspace/diagnostic/refresh` are not used. `diagnostics(document)` still reads only the cache | A host that re-reads diagnostics from a listener would loop if `diagnostics` pulled |
| `workspace/applyEdit` and rename | The whole edit goes to the host, which alone knows each state's thread. A rename reaching other files asks the host first, with this document's edits removed and a null label, in the caller's coroutine, and applies its own only if the host returned true; it is given up if the text moved while the server worked. A file operation on this document, or `documentChanges` that cannot be read, refuses the rename or code action. Multi-file code actions stay left out | Nothing hears when a code action is chosen, so sending one to the host would apply it unchosen |
| `positionEncoding` | A server answering anything but `utf-16` is kept to whole-text sync and pushed diagnostics; the host gets `logMessage(1, ...)`, `supports` is false for everything else, and its `workspace/applyEdit` is refused | |

Known limits: a pending change with no net change in length, delivered across `detach` and
`attach`, is not detected, since `CodeDocument.version` is internal; a host that does its handshake
through `sendRequest("initialize")` leaves `serverCapabilities` null; a server that never answers
`initialize`, with a host that never times it out, keeps folding and semantic tokens waiting.

#### `:editor-web` and the npm package

| Ledger | Built | Why |
| --- | --- | --- |
| `connectLanguageServer(url, languageId)` | npm: `Promise<{ dispose(): void }>`, resolved once asked and never rejected on the server's account. `AardinkWeb.connectLanguageServer` returns `kotlinx.coroutines.DisposableHandle`. Template exports `aardinkConnectLanguageServer(url, languageId): Int` and `aardinkDisconnectLanguageServer(id)`. One client per connection, one `LspLanguageService` per editor, under `file:///aardink/editor-N.<ext>` with a null `rootUri`. An editor counts as the language if its option or its resolved language is that id | It needs the wasm loaded; a hung server must not withhold the disposable |
| Who answers first (agreed 2026-11-07) | A registered language: its providers and the language it extends, then the server. A built-in language: the server, then the language. Enter, closing pairs and surround are always the language's, and an editor with no language service types as it does without a server. A second server adds to the first. Pushed diagnostics show after a 500 ms pause in typing | Built-in languages come second so a real server's formatter and outline are not hidden by JSON's, TOML's, Kotlin's or XML's. A registered language extending one keeps that language's ahead: a true host, server, base order is §8.2 |
| `registerInlineCompletionsProvider(languageId, provider)` | Its own call, not a dispatcher method. `AardinkWeb.registerInlineCompletionsProvider(languageId, provider: suspend (text, line, column) -> String?)` returning `DisposableHandle`; exports `aardinkRegisterInlineCompletionsProvider` and `aardinkDisposeInlineCompletionsProvider`; npm types `AardinkInlineCompletions`, `AardinkInlineCompletion`, `AardinkInlineCompletionsProvider`, and a `Promise<{ dispose(): void }>`. Several for a language are all asked, oldest first. `{ snippet }` items are skipped; `additionalTextEdits`, `command`, the `handle*` callbacks, `context` and cancellation are left out | As Monaco's: works for built-in languages and ones registered later |
| `editor.action.inlineSuggest.*` | `hide` labelled "Hide Inline Suggestion", as Monaco 0.55.1. A capturing key listener on the editor's viewport takes Alt+] and Alt+[ to the bindings, a host's `addCommand` first | Compose's web input treats every Alt+character as typing; other Alt+character bindings still never fire (§8.2) |
| `provideInlayHints`, `provideCodeLenses`, `runCodeLensCommand` | `WebLanguageProviders.inlayHints: suspend (text, rangeJson) -> String?`, `codeLenses: suspend (text) -> String?`, `runCodeLensCommand: suspend (id, argsJson) -> Unit`; the dispatcher sends `[range]` and `[id, args]`, the latter with empty text. npm `AardinkInlayHint { position, label }`, `AardinkCodeLens { range, command }`. No `resolveCodeLens`, so each lens has its command | One dispatcher, so the template does not change |
| `AardinkWeb.registerLanguage` with the dispatcher | `registerLanguage(definitionJson, dispatcher: suspend (method, text, argsJson) -> String?)`; an unknown method answers null | A new provider is one line, with no template change |
| `editor.onOpenLink(listener)` | `aardinkOnOpenLink` takes a nullable callback, null removing it. Ctrl/Cmd+click opens in the pointer-down task, a card's link in pointer-up, both with user activation; checked in Chrome with its popup blocker on | |
| `configuration` | Also the file's text as a string. npm types `AardinkLanguageConfiguration`, `AardinkOnEnterRule`, `AardinkCharacterPair`, `AardinkConfigurationRegExp`; a RegExp literal becomes `{ pattern, flags }` | |
| `nextEmbedded` resolved from registered grammars | Looked up by id as text is tokenized, so a grammar registered before or after works and one registered again is followed. An open editor is not recoloured by a registration; text already scanned changes on its next read | |
| `WebEditorOptions.semanticHighlighting` and the npm option | The plain key `semanticHighlighting`; Monaco's `'semanticHighlighting.enabled'` is not read | |
| `WebEditorOptions.inlayHints` and the npm option | Also Monaco's `{ enabled }`, where `'onUnlessPressed'` and `'offUnlessPressed'` read as on and off, as no key is watched; `null` is off | |

Also changed without new API: `AardinkWeb.revalidate` also reaches the language's diagnostics
collected beside owners' markers; the npm package's `before` and `after` decoration options, ignored
until now, are drawn.

The web bundle: `aardink-web.wasm` went from 5,201,007 to 5,422,720 bytes with
`connectLanguageServer` (+221,713, 4.3%), 1,585,294 to 1,648,018 gzipped (+62,724, 4.0%), nearly
all of it `:languages-lsp`; `skiko.wasm` did not change. As built for 0.9,
`aardink-web.wasm` is 5,537,300 bytes (1.7 MB gzipped) and `skiko.wasm` 8,648,883 (3.3 MB). Against
the npm package's 0.8.0, whose `aardink-web.wasm` is 5,051,231 bytes (1,548,756 gzipped) and whose
`skiko.wasm` is the same, 0.9 adds 486,069 bytes (9.6%), 145,013 gzipped (9.4%; both gzipped at
gzip's default level, 1,693,769 for 0.9). The 5,201,007 above was a mid-wave baseline that already
held earlier 0.9 work.

#### Still open

0.9 shipped on 2026-11-08 with these open; the performance items are carried in §8.4.

- **Timing with real hosts**, measured on 2026-11-08 with nothing else running on the machine:
  medians of three interleaved runs in headless Chrome 157. With nothing opted in, 0.9 matches 0.8.0:
  key-to-idle p95 272.1 ms against 270.3, key-to-change p95 4.1 ms against 4.3, and the same at
  100,000 lines (23.5 ms against 24.4). Two opt-in paths cost more. In both, typing at a steady pace
  stays fast (key-to-change p95 at most 6 ms, no key lost), but a key pressed while an answer lands
  waits for it. Both costs move to §8.4.
  - Semantic tokens from a server (`--semantic`): key-to-idle p95 is 484 ms, against 272 ms with them
    off, because each edit asks for the whole document again. As an answer of about 28,000 tokens
    (272 KB) lands, one task of about 73 ms runs and a frame takes about 72 ms. The decode and the
    store are paced; the JSON parse of the answer in `LspClient` is one block on wasm.
  - Hints and lenses at 60,000 lines (`--hints --lines 60000`, about 3,000 lenses): key-to-idle p95
    is 215 ms, against 20 ms at 5,000 lines, and set-value to idle is about 520 ms. Lenses are asked
    about the whole document after each pause, and `InlineContent` maps over the lens list on each
    edit. Not profiled further.
  - Above the 2 MiB analysis limit, about 62,000 lines of this Kotlin, nothing asks for hints, lenses
    or semantic tokens, so `--hints --lines 100000` has nothing to measure and stops.
  - `perf.mjs --gate` fails on this machine for 0.8.0 and 0.9 alike, on key-to-idle p95 (285 ms
    against the 50 ms gate); CI's run is the gate. One `--gate` run read key-to-change p95 at
    19.2 ms, under the 20 ms target. In seven runs 0.9 has shown two such slow keys (13.8 and
    19.2 ms) and 0.8.0 none in six, which is too few runs to tell from noise.

## 16. API ledger for 0.10

Drafted on 2026-11-14 from §8, and from what 0.7 to 0.9 left open, against commit `fafec9e`
(`main` after `v0.9.0`), and approved as a whole the same day, with the Android and bundle choices
below. What is built where it differs, and the symbols it does not name, go in §16.1 as the work
lands.

### Carried in from earlier versions

| Item | From | In 0.10 |
| --- | --- | --- |
| Colour swatch before the token, now that inline content exists; the 3 dp bar goes | §6.6, §14.1 | §8.3, no new symbol |
| A Monaco rule's `background` drawn | §11.1, §15 | §8.2 |
| A server's `inlayHint/refresh`, `codeLens/refresh`, `semanticTokens/refresh` and `diagnostic/refresh` honoured, with `refreshSupport` declared | §15.1 (`DefaultClientCapabilities`; KDoc at `LspLanguageService.kt:835`, `:878`) | One `:editor` symbol, below |
| `semanticTokens/delta` and `/range` | §15, Not in 0.9 | §8.4, internal |
| Inlay hint tooltips; padding as space, not text | §15, Not in 0.9 | `InlayHint.tooltip`; label parts' commands and locations stay out |
| `willSaveWaitUntil` | §15, Not in 0.9 | `:languages-lsp` |
| JS providers for semantic tokens and `resolveCompletion`; `resolveCodeLens`; `{ snippet }` inline completions | §15, §15.1 | §8.2 |
| Code actions that reach other files or run a server command | §15.1 (rename and `workspace/applyEdit`) | `CodeAction.onApply` |
| Links in the public `HoverDocPopup` and `SignatureHelpPopup` | §15.1 (`onOpenLink`) | A defaulted `onOpenLink` on each |
| `serverCapabilities` after a host's own `sendRequest("initialize")` | §15.1, Known limits | Internal |
| A colour for inlay hints, lenses and ghost text in the theme | §15.1 (`InlayHint`) | §8.2's theme keys |
| Token tests for TypeScript, JSON, CSS, Markdown and HTML; tests for `RenameDialog`, `GoToLineDialog`, `KeyboardToolbarRow`; Roborazzi scenes for the find panel, rename, go to line, signature help and the keyboard toolbar | §10 | Tests only |

Not carried:

- CMP 1.13 and a W-1 heap check that fails on a leak (§4). 1.13 was at `1.13.0-beta02` on
  2026-11-14; adopted after its stable release, with W-1 fixed, on 2026-12-02 (§1.3).

### Choices behind the ledger

| Choice | Proposed | Why |
| --- | --- | --- |
| How 0.10 lands | One `feat/0.10` branch and one PR, as 0.8 and 0.9 | |
| Grammar-as-data languages | `DeclarativeGrammar` JSON plus a `LanguageConfiguration`, both as internal Kotlin string constants in `:languages`, parsed on first use | No resource loading on wasm, no new dependency; a language that is never opened costs nothing |
| CSS and JS inside HTML | The HTML tokenizer hands `<style>` and `<script>` bodies to the built-in CSS and TypeScript tokenizers through its line state. Internal; HTML stays hand-written | Rewriting HTML, CSS and TypeScript as data first, as §8.1 assumed, would replace three tested tokenizers to reach the same colours |
| TypeScript regexp literals | `RegexTokenizer.scan` sees the previous significant token (internal); measured on wasm against the key-to-change gate | `refine` can retype a token but not split one, and `/a"b/` must be one token |
| Format on type | Asked after the typed character, off the typing path. Its edits apply only if nothing was typed since, and join that keystroke's undo step | A server's answer cannot be awaited inside a keystroke; a late edit must not land on newer text |
| A host, then a server, then the base language (§8.2) | `WebLanguageService` splits into the host's providers and its base; `servedLanguage` composes host, server, base, with `exclusive` and `inheritCompletions` applied at the first step | Internal: no symbol changes |
| Wheel and keyboard scroll animation (`smoothScrolling`) | On the scroll the editor already owns; touch flings are unchanged | |
| New options' defaults | Off, or what the editor does today, except `wordWrap` on the web (§8.2) | An upgrade changes nothing on screen, as in 0.8 |
| The wasm bundle (§8.4) | Record `aardink-web.wasm` and `skiko.wasm`, raw and gzipped, per release and fail the build above the recorded size plus 2%; measure Brotli and skiko's options; drop the 3 MB target (agreed 2026-11-14) | `skiko.wasm` alone is 3.3 MB gzipped, so 3 MB cannot be reached from this repo |
| Android performance (§8.4) | An Android emulator job in CI generates `:sample`'s baseline profile and runs the Android gate (agreed 2026-11-14). The gate compares against a baseline measured on the same runner image, not fixed milliseconds. A JVM gate runs beside it | An emulator stands in for the device checks dropped from 0.10; its timings are only comparable with itself |

### `:editor`, new

| Symbol | Item |
| --- | --- |
| `LanguageService.formatOnType(document, offset, typed: Char, options: FormattingOptions): List<TextEdit>` (suspend, default empty); `LanguageService.formatOnTypeCharacters: Set<Char>` (default empty); `EditorOptions.formatOnType` (false) | §8.3 |
| `EditorOptions.lineNumbers: LineNumberStyle` (`Absolute`, `Relative`, `Interval`; `Absolute`); `showLineNumbers` stays the switch | §8.3 |
| `EditorOptions.indentGuides`, `bracketPairGuides` (false); `rulers: List<Int>` (empty) | §8.3 |
| `EditorOptions.cursorStyle: CursorStyle` (`Line`, `Block`, `Underline`, `LineThin`, `BlockOutline`, `UnderlineThin`; `Line`), `cursorBlinking: CursorBlinking` (`Blink`, `Smooth`, `Solid`; `Blink`) | §8.3 |
| `EditorOptions.smoothScrolling` (false), `scrollBeyondLastLine` (false), `cursorSurroundingLines` (0), `dragAndDrop` (false) | §8.3 |
| `EditorOptions.wrappingIndent: WrappingIndent` (`None`, `Same`, `Indent`, `DeepIndent`; today's), `wordWrapColumn: Int?` (null) | §8.3 |
| `FindReplaceState.inSelection`, `preserveCase`; `CodeEditorLayout(onSearchWorkspace: ((query: String, options: FindEngine.Options) -> Unit)?)` | §8.3. The search history and the replace preview are internal |
| `EditorTheme.chromeColors: ChromeColors(minimapBackground, minimapSlider, scrollbarSlider, scrollbarSliderHover, indentGuide, activeIndentGuide, bracketPairGuide, ruler, widgetBackground, widgetForeground, widgetBorder, inlayHint, inlayHintBackground, codeLens, ghostText)`, unspecified colours following the theme; `EditorTheme.tokenBackgrounds: Map<TokenType, Color>` (empty) | §8.2, read by the parser from Monaco's keys |
| `EditorThemes.HighContrastDark`, `HighContrastLight` | §8.2 |
| `InlayHint.tooltip: String?` (Markdown, null) | Carried in |
| `CodeAction.onApply: (suspend () -> Unit)?` (null), run after `edits` when the action is chosen | Carried in |
| `CodeEditorState.refreshLanguageFeatures()`: ask again for diagnostics, hints, lenses, semantic tokens and folds | Carried in |
| `HoverDocPopup(onOpenLink)`, `SignatureHelpPopup(onOpenLink)`, defaulted to links as text | Carried in |
| `InlineCompletion.isSnippet: Boolean` (false), so ghost text can be a snippet with tab stops | Carried in; asked for on 2026-11-15 |

Each new `LanguageService` member gets a merge rule on `CompositeLanguageService`. `formatOnType`
follows `format`: the primary's when it has edits, else the fallback's. The characters are united.

### `:languages`, new

| Symbol | Item |
| --- | --- |
| `BuiltInLanguages.Yaml`, `Properties`, `Ini`, `Shell`, `Python`, `Sql`, `Java`, `Groovy` (also `.gradle`), `Dockerfile`, `Diff`, `Scss`, `Less`, in `all` and `LanguageRegistry.withBuiltIns()` | §8.1 |
| `LanguageDefinition.fileNames: List<String>` (empty), whole names with `*` as VS Code's `filenames` and `filenamePatterns`; `LanguageRegistry.byFileName(fileName)`, a name or a path, its names before its extension | Asked for on 2026-11-14, for `Dockerfile`, `Jenkinsfile` and `.bashrc` |
| No new symbol: services for TypeScript, CSS and Markdown from configurations, a CSS formatter, Markdown table formatting, hover and signature help for Kotlin's catalogue, CSS and JS inside HTML, TypeScript regexp literals | §8.1 |

### `:languages-lsp`, new

| Symbol | Item |
| --- | --- |
| Overrides of `formatOnType` and `formatOnTypeCharacters` from `documentOnTypeFormattingProvider` | §8.3 |
| `LspLanguageService.willSaveWaitUntil(reason: LspSaveReason): List<TextEdit>` (suspend) | Carried in |
| No new symbol: `semanticTokens/delta` and `/range`, refresh requests through `attach`'s state, code actions with a `command` or other files through `onApply` and `LspClientHost.applyWorkspaceEdit`, inlay hint tooltips, the answer parse in slices | §8.4, Carried in |

### `:editor-web` and the npm package, new

| Symbol | Item |
| --- | --- |
| `provideDefinition`, `provideReferences`, `provideDocumentFormattingEdits`, `provideDocumentRangeFormattingEdits`, `provideSignatureHelp` (with `signatureHelpTriggerCharacters`), `provideCodeActions`, `provideRenameEdits` and `resolveRenameLocation`, `provideFoldingRanges`, `provideOnTypeFormattingEdits` (with `autoFormatTriggerCharacters`), `provideDocumentSemanticTokens` (with a `legend`), `resolveCompletionItem`, `resolveCodeLens` in `registerLanguage`'s providers, in Monaco's shapes; the matching `WebLanguageProviders` fields, all through the 0.9 dispatcher | §8.2, Carried in |
| `{ snippet }` inline completion items, inserted as snippets | Carried in |
| `registerFont(name, urlOrBytes)` returning a `Promise`; `fontFamily` option; `AardinkWeb.registerFont(name, bytes)`; template export `aardinkRegisterFont` | §8.2 |
| `WebEditorOptions` and npm options in Monaco's names: `lineNumbers` (`'on'`, `'off'`, `'relative'`, `'interval'`), `rulers`, `guides: { indentation, bracketPairs }`, `cursorStyle`, `cursorBlinking`, `smoothScrolling`, `scrollBeyondLastLine`, `wrappingIndent`, `wordWrapColumn` with `wordWrap: 'wordWrapColumn'`, `cursorSurroundingLines`, `dragAndDrop`, `formatOnType`, `fontFamily` | §8.2, §8.3 |
| Built-in themes `hc-black` and `hc-light`; `defineTheme` reads the chrome keys and a rule's `background` | §8.2 |
| `editor.onSearchWorkspace(listener)`, returning a disposable | §8.3 |

### Breaking

| Symbol | Change | Item |
| --- | --- | --- |
| `wordWrap` on the web | Defaults to off, as in Monaco. `MIGRATION_0.10.md` | §8.2 |
| `EditorOptions`, `EditorTheme`, `InlayHint`, `CodeAction`, `InlineCompletion`, `FindReplaceState`, `WebEditorOptions`, `WebLanguageProviders` | Gain fields (data class signatures) | All |
| `CodeEditorLayout`, `HoverDocPopup`, `SignatureHelpPopup` | Gain a defaulted parameter (recompile) | §8.3, Carried in |
| `BuiltInLanguages.all` | Lists the new languages, so a host that offers every language offers more | §8.1 |
| `LanguageDefinition` | Gains `fileNames` (data class signature) | §8.1 |
| Template copies | Copy `aardinkRegisterFont` | §8.2 |

### If the wave overruns

In this order, each to a 0.10 patch or a later minor: Groovy, Dockerfile, diff, SCSS and LESS; the replace
preview and search history; drag and drop; `semanticTokens/range`; inlay hint tooltips; Kotlin's
hover and signature help.

### 16.1 As built

The 0.10 work follows the ledger above, with these differences and additions, each forced by the
design or found while building it.

| Ledger | Built | Why |
| --- | --- | --- |
| Format on type: edits join that keystroke's undo step | An undo step of their own, as VS Code's: the first undo takes the formatting back and keeps what was typed. Asked with a single caret only, not while an input method composes, and cancelled by the next keystroke | A server's answer comes after the keystroke's step is recorded, and VS Code's behaviour is what users expect from undo |
| `LanguageService.formatOnType(document, offset, typed, options)` | `offset` is the caret after the character and after what the editor added at once (Enter's indentation, an auto-closed bracket after the caret), as LSP's `position`. `CompositeLanguageService` asks each side only for its own characters | |
| LSP `onTypeFormatting` | `formatOnTypeCharacters` from `documentOnTypeFormattingProvider`, declared or registered, worked out once per change of either; none while the capabilities are unknown. `textDocument.onTypeFormatting` is declared in `DefaultClientCapabilities` | Read at every keystroke |
| `CodeEditorState.refreshLanguageFeatures()` | Asks again for diagnostics, symbols, folds, colours, links, semantic tokens, hints and lenses, each after its usual pause. `LspLanguageService` hears the four `workspace/.../refresh` requests while attached, through an internal listener list on `LspClient`; `diagnostic/refresh` pulls at once and then revalidates. `refreshSupport` is declared for all four | The server's requests are about the workspace, so each attached document asks again |
| `LspLanguageService.willSaveWaitUntil(reason)` | `willSaveWaitUntil(document, reason)`: the edits are offsets in `document`, read on the caller's thread, for the host to apply while the text is still that. Sent only to a server that declared or registered it (not while its capabilities are unknown), and given up after 1.5 s, as VS Code gives up on a slow save participant | Offsets need the text they are about, and the attached state cannot be read off its thread |
| `CodeAction.onApply` | Run in the layout's scope after `edits`, a failure ignored. From LSP: a server command of an action or a bare `Command` runs through `workspace/executeCommand` after the edit, if the server runs it. An edit reaching other files has no `edits` of its own: `onApply` sends the other files to the host first, and applies this document's part through the attached state only if the host made them and the text has not moved; without a state attached the action is left out | 0.9's rule that a workspace edit is never half applied, as rename keeps it |
| `InlayHint.tooltip` | Shown under a resting mouse in the hover card, with the label as its title, in place of the hover of the text under the hint. From LSP the hint's own `tooltip` (a plain string escaped as Markdown); a label part's is still not read. On the web, a hint's `tooltip`, a string or Monaco's `{ value }`, read as Markdown | |
| `HoverDocPopup(onOpenLink)`, `SignatureHelpPopup(onOpenLink)` | `onOpenLink: ((target: String) -> Unit)? = null` after `modifier`; null keeps links as text | |
| `CursorStyle.Block` | Fills the character's box at half strength, so the character shows through; VS Code redraws it in the background colour instead | The caret layer is drawn over the text, and redrawing the character there would put text drawing in the caret's layer |
| `indentGuides`, `bracketPairGuides` | Worked out for the lines on screen and 500 either side, once per change of text, tokens or window, not per frame. A bracket pair is found only within that window: a block more than 500 lines taller than the view has no bracket guide. A pair's guide runs between its lines at the smaller of its two lines' indentation. Colours from the text colour (and `bracketPairColors` at half strength) until the theme keys of §8.2 | The rendering rule: never a pass over the whole document |
| `scrollBeyondLastLine`, `cursorSurroundingLines` | Off and 0 by default, where VS Code's are on and 0; 0 keeps the one line the editor has always kept. `cursorSurroundingLines` is capped at half the view | An upgrade changes nothing on screen |
| `smoothScrolling` | Animates the scrolls the editor makes to keep the caret in view (arrows, Page Up and Down, Go to Line, `Reveal`), by more than half a line; wheel, touch and fling stay the platform's | The scroll the editor owns, as §16's choice has it |
| `wrappingIndent`, `wordWrapColumn` | `WrappingIndent.None` is the default, as the editor has always wrapped (VS Code's is `same`). Through the line layout's `TextIndent`, with a monospaced font only; an indent past half the wrap width falls back to none. `wordWrapColumn` wraps at the column or the edge, whichever comes first, VS Code's `bounded` | |
| `dragAndDrop` | Mouse only; Ctrl (Alt on macOS) held at the release copies. The drop is shown as a caret, and the result is one `executeEdits` step with the text selected | Touch drags select and scroll |
| `provideOnTypeFormattingEdits` (with `autoFormatTriggerCharacters`) | `provideOnTypeFormattingEdits(text, line, column, ch, { tabSize, insertSpaces })`, answering Monaco's `TextEdit`s (npm `AardinkTextEdit`); `autoFormatTriggerCharacters` goes with the definition, as `triggerCharacters` does, and counts only with the provider. `WebLanguageProviders.formatOnType: suspend (text, line, column, ch, optionsJson) -> String?`, through the dispatcher as `formatOnType` | The shape of the other providers, which take the text and a 1-based place rather than a model |
| `EditorTheme.chromeColors: ChromeColors(...)` | As listed, each unspecified by default and following the theme as before, so the six existing themes draw as they did. The parser also reads the older `editorIndentGuide.background` and `.activeBackground`, and `contrastBorder` where `editorWidget.border` is missing. `bracketPairGuide` is one colour for every depth (`editorBracketPairGuide.background1`), in place of the bracket-pair colours at half strength. The scrollbar colours reach desktop and the web; Android draws no scrollbar. `widgetBackground` is the cards' surface (Material's `surfaceContainerHigh`), the shades either side step from it, and `widgetForeground` is still moved towards white or black where it would not read. `widgetBorder` draws a 1 dp border on the cards, menus and find panel, not on the completion strip | A theme that sets nothing must look the same after the upgrade |
| `EditorTheme.tokenBackgrounds` | Filled from a Monaco rule's `background`, keyed by the rule's token, and found by the longest scope prefix, as token colours are; drawn as the token's span background. The empty token's `background` sets the editor's background unless `editor.background` is given, as in Monaco. A VS Code theme's `tokenColors` `background` is not read, as VS Code ignores it | |
| `EditorThemes.HighContrastDark`, `HighContrastLight` | Colours after VS Code's High Contrast and High Contrast Light, every token colour at 7:1 or more on the background (a test holds it), with a border on the cards. The current line, the selection and find matches stay fills, where VS Code draws outlines. Monaco's `base: 'hc-black'` and `'hc-light'` now fill in from these, where they took Dark+ and Light+ before | The editor draws no outline decorations; an outline style is 0.14's accessibility work (§9.3) |
| `FindReplaceState.inSelection` | Searches the text selected when the option goes on, or the caret's line with nothing selected, and again on each opening of the panel with text selected (not when the selection is the current match, which find itself selected). The place moves with edits and is shaded, under the selection. A match must lie wholly inside it; a regular expression still sees the text around it (`\b` at its edge). A chip in the panel | VS Code's behaviour with `editor.find.autoFindInSelection` at its default, `never` |
| `FindReplaceState.preserveCase` | VS Code's rules: all capitals, all small letters, else the first letter's case; part by part where the match and the replacement have as many `-` or `_` separated parts. Applies to regex replacements after `$1` is expanded. A chip shown in replace mode | |
| `CodeEditorLayout(onSearchWorkspace)` | Called by the new `EditorCommand.SearchWorkspace`, bound to Ctrl+Shift+F (Cmd+Shift+F on macOS) in `EditorKeyBindings.Default`, and by a "Search all files" button in the find panel, both only when it is set, with the selection on one line, else the find panel's query, and the panel's options. Without it the command cannot run, so the key goes to the host. On the web, `trigger('workbench.action.findInFiles')`, VS Code's id, runs it | `EditorCommand.SearchWorkspace` is not in the ledger: added at the owner's request (2026-11-14) so the key can be rebound like any other |
| Search history, replace preview (internal) | Up and Down in the find and replace fields step through the last 50 entries, each kept once, newest first, and back to what was being typed. An entry is kept on Enter, on a replace, on Ctrl+Shift+F and when the panel closes. The preview, under the replace row, is the current match's line with the match struck through and the replacement after it, 30 characters either side, read from that line only. The public `FindReplacePanel` keeps its signature and has the history; the button and the preview come through the layout | The rendering rule: a keystroke reads one line, not the document |
| Colour swatch before the token (carried in) | Two non-breaking spaces of inline content before each colour, last at its column (after a hint there), with a square in the colour drawn in them over a grey edge; the 3 dp bar under the colour is gone. A click on the square opens the colour picker for it, where VS Code opens it on hover. The colours moved from the layout into the state, which moves them with each edit as it does hints, so the room is in place in the frame the edit draws | The room is part of the line's layout, so it must move with the text before the view lays the line out again |
| `WebEditorOptions` in Monaco's names | As listed, plus `wordWrapColumn`; `guides` is two flat fields on the Kotlin side, `indentGuides` and `bracketPairGuides`, so a patch of one does not reset the other. The npm package takes Monaco's `guides: { indentation, bracketPairs }`, `rulers` as numbers or `{ column }`, `wordWrap: 'wordWrapColumn'` and `'bounded'` (both wrap at the column or the edge, whichever comes first) and Monaco's `vs` and `vs-dark` theme names. `wordWrap` is off by default | `patchOptions` merges at the top level only |
| `hc-black`, `hc-light`; `defineTheme` reads the chrome keys and a rule's `background` | The two as built-in theme keys. Monaco's `defineTheme` data now goes to the Kotlin side as it is and is read by `EditorThemeParser.fromMonacoJson`, where the npm package turned it into VS Code JSON before; VS Code theme JSON takes the chrome colours it leaves out from its base | Turning Monaco's rules into VS Code JSON lost their backgrounds |
| `editor.onSearchWorkspace(listener)` | As listed, with VS Code's Find in Files arguments, `{ query, isRegex, isCaseSensitive, matchWholeWord }`. Through a new template export, `aardinkOnSearchWorkspace`, so template copies take that one as well as `aardinkRegisterFont` | Breaking for template copies, as `aardinkRegisterFont` is |
| The JS providers of §8.2 and those carried in | All of them, in Monaco's shapes with the text and a 1-based place for the model and position, as the earlier ones have. The definition says which providers the page has (`provided`, filled in by the npm package), so the dispatcher asks only those and `supportsRename` and the folds follow them; a template's definition without it has them all. Locations without a `uri` are in this text; with one, another file's, which the editor does not open (no page hook yet; models are §9's). An edit to another file leaves a code action out and a rename undone. `provideCodeActions` gets the markers of the provider's own last diagnostics. A code action's `command` goes to `runCodeLensCommand`. `signatureHelpTriggerCharacters` is accepted and unused: the editor asks whenever the caret is in a call's arguments. Folds replace the language's own. The semantic token legend is the provider's `getLegend()` or `legend`, sent with the definition as `semanticTokensLegend`, and names types as `:languages-lsp` does; the decoder is a copy of its internal one. `resolveCodeLens` is asked for every lens without a command as the answer comes, at most 100, where Monaco asks for those in view | `:editor-web` asks through the definition and the dispatcher, with no model; a lens's place on screen is not known to the language service |
| `{ snippet }` inline completions, inserted as snippets | Through the new `InlineCompletion.isSnippet`. The ghost text shows what the snippet expands to where it lands: a placeholder as its default, a choice as its first, a variable as its value, its lines indented as the caret's line, which the shown pieces are then worked out from as for any text. Accepting replaces the whole range, typed part and all, with the snippet, as Monaco does, rather than putting in only the pieces shown, and selects its first stop; Tab then steps through the stops, and nothing is asked for until the snippet ends. One undo step. An empty `{ snippet }` is left out | Inserting a snippet from ghost text needs `InlineCompletion` to say it is one, an `:editor` symbol the ledger did not list; added at the owner's request (2026-11-15) |
| `registerFont(name, urlOrBytes)`, `fontFamily`, `AardinkWeb.registerFont(name, bytes)`, `aardinkRegisterFont` | As listed. `fontFamily` is a CSS font list, and its first name that was registered is the font, else the bundled one; a registered font is used at once, with no wait. Bytes that do not start as a TrueType or OpenType file (or collection) are refused: a development server answers a missing file with its page, which would otherwise be registered. The export returns what was wrong, as `aardinkRegisterTheme` does, and the npm package rejects with it | Found by the smoke test: Vite serves `index.html` for a path that is not there |
| A host, then a server, then the base language | As chosen: `WebLanguageService.withServer` puts the server between the host's providers and the language extended. `exclusive` and `inheritCompletions: false` still leave out only the base's completions; a server's come as before | A host's `exclusive` answer was never about a server |
| `serverCapabilities` after a host's own `sendRequest("initialize")` (carried in) | Set from the answer, as `initialize` sets it, with the same notice when its positions cannot be read; the host still sends `initialized` itself | |
| `BuiltInLanguages.Yaml`, `Properties`, `Ini`, `Shell`, `Python`, `Sql`, `Java` | Each a `DeclarativeGrammar` and a VS Code language configuration as internal string constants, behind a tokenizer that parses the grammar at its first use and a service that reads the configuration at the first key it is asked about; comments, folding and the toolbar are given in Kotlin so that neither is read before then. Folding: YAML, Shell, Python and SQL by indentation, INI by section, Java by braces, Properties none; each with its comment syntax's region markers. Token names are Monaco's. YAML keeps a state for the inside of a flow collection (`[...]`, `{...}`), where a comma or a bracket ends a scalar; outside one, both are text, and a `#` is a comment only after whitespace (#47). What a grammar written as data cannot do is not done: YAML block scalars (`|`, `>`) are not told from the keys and values inside them, a shell heredoc's body is shell, a Python f-string's expressions are string, and `Shell` is one language for sh, Bash, zsh and ksh | A grammar is data, read on demand; one with a stack of states and no counting of indentation |
| `BuiltInLanguages.Groovy`, `Dockerfile`, `Diff`, `Scss`, `Less` | As the seven above. Groovy is also `.gradle`, `.gvy`, `.gy` and `.gsh`; its `$` and `${}` are read in double-quoted strings, and a slashy string only after `~`, `=~` and `==~` (elsewhere a `/` is division), with `$/ /$` anywhere. Dockerfile is found by `byFileName` (`Dockerfile`, `Dockerfile.*`, `Containerfile`, `Containerfile.*`) or by the extension `.dockerfile`; what `RUN` runs is not read as shell. Diff colours inserted lines `string.inserted` and removed ones `invalid.deleted`, as no built-in theme has a colour for either, and folds each file and each hunk, a hunk by its header's line counts. SCSS and LESS have CSS's colour swatches, through `grammarLanguage`'s internal `service` | |
| `LanguageDefinition.fileNames`, `LanguageRegistry.byFileName` | As listed. The built-ins' names: Dockerfile's above, Groovy `Jenkinsfile`, Shell `.bashrc`, `.bash_profile`, `.bash_aliases`, `.bash_logout`, `.profile`, `.zshrc`, `.zprofile` and `.zshenv`, INI `.gitconfig` and `.gitmodules`. A name with no dot and no match is no language, as `Makefile` is. Not on the web: `registerLanguage` has no `filenames`, and the web has no lookup by path | |
| Services for TypeScript, CSS and Markdown; a CSS formatter; Markdown table formatting | Each from a VS Code language configuration, read at the first key that asks it something, over the language's own service where it has one. TypeScript: C's pairs with backticks, `/**` closed by ` */` and ` * ` carried on inside it, and Monaco's indentation rules. CSS: its pairs outside strings and comments; formatting puts a rule's selectors one to a line and a declaration to a line as `name: value;` (the last one given its `;`), a blank line after a top-level rule, and keeps strings, comments (a trailing one on its line) and one blank line where there were more; CR LF stays. Markdown: a `-`, `*` or `+` item, a task (as `- [ ] `) or a quote carries on when Enter ends one that has text, a numbered item does not, and `<` is not closed; formatting lines up each table's columns as its delimiter row aligns them, each at least three wide, counting characters (a wide one counts as one), and leaves tables in fenced or indented code alone. SCSS and LESS keep CSS's colours but not its formatter | CSS's formatter would read SCSS's and LESS's `//` comments and nesting as CSS |
| Hover and signature help for Kotlin's catalogue | From an internal catalogue of 24 standard-library functions (each overload's declaration, what it does and what each parameter is for), the 11 types Kotlin completes and the 8 annotations it offers after `@`, from which the completions now take their names. By name alone: a function is hovered only where it is called (`name(`, `name {`, `name<T>(`), so a `val map` is not `map`, but a function the document declares with a catalogue name is not told apart, and a name in a comment or a string is hovered as any other. Signature help is for the innermost `(` the caret is directly in (not in a lambda or brackets inside it), read from at most 4,000 characters before the caret, skipping strings and comments: the first overload with a parameter for the arguments typed so far is active, and a `vararg` takes every argument from its own on. `KotlinLanguageService`, a public object, gains the two overrides in its ABI dump | |
| CSS and JS inside HTML | Through the scan's constructs, not a line state: XML's scanner is now an internal `MarkupTokenizer`, behind `XmlTokenizer` and `HtmlTokenizer` alike (both public objects keep their shape). In HTML, a `<style>` body is CSS and a `<script>` body JavaScript, or JSON for a JSON `type` (an import map's and `speculationrules` included), or plain text for any other type, such as a template's; a self-closed one has none. A body runs to `</style` or `</script` in any case, then whitespace, `/` or `>`, as in a browser, or to the end without one. The opening tag and the body are one construct, so a rescan never takes the body as in step on its own: an edit to the tag recolours it, and an edit in it rescans the whole body (only its changed lines is §8.4). The embedded scans are not kept in the CSS, TypeScript and JSON tokenizers' own caches of four (an internal `RegexTokenizer.tokenizeEmbedded`); a cooperative pass yields inside a body too. A script's `type` is read attribute by attribute, never from inside another attribute's value. SCSS and LESS colours skip `//` comments, which CSS does not have. XML has no embedded languages. HTML's service already read `<script>` and `<style>` as raw text; its tag folding still reads a `<` in them as markup | Following the constructs is how the scanner already rescans; a line state would have been a second mechanism |
| TypeScript regexp literals | An internal hook in `RegexTokenizer`, `contextual`, asked about each token the rules find when a tokenizer opts in, with the last token before it that is not a comment: it may take a longer token, or a shorter one, in its place. TypeScript takes a `/` as a regular expression literal (Monaco's `regexp`, coloured as a string) after an operator, an opening bracket, `,`, `;`, `:`, `}`, a keyword other than `this`, `super`, `true`, `false`, `null` and `undefined`, or nothing; as division after a name, a number, a string, `)`, `]`, `++` or `--`. A literal ends at its first `/` outside a class, on its line, with its flags. An operator run with a `/` in it (`=/re/`) is cut before the `/`, except `</`, and nothing after a lone `>` is a literal, so JSX tags read as before. A rescan gets back in step only on a token with the old one's type and text, so an edit before a `/` re-reads it. Measured on wasm in headless Chrome on 5,000 lines, three interleaved runs each way: a key's rescan p95 7.2 to 7.6 ms with it against 7.4 to 7.7 ms without, a full scan 461 ms against 451 ms (median), within the runs' noise | |
| Alt+character keys | Every key with Alt and a letter, a digit or punctuation, with or without Shift, read by `KeyboardEvent.code` and run by the host's actions, then the editor's bindings, where only Alt+] and Alt+[ were before. Not with Ctrl or Meta held, so AltGr types | Compose's web input types such a key and never hands it over |
| The wasm bundle (§8.4) | `tools/vite-smoke/bundle-size.mjs` measures what the npm package loads, raw, gzipped and with Brotli, and fails when `aardink-web.wasm` or `skiko.wasm` is more than 2% over the gzipped size in `bundle-size.json` (the `.mjs` files that load them are reported, not gated: each export grows them a little); in CI after the smoke test, and in pre-push. Recorded for 0.10: `aardink-web.wasm` 5,756,284 bytes, 1,769,514 gzipped, 1,292,372 Brotli; `skiko.wasm` 8,648,883, 3,358,368, 2,624,012; everything 15.0 MB, 5.2 MB, 4.0 MB. Brotli is 24% smaller than gzip, and `WEB_INTEGRATION.md` says to serve it. Skiko has no size options in CMP 1.12; `wasm-opt -Oz` over the prebuilt `skiko.wasm` saved 1.0% gzipped (35 KB) and was left out, and it has no debug sections to strip. The font: an editor in a registered font no longer asks for the bundled one. Unused resources: the package no longer ships `skikod8.mjs` (Skiko for the d8 shell, 502 KB) or `js-reexport-symbols.mjs` (the webpack bundle's, 119 KB), which nothing in it imports, nor the empty `composeResources` folders of the modules without resources | The 3 MB target was dropped for the ceiling (§16's choice) |
| A JVM gate beside the web one (§8.4) | `EditorPerfTest` in `:editor`'s `jvmTest`, tagged `perf`: `jvmTest` leaves it out and `./gradlew :editor:jvmPerfTest` runs it alone, in CI after the unit tests, writing `editor/build/perf-jvm.json`. On the web gate's 5,000-line reference document, in `runComposeUiTest` with a 1000 × 600 dp `CodeEditorLayout` and the built-in Kotlin language, after a warm-up mount and 20 keys: mount to idle (gate 400 ms), key to idle p50 and p95 for 30 keys in the middle of the text (gate 50 ms at p95), `replaceText` to idle, `FindEngine.findAll` (gate 50 ms) and a full tokenize (gate 300 ms), each with a target as `perf.mjs` has. On the dev machine (JDK 21): mount 71 ms, key p50 9.9 ms and p95 13.5 ms, set value 20 ms, find 2.4 ms, tokenize 65 ms. Not in pre-push, whose machine is busy with the rest | Fixed limits as on the web: the JVM's timings on a CI runner are steady enough, unlike an emulator's |
| Android: a baseline profile in `:sample`, startup measured, an emulator gate (§8.4, §16's choice) | A new `:sample-benchmark` module (`com.android.test`, androidx.benchmark 1.5.0 and its `androidx.baselineprofile` plugin, which takes AGP 9.5.1 as it is). Its journey starts the app, opens the Kotlin sample, taps into the editor, types three times through `input text` and scrolls down and back. `BaselineProfileGenerator` collects `:sample`'s profile and startup profile over it, committed in `sample/src/release/generated/baselineProfiles/` (23,872 rules, 3,757 of them Aardink's, from an API 35 emulator); `:sample` gets `profileinstaller` and the plugin, `:editor` neither. `SampleBenchmarks` measures a cold start (`StartupTimingMetric`, 10 runs) and the journey's frames (`FrameTimingMetric`, 5 runs; with no startup mode, as COLD kills the app between the setup and what is measured), compiled with the profile when there is one. CI's `android-perf` job, on pull requests only, checks out main beside the change and runs both on one API 34 emulator, main first (`tools/android-perf/run.sh`); `tools/android-perf/compare.mjs` fails when the change's median time to initial display is over main's by 15% plus 30 ms, or its p90 frame CPU time by 20% plus 2 ms, and only records while main has no `:sample-benchmark`. The job also generates the change's profile, uploaded beside the results. On the headless API 35 emulator here: cold start 2,168 ms, frame p90 86 ms, software rendering, comparable only with the same emulator. Not in pre-push | A baseline from the same runner, measured in the same job (owner, 2026-11-15) |
| A cheaper plain-text-with-find path above the `EditorLimits` size (§8.4) | Measured, and nothing built: above `plainTextFallbackChars` the editor already skips highlighting, folding and every language feature, and find already runs through `FindEngine.findAllCooperatively`, 200 ms after typing pauses, yielding every 64 K characters and stopping at `maxFindMatches`. On 100,000 lines (3.3 MB) in headless Chrome: key to idle p95 35 ms (34 ms on the 5,000-line document), mount 218 ms, set value 217 ms | The path was there already; the numbers show it costs what the reference document does |
| Parse a large LSP answer in slices (§8.4) | `LspClient` parses each message once, where it parsed every response twice (once for its id, once to decode it). On wasm, a message of 64 K characters or more goes through an internal `parseJsonInSlices`, which lets the page paint every 8 ms as the token decode already did. Its tree is the one `parseToJsonElement` gives (a test holds it over escapes, numbers, duplicate keys and nesting; deeper than 200 levels is left to `parseToJsonElement`). `perf.mjs --semantic` on the reference document: the first answer (27,848 tokens, 272 KB) now lands with no long task (117 ms before) and a longest frame of 18.5 ms (107 ms) | |
| `semanticTokens/delta` and `/range` | Delta only. `semanticTokens.requests.full.delta` is declared. For a server that declares or registers `full: { delta: true }`, every request after a whole answer with a `resultId` is `full/delta` from it. Its edits are applied in order of their starts; edits that do not fit, an error, or an answer with neither edits nor data ask for the whole answer again, and the last answer is forgotten at `didOpen`, `didClose` and a `semanticTokens/refresh`. The `perf.mjs` server answers deltas: 22 of the 23 requests on the reference document were deltas. Range is left to a 0.10 patch | A range request needs the lines on screen, which `LanguageService.semanticTokens(document)` is not given; that needs a new `:editor` symbol (owner, 2026-11-15, as the overrun order allows) |
| Keep a keystroke's code lens cost off the document's size (§8.4) | Profiled first, with a new `perf.mjs --profile` (a CPU profile of the keys, read from a development build for the names). At 60,000 lines with hints and lenses, the cost was highlighting, not lenses. `DeclarativeTokenizer`'s partial pass read the whole text twice more for its line starts. The editor gave up partial passes for the document's life after one pass over 50 ms, which the first passes after a mount always were while the browser compiled, so every key highlighted the whole document again. Now the line starts come from the old ones and the edit (internal `lineStartsAfter`), and the editor gives up only after three slow passes in a row. Busy time over 10 keys at 60,000 lines went from 6.6 s to 1.8 s, and hints at p95 on the reference document from 84 ms to 30 ms. At 60,000 lines key to idle stays near 400 ms: after the 300 ms pause, the answer for about 3,000 lenses is decoded within one frame of more than 34 ms, and the measure waits for the frames to settle. Moving lenses with an edit was under 1% of the profile and is unchanged | 0.9's note blamed lenses without a profile |
| `perf.mjs --hints` and `--semantic` under `--gate` | Both in CI with `--gate`. `--hints` is held to the plain run's limits. `--semantic` is held to its landing frame and longest task (gate 50 ms each) and to key to idle; its mount, which includes connecting to the server, is reported but not gated. On the dev machine: hints p95 35 ms; semantic p95 35 ms, landing frame 25 ms, no long task | |
| Token tests for TypeScript, JSON, CSS, Markdown and HTML; tests for `RenameDialog`, `GoToLineDialog`, `KeyboardToolbarRow`; Roborazzi scenes for the find panel, rename, go to line, signature help and the keyboard toolbar (carried in) | Token tests in `:languages` for each language's text and Monaco scope, in order: 23 tests over five files (`TypeScriptTokenizerTest` and the rest). UI tests on the desktop JVM: `ChromeDialogsUiTest` covers both dialogs. For rename, the current name in the field and the question, Rename offered only for a new name that is not blank, the name trimmed, and Cancel. For go to line, the lines there are, digits only and at most seven, a line outside the document refused, and Cancel. `KeyboardToolbarRowUiTest` covers each button, undo and redo following `canUndo` and `canRedo`, the host's items after the quick characters, and the row hidden with no keyboard. New scenes are `signature-help` (two overloads, the active parameter and its documentation) and `keyboard-toolbar` (`BottomFixed`). The find panel's new chips and its replace preview are in the existing `find-replace` scene, and rulers are in `guides` and `high-contrast`. Not as scenes: rename and go to line, which are `AlertDialog`s with a field whose caret keeps Compose from ever being idle under Robolectric, even with the clock stopped; and the inlay hint tooltip, whose resting mouse Robolectric does not deliver. The UI tests above, and `InlayHintsUiTest`'s tooltip test, cover them. Found while writing the token tests and left as they are: TypeScript's template literal is one string, `${}` and all, where Monaco colours what is inside; and in CSS, `url(x.png)` reads `.png` as a class | The dialogs' and tooltip's scenes cannot be taken in the sample's Robolectric tests |

## 17. API ledger for 0.12

Drafted on 2026-11-22 from §9.1, against `feat/0.12` after the spike (`docs/spikes/0.12-diff-rows.md`,
every step passed), and approved as a whole the same day. What is
built where it differs, and the symbols it does not name, will go in §17.1.

The spike's code is internal and stays so: the diff computer in `core/diff/`, rows with a
background and token spans on the inline layout, a per-line table of a diff's rows on the state, and
`DiffRows`, which builds them.

### Choices behind the ledger

| Choice | Proposed | Why |
| --- | --- | --- |
| How 0.12 lands | One `feat/0.12` branch and one PR, as 0.8 to 0.10 | |
| The diff | Myers's, in linear space, over interned lines, then over the characters of each change of at most 10,000 characters a side. A time limit (5 s, as Monaco's) ends the search with the rest as one change per region, and says so | Optimal and complete (the spike's property test). Monaco's newer algorithm also finds moved code; that is not in 0.12 |
| When it runs | On `computeDispatcher`, 300 ms after typing stops on either side, never while a key is handled. Until then an edit moves the rows with the lines | As the gutter's lane does today |
| Side by side | Filler rows keep the two sides aligned by rows, so soft wrap and a split of any width line up (D5). One scroll position serves both sides (D3) | Monaco aligns under wrap too; nothing maps positions across |
| Inline | The original's deleted lines are rows above the modified line, in the original's token colours, out of reach of the caret. At most 1,000 rows of a block show, then a row that shows the rest on a click | D6: a block of 10,000 lines costs 178 ms to lay out the first time on the JVM |
| Which view | Side by side, inline below `renderSideBySideInlineBreakpoint` (900 dp, Monaco's 900 px) or with `renderSideBySide = false` | So a phone gets the inline view |
| What can be edited | The modified side always (unless `EditorOptions.readOnly`). The original only with `originalEditable`, side by side | Monaco's defaults |
| Revert and accept | Revert puts a change's original lines back in the modified side; accept puts its modified lines into the original (only when it is editable). One undo step each, on the side it changes | |
| Unchanged regions | `hideUnchangedRegions` folds runs of unchanged lines longer than twice the context, on both sides at once, with a row to show them. Off by default, as Monaco | The fold machinery already hides lines and rows |
| The gutter's lane | `SimpleDiffProvider` uses the new diff: lines are marked after Myers's, not by position, and deletions get a marker | A line moved down by an insertion was marked modified before |
| New defaults | Nothing changes on screen for a `CodeEditorLayout` that does not use the new symbols, except the lane's marks, which are now right | |

### `:editor`, new

| Symbol | Item |
| --- | --- |
| `TextDiff.compute(original: CharSequence, modified: CharSequence, options: TextDiffOptions = TextDiffOptions()): TextDiffResult`; `TextDiffOptions(ignoreTrimWhitespace = true, maxComputationTimeMs = 5_000, computeCharChanges = true)`; `TextDiffResult(changes: List<LineChange>, identical: Boolean, hitTimeout: Boolean)`; `LineChange(originalLines: IntRange, modifiedLines: IntRange, charChanges: List<CharChange>?)` (line indices, `until` ranges, one side empty for an insertion or a deletion); `CharChange(original: IntRange, modified: IntRange)` (offsets) | §9.1 item 1 |
| `DiffEditorState(original: CodeEditorState, modified: CodeEditorState)` and `rememberDiffEditorState(original, modified)`: `changes: List<LineChange>` and `hitTimeout` (snapshot state), `changeAt(line, modifiedSide = true)`, `revert(change)`, `accept(change)`, `addDiffListener` and `removeDiffListener` | §9.1 items 3, 4 |
| `CodeDiffEditorLayout(state: DiffEditorState, modifier, options: DiffEditorOptions = DiffEditorOptions(), editorOptions: EditorOptions = EditorOptions(), languageService: LanguageService? = null, originalLanguageService: LanguageService? = languageService)` | §9.1 item 3 |
| `DiffEditorOptions(renderSideBySide = true, renderSideBySideInlineBreakpoint: Dp = 900.dp, ignoreTrimWhitespace = true, maxComputationTimeMs = 5_000, originalEditable = false, hideUnchangedRegions = false, unchangedContextLines = 3, renderIndicators = true, enableSplitViewResizing = true, splitRatio = 0.5f)` | §9.1 item 3 |
| `EditorCommand.NextChange`, `PreviousChange`, `RevertChange` (the change at the caret), bound to F7, Shift+F7 and nothing in `EditorKeyBindings.Default`; available only in a diff editor | §9.1 item 4 |
| `ChromeColors.diffInsertedLine`, `diffRemovedLine`, `diffInsertedText`, `diffRemovedText`, `diffFiller`, `gutterAdded`, `gutterModified`, `gutterDeleted`, read by the parser from Monaco's `diffEditor.insertedLineBackground`, `removedLineBackground`, `insertedTextBackground`, `removedTextBackground`, `diagonalFill` and `editorGutter.addedBackground`, `modifiedBackground`, `deletedBackground`; unspecified colours follow the theme | §9.1 items 2, 3 |
| `LineDiffKind.Deleted`; `CodeEditorLayout(diffProvider: DiffProvider = SimpleDiffProvider)` | §9.1 item 2 |
| `LanguageService.semanticTokens(document: CodeDocument, range: IntRange): List<Token>?` (suspend, default null: not supported, so the whole document is asked), with a `CompositeLanguageService` rule (the primary's when not null) | §9.1 item 7, carried in |

### `:languages-lsp`, new

| Symbol | Item |
| --- | --- |
| No new symbol: `LspLanguageService` overrides `semanticTokens(document, range)` with `textDocument/semanticTokens/range` for a server that declares or registers `range`, and the editor asks for the lines on screen while the whole answer is on its way | §9.1 item 7, carried in |

### `:languages`, new

| Symbol | Item |
| --- | --- |
| No new symbol: an edit in an HTML `<script>` or `<style>` body rescans only its changed lines | §9.1 item 7, carried in |

### `:editor-web` and the npm package, new

| Symbol | Item |
| --- | --- |
| `createDiffEditor(container, options): Promise<AardinkDiffEditor>`; `AardinkDiffEditor`: `getOriginalEditor()`, `getModifiedEditor()` (each an `AardinkEditor`), `setOriginalValue`, `setModifiedValue`, `getLineChanges()` in Monaco's `ILineChange` shape (1-based, with `charChanges`), `onDidUpdateDiff(listener)` returning a disposable, `goToDiff('next' \| 'previous')`, `revertChange(index)`, `updateOptions(options)`, `dispose()` | §9.1 item 5 |
| Diff options in Monaco's names: `renderSideBySide`, `renderSideBySideInlineBreakpoint`, `ignoreTrimWhitespace`, `maxComputationTime`, `originalEditable`, `hideUnchangedRegions: { enabled, contextLineCount }`, `renderIndicators`, `enableSplitViewResizing`, with the editor options (`language`, `theme` and the rest) for both sides | §9.1 item 5 |
| `defineTheme` reads the `diffEditor.*` and `editorGutter.*` keys above | §9.1 items 2, 3 |
| `AardinkWeb.mountDiff`, its handle, and template exports `aardinkCreateDiff`, `aardinkDiffSetValues`, `aardinkDiffLineChanges`, `aardinkDiffGoTo`, `aardinkDiffRevert`, `aardinkDiffUpdateOptions`, `aardinkDiffDispose`, `aardinkOnDidUpdateDiff` | §9.1 item 5 |

### Breaking

| Symbol | Change | Item |
| --- | --- | --- |
| `LineDiffKind` | Gains `Deleted` (an exhaustive `when` in a consumer breaks) | §9.1 item 2 |
| `SimpleDiffProvider` | Marks lines after Myers's diff, with deletions; the lines it marks change for the better. `MIGRATION_0.12.md` | §9.1 item 2 |
| `ChromeColors` | Gains fields (data class signature) | §9.1 items 2, 3 |
| `CodeEditorLayout` | Gains a defaulted parameter (recompile) | §9.1 item 2 |
| Template copies | Copy the new exports | §9.1 item 5 |

### Not in 0.12

- Moved code (Monaco's `experimental.showMoves`), three-way merge, and word-level diffs other than by
  characters.
- The accessible diff viewer: 0.14 (§9.3).
- Models: the diff editor takes two states, and the web's `setModel` comes with 0.13 (§9.2).

### If the wave overruns

In this order, each to the next minor: `hideUnchangedRegions`, the draggable split, accept into the
original, the inline view's cap row (a block then shows in full).

### 17.1 As built

Approved as a whole on 2026-11-22. The 0.12 work follows the ledger above, with these differences and
additions, each forced by the design or found while building it.

| Ledger | Built | Why |
| --- | --- | --- |
| `TextDiff.compute` | As listed. `maxComputationTimeMs` of 0 or less is no limit. With `ignoreTrimWhitespace`, texts that differ only in such whitespace have no changes and are not `identical`. `MinimalEdits`, behind formatting and `replaceValue`, runs on the same linear-space core in place of its O(D²) trace | One diff in the editor |
| `SimpleDiffProvider` marks lines after Myers's diff | As listed, with whitespace counting (the lane is about what saving changes). Of a change that replaces lines, as many lines as it replaced are `Modified` and the rest `Added`, as before; VS Code marks them all modified. A `Deleted` mark's `lineIndex` is the line below the deleted lines, or the line count for after the last line, where the lane draws a wedge on the bottom edge | Less change for a host reading the marks |
| Lane colours from the theme | An unset `gutterAdded`, `gutterModified` or `gutterDeleted` draws the lane's old green and blue, and red, so a theme without the keys looks as before | |
| `LanguageService.semanticTokens(document, range)` | As listed. The range is a line's start to the end of the last line, as `inlayHints` takes it, and an answer may reach past it. While the whole answer is on its way, the editor asks for the lines on screen with a screen's margin, split where folds hide long runs as the inlay hint window is, at each pause in typing; a range answer replaces those lines' tokens only, and the whole answer replaces everything when it lands. A scroll asks nothing. An empty list is an answer; null changes nothing | |
| LSP `semanticTokens/range` | As listed, for a server that declares or registers `range` (`true` or an object) with a legend. Its numbers are relative to the document's start, as the specification has them. It leaves the last whole answer's `resultId` alone, so the next request is still `full/delta`. `semanticTokens.requests.range` is declared. The legend of a range-only server is used for range requests; its whole requests are still not sent | |
| An edit in an HTML body rescans only its changed lines | Each `<script>` and `<style>` body keeps its own scan. An edit inside a body rescans from a little before the edit until the body's tokenizer is back in step, and the tokens after the body are moved by the edit, not scanned again: a one-character edit in the middle of a 2,000-line body scans 270 characters where it scanned 112,001. An edit to the tag, to the closing tag, or one that makes an earlier closing tag falls back to the whole body. An edit after a body's closing tag no longer rescans the body. The bodies now share the top-level tokenizers' one limit: a string or comment opener that matched nothing can become a token's start more than 256 characters before an edit that closes it, and a partial pass misses that, as it already does in a JSON, TypeScript or CSS document (§9.6) | |
| `DiffEditorState(original, modified)` | As listed, with `original` and `modified` as public properties, which its constructor makes them. The layout drives the diff: the first at once, then 300 ms after typing stops on either side, on the modified state's compute dispatcher, and an answer for text edited since is dropped. A state shown by no layout works nothing out, and its `changes` stay empty. `revert` and `accept` do nothing when the text has changed since the last diff, or when the side they would change is read-only, so `accept` needs `originalEditable`. `changeAt` finds a deletion at the line after it, or at the last line for one at the end | A diff is worth working out only while it is shown |
| `CodeDiffEditorLayout` | As listed. Both sides show their overview ruler, which the change marks need. The context menu has Revert change (Accept change on an editable original), Next change and Previous change, and the lane has an arrow on each change's first line that reverts it. In the inline view the original is not shown, so `originalEditable` does nothing there. A change found after the time limit shows as any other | |
| Filler rows and one scroll position | Each unit (a block, or an unchanged line and its other side's) gives its shorter side the rows it lacks, after its last line. Without soft wrap that is one pass over the blocks per diff. Under soft wrap every unit is worked out once per diff and when a pane keeps a new width for 100 ms; after that each frame works out only the units of the lines on screen, a search each, and moves only the lines whose filler changed, so a scroll costs one more layout pass at most. Lines off screen are aligned by the row estimate, so a long jump can show a small shift until the lines on screen settle. The side that scrolled sets the other's position, on both axes | The rendering rule: never a pass over the whole document per frame |
| `hideUnchangedRegions` | A hidden run is a fold on each side, its first line the last line of context, with "N unchanged lines" after it. Opening one opens the other side's. A region opened stays open when the diff is worked out again; new ones start folded. `unchangedContextLines` is at least 1 | The fold machinery hides lines and rows already |
| The inline view's cap | 1,000 rows of a block, then a row with the number of lines left, which shows them all when clicked. The deleted lines take the original's token colours, and follow them as the original is highlighted | §17's choice |
| — | `EditorView.attach` shows rows published before the view was attached, which it missed before | Found by the layout's first UI test |
| — | The inline view's deleted rows mark the characters a change removed, as the original side does | Found looking at the `diff-inline` scene |
| `createDiffEditor` and `AardinkDiffEditor` | As listed. The options take `original` and `modified`, the two texts, until 0.13's models; `hideUnchangedRegions` is `true` or `{ enabled, contextLineCount }`, and Monaco's `minimumLineCount` and `revealLineCount` are taken and ignored. `getLineChanges()` is Monaco's legacy `ILineChange`, 1-based and inclusive, with an end line of 0 and the line before the change as the start on the side of an insertion or a deletion, and `charChanges` left out where the editor has none; it is `[]` before the first diff. Both sides share one set of editor options, as `CodeDiffEditorLayout` takes one; the original's own options choose only its language. A side's host diagnostics, markers, baseline, find state, `onOpenLink` and `onSearchWorkspace` are not shown, as the layout takes none per side, and disposing a side does nothing. `npm` also exports the types `AardinkLineChange` and `AardinkCharChange` | The layout's one `EditorOptions` |
| `trigger` ids | `editor.action.accessibleDiffViewer.next` and `.prev`, `editor.action.diffReview.next` and `.prev`, and `workbench.action.compareEditor.nextChange` and `.previousChange` run `NextChange` and `PreviousChange`, only on a side a diff layout shows | Monaco's current and older names |
| `AardinkWeb.mountDiff`, its handle | `mountDiff(containerId, original, modified, optionsJson, …)` takes the options as JSON, as the template passes them, and returns `AardinkDiffHandle` with `original` and `modified`, each an `AardinkEditorHandle`, so every existing per-editor export works on either side. Also public, as the Kotlin side of the approved npm lines: `diffSetValues`, `diffLineChangesJson`, `diffGoTo`, `diffRevert`, `diffUpdateOptions`, `diffDispose` and `onDidUpdateDiff` on `AardinkWeb` | The exports in `:sample-web` and in the template are in other modules |
| `defineTheme` reads the diff keys | The Kotlin parser read them already; the npm path dropped them, as a registered theme's `ChromeColors` copied only the older fields. It copies them all now | Found by the smoke test's pixels |
| — | A read-only original refuses `executeEdits` from the web unless `originalEditable` | The state's read-only flag stops typing, not edits through the API |
| `perf.mjs --diff` | The 5,000-line reference document as the modified side, a change about every 20 lines, side by side; in CI with `--gate`. Key to change is held to the plain run's limits. Key to idle is reported, not gated: the diff runs 300 ms after typing stops, inside the window that ends a key's time, so a key's time takes it in. On the dev machine: about 250 changes found 370 ms after mount, key to change p95 17 to 19 ms. A new original starts with one task of 65 to 96 ms, gated at 100 ms: a profile (`--diff --profile`) shows it is the first slices of the original's full highlighting pass, not the diff, which is one task of 13 to 14 ms, with 20 ms to publish | The highlighting pass is §9.6's, and plain `setValue` has the same task |
| — | The wasm bundle grows 2.5 % gzipped with the diff editor: `aardink-web.wasm` 1,813,565 bytes against 0.10's 1,769,514. Recorded anew in `bundle-size.json`, as a change meant to grow the bundle is | Over the 2 % ceiling |

## 18. API ledger for 0.13

Drafted on 2026-12-13 from §9.2, against `main` at `v0.12.1`, and approved as a whole the same day. What
is built where it differs, and the symbols it does not name, will go in §18.1.

### What §9.2 found in the code

| §9.2 item | As of `v0.12.1` |
| --- | --- |
| `saveViewState` / `restoreViewState` | Selections are on `CodeEditorState`; the scroll is in the layout's `EditorView`, which a new state throws away; folds are in the host's `FoldState`, one per layout |
| Several documents behind one layout | `CodeEditorLayout` takes any state and rebuilds its view for a new one, but its popups (completion, hover, references, rename, code actions) are remembered without the state and carry over, and the host's `FoldState` keeps the old document's folds. `CodeDiffEditorLayout` keys on its `DiffEditorState` already. No document has a URI |
| Web models | One `CodeEditorState` per editor for its life, made with the editor's scope. Markers, the language's diagnostics, the baseline and the servers' documents hang on the editor |
| A location in another file | Kotlin: definition and references already go to `onNavigateToLocation`, and an LSP rename or code action reaching other files already goes to `LspClientHost.applyWorkspaceEdit`. A `Location` is "this document" only by having a range, so one in this document by URI and line alone (a JS provider's) is treated as another file. Web: nothing opens another file; a JS provider's or a server's edit to another file leaves the rename undone and the action out (§16.1) |
| `registerLanguage` `filenames` | Not read; no lookup by path on the web |
| LSP over several documents | Kotlin: one `LspClient` already serves one `LspLanguageService` per document, each its own `didOpen` and `didClose`. Web: one connection follows every editor of its language, one document each, named `file:///aardink/editor-N.ext`; it has no `LspClientHost`, so a server's edit to another file is refused |

### Choices behind the ledger

| Choice | Proposed | Why |
| --- | --- | --- |
| How 0.13 lands | One `feat/0.13` branch, one PR, as 0.8 to 0.12 | |
| The model in Kotlin | `CodeEditorState` is the model; a layout shows another document when it is given another state. No `setModel` | Compose's own idiom; the web needs the name, Kotlin does not |
| A layout given a new state | Starts afresh for it: popups closed, the host's `FoldState` unfolded (then the new state's restored view state, if one is waiting), focus kept if it had it | As Monaco's `setModel` |
| What a view state holds | Selections, the first visible line and how far into it the view is scrolled, the horizontal scroll, and the folded ranges' first lines. Not find, not undo (the model keeps that) | Monaco's `ICodeEditorViewState`: cursor, view, folding contribution. The first line rather than a pixel offset survives a new width or font size |
| When a restore applies | At once on a state that a layout shows; otherwise kept on the state until a layout shows it, so a host restores before or after switching. Folds whose ranges are not known yet are folded when they arrive | `setModel` then `restoreViewState` is Monaco's order, and the layout's first frame comes after it |
| A URI | `CodeEditorState(uri)`, fixed for its life, null by default. A `Location` with the state's URI is in this document, read by line and column when it has no range | Monaco's `model.uri` is fixed |
| Web models | `createModel(value, language?, uri?)` makes a model that outlives editors, with its own scope; an editor made with `value` and `language` makes one of its own, disposed with it, as Monaco's. Text, language, markers, decorations, undo and the language's diagnostics belong to the model; options, find, the baseline and listeners to the editor | Monaco's split |
| A model in two editors at once | Refused: `setModel` and `create({ model })` throw while another live editor shows it | The state has one viewport, one focus flag and one pending navigation; Monaco allows it, so it is in "Not in 0.13" |
| `setModel(null)` | An empty read-only editor; `getModel()` is `null` | Monaco's |
| A URI with no language | `createModel(value, undefined, uri)` takes the language from the URI's file name, then its extension (`byFileName`), else plain text | Monaco's |
| A model without a URI | `inmemory://model/N`, as Monaco names it; a server sees `file:///aardink/model-N.ext` for it, as today | gopls takes no other scheme |
| Following another file on the web | `registerEditorOpener({ openCodeEditor(source, resource, selectionOrPosition) })`, as Monaco's: a definition, a reference row or a link to another URI goes to the openers in turn until one returns `true` (or a promise of it). With none, nothing happens, as in Monaco | Monaco's hook; the page decides which editor shows what |
| Edits to other files on the web | A rename or a code action whose edits reach other URIs is applied when every URI is a live model, each model one undo step, and is still left undone otherwise. The same rule answers a server's `workspace/applyEdit` and the edits of its rename. File operations (create, rename, delete) are refused | 0.9's rule: a workspace edit is never half applied |
| Which models a server opens | Every live model of its language, whether an editor shows it or not, as `monaco-languageclient` does; `didClose` when the model is disposed or changes language | A server answering about another file needs it open |

### `:editor`, new

| Symbol | Item |
| --- | --- |
| `EditorViewState(selections: List<TextRange>, firstVisibleLine: Int, firstLineOffset: Float, scrollLeft: Float, foldedLines: List<Int>)` | §9.2 view state |
| `CodeEditorState.saveViewState(): EditorViewState` and `restoreViewState(viewState: EditorViewState)` | §9.2 view state |
| `CodeEditorState(uri: String? = null)` (last constructor parameter) and `val uri: String?` | §9.2 URIs |

### `:languages`, new

| Symbol | Item |
| --- | --- |
| No new symbol: `LanguageRegistry.byFileName` already takes a path, which a URI's path is | §9.2 `filenames` |

### `:languages-lsp`, new

| Symbol | Item |
| --- | --- |
| No new symbol: a test that one client follows several documents, each with its own `didOpen`, changes, diagnostics and `didClose` | §9.2 LSP |

### `:editor-web` and the npm package, new

| Symbol | Item |
| --- | --- |
| `createModel(value, language?, uri?): AardinkModel`, `getModel(uri)`, `getModels()`, `setModelLanguage(model, languageId)`, `setModelMarkers(model, owner, markers)`, `onDidCreateModel(listener)` | §9.2 web models |
| `AardinkModel`: `id`, `uri`, `getValue()`, `setValue(text)`, `getLanguageId()`, `getLineCount()`, `getLineContent(line)`, `getVersionId()`, `getAlternativeVersionId()`, `onDidChangeContent(listener)`, `onWillDispose(listener)`, `isDisposed()`, `dispose()` | §9.2 web models |
| `create(container, { model })`; `AardinkEditor.getModel()`, `setModel(model \| null)`, `onDidChangeModel(listener)` (`{ oldModelUrl, newModelUrl }`), `saveViewState()`, `restoreViewState(state)` | §9.2 view state, web models |
| `AardinkDiffEditor.setModel({ original, modified })` and `getModel()`; `createDiffEditor` still takes `original` and `modified` as texts | §9.2 diff `setModel` |
| `registerEditorOpener(opener)` returning a disposable | §9.2 another file |
| `registerLanguage({ filenames })` | §9.2 `filenames` |
| `AardinkModelHandle` and on `AardinkWeb`: `createModel`, `modelByUri`, `models`, `disposeModel`, `getModelValue`, `setModelValue`, `setModelLanguage`, `setModelMarkersJson`, `onDidChangeModelContent`, `onWillDisposeModel`, `onDidCreateModel`, `mount(containerId, model, options)`, `editorModel`, `setEditorModel`, `onDidChangeModel`, `saveViewStateJson`, `restoreViewStateJson`, `diffSetModels`, `onOpenEditor`; template exports `aardinkCreateModel`, `aardinkModelDispose`, `aardinkModelGetValue`, `aardinkModelSetValue`, `aardinkModelInfo`, `aardinkModelSetLanguage`, `aardinkModelSetMarkers`, `aardinkOnDidChangeModelContent`, `aardinkOnWillDisposeModel`, `aardinkOnDidCreateModel`, `aardinkCreateWithModel`, `aardinkGetModel`, `aardinkSetModel`, `aardinkOnDidChangeModel`, `aardinkSaveViewState`, `aardinkRestoreViewState`, `aardinkDiffSetModel`, `aardinkOnOpenEditor` | §9.2 web |

### Breaking

| Symbol | Change | Item |
| --- | --- | --- |
| `CodeEditorState` | Gains a constructor parameter (recompile) | §9.2 URIs |
| `CodeEditorLayout` | A new state closes the popups and unfolds the host's `FoldState`, where both carried over | §9.2 several documents |
| `connectLanguageServer` | Opens every model of its language, not only those an editor shows; a model's document is named by its URI | §9.2 LSP |
| Web markers, decorations, language | Belong to the model: an editor's `setModel` shows the new model's | §9.2 web models |
| Template copies | Copy the new exports | §9.2 web |

### Not in 0.13

- One model in two editors at once (split views over one document).
- `filenamePatterns`, `firstLine` and `mimetypes` in `registerLanguage`.
- A model's own `applyEdits` and `pushEditOperations`; the editor's `executeEdits` stays.
- `monaco.Uri` objects: URIs are strings, and an object is taken by its `toString()`.
- A Kotlin helper that routes a workspace edit to open states by URI: `LspClientHost` is the host's.

### If the wave overruns

In this order, each to the next minor: `onDidCreateModel`, the diff editor's `setModel`, servers opening
models no editor shows (they would open the shown ones, as today).

### 18.1 As built

Approved as a whole on 2026-12-13. The wave did not overrun: everything in the ledger is built. The 0.13
work follows the ledger above, with these differences and additions, each forced by the design or found
while building it.

| Ledger | Built | Why |
| --- | --- | --- |
| `EditorViewState` | As listed, with defaults for all but `selections`; lines are 0-based. The state asks the layout showing it for the scroll and folds through an internal host, and keeps them when the layout lets it go, so `saveViewState()` on a state no layout shows gives where it was last seen | One answer whether shown or not |
| A restore while shown | Sets the selections, then the first line and its offset and the horizontal scroll, without a reveal, and folds the lines given; folds whose ranges are not known yet are folded when the folding provider's answer arrives, and are dropped with the next new state | The folding answer comes after the first frame |
| A layout given a new state | As listed. The layout keys its content on the state, so everything remembered under it (popups, the view, the inlay and lens caches) starts afresh; focus is handed to the new content after one frame if the old had it | Compose's `key` is the reset |
| A `Location` with the state's URI | As listed. One with an empty range and a line is read at that line and column, and gets the range of the word there (one character where there is none) | A JS provider's or a server's location carries a line, not offsets |
| `registerLanguage({ filenames })` | Read into `LanguageDefinition.fileNames`, which 0.12 had added for Kotlin | |
| `createModel` | The language is the one given, else `byFileName` on the URI with its query and fragment dropped, else plain text. A URI a live model has is refused; it is free again once that model is disposed | |
| A model without a URI | `inmemory://model/N`, and `id` is `$modelN`, as Monaco's | |
| `AardinkModel` | As listed. `setValue` clears the model's undo history, as the editor's and Monaco's do. One object per model: `getModel`, `getModels`, `editor.getModel()` and a provider's argument give the same one | So a host can compare models with `===` |
| An editor with no model | Read-only and empty. `setValue`, `replaceValue` and `executeEdits` do nothing; `saveViewState()` is `null` | Monaco's |
| `createEditor(container, onChange, { model })` | As listed; `model: null` makes an editor with no model. Without `model` the editor makes its own from `value` and `language`, disposed with it or when `setModel` replaces it | |
| `saveViewState()` on the web | `{ cursorState, viewState: { firstLine, firstLineOffset, scrollLeft }, folded }`: the selections as `getSelections` gives them, the first line and folded lines 1-based. Monaco's own shape is not copied, as its view state is opaque too; a host stores it and gives it back | |
| `registerEditorOpener` | As listed. The opener gets the editor the place came from (or `null` for one the page cannot name), the URI, and a position for a point or a range otherwise. A server's name for a model (`file:///aardink/model-N.ext`) is turned back into the model's URI first | The page knows models by their URIs |
| Providers and their model | Each provider of `registerLanguage` gets the `AardinkModel` asked about as its last argument, as Monaco's providers get `model` first. On the Kotlin side `dispatchedProviders` adds `{ "aardinkModel": uri }` after the arguments, and each model's service asks through its own copy of the providers | A provider that answers across files needs the URI |
| Edits to other files on the web | As listed. A `resource` may be a model, its URI or an object whose `toString()` is one. A rename applies other models' edits first, all or none, and then its own; a code action reaching other models is offered and applies them when chosen | 0.9's rule |
| Which models a server opens | As listed. A model is opened under its own URI, unless that is `inmemory:`, which a server gets as `file:///aardink/model-N.ext`, skipping a name another document or a live model has. A model created later under a name already given takes it: the other is closed and opened again under a new one | gopls takes no other scheme |
| A server's edits to other files | All or none, as listed; a `TextDocumentEdit` that names a version applies only if the server has that version of the model's text now, and refuses the whole edit otherwise | An edit worked out for older text would land in the wrong place |
| A model's language service | Each model wraps its language's service in one of its own (with the model's URI), so `handle.languageService` is not the language's object; a server ending gives the model its own back | The URI rides with the service |
| — | `LspLanguageService.syncedVersion()`, which the version check above reads. `AardinkModelHandle.id` and `uri`; on `AardinkWeb`: `isModelDisposed`, `getModelLineContent`, `modelInfoJson` and `diffModels`. Template exports `aardinkModels` and `aardinkModelGetLineContent`. npm exports the type `AardinkViewState` | The npm lines need them |

## 19. API ledger for 0.14

Drafted on 2026-12-13 from §9.3, against `main` at `v0.13.0`. **Approved as a whole on 2026-12-13**, after the build, with the
differences in §19.1. The spike below was to answer first, as 0.9's and 0.12's did; what a headless
browser could show answered question 1, and questions 2, 3 and 5 wait for the checks by hand.

### What §9.3 found in the code

| §9.3 item | As of `v0.13.0` |
| --- | --- |
| Strings | Literals in thirteen UI files and two more the first attempt missed: "Code editor" and "Line N of M", which a screen reader says (`ui/view/EditorInputNode.kt`), and "N more deleted lines" (`ui/view/DiffRows.kt`). Two are British where the rest are not: "Colour" (`ui/view/EditorSelectionUi.kt`) and "Pick colour…" (`ui/EditorHoverCard.kt`). No table, no CompositionLocal |
| A screen-reader mode | One semantics node for the text (`EditorInputNode`): the 50 lines each side of the caret as one editable text with the selection in it, built again at every change of the text or the selection. Its `setText` replaces only that window (0.6.3). No option, and nothing asks the platform whether a reader is running |
| Tab | Indents, steps through a snippet's stops or accepts ghost text. Nothing moves focus out of the editor by the keyboard |
| Popups, gutter, diagnostics, folds | Semantics of their own only in `FindReplacePanel`, `KeyboardToolbarRow` and `AnnotationTooltip`. The completion list, hover, signature help, code actions, the references peek, the symbol picker, rename and go to line have what Material's components give and no more: no role, no selected row. The gutter, the fold lane, squiggles and the overview ruler are drawn, with no node at all |
| Announcements | No live region anywhere |
| Accessible diff viewer | Monaco's `editor.action.accessibleDiffViewer.next` and `.prev` run `NextChange` and `PreviousChange` on the web (§17.1). No viewer |
| High-contrast outlines | `EditorThemes.HighContrastDark` and `HighContrastLight` (0.10) fill the current line, the selection and find matches as the other themes do. `DecorationStyle.border` draws a box; the theme has no border keys for the three |
| Web | A canvas in a `ComposeViewport`. No accessibility in `:editor-web`, `index.d.ts`, `smoke.mjs` or `checklist.mjs` |
| Checks | Compose UI tests read the text node's semantics. TalkBack and NVDA were never run: open since 0.6 |

### The spike (`docs/spikes/0.14-web-accessibility.md`)

Before approval, on the web sample with NVDA and Chrome on Windows and VoiceOver and Safari on macOS:

1. Does Compose 1.13 put the semantics tree in the DOM for a `ComposeViewport`, and must it be switched on?
2. Does a reader find the editor as an editable text, read the line at the caret, and follow the caret
   with the arrow keys, by character, word and line?
3. Is a live region's text spoken, once?
4. What does the tree cost at each key on the 5,000-line reference document (`perf.mjs`)?
5. Does the browser's own caret in Compose 1.13's `contenteditable` input (§1.3) get in the reader's way?

If 1 to 3 hold, the web takes the same semantics as Android and the desktop and the ledger stands. If
not, the web's mode is a DOM mirror in `:editor-web` (a hidden text area with the lines around the caret
and an `aria-live` element), which is a ledger line of its own, or moves to the next minor (see "If the
wave overruns").

### Choices behind the ledger

| Choice | Proposed | Why |
| --- | --- | --- |
| How 0.14 lands | One `feat/0.14` branch, one PR, as 0.8 to 0.13. The string table is its first unit of work | Every later unit adds strings |
| The table's shape | `EditorStrings` is an open class with US English in it: a property for each fixed string, a function for each with a number or a name in it (`lineOfLines(line, count)`), so a language written in Kotlin can follow any grammar. A language is a subclass that overrides what it translates and is English for the rest | A new string in a later version breaks no host and no language (#57's review, point 1) |
| The default | `LocalEditorStrings` is never null and gives US English, as `LocalEditorTheme` gives a theme. The editor does not read the system's locale | An app only in English must not show another language after an update (point 3) |
| The base language | US English: "Color". The two British literals become American | Decided 2026-12-13 |
| Other languages | None in 0.14, British English and Portuguese included: the release prepares the strings and ships the default only. A host that wants another wording subclasses `EditorStrings` and provides it through `LocalEditorStrings`. Languages, `forLanguageTag` and the web's `locale` are 0.15's (§9.4) | Decided 2026-12-13. Translations before the layouts are checked with longer text would ship clipped rows |
| No `EditorOptions.languageTag` | The CompositionLocal is the one way in Kotlin | Two ways, of which one silently wins (point 3) |
| Web | No `locale` option and no strings from JavaScript: the web is in US English until 0.15. `ariaLabel` alone names the editor | 0.15 brings both with the languages |
| Key names | Named for what the string is for, not its English text: one name for a string used in two places with different capitals, the emoji of a chip outside the translation | #57's review, "Smaller" |
| `accessibilitySupport` | `Auto`, `On`, `Off`, as Monaco's; `Auto` is the default and asks the platform (an `expect` under `platform/`): Android's touch exploration, the desktop's and the web's as the spike finds. Where the platform cannot say, `Auto` is `Off` | Monaco's option |
| What the mode changes | The text node reads the line at the caret first and announces moves; positions, problems and the selected completion are announced; soft wrap and folding stay as the host set them. With the mode off, the semantics are as today, so UI tests and Android's accessibility services lose nothing | Spike. Monaco turns wrapping off in the mode; the editor's rows are not the reader's lines, so it need not |
| The size of the text window | Stays 50 lines each side. No `accessibilityPageSize` | Not asked for; in "Not in 0.14" |
| Tab | `EditorOptions.tabFocusMode`, and `EditorCommand.ToggleTabFocusMode` on Ctrl+M (Ctrl+Shift+M on macOS), as VS Code's. While on, Tab and Shift+Tab move focus and the change is announced. Escape then Tab does not leave the editor: Escape has too many meanings here already | WCAG 2.1.2 |
| Popups | Each list is a list with a selected row and a count; each popup has a name from the table and is a dialog or a tooltip by role. Focus stays in the text, as now, and the selected row is announced | A reader follows announcements, not a focus that never moves |
| Gutter, folds, problems | Not a node for each line. The line at the caret says what its gutter shows ("folded, 12 lines", "error: …") as part of its state, and `EditorCommand.AnnounceLineStatus` says it again on demand | The rendering rule: work for the lines on screen at most, and a node for each line is a tree the size of the view at every scroll |
| The accessible diff viewer | A panel over `CodeDiffEditorLayout` that lists one change at a time as text lines, each named "added", "removed" or "unchanged" with its line numbers, moved through with the arrow keys and closed with Escape, as Monaco's. `EditorCommand.ShowAccessibleDiffViewer`, bound to nothing by default: F7 stays `NextChange` | Monaco binds F7 to its viewer; 0.12 gave F7 to the next change and hosts have it |
| Monaco's `accessibleDiffViewer.next` and `.prev` on the web | Open the viewer at the next or previous change when the mode is on; run `NextChange` and `PreviousChange` as in 0.12 when it is off | The ids mean the viewer in Monaco |
| Outlines | `ChromeColors` gains `lineHighlightBorder`, `selectionBorder`, `findMatchBorder` and `findMatchHighlightBorder`, unset by default, read from VS Code's `editor.lineHighlightBorder`, `editor.selectionHighlightBorder`, `editor.findMatchBorder` and `editor.findMatchHighlightBorder`. The two high-contrast themes set them and drop the fills | §16.1 |
| The checks by hand | A list in `docs/ACCESSIBILITY.md`, run and dated for each platform before the release: TalkBack on Android, NVDA on the Windows desktop and in Chrome, VoiceOver on the macOS desktop and in Safari. A platform not run is named as not run in the changelog | Open since 0.6 |

### Pull request #57

[#57](https://github.com/aardarch/aardink/pull/57) (naitangs, 2026-11-23) proposed an i18n system with a
Brazilian Portuguese translation. Its review asked for another shape of API (the points cited above),
and it has not changed since. 0.14 does not wait for it and does not build on its branch.

- What 0.14 takes from it carries the credit: the literals replaced across the thirteen UI files, and
  key names kept as they are. Each such commit has a `Co-authored-by:` trailer for its author, and
  the changelog entry for the table names them and the pull request.
- Its Portuguese text is not taken in 0.14. In 0.15 it becomes a set of overrides over the base, with
  the same credit, and the strings 0.14 added are translated or left in English.
- #57 stays open through 0.14. If its author reworks it onto 0.14's table, it is merged in 0.15 in
  place of the line above. Otherwise it is closed when Portuguese is in `main`, with a note that
  says where its work went.

### `:editor`, new

| Symbol | Item |
| --- | --- |
| `open class EditorStrings` with a member for each string, in US English; `EditorStrings.Default`, the instance `LocalEditorStrings` gives | §9.3 strings |
| `LocalEditorStrings: ProvidableCompositionLocal<EditorStrings>` | §9.3 strings |
| `enum class AccessibilitySupport { Auto, On, Off }` and `EditorOptions.accessibilitySupport` (default `Auto`) | §9.3 screen-reader mode |
| `EditorOptions.tabFocusMode: Boolean = false`; `EditorCommand.ToggleTabFocusMode` | §9.3 Tab |
| `EditorCommand.AnnounceLineStatus`, `EditorCommand.ShowAccessibleDiffViewer` | §9.3 gutter, diff viewer |
| `ChromeColors.lineHighlightBorder`, `selectionBorder`, `findMatchBorder`, `findMatchHighlightBorder` | §9.3 outlines |

### `:languages` and `:languages-lsp`, new

| Symbol | Item |
| --- | --- |
| No new symbol. A language's own names and a server's messages are not the editor's strings and stay as they come | §9.3 strings |

### `:editor-web` and the npm package, new

| Symbol | Item |
| --- | --- |
| Options `accessibilitySupport` (`'auto' \| 'on' \| 'off'`), `tabFocusMode` and `ariaLabel` (what the editor is called, in place of the table's "Code editor") | §9.3 web |
| `trigger` ids `editor.action.toggleTabFocusMode`, `editor.action.accessibleDiffViewer.next` and `.prev` (the viewer, with the mode on), `editor.action.showAccessibilityHelp` taken and ignored | §9.3 web |
| Theme data: the four border keys in `defineTheme`'s `colors` | §9.3 outlines |
| A DOM mirror, if the spike calls for one | Spike |

### Breaking

| Symbol | Change | Item |
| --- | --- | --- |
| `EditorOptions` | Gains two constructor parameters (recompile) | §9.3 |
| `ChromeColors` | Gains four constructor parameters (recompile) | §9.3 outlines |
| `EditorCommand` | Three new commands: an exhaustive `when` over it in a host no longer compiles | §9.3 |
| The two high-contrast themes | Outlines where they filled | §9.3 outlines |
| "Colour" and "Pick colour…" | "Color" and "Pick color…". A host that wants the old spelling overrides the two strings | §9.3 strings |
| Ctrl+M | Bound, where a host's own binding or the browser had it | §9.3 Tab |
| `accessibleDiffViewer.next` and `.prev` on the web | Open the viewer when the mode is on | §9.3 diff viewer |
| The text node's semantics with the mode on | What it reads first, and its announcements; a UI test that reads the node with `accessibilitySupport = On` sees the new form | §9.3 screen-reader mode |

### Not in 0.14

- Strings as JSON, plural categories as data, strings registered from JavaScript, right-to-left chrome
  and the layouts with longer text: 0.15 (§9.4).
- Any language but US English: British English, Brazilian Portuguese, `forLanguageTag` and the web's
  `locale` are 0.15's (§9.4). Following the system's locale without the host asking is in no version.
- `accessibilityPageSize`, Monaco's accessibility help dialog, and audio cues.
- A semantics node for each line, each gutter mark or each fold.
- Voice access and switch access beyond what the semantics above give them.

### If the wave overruns

In this order, each to the next minor: the accessible diff viewer, the outlines, the web's
screen-reader mode if the spike asks for a DOM mirror. The string table,
`tabFocusMode` and the mode on Android and the desktop are the release.

### Notes for the build

- The table lands first and alone, with no change a user sees but the two American spellings: Roborazzi
  must pass with no new baseline but the scenes that show "Colour".
- A test fails when a member of `EditorStrings` is blank, and another reads the UI
  sources for a quoted literal handed to `Text(` or `contentDescription`, so a new literal cannot come
  back.
- Tests over the semantics tree for each popup, the announcements and `tabFocusMode`, on the JVM and, as
  the spike allows, in the browser.
- `perf.mjs --a11y --gate` in CI, at the plain run's limits, and the mode on in `:editor:jvmPerfTest`.
- The bundle: see below.

### The bundle before 0.14

Recorded on 2026-12-13 from `v0.13.0` (`tools/vite-smoke/bundle-size.json`), which neither 0.12.1 nor
0.13 had done. Against the record before it, 0.12.0's:

| File | Gzipped, 0.12.0 | Gzipped, 0.13.0 | Change | Gated |
| --- | --- | --- | --- | --- |
| `aardink-web.wasm` | 1,813,565 | 1,845,991 | +1.79 % | Yes; new ceiling 1,882,910 |
| `skiko.wasm` | 3,358,368 | 3,063,455 | −8.78 % | Yes; new ceiling 3,124,724 |
| `skiko.mjs` | 61,293 | 82,030 | +33.8 % | No |
| `aardink-web.import-object.mjs` | 8,183 | 10,890 | +33.1 % | No |
| `js-skiko-reexport-symbols.mjs` | not shipped | 9,248 | new | No |
| `aardink-web.mjs` | 1,627 | 1,435 | −11.8 % | No |
| `aardink-web.js-builtins.mjs` | 607 | 607 | | No |
| All | 5,243,643 | 5,013,656 | −4.4 % | |

- `aardink-web.wasm` grew 1.79 % with models and view states, inside the allowance, but against the old
  record 0.14 would have had 0.21 % left: its first unit of work would have failed the gate for what
  0.13 added.
- Skiko's files are Compose 1.13's doing (0.12.1), not the editor's: 295 KB less in `skiko.wasm`, and
  about 32 KB more in the loaders beside it, of which one is new. The package is smaller as a whole.
- The loaders are measured and not gated, so the 34 % passed without a word. Left so: they are 2 % of
  the package, and they move with Compose, not with the editor (§9.6).
- `create-release.ps1` now builds the package again once the version is set, records its sizes and
  commits them with the release. The version is compiled into the wasm, so the package its gate built
  as `-SNAPSHOT` is not quite the one that ships.

### 19.1 As built

Built on 2026-12-13, on `feat/0.14`, before the ledger was approved (as a whole, the same day, with
the differences below) and before the spike's readers were run: the units the ledger names as the release whatever the spike finds came first, and everything else
in it was built too. The wave did not overrun. What differs from the ledger, and what it did not name:

| Ledger | Built | Why |
| --- | --- | --- |
| The table | As listed: `open class EditorStrings`, `EditorStrings.Default`, `LocalEditorStrings` a `staticCompositionLocalOf`. #57's key names where the purpose is the same (`selectAll`, `quickFix`, `quickFixMenu`, `color`, `pickColor`, ...). The chip's emoji is outside the string. The literals' commit carries #57's author as co-author | |
| Strings the ledger did not list | The ones the later units say: `tabFocusModeOn` and `Off`, `linePosition`, `lineAnnouncement`, `blankLine`, `foldedLines`, `severityName`, `problemOnLine`, `problemCount`, `completionItem`, the popups' names, the find chips' descriptions, and the diff viewer's | Each unit adds strings, as §9.3 says |
| The guard against literals | `EditorStringsTest` fails on a blank string, and reads `ui/` for a quoted literal handed to `Text(`, `contentDescription` and the like, with template expressions stripped and "CE", "Aa" and "ab" allowed (glyphs, not words) | |
| `accessibilitySupport` `Auto` | Android: on while touch exploration is (`AccessibilityManager`, followed as it changes). The desktop and the web: off. Skiko gives no way to ask on either, and the web's browser does not say | Where the platform cannot say, `Auto` is `Off` (the ledger) |
| What the mode changes | The text node's state is "Line N of M" and then the caret line's status (a fold, its problems), observed so a change to either is said again. Announcements go through one polite live region in the layout (`EditorTestTags.ANNOUNCEMENTS`), which alternates a trailing no-break space so the same text is spoken twice. A jump of more than one line with no edit says the line; the problem count is said a second after it settles; the selected completion as it changes. The node does not read "the line at the caret first": its text is the window, as before, and what a reader reads of it is its own doing | A reader reads an editable text by its caret; changing the text's order would break the selection mapping and `setText` |
| The size of the text window | 50 lines each side, unchanged | Ledger |
| Tab focus mode | As listed. An unmodified Tab and Shift+Tab are left unconsumed, before any popup or snippet sees them, and the platform moves focus. The switch is announced in any mode | |
| Popups | `paneTitle` with the name for each popup; `dialog()` for the symbol picker and the color picker; `collectionInfo`, and `collectionItemInfo` and `selected` on each row, for the completion list, the references peek, the symbol picker and the code actions. Compose has no tooltip role, so hover, signature help and the annotation tooltip are panes with a name | |
| Gutter, folds, problems | As listed, by the line status. `AnnounceLineStatus` speaks it with the line and column, in any mode | |
| The accessible diff viewer | As listed: a panel over the diff layout's whole size, a change at a time with a line of context on each side. Up and Down, F7 and Shift+F7, Enter goes to the line and gives the text focus, Escape closes. It has its own live region. Internal: `DiffEditorState.viewerChange` and `CodeEditorState.focusRequests`, which the layout answers with focus | Focus must come back to the text from outside it |
| Outlines | As listed, except that the high-contrast themes keep the selection's fill under its outline: without it a selection of whole lines is an outline round a block of text and hard to tell from the line highlight. The current line and find matches lose their fills | Usability, judged on the high-contrast Roborazzi scene |
| `editor.action.showAccessibilityHelp` | Not taken: an unknown id already returns `false` from `trigger`, and nothing else is needed | |
| The web | As listed. `ariaLabel` overrides `editorName` through a subclass of the table. No DOM mirror: Compose 1.13 mirrors the semantics into the DOM itself (the spike) | |
| Performance | `perf.mjs --a11y` at the plain run's limits, gated in CI after the semantic run. `:editor:jvmPerfTest` types the same keys again with the mode on and gates `a11yKeyToIdleP95Ms` at 50 ms (8.6 ms, against 10.9 off). On the web the mode's key p95 was 23 to 26 ms where the plain run's was 62 to 72 ms on the same machine in the same hour: no cost that can be told from noise | |
| The checks by hand | `docs/ACCESSIBILITY.md`: the list, and a record in which every platform is "Not run" | No reader could be run while building |

## 20. API ledger for 0.15

Drafted on 2026-12-14 from §9.4, against `main` at `v0.14.0`. **Approved as a whole on 2026-12-17**,
after the build and the release (2026-12-15), with the differences in §20.1. The choices below read
as they were proposed; §20.1 has each symbol as it is.

### What §9.4 found in the code

| §9.4 item | As of `v0.14.0` |
| --- | --- |
| The table | `open class EditorStrings` (`ui/EditorStrings.kt`), in US English: a property for each fixed string, a function for each with a number or a name in it. `EditorStrings.Default`, and `LocalEditorStrings`, which gives it. No other language |
| Finding a language | Nothing: no `forLanguageTag`, and nothing reads the system's locale. A host subclasses the table and provides it |
| Plurals | Five functions choose between two wordings by `count == 1`, in Kotlin: `foldedLines`, `problemCount` (twice, for errors and warnings), `referencesCount`, `diffUnchangedLines` and `diffMoreDeletedLines`. Right for English, and for no language with more than two forms |
| Strings by kind | `severityName(DiagnosticSeverity)` and `symbolKindLabel(SymbolKind)` answer by `when`. A form as data needs a key for each kind |
| Strings as data | None: no JSON form and no parser. `EditorThemeParser` is the precedent for JSON in `:editor`, on `kotlinx-serialization-json` |
| The web | `webStrings(ariaLabel)` (`AardinkWeb.kt`, also the diff editor's in `WebDiff.kt`) subclasses the table to rename the editor, and that is all. No `locale` in `WebEditorOptions` or `index.d.ts`, no strings from JavaScript |
| Right to left | Nothing in `ui/` acts on the layout direction: the two popup position providers (`EditorPopupLayer.kt`) are handed it and place the popup the same way whatever it is. The text itself is left to right, as code is |
| Longer text | Not checked. The find panel's row and the touch chips are one line and do not wrap (§9.4) |
| The guard | `EditorStringsTest` (`jvmTest`) fails on a blank string and on a quoted literal in `ui/`. It knows one language |
| #57 | Open, on its own branch, last changed 2026-12-01 and not reworked onto 0.14's table. Its Portuguese text is in `EditorStringsPtBr.kt` there |

### Choices behind the ledger

| Choice | Proposed | Why |
| --- | --- | --- |
| How 0.15 lands | One `feat/0.15` branch, one PR, as 0.8 to 0.14. The lookup and British English are its first unit of work | The smallest proof that a language overrides only what it changes, before a full translation leans on it (§9.4) |
| Finding a language | `EditorStrings.forLanguageTag(tag)`, by BCP 47's fallback: the tag, then the tag without its last subtag, then US English. Case and `_` for `-` are forgiven. It never returns null | §9.4 |
| Who chooses | The host, by asking: `LocalEditorStrings provides EditorStrings.forLanguageTag(tag)`. The editor still reads no locale by itself, and there is still no `EditorOptions.languageTag` | §19: an app only in English must not show another language after an update, and two ways in, of which one silently wins |
| British English | For `en-GB` and `en-AU`, and so for `en-NZ`, `en-IE` and `en-ZA` by a list, not by fallback: `en` alone is US English. A handful of overrides ("Colour") | §9.4. BCP 47's fallback takes `en-AU` to `en`, not to `en-GB` |
| Brazilian Portuguese | For `pt-BR` and `pt`: #57's text as overrides over the base, with the credit §19 set out. What 0.14 added after #57 was written is translated or left in English, and the changelog says which | §19, "Pull request #57" |
| Swedish | For `sv`: a full translation written with 0.15, the third language. It tests the guide on text that did not come from #57 | The owner's choice, 2026-12-14 |
| Where languages live | In `:editor` to begin with. Measured in `aardink-web.wasm` when Portuguese lands; if a language costs more than the bundle's allowance can carry release after release, they move to an artifact of their own before the release, and `forLanguageTag` with them | §9.4. The ceiling is 2 % a release (see "The bundle before 0.15") |
| Strings as data | A JSON form of the table: a key for each member, named as the member is; `{name}` placeholders named as the parameters are; an object of CLDR's plural categories (`zero`, `one`, `two`, `few`, `many`, `other`) where a member counts one number. `problemCount`, the one member that counts two, has a key for each part: `problemCount.none`, `problemCount.errors` and `problemCount.warnings` (each an object of categories, with `{errors}` or `{warnings}`) and `problemCount.separator`; a part whose number is 0 is left out, as now, and the Kotlin member stays one function. `EditorStrings.fromJson(json, languageTag, base)` gives a table that is `base` for every key the JSON leaves out. `languageTag` says whose plural rules choose among the JSON's categories, whatever `base` is: a Russian JSON over the US English base counts as Russian does | §9.4: `one` and `other` alone are wrong for Russian, Polish and Arabic. One object of categories cannot word two numbers, and the JSON's categories do not say whose rules they are: 21 is `one` in Russian and `other` in English |
| Which category a number takes | The plural rules of the languages that ship, and of those a guide names, written in Kotlin in `:editor`. No ICU and no dependency: common Kotlin has neither, and `Intl.PluralRules` is the web's alone. `fromJson`'s `languageTag` picks the rules, by `forLanguageTag`'s fallback (`ru-RU`, then `ru`). A tag whose rules are not written takes `other` for every number, and that is reported with the keys not taken. A category the JSON leaves out is worded as `other` | No new runtime dependency (AGENTS.md). `other` is the one category every language has |
| An unknown key or a bad placeholder in JSON | The key is ignored and reported in a list the caller can read; the rest loads | A table from a later version must load in an earlier one |
| The web | A `locale` option (a BCP 47 tag, `null` by default for US English), on the editor and the diff editor, changed by `updateOptions`. Strings from JavaScript in the JSON form, registered for a tag, which is also the `languageTag` their plurals are chosen by; `ariaLabel` still wins for the editor's name. `navigator.language` is not read: the page passes it if it wants it | §9.4, and "Who chooses" |
| Right to left | The chrome follows the layout direction the host gives (`LocalLayoutDirection`): the find panel, the dialogs, the popups' rows, the toolbar. The text, the gutter and the minimap stay left to right in every locale | Code is left to right. Bidirectional text inside a line is not this item |
| Longer text | The find panel's row and the touch chips checked with a table whose every string is half as long again, by a Roborazzi scene, and made to wrap or shorten where they clip | §9.4; §19 held translations back for this |
| The guide | `docs/I18N.md`: how a host chooses a language, overrides a string, loads JSON, and how a language is added to the editor | §9.4 |

### Pull request #57

As §19 left it: [#57](https://github.com/aardarch/aardink/pull/57) stays open until Portuguese is in
`main`. If its author reworks it onto 0.14's table before then, it is merged in place of the line
above; otherwise it is closed with a note that says where its work went. Either way the commits that
carry its text have a `Co-authored-by:` trailer for its author, and the changelog names them.

### `:editor`, new

| Symbol | Item |
| --- | --- |
| `EditorStrings.forLanguageTag(tag: String): EditorStrings`, on the companion | §9.4 finding a language |
| `EditorStrings.availableLanguageTags: List<String>`, on the companion | §9.4 finding a language |
| The languages themselves, reached through `forLanguageTag` only: no public class for each | §9.4 British English, Portuguese |
| `EditorStrings.fromJson(json: String, languageTag: String, base: EditorStrings = Default)`, and what it reports: the keys it did not take, and a tag whose plural rules are not written | §9.4 strings as data |
| A member of `EditorStrings` for any string the build finds it needs | As §19.1's second row |

### `:languages` and `:languages-lsp`, new

| Symbol | Item |
| --- | --- |
| No new symbol. A language's own names and a server's messages are not the editor's strings | As §19 |

### `:editor-web` and the npm package, new

| Symbol | Item |
| --- | --- |
| Option `locale` (`string \| null`) on the editor and the diff editor | §9.4 web |
| `registerStrings(tag, strings)`, in the JSON form, returning a disposable; the tag chooses the plural rules too | §9.4 strings as data |
| `WebEditorOptions.locale`, and what `AardinkWeb` needs behind the two lines above | §9.4 web |

### Breaking

| Symbol | Change | Item |
| --- | --- | --- |
| `WebEditorOptions` | Gains a constructor parameter (recompile) | §9.4 web |
| The find panel and the touch chips | May wrap or shorten where they were one line, if the check with longer text asks for it; screenshot tests of them are recorded again | §9.4 longer text |
| The chrome under a right-to-left layout direction | Mirrors, where it was left to right whatever the host gave | §9.4 right to left |
| Nothing else is meant to break | A host that provides no strings and no `locale` sees US English, as in 0.14 | |

### Not in 0.15

- The API stability policy, `@ExperimentalAardinkApi` and the deprecation rule: 0.16 (§9.5, §21).
- Following the system's or the browser's locale without the host asking: in no version.
- `EditorOptions.languageTag`: the CompositionLocal stays the one way in Kotlin (§19).
- Translating what a language service or a server says, and the built-in languages' own names.
- Bidirectional text inside a line, and a right-to-left text area.
- Formatting numbers by locale (digits, separators): line numbers and counts stay as Kotlin prints them.
- The checks by hand with TalkBack, NVDA and VoiceOver, which 0.14 left "Not run" (`docs/ACCESSIBILITY.md`):
  they are 0.14's, run when a reader can be, and not part of this ledger.

### If the wave overruns

In this order, each to the next minor: right-to-left chrome, strings registered from JavaScript, the
JSON form. The lookup, British English, Brazilian Portuguese, the web's `locale` and the check with
longer text are the release.

### Notes for the build

- `EditorStringsTest` grows with the languages: no language has a blank string, each overrides only
  members the base has, and a function's placeholders are all used. A test over `forLanguageTag`
  for the fallback, tag by tag.
- The JSON form has a test that writes the base as JSON, reads it back and compares every member, so
  a member added later without a key fails. `problemCount` is compared through its four keys, at
  (0, 0), (1, 0), (0, 2) and (1, 2).
- A test that the tag and not `base` picks the category: a Russian JSON over the default base words
  21 as `one` and 22 as `few`.
- `docs/MIGRATION_0.15.md` is written as built, as 0.14's was, and README's "Upgrading?" note gains it.
- The ABI dumps change (`updateAbiAll`); `index.d.ts`, `ExportsTemplate.kt` and `:sample-web`'s
  `Exports.kt` stay in step.
- The bundle is measured after British English and again after Portuguese, for "Where languages live".

### The bundle before 0.15

As `v0.14.0`'s release commit recorded it (`tools/vite-smoke/bundle-size.json`), against 0.13.0's:

| File | Gzipped, 0.13.0 | Gzipped, 0.14.0 | Change | Gated |
| --- | --- | --- | --- | --- |
| `aardink-web.wasm` | 1,845,991 | 1,866,084 | +1.09 % | Yes; new ceiling 1,903,405 |
| `skiko.wasm` | 3,063,455 | 3,063,455 | | Yes; ceiling 3,124,724 |
| `skiko.mjs` | 82,030 | 82,030 | | No |
| `aardink-web.import-object.mjs` | 10,890 | 10,890 | | No |
| `js-skiko-reexport-symbols.mjs` | 9,248 | 9,248 | | No |
| `aardink-web.mjs` | 1,435 | 1,088 | −24.2 % | No |
| `aardink-web.js-builtins.mjs` | 607 | 607 | | No |
| All | 5,013,656 | 5,033,402 | +0.39 % | |

- `aardink-web.wasm` grew 1.09 % with the string table, the screen-reader mode and the diff viewer,
  inside the allowance. 0.15 has 37,321 bytes gzipped before its gate fails: that is what the
  languages, the plural rules and the JSON parser share.
- Compose did not move, so neither did Skiko's files.

### 20.1 As built

Built on 2026-12-14 on `feat/0.15`, before the ledger was approved (as a whole, on 2026-12-17, with
the differences below). All of it was built, so the wave
did not overrun. One unit moved: `fromJson` came before the web's `locale`, because the web lays
`ariaLabel` over a language through it. This table lists what differs from the ledger, and what the
ledger did not name.

| Ledger | Built | Why |
| --- | --- | --- |
| Finding a language | As listed. `availableLanguageTags` is `en`, `en-US`, `en-GB`, `en-AU`, `en-IE`, `en-NZ`, `en-ZA`, `pt`, `pt-BR`, `sv`. The fallback is an internal `findByLanguageTag`, shared with the plural rules and the web's registered strings | |
| British English | `color`, `pickColor`, and also `colorPickerName` ("Colour picker"), which 0.14 added. No other base string has an American spelling. A test holds it to those three members | |
| Brazilian Portuguese | #57's text, mapped onto 0.14's keys: `quickFixEllipsis` is `quickFixMenu`, `selectAllMenu` is merged into `selectAll`, and the chip's emoji is dropped. Translated with 0.15: the announcements, the popups' names, the problem counter, the accessible diff viewer, `diffMoreDeletedLines` and the symbol kinds. `problemOnLine` is inherited and says Portuguese severity names. The commit has `Co-authored-by:` naitangs | The owner's choice: translate rather than leave in English, and ask a native speaker to review |
| Swedish | A full translation. "Info", "Problem" and the go-to-line range are the same words as in English, and the test names them | New row in the choices |
| The guard | `EditorStringsTest` checks every language for blank strings and for placeholders a wording drops, and checks that a full translation leaves nothing in English but the words it names. `EditorStringsLookupTest` checks the fallback tag by tag | Ledger |
| Plural rules | Internal: `PluralCategory` and `pluralRuleFor(tag)`, CLDR's rules for whole numbers. They cover the shipped languages and the ones the guide names. Besides the ledger's, that is `many` for millions in `es`, `it`, `ca`, `pt-PT`, `pt` and `fr`, and `other` only for `id`, `th` and `vi`. A negative count is read as its absolute value | |
| `fromJson`'s return type | A public `JsonEditorStrings : EditorStrings`, final, with an internal constructor. It carries `unusedKeys` and `pluralRulesKnown`, so `LocalEditorStrings provides EditorStrings.fromJson(...)` works as it is | The one shape the ledger left open |
| The JSON form | As listed, and also: `completionItem` has two keys, `completionItem.withDetail` and `.withoutDetail`. A dotted key may be written as an object. A string where categories may stand is used for every count. Braces that are not a `{name}` are text. A `problemCount` part the JSON leaves out is the base's wording of that count alone, and the separator is `", "` by default. A category left out is `other`, and without `other` the member is the base's | `completionItem` words a detail that may be absent; the rest makes hand-written tables forgiving |
| What a JSON table reports | `unusedKeys` in the JSON's order, with a bad category as `key.category`. `pluralRulesKnown` | Ledger |
| The template | `docs/i18n/en-US.json`. A JVM test reads it over the base and over Portuguese and finds US English in every member, at counts 0, 1 and 7. A second test marks every string and finds every member changed, so a member added without a key fails | Ledger, "Notes for the build" |
| The web | `locale` as listed. An editor's strings are found in this order: strings registered for the locale, by the fallback, over `forLanguageTag(locale)`; then `ariaLabel`, through `fromJson`. `registerStrings` returns a disposable, and the newest registration for a tag wins until it is disposed. It bumps the registrations counter, so open editors change. On the web it does not report unused keys | The exports cross only strings and numbers; a Kotlin test can read `unusedKeys` |
| Right to left | As listed. An internal `CodeDirection` lays out `VirtualizedEditorBody`, a code block's contents and the diff's two sides left to right. `ChromeDirection` gives the host's direction back to the menus and the popups. The find panel, tooltip, dialogs, toolbar and breadcrumbs are outside the code and mirror as Compose mirrors them. `placeBeside` tries the left side first | The jvmTest the plan asked for first showed every line laid out as a right-to-left paragraph |
| Not in the ledger: line direction | Every line of code is a left-to-right paragraph (`TextDirection.Ltr`) in any host, and a code block's lines too. Documentation paragraphs take their own direction (`TextDirection.Content`) | A line starting with Hebrew was a right-to-left paragraph even for a left-to-right host. Documentation is in the service's language |
| Longer text | The replace row was the only part to change. Its buttons are one line with an ellipsis, each at most half the row, and go under the field when the field would get less than 40 % of it. The options row and the touch menu already scroll sideways, and the problem strip wraps. Five `scene-strings-*` scenes: long text in the find panel, the touch menu and the problem tooltip, and Portuguese and Swedish in the find panel | The chips did not need to wrap |
| Tests of the web | `WebLocaleTest` (wasm) covers the locale, the fallback, registering, newest-wins, disposal and refusal. The smoke test reads the editor's accessible name in the shadow root Compose mirrors into, through `locale`, `updateOptions`, `registerStrings`, `ariaLabel` and the diff editor | |
| The bundle | See below | |

The bundle, measured with `bundle-size.mjs` against 0.14.0's sizes:

- Until the web called `forLanguageTag` (the `locale` unit), dead code elimination left the languages
  out of `aardink-web.wasm`. The measurements after British English and Portuguese were build noise of
  a few hundred bytes, not the languages.
- With `locale` and `registerStrings`, `aardink-web.wasm` is 1,882,939 bytes gzipped, +16,855
  (+0.90 %), under the 1,903,405 ceiling. That covers the lookup, three languages, the plural rules,
  `JsonEditorStrings` and the web's use of them.
- Measured once with Portuguese and Swedish taken out of the map, it was 1,877,385. So the two full
  translations are 5,517 bytes, about 2.8 KB a language. Three a release would take about a quarter of
  the 2 % allowance, so the languages stay in `:editor`.
- Skiko's files did not change.

## 21. API ledger for 0.16

Drafted on 2026-12-17 from §9.5, against `main` at `v0.15.0`. **Approved as a whole on 2026-12-17**,
before any of it is built, with the choices below as written. What is approved is the policy: the
rules, the choices and the symbols named here. The tier of every other symbol is the review's to
set ("Notes for the build"); its table is §21.1's first part, written in the build and approved on
its own before an annotation lands. Each symbol is named as it will be, not as it is; what the
build changes goes into §21.1 too. Unlike the ledgers before it, this
one adds almost no feature: its lines are the rules the later ledgers are held to.

### What §9.5 found in the code

| §9.5 item | As of `v0.15.0` |
| --- | --- |
| The public surface | From the committed JVM dumps: `:editor` 93 types (199 with nested ones, 59 of them `EditorCommand`'s) and 20 files of top-level functions; `:languages` 31 types; `:languages-lsp` 48; `:editor-web` 13 (klib only). 116 data classes in all. The npm `index.d.ts` is 1,357 lines: 17 functions, 3 values, 46 interfaces, 2 type aliases |
| Tiers | None. No `@RequiresOptIn` annotation is defined anywhere; `@ExperimentalAardinkApi` exists only in this document. Everything public is equally public |
| Visibility | No module uses explicit API mode, and no declaration says `public`: a symbol is public by leaving `internal` out. `com.aardarch.aardink.languages.internal.*` has 20 public types that way (the tokenizers, the services, the folding providers, and the abstract `RegexTokenizer`, `BaseLanguageService` and `TagValidator`), and `:editor-web`'s own tests import one of them |
| Deprecations | One: `Diagnostic`'s 0.6 constructor, deprecated in 0.7 at the default level and still there eight minors on. No `@deprecated` tag in `index.d.ts`. No rule says how long a deprecated symbol stays |
| What is written about stability | `AGENTS.md`: versions stay 0.x and a minor may break the API. The README said a break needs a major version, which no release has followed; corrected on 2026-12-17 with this draft |
| The ABI dumps | `checkAbiAll` compares the build with the committed dumps (CI, the release, pre-push). `abiValidation { }` is empty in all four modules: no filter. A dump shows what changed in a change; nothing compares it with the last release's, so a removal passes once its dump is committed. The klib dumps also list Compose's `$stableprop` entries for internal classes |
| What breaks most often | A constructor that gains a parameter: `EditorOptions` (47 parameters), `WebEditorOptions` (45), `ChromeColors` (27), all data classes, each in most migration guides as "recompile". Then a sealed class or an enum that gains a member (`EditorCommand` in 0.10, 0.12 and 0.14; `LineDiffKind` in 0.12; `DiagnosticSeverity` in 0.7), which breaks a host's exhaustive `when` |
| Interfaces a host implements | `LanguageService` has 35 members, 29 with a default; `IncrementalTokenizer` 6 and 3; `FoldingProvider`, `InlineCompletionProvider` and `DiffProvider` are `fun interface`s; `LspTransport` has 3 and no default; `LspClientHost` 5, all with defaults |
| `EditorKeyBindings` | `KeyChord`, `EditorKeyBinding` and `EditorKeyBindings.Default` are public. Tests hold that no two defaults share their keys and pin a handful of them; none pins the table, so a default key can change with no test failing |
| `index.d.ts` | Written by hand beside `index.js`. Nothing compiles it, nothing compares its exports with `index.js`'s (they match today, by reading), and nothing checks that an `aardink*` call in `index.js` has an export. CI runs `publint` and `arethetypeswrong`, which check the package, not the types' content. Two options `index.js` reads are not in it (`highlightCurrentLine`, `overviewRuler`) |
| The export template | `verifyExportsMatchTemplate` holds `Exports.kt` and `ExportsTemplate.kt` to the same 92 functions by name and parameter text |
| KDoc | Of `:editor`'s top-level symbols two have none (`CodeActionKind`, `LineDiffKind`); in `:languages-lsp`, the 27 message classes in `LspMessage.kt` |
| A consumer's view | `tools/consumer-smoke` compiles five symbols against the version being built. Nothing compiles last release's consumer against this one |

### Choices behind the ledger

| Choice | Proposed | Why |
| --- | --- | --- |
| How 0.16 lands | One `feat/0.16` branch, one PR, as 0.8 to 0.15. The policy document and the two annotations are its first unit of work; the review of the symbols is its second, and its result is added to this ledger as §21.1 and approved there before the annotations land | The review decides most of the lines below, and it cannot be done before the tiers exist |
| What stable promises | A stable symbol keeps compiling from one minor to the next, with the same meaning, unless the minor before deprecated it. Source compatibility, not binary: a host compiles against the version it ships, as every migration guide's "recompile" has assumed. A patch changes no public symbol at all | Binary compatibility across minors would forbid a new defaulted parameter, which is how the editor has grown. No host has asked for it |
| What a minor may still do to a stable symbol | Add a parameter with a default at the end of a constructor or a function; add a member with a default body to an interface; add a member to an enum or a sealed class named as open in its KDoc; add a field to a data class. Each is listed in the migration guide where a host could notice | These are the editor's ordinary growth. Calling them breaks would make every minor's promise empty |
| Data classes | Stable for construction with named arguments, for `copy` with named arguments, and for reading properties. Positional construction past the first parameter, and destructuring (`componentN`), are not covered, and the KDoc of each says so. No options class becomes a builder | 116 data classes; turning `EditorOptions` into something else would break every host to spare them a recompile they already do |
| Enums and sealed classes | Each is either closed (no member is added without a deprecation cycle: `LineEnding`, `AccessibilitySupport`, `CursorStyle` and the like) or open (`EditorCommand`, `CompletionKind`, `SymbolKind`, `DiagnosticSeverity`, `LineDiffKind`, `KeyboardToolbarItem`), and an open one's KDoc tells a host to write an `else`. Which is which is a line of the review | The two kinds exist already; only the label is missing |
| `@ExperimentalAardinkApi` | `@RequiresOptIn` at the error level, in `:editor` (`com.aardarch.aardink`), used by all four modules. An experimental symbol may change or go in any minor, with a line in the migration guide and no deprecation. It is not for a symbol that is merely new: a symbol is experimental when a planned version is known to reshape it, or when it has no second user to have tested its shape | Error, as Compose's own: a warning is not read. The rule keeps the annotation from being put on everything |
| `@InternalAardinkApi` | `@RequiresOptIn` at the error level, for what is public only so another Aardink module or the export template can reach it. No promise at all | `:editor-web` and the template sit in other modules, and Kotlin has no visibility for that |
| What is experimental at first | Approved as the set the review starts from: the diff editor's API (`DiffEditorState`, `CodeDiffEditorLayout`, `DiffEditorOptions`, `TextDiff` and its results), which §9.12 changes; `EditorViewState`, which §9.8's split view changes; `InlineCompletionProvider` and `InlineCompletion`, which §9.9 gives a context and cancellation; `JsonEditorStrings` and `EditorStrings.fromJson`, one release old. Everything else in the ledgers §11 to §20 is stable. The review may find a reason to add a symbol or to take one out; that is a line of its table, approved with it | Each has a version in §9 that is known to touch it, or one release of use |
| `languages.internal.*` | The three abstract bases (`RegexTokenizer`, `BaseLanguageService`, `TagValidator`) become `@InternalAardinkApi`. The tokenizers, services and folding providers a host can name today stay public and stable, and move out of `internal` to `com.aardarch.aardink.languages.builtin`, with a deprecated `typealias` at each old name for one minor | A host passes `XmlLanguageService` as `XmlSchemaLanguageService`'s base and names `KotlinTokenizer` in a `CodeBlock`; those are uses the editor documents. Nobody should extend the bases, whose hooks change with each tokenizer fix |
| Explicit API mode | `explicitApi()` in the four libraries. Every public declaration gains `public` and a return type; nothing changes for a host | So that a symbol is public because someone wrote that it is |
| KDoc | Every public symbol has it; Dokka already fails on an unresolved link, and the 29 without are written | The review reads each symbol anyway |
| The deprecation rule | A stable symbol is deprecated for one whole minor before it is removed or changes meaning: `@Deprecated` with a `ReplaceWith` where there is one, at the warning level, named in that minor's changelog under "Deprecated"; removed in a later minor, named under "Removed". The npm package tags `@deprecated` and warns once on the console | §9.5 |
| The first removal | `Diagnostic`'s 0.6 constructor, deprecated since 0.7 | Eight minors is more than one |
| The dumps as the contract | The dumps keep every public symbol, experimental and internal included, so a review still sees them. A new check, `checkAbiAgainstRelease`, compares each JVM and klib dump with the same file at the last release's tag: a line gone or changed must belong to a symbol that was deprecated, experimental or internal at that tag, or the check fails. In CI and pre-push | The existing check cannot see a removal once the dump is committed. Reading the annotations out of the last tag's sources keeps it one script with no list to maintain |
| `EditorKeyBindings.Default` | Stable, on both key sets (macOS and the others). A test pins the whole table as text; changing a default key is a change to that file, and a line in the migration guide | A user's fingers are a consumer too |
| `index.d.ts` | The npm package's contract, under the same three tiers, with `@experimental` and `@deprecated` tags. Three checks, in the smoke test's job: `tsc --noEmit` over the file and over a consumer file that uses every export; the export names of `index.d.ts` and `index.js` compared; every `aardink*` name `index.js` calls found among the template's exports | None exists (above) |
| `:editor-web`'s Kotlin API | `AardinkWeb` and the classes beside it are `@InternalAardinkApi` but for what a host that builds its own bundle from the template calls, which the template itself defines: the 92 exports stay as `verifyExportsMatchTemplate` holds them | The npm package is the web's API. The Kotlin side has grown a symbol for every npm line, for the template alone |
| `:languages-lsp`'s message classes | Stable as data classes are (above), and they follow the LSP specification: a field the specification adds is added with a default | They are the specification's shapes, not the editor's |
| The text fields | The five fields move to `TextFieldState` in one change, and stay moved only if `aardink-web.wasm` ends no larger than before it. No API | §9.6: moving two of five put both implementations in the bundle |

### `:editor`, new

| Symbol | Item |
| --- | --- |
| `annotation class ExperimentalAardinkApi` and `annotation class InternalAardinkApi`, in `com.aardarch.aardink`, each a `@RequiresOptIn` at the error level | §9.5 tiers |
| No other new symbol. The annotations land on existing ones as the review decides, each a line of the review's table in §21.1, approved before it lands | §9.5 review |

### `:languages`, new

| Symbol | Item |
| --- | --- |
| Package `com.aardarch.aardink.languages.builtin`, with the tokenizers, services and folding providers that were under `languages.internal` | §9.5 review |

### `:languages-lsp`, new

| Symbol | Item |
| --- | --- |
| No new symbol | |

### `:editor-web` and the npm package, new

| Symbol | Item |
| --- | --- |
| `index.d.ts`: `@experimental` and `@deprecated` tags; the options `highlightCurrentLine` and `overviewRuler`, which `index.js` reads already, declared or their reading removed, as the review finds | §9.5 `index.d.ts` |
| No new function | |

### Breaking

| Symbol | Change | Item |
| --- | --- | --- |
| `Diagnostic(range, lineNumber, message, severity, source)` | Removed, after its deprecation in 0.7. `Diagnostic(range, message, severity, source)`, and `lineIn(document)` for the line | §9.5 deprecation rule |
| What is marked `@ExperimentalAardinkApi` | A host that uses it adds `@OptIn(ExperimentalAardinkApi::class)`, or the compiler argument, once. Nothing else about the symbol changes in 0.16 | §9.5 tiers |
| `RegexTokenizer`, `BaseLanguageService`, `TagValidator` | `@InternalAardinkApi`: a host that extends one opts in, and is told there is no promise | §9.5 review |
| `com.aardarch.aardink.languages.internal.*` | The public types move to `languages.builtin`; the old names stay for 0.16 as deprecated aliases and go in 0.17 | §9.5 review |
| `AardinkWeb` and its classes | `@InternalAardinkApi`. A copy of the export template gains the opt-in line the template has | §9.5 `:editor-web` |
| Nothing else is meant to break | A host that uses no experimental symbol and names nothing under `languages.internal` compiles as it did | |

### Not in 0.16

- Binary compatibility between minors, and a test that runs last release's compiled consumer against
  this one.
- Builders or DSLs in place of the options data classes.
- A 1.0, or any promise that outlives a deprecation cycle: versions stay 0.x (§9).
- Monaco's names and objects on the web, and a single kind of listener handle: 0.18 (§9.9), which
  adds beside what is there, as the policy will then require.
- Any feature. The table in §9.7 starts with 0.17.

### If the wave overruns

In this order, each to the next minor: the text fields' move, the check that `index.js`'s calls have
exports, the move of `languages.internal` (the bases are marked either way), explicit API mode. The
policy document, the two annotations, the review, the removal of the 0.7 constructor, the pinned key
table, `checkAbiAgainstRelease` and the compile check of `index.d.ts` are the release.

### Notes for the build

- The review is a table, one row for each public type and top-level function in the four dumps, with
  its tier, whether it is open or closed where that applies, and the ledger that added it. It is
  written into this document as §21.1's first part and approved there before any annotation lands,
  not after.
- `docs/API_STABILITY.md` is the policy for a host to read; `AGENTS.md`'s "Versioning" and "Public
  API discipline" point at it, and the pull request template's ABI line gains the tier.
- `checkAbiAgainstRelease` is tested on the 0.15 dumps first: against `v0.14.0` it must report the
  recompiles `MIGRATION_0.15.md` lists and nothing else.
- Explicit API mode is one mechanical commit a module, each with no change to its dump; a dump that
  moves means a symbol was public by accident, and that is a line for the review.
- The Compose `$stableprop` lines in the klib dumps are left: they are the compiler's, and a filter
  that hid them could hide a real symbol.
- `docs/MIGRATION_0.16.md` is written as built, and README's "Upgrading?" note gains it.
- The ABI dumps change (`updateAbiAll`); `index.d.ts`, `ExportsTemplate.kt` and `:sample-web`'s
  `Exports.kt` stay in step.

### The bundle before 0.16

As `v0.15.0`'s release commit recorded it (`tools/vite-smoke/bundle-size.json`), against 0.14.0's:

| File | Gzipped, 0.14.0 | Gzipped, 0.15.0 | Change | Gated |
| --- | --- | --- | --- | --- |
| `aardink-web.wasm` | 1,866,084 | 1,885,079 | +1.02 % | Yes; new ceiling 1,922,780 |
| `skiko.wasm` | 3,063,455 | 3,063,455 | | Yes; ceiling 3,124,724 |
| `skiko.mjs` | 82,030 | 82,030 | | No |
| `aardink-web.import-object.mjs` | 10,890 | 10,890 | | No |
| `js-skiko-reexport-symbols.mjs` | 9,248 | 9,248 | | No |
| `aardink-web.mjs` | 1,088 | 1,096 | +0.7 % | No |
| `aardink-web.js-builtins.mjs` | 607 | 607 | | No |
| All | 5,033,402 | 5,052,405 | +0.38 % | |

- `aardink-web.wasm` grew 1.02 % with the languages, the plural rules, the JSON form and the web's
  `locale`: 18,995 bytes, a little over the 16,855 §20.1 measured on the branch. 0.16 has 37,701
  bytes gzipped before its gate fails, and should need almost none: two annotations and explicit
  visibility compile to nothing. The text fields' move is the one item that can spend it.
- Compose did not move, so neither did Skiko's files.

### 21.1 As built

#### The review

**Approved 2026-12-20**, before any annotation landed on a symbol. One row for
each public type and top-level function in the `v0.15.0` dumps, 208 in all: 179 stable, 12
experimental, 17 internal; after the second review below, 177, 12 and 19. A nested type has its outer type's tier. "Added by" is the ledger of the
first release whose dump has the symbol; the dumps start at 0.5.

Where the review departs from the ledger above, or decides what it left open:

| Line | Proposed | Why |
| --- | --- | --- |
| `InlineCompletionProvider` | The type stays unmarked. Its method `provideInlineCompletions` and the class `InlineCompletion` are experimental | The compiler asks for an opt-in wherever a called function's signature names a marked type, used or not. `CodeEditorLayout` has a parameter of this type, so marking it would make every host opt in to call the layout. Compiled both ways on stand-ins of the same shape: marked as proposed, a plain host compiles, and one that writes a provider must opt in |
| `EditorViewState` | Experimental, as the ledger has it; `CodeEditorState.saveViewState` and `restoreViewState` are marked with it | They ask for the opt-in through their signatures anyway; the mark says so in the documentation |
| `JsonEditorStrings` | Experimental, as the ledger has it, and `EditorStrings.fromJson` with it. `EditorStrings` itself is stable | As above |
| `rememberDiffEditorState`, `TextDiffOptions`, `TextDiffResult`, `LineChange`, `CharChange` | Experimental | The rest of the diff editor's API the ledger names as a set |
| `DiffProvider`, `LineDiff`, `LineDiffKind`, `SimpleDiffProvider` | Stable | The gutter's marks, not the diff editor, and older than it; §9.12 does not touch them |
| `EditorDispatchers` | `@InternalAardinkApi`; not named in the ledger, so a break it did not list | Public only because `:languages` and `:languages-lsp` use it. No guide mentions it. A host that uses it opts in or names its own dispatcher |
| `AcceptInlineCompletion`, `CycleInlineCompletion`, `DismissInlineCompletion` | Stable, as the rest of `EditorCommand` | They are in the default key table, which is stable |
| `CodeActionKind`, `DiagnosticTag`, `SelectionChangeReason` | Open, beside the six the ledger names | The first two follow LSP, which adds to them; §9.8 brings new ways for a selection to change. Every other enum and sealed class is closed |
| The web options `highlightCurrentLine` and `overviewRuler` | Declared in `index.d.ts` | `index.js` reads them today, so a page may pass them; removing the reading would break it with no warning |

#### What differs from the ledger

| Ledger | Built | Why |
| --- | --- | --- |
| The text fields move to `TextFieldState` | Not moved. `aardink-web.wasm` went from 1,885,156 to 1,905,920 bytes gzipped | The ledger's own condition: it stays only if the bundle ends no larger |
| The annotations, explicit visibility and KDoc cost nothing in the bundle | 77 bytes gzipped over 0.15.0's record | As expected |
| `checkAbiAgainstRelease` compares each JVM and klib dump line by line | The klib dumps in full; in the JVM and Android dumps, the classes the klib dump does not have, and that no member name of the others is gone | Only the klib dump says which parameters have defaults, which is the difference between growth and a break |
| A gone line must have been deprecated, experimental or internal | Also allowed: a class whose old name is now an alias, compared member by member with the class it names; and growth §9.5 allows, which is listed. Also refused: a new member without a body in an interface, a new member of a closed type, and any change in a patch | The move to `languages.builtin` leaves aliases, which no dump shows. The rest is the policy's own list |
| Against `v0.14.0` it reports what `MIGRATION_0.15.md` lists and nothing else | It does: `WebEditorOptions`'s constructor and `copy` | |
| The KDoc of each data class says that its order is not covered | Each stable top-level one. Nested ones do not repeat it, nor do experimental ones or `:editor-web`'s | A nested type has its outer type's tier, and the other two promise nothing about order or anything else |
| `index.d.ts` under the same tiers | `@experimental` on what stands for an experimental symbol: the diff editor, inline completions, `AardinkViewState` with `saveViewState` and `restoreViewState`, and `registerStrings` | The review's table covers the Kotlin dumps only; this follows it |

A parameter's name is in no dump, so renaming one, which breaks a host that names it, passes every
check. Only a review sees it.

#### The second review

**Approved 2026-12-21**, and landed after it. It is a reading of the
branch against §9.8 to §9.12 and against Monaco's typings, for what 0.17 to 0.21 would have to break
under the policy as written. 0.16 is the one release that sets a tier without a deprecation; after it
each line costs a minor.

What a planned version is known to change:

| Line | Proposed | Why |
| --- | --- | --- |
| A member a host overrides | `API_STABILITY.md`: a member of an interface or an open class does not gain a parameter; it grows by a new member with a body. The policy's "a parameter with a default at the end" is for constructors and functions nobody overrides | A new parameter on `LanguageService.completions` breaks every host's override. `LanguageService`, `IncrementalTokenizer`, `FoldingProvider`, `DiffProvider`, `LspTransport`, `LspClientHost`, `EditorStrings` and `CompositeLanguageService` are all overridden. `check-release.mjs` refuses it already (below) |
| `LspLanguageService.typeDefinition`, `implementation`, `declaration` | Experimental | §9.11 makes them `LanguageService` members. Stable, their signatures today would decide the interface's |
| `LanguageService.definition` | Stays, returning one `Location?`. 0.20 adds `definitions` with a body that calls it, and deprecates it | §9.11's several places for one definition. Named here so that the deprecation is planned and not found. The alternative is a list in 0.16, which breaks every service now |
| The built-in languages' content | `API_STABILITY.md`, beside "Default keys": a built-in language's file extensions, file names, tokens and diagnostics may change in a minor, each listed in the migration guide | §9.10 takes `js`, `jsx`, `mjs` and `cjs` from `BuiltInLanguages.TypeScript` and `jsonc` from `Json`, so `byFileName("a.js")` answers another language. No rule of growth covers that |
| `DocumentLink.target` | Its KDoc: a blank target is one not yet known, as `CodeLens`'s blank title is | §9.11 keeps a link whose target the server resolves later. A nullable type would be a break |
| `DefaultClientCapabilities` | Its KDoc: what it holds grows with each minor and is not covered; a host that needs a fixed set passes its own | §9.11 adds workspace folders, `showDocument` and three resolves to it, and a server answers by it |

What is public and should not be leaned on:

| Line | Proposed | Why |
| --- | --- | --- |
| `CodeEditorState.pendingNavigation`, `clearNavigation`, `pendingRename`, `clearRename`, `externalEditVersion`, `scheduleTokenization`, and the nested `Navigation` and `Rename` | `@InternalAardinkApi` | Only `CodeEditorLayout` reads or calls them. `navigateTo` and `requestRename` are the host's side and stay. §9.8's second view of a document has its own pending navigation |
| `CodeDocument.insert`, `delete`, `replaceAll` | `@InternalAardinkApi`. The setter of `eol`, proposed with them, was private already | Through `state.document` they change the text past the undo history, the tokens, the listeners and the selections. `LspDocumentSync` in `:languages-lsp` calls them on its own copy, so they cannot be `internal` |
| `HoverDocPopup`, `SignatureHelpPopup`, `CodeActionMenu`, `EditorAttributionBadge` | `@Deprecated` in 0.16, removed in 0.17 | The editor calls none of them: its own popups are internal and have moved on. No replacement; a host that shows one copies it |
| `LspMessage`, `LspError` | `@InternalAardinkApi` | No public function takes or returns either. `Request.id` is a `Long` where JSON-RPC allows a string |
| `LanguageConfiguration.IndentAction` | Closed. `IndentOutdent`'s KDoc said already that it adds no second line | The one enum without the word. Its four members are Monaco's |
| `LspTransportException` | A note in the table: wasmJs only | As `StreamLspTransport` has for the JVM and Android |

In `index.d.ts`, where a stable type disagrees with Monaco under Monaco's own name and §9.9 promises
to remove nothing:

| Line | Proposed | Why |
| --- | --- | --- |
| `AardinkModel.uri`, `onDidChangeModel`'s `oldModelUrl` and `newModelUrl`, `openCodeEditor`'s `resource` | `@experimental`. A tag is on a member, so the event and the opener, written inline before, are the interfaces `AardinkModelChangedEvent` and `AardinkEditorOpener`, and `openCodeEditor` carries the tag for its parameter | Strings here, a `Uri` in Monaco. §9.9 adds the `Uri` class, and then these change their type or stay wrong |
| `AardinkSelectionChangeEvent.reason` | `@experimental` | A word here, the number `CursorChangeReason` in Monaco, so a page's `e.reason === CursorChangeReason.Explicit` is never true. §9.9 adds the enum |
| `AardinkEditor.revealPosition(line, column)` | Stays. 0.18 adds Monaco's `(position, scrollType?)` as an overload | Told apart by the first argument's type, so nothing breaks |

What `check-release.mjs` did not see, fixed on the branch with a test for each:

| Hole | Now |
| --- | --- |
| A member a host overrides gained a parameter with a default and passed as growth | Fails |
| A stable symbol newly marked experimental or internal, or deprecated as an error, left its dump unchanged and passed | Fails, once the last release has the tiers. Against `v0.15.0` every mark is new, so 0.16 itself is not held to it |
| "Closed" was read from the new sources only, so taking the sentence out opened the type; a closed sealed class's subclass declared outside it passed | Closed if either side says so; a subclass fails wherever it is |
| A mark's key from the sources did not match the dump's for a function type or a defaulted composable parameter, so `CodeDiffEditorLayout` counted as stable | The keys agree: a function type is one word and `?` is left out |
| A mark on an enum entry or a parameter was given to the next declaration; a mark on a class or a property covered a function of the same name | Read from the annotated declaration only; a function's mark has its parameters |
| A private alias excused a moved class; a stable alias that went was not seen | Only public aliases count, and one that is gone or renamed fails unless it was deprecated |
| A nested class that is not a data class was compared line by line in the JVM dump, so a defaulted constructor parameter read as gone | Found in the klib dump by its id and compared there |
| `index.d.ts` was compared with nothing | An export or an interface member that is gone fails unless it was tagged at the tag; a newly tagged one fails; a declaration whose text changed is listed to be read |

Left as they are, and for a review to see: a new parameter's place among others of its type; a
default taken from a composable's parameter of a primitive or value type; a class only the JVM has
(`StreamLspTransport`), which is still compared line by line; `val` to `var` and a new supertype, which
are refused though they break nothing; and `KeyChord.matches` and the fixed keys in
`ui/view/EditorKeyBindings.kt`, which the pinned table does not hold. `release.yml` runs `checkAbiAll`
and not this check; `create-release.ps1` runs it through `pre-push.ps1`.

#### `:editor`

| Symbol | Kind | Tier | Open or closed | Added by | Note |
| --- | --- | --- | --- | --- | --- |
| `AccessibilitySupport` | enum class | Stable | Closed | §19 | |
| `AnnotationTooltip` | fun | Stable | | 0.5 or before | |
| `CharChange` | data class | Experimental | | §17 | |
| `ChromeColors` | data class | Stable | | §16 | |
| `CodeAction` | data class | Stable | | 0.5 or before | |
| `CodeActionKind` | enum class | Stable | Open | 0.5 or before | |
| `CodeActionMenu` | fun | Stable | | 0.5 or before | Deprecated in 0.16 |
| `CodeBlock` | fun | Stable | | §14 | |
| `CodeDescription` | data class | Stable | | §11 | |
| `CodeDiffEditorLayout` | fun | Experimental | | §17 | |
| `CodeDocument` | class | Stable | | 0.5 or before | `insert`, `delete` and `replaceAll` are internal |
| `CodeEditorLayout` | fun | Stable | | 0.5 or before | |
| `CodeEditorState` | class | Stable | | 0.5 or before | `saveViewState` and `restoreViewState` are experimental; what only the layout uses is internal (the second review) |
| `CodeLens` | data class | Stable | | §15 | |
| `ColorInfo` | data class | Stable | | §14 | |
| `ColorPresentation` | data class | Stable | | §14 | |
| `CommentSyntax` | data class | Stable | | 0.6 plan §5 | |
| `CompletionDropdown` | fun | Stable | | 0.5 or before | |
| `CompletionItem` | data class | Stable | | 0.5 or before | |
| `CompletionKind` | enum class | Stable | Open | 0.5 or before | |
| `CompositeLanguageService` | class | Stable | | §11 | |
| `ContentChange` | data class | Stable | | §11 | |
| `CursorBlinking` | enum class | Stable | Closed | §16 | |
| `CursorStyle` | enum class | Stable | Closed | §16 | |
| `Decoration` | data class | Stable | | §14 | |
| `DecorationStyle` | data class | Stable | | §14 | |
| `Diagnostic` | data class | Stable | | 0.5 or before | |
| `DiagnosticRelatedInformation` | data class | Stable | | §11 | |
| `DiagnosticSeverity` | enum class | Stable | Open | 0.5 or before | |
| `DiagnosticTag` | enum class | Stable | Open | §11 | |
| `DiffEditorOptions` | data class | Experimental | | §17 | |
| `DiffEditorState` | class | Experimental | | §17 | |
| `DiffProvider` | fun interface | Stable | | 0.5 or before | |
| `DocumentHighlight` | data class | Stable | | §14 | |
| `DocumentHighlightKind` | enum class | Stable | Closed | §14 | |
| `DocumentLink` | data class | Stable | | §14 | |
| `DocumentSymbol` | data class | Stable | | §14 | |
| `EditChangeKind` | enum class | Stable | Closed | 0.6 plan §5 | |
| `EditorAttributionBadge` | fun | Stable | | 0.5 or before | Deprecated in 0.16 |
| `EditorCommand` | sealed class | Stable | Open | §11 | |
| `EditorDispatchers` | object | Internal | | 0.5 or before | For `:languages` and `:languages-lsp` |
| `EditorKeyBinding` | data class | Stable | | §14 | |
| `EditorKeyBindings` | object | Stable | | §14 | |
| `EditorLimits` | object | Stable | | 0.5 or before | |
| `EditorMenuItem` | class | Stable | | §11 | |
| `EditorOptions` | data class | Stable | | 0.6 plan §5 | |
| `EditorStrings` | class | Stable | | §19 | `fromJson` is experimental |
| `EditorTheme` | data class | Stable | | 0.5 or before | |
| `EditorThemeParser` | object | Stable | | 0.5 or before | |
| `EditorThemes` | object | Stable | | 0.5 or before | |
| `EditorTypography` | data class | Stable | | 0.5 or before | |
| `EditorViewState` | data class | Experimental | | §18 | |
| `FindEngine` | object | Stable | | 0.5 or before | |
| `FindReplacePanel` | fun | Stable | | 0.5 or before | |
| `FindReplaceState` | class | Stable | | 0.5 or before | |
| `FoldKind` | enum class | Stable | Closed | §14 | |
| `FoldRange` | data class | Stable | | 0.5 or before | |
| `FoldState` | class | Stable | | 0.5 or before | |
| `FoldingProvider` | fun interface | Stable | | 0.5 or before | |
| `FormattingOptions` | data class | Stable | | §11 | |
| `GoToLineDialog` | fun | Stable | | 0.5 or before | |
| `GutterAnnotationKind` | enum class | Stable | Closed | 0.5 or before | |
| `HoverDoc` | data class | Stable | | 0.5 or before | |
| `HoverDocPopup` | fun | Stable | | 0.5 or before | Deprecated in 0.16 |
| `IncrementalTokenizer` | interface | Stable | | 0.5 or before | |
| `InlayHint` | data class | Stable | | §15 | |
| `InlineCompletion` | data class | Experimental | | §15 | |
| `InlineCompletionProvider` | fun interface | Stable | | §15 | Its method is experimental, the type is not (see above) |
| `JsonEditorStrings` | class | Experimental | | §20 | |
| `KeyChord` | data class | Stable | | §14 | |
| `KeyboardToolbarDefaults` | object | Stable | | 0.5 or before | |
| `KeyboardToolbarItem` | sealed class | Stable | Open | §11 | |
| `KeyboardToolbarPlacement` | enum class | Stable | Closed | 0.5 or before | |
| `KeyboardToolbarRow` | fun | Stable | | 0.5 or before | |
| `KeyboardToolbarStyle` | data class | Stable | | 0.5 or before | |
| `LanguageService` | interface | Stable | | 0.5 or before | |
| `LineChange` | data class | Experimental | | §17 | |
| `LineDiff` | data class | Stable | | 0.5 or before | |
| `LineDiffKind` | enum class | Stable | Open | 0.5 or before | |
| `LineEnding` | enum class | Stable | Closed | §11 | |
| `LineNumberStyle` | enum class | Stable | Closed | §16 | |
| `LinkedEditingRanges` | data class | Stable | | §14 | |
| `LocalCodeFenceTokenizers` | val | Stable | | §15 | |
| `LocalEditorStrings` | val | Stable | | §19 | |
| `LocalEditorTheme` | val | Stable | | 0.5 or before | |
| `LocalEditorTypography` | val | Stable | | 0.5 or before | |
| `Location` | data class | Stable | | 0.5 or before | |
| `NamedTokenType` | data class | Stable | | 0.6 plan §5 | |
| `NoOpFoldingProvider` | val | Stable | | 0.5 or before | |
| `OverviewRulerColors` | data class | Stable | | §14 | |
| `ParameterInformation` | data class | Stable | | 0.5 or before | |
| `PlainTextTokenizer` | object | Stable | | 0.5 or before | |
| `PlatformInfo` | object | Stable | | 0.5 or before | |
| `RenameDialog` | fun | Stable | | 0.5 or before | |
| `RenderWhitespace` | enum class | Stable | Closed | 0.6 plan §5 | |
| `SelectionChangeReason` | enum class | Stable | Open | §11 | |
| `SelectionRange` | data class | Stable | | §14 | |
| `SignatureHelp` | data class | Stable | | 0.5 or before | |
| `SignatureHelpPopup` | fun | Stable | | 0.5 or before | Deprecated in 0.16 |
| `SignatureInformation` | data class | Stable | | 0.5 or before | |
| `SimpleDiffProvider` | object | Stable | | 0.5 or before | |
| `SymbolKind` | enum class | Stable | Open | §14 | |
| `TextDiff` | object | Experimental | | §17 | |
| `TextDiffOptions` | data class | Experimental | | §17 | |
| `TextDiffResult` | data class | Experimental | | §17 | |
| `TextEdit` | data class | Stable | | 0.5 or before | |
| `Token` | data class | Stable | | 0.5 or before | |
| `TokenFontStyle` | data class | Stable | | 0.6 plan §5 | |
| `TokenType` | interface | Stable | | 0.5 or before | |
| `ViewportInfo` | data class | Stable | | §14 | |
| `WrappingIndent` | enum class | Stable | Closed | §16 | |
| `fromColorScheme` | fun | Stable | | §14 | |
| `rememberCodeEditorState` | fun | Stable | | 0.5 or before | |
| `rememberDiffEditorState` | fun | Experimental | | §17 | |

#### `:languages`

| Symbol | Kind | Tier | Open or closed | Added by | Note |
| --- | --- | --- | --- | --- | --- |
| `BaseLanguageService` | abstract class | Internal | | 0.5 or before | |
| `BraceFoldingProvider` | class | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `BuiltInLanguages` | object | Stable | | 0.5 or before | |
| `CssTokenizer` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `DeclarativeGrammar` | class | Stable | | 0.6 plan §5 | |
| `DeclarativeTokenizer` | class | Stable | | 0.6 plan §5 | |
| `FoldingRegionMarkers` | data class | Stable | | §14 | |
| `HtmlLanguageService` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `HtmlTokenizer` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `IndentationFoldingProvider` | class | Stable | | §14 | |
| `JsonLanguageService` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `JsonTokenizer` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `KotlinLanguageService` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `KotlinTokenizer` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `LanguageConfiguration` | data class | Stable | | §15 | Its `IndentAction` is closed |
| `LanguageDefinition` | data class | Stable | | 0.5 or before | |
| `LanguageRegistry` | class | Stable | | 0.5 or before | |
| `MarkdownFoldingProvider` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `MarkdownTokenizer` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `RegexTokenizer` | abstract class | Internal | | 0.5 or before | |
| `TagFoldingProvider` | class | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `TagValidator` | abstract class | Internal | | 0.5 or before | |
| `TomlFoldingProvider` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `TomlLanguageService` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `TomlTokenizer` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `TypeScriptTokenizer` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `XmlLanguageService` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `XmlSchema` | data class | Stable | | §11 | |
| `XmlSchemaLanguageService` | class | Stable | | §11 | |
| `XmlTokenizer` | object | Stable | | 0.5 or before | Moves to `languages.builtin` |
| `withRegionMarkers` | fun | Stable | | §14 | |

#### `:languages-lsp`

| Symbol | Kind | Tier | Open or closed | Added by | Note |
| --- | --- | --- | --- | --- | --- |
| `ChannelLspTransport` | class | Stable | | 0.5 or before | |
| `DefaultClientCapabilities` | val | Stable | | §15 | |
| `LspClient` | class | Stable | | 0.5 or before | |
| `LspClientHost` | interface | Stable | | §15 | |
| `LspCodeAction` | data class | Stable | | 0.5 or before | |
| `LspCodeActionContext` | data class | Stable | | 0.5 or before | |
| `LspCodeActionParams` | data class | Stable | | 0.5 or before | |
| `LspCodeDescription` | data class | Stable | | §11 | |
| `LspCompletionEdit` | data class | Stable | | 0.5 or before | |
| `LspCompletionItem` | data class | Stable | | 0.5 or before | |
| `LspCompletionList` | data class | Stable | | 0.5 or before | |
| `LspDiagnostic` | data class | Stable | | 0.5 or before | |
| `LspDiagnosticRelatedInformation` | data class | Stable | | §11 | |
| `LspDidChangeTextDocumentParams` | data class | Stable | | 0.5 or before | |
| `LspDidCloseTextDocumentParams` | data class | Stable | | 0.5 or before | |
| `LspDidOpenTextDocumentParams` | data class | Stable | | 0.5 or before | |
| `LspDocumentFormattingParams` | data class | Stable | | 0.5 or before | |
| `LspDocumentRangeFormattingParams` | data class | Stable | | 0.5 or before | |
| `LspError` | data class | Internal | | 0.5 or before | The second review |
| `LspFoldingProvider` | class | Stable | | §15 | |
| `LspFormattingOptions` | data class | Stable | | 0.5 or before | |
| `LspHover` | data class | Stable | | 0.5 or before | |
| `LspLanguageService` | class | Stable | | 0.5 or before | `typeDefinition`, `implementation` and `declaration` are experimental |
| `LspLocation` | data class | Stable | | 0.5 or before | |
| `LspLocationLink` | data class | Stable | | 0.5 or before | |
| `LspMarkupContent` | data class | Stable | | 0.5 or before | |
| `LspMessage` | sealed class | Internal | Closed | 0.5 or before | The second review |
| `LspParameterInformation` | data class | Stable | | 0.5 or before | |
| `LspPosition` | data class | Stable | | 0.5 or before | |
| `LspPublishDiagnosticsParams` | data class | Stable | | 0.5 or before | |
| `LspRange` | data class | Stable | | 0.5 or before | |
| `LspReferenceContext` | data class | Stable | | 0.5 or before | |
| `LspReferenceParams` | data class | Stable | | 0.5 or before | |
| `LspRenameParams` | data class | Stable | | 0.5 or before | |
| `LspRenameSupport` | enum class | Stable | Closed | 0.5 or before | |
| `LspRequestException` | class | Stable | | 0.5 or before | |
| `LspSaveReason` | enum class | Stable | Closed | §15 | |
| `LspSignatureHelp` | data class | Stable | | 0.5 or before | |
| `LspSignatureInformation` | data class | Stable | | 0.5 or before | |
| `LspTextDocumentContentChangeEvent` | data class | Stable | | 0.5 or before | |
| `LspTextDocumentIdentifier` | data class | Stable | | 0.5 or before | |
| `LspTextDocumentItem` | data class | Stable | | 0.5 or before | |
| `LspTextDocumentPositionParams` | data class | Stable | | 0.5 or before | |
| `LspTextEdit` | data class | Stable | | 0.5 or before | |
| `LspTransport` | interface | Stable | | 0.5 or before | |
| `LspTransportException` | class | Stable | | 0.5 or before | wasmJs only |
| `LspVersionedTextDocumentIdentifier` | data class | Stable | | 0.5 or before | |
| `LspWorkspaceEdit` | data class | Stable | | 0.5 or before | |
| `StreamLspTransport` | class | Stable | | 0.5 or before | JVM and Android only |
| `WebSocketLspTransport` | class | Stable | | 0.5 or before | |

#### `:editor-web`

| Symbol | Kind | Tier | Open or closed | Added by | Note |
| --- | --- | --- | --- | --- | --- |
| `AardinkDiffHandle` | class | Internal | | §17 | |
| `AardinkEditorHandle` | class | Internal | | 0.5 or before | |
| `AardinkModelHandle` | class | Internal | | §18 | |
| `AardinkWeb` | object | Internal | | 0.5 or before | |
| `WebDiagnostic` | data class | Internal | | 0.5 or before | |
| `WebDocumentSymbol` | data class | Internal | | §14 | |
| `WebEdit` | data class | Internal | | 0.6 plan §5 | |
| `WebEditorOptions` | data class | Internal | | 0.5 or before | |
| `WebLanguageProviders` | class | Internal | | 0.6 plan §5 | |
| `WebPosition` | data class | Internal | | §11 | |
| `WebRange` | data class | Internal | | 0.6 plan §5 | |
| `WebRelatedInformation` | data class | Internal | | §11 | |
| `WebSelection` | data class | Internal | | 0.6 plan §5 | |

## 22. API ledger for 0.17

Drafted on 2026-12-26 from §9.8, against `main` at `v0.16.0`. **Approved 2026-12-26**, as a whole. The spike below answered
first, as 0.9's and 0.12's did (2026-12-26, [report](spikes/0.17-host-surfaces.md)), and what it found is
written into this ledger. Each symbol is named as it is proposed, not as it is. This is the
first ledger held to the policy of §21 and [`API_STABILITY.md`](API_STABILITY.md): it says each new
symbol's tier, and removes only what 0.16 deprecated.

### What §9.8 found in the code

| §9.8 item | As of `v0.16.0` |
| --- | --- |
| Rows between lines | `Injection.rowAbove` (`ui/view/OffsetMap.kt`) adds rows of text to a line's own layout, for code lenses and a diff's rows. Every row is one text line high: `VisualLineMap` counts rows, not pixels. Nothing holds a composable, and nothing has a height of its own |
| Widgets | The editor's own popups are placed at an offset; a host has `contextMenuItems`, `touchMenuItems` and `keyboardToolbarItems`, and no slot for a composable |
| The gutter | `DecorationStyle.gutterColor` draws a bar. `EditorGutterView` has one tap handler, which tells the diff arrow, the fold marker, the problem mark and the line number apart and acts on each itself; the host hears of none |
| Pointer events | `EditorPointerHandler.press` works out what was hit (a pinned line, injected text, a fold's placeholder, an offset) and keeps it to itself. A right click moves the caret, then opens the menu |
| Key events | `EditorController.handleKey`: a chord's second key, tab focus mode, an open popup, the host's `keyBindings`, then the editor's. `EditorKeyBinding` runs an `EditorCommand`; a host cannot see a key that has none |
| Paste | Every paste ends in `EditorController.pasteText`. The host sees a content change of kind `Edit`, which any other edit is too |
| Commands | `EditorCommand` has 59 members and no label. Moving, copying and deleting lines, deleting words, adding a caret above or below, the next occurrence, find next and previous, select all, indent and outdent are `KeyCommand`s in the internal `KeyTable`, so a host can neither run nor rebind them. The web keeps its own English labels by Monaco id (`WebKeybindings.kt`) |
| A palette | None. F1 and Ctrl+Shift+P are unbound. `SymbolPickerCard` is the same list with a filter, for symbols |
| One document, two layouts | `CodeEditorState` makes its own `CodeDocument` and holds, in one class, what belongs to the text (undo, tokens, decorations, hints, listeners) and what belongs to one view (selections, `viewport`, `isFocused`, `pendingNavigation`, `pendingRename`, the position host, the command handler, `readOnly`, ghost text). Diagnostics are on neither: each `CodeEditorLayout` keeps a `DiagnosticsTracker` and asks the language service itself. In Kotlin nothing refuses a second layout: it takes the first one's command handler, and clears it when it goes. The web refuses it (`setModel` throws) |
| Placeholder, read-only message | Neither. A key in a read-only editor does nothing |

### The spike (`docs/spikes/0.17-host-surfaces.md`)

Before approval, internal to `:editor`, with nothing public added:

1. **Height.** Can a row between lines have a height in pixels, the host's or measured, while
   `VisualLineMap` keeps finding a line from a scroll position in the same time, on 100,000 lines with
   5,000 zones?
2. **Scrolling.** What do zones cost a frame, on the JVM and on the web? Only the zones on screen are
   composed. What does a zone that is measured late do to the scroll position?
3. **Focus.** With a text field inside a zone, do keys, the soft keyboard and the screen-reader node go
   to the right one, and does focus come back to the text? The text has one input node, and a zone must
   not be under it.
4. **Two views.** Can `CodeEditorState` be split into what the document owns and what a view owns with no
   change to its public members? Which view's selections does an undo restore?
5. **The web.** Does a DOM node placed over the canvas stay on its line while scrolling, or trail it by a
   frame? Do F1 and Ctrl+Shift+P reach the page in Chrome, Edge, Firefox and Safari?
6. **The bundle.** What the spike's code adds to `aardink-web.wasm` (see "The bundle before 0.17").

All six are answered, and nothing failed: zones may be measured and hold focusable content, and the split
view stays. Not run: a soft keyboard on a device, Firefox, and Safari. What follows is the rule the answers
were held to.

If 1 or 3 fails, zones take a height the host gives in whole rows, or hold no focusable content, and the
ledger says which. If 4 fails, the split view leaves 0.17.

### Choices behind the ledger

| Choice | Proposed | Why |
| --- | --- | --- |
| How 0.17 lands | One `feat/0.17` branch, one PR, as 0.8 to 0.16. The removals are its first unit of work, the spike its second | The removals need no decision: 0.16 announced them |
| Where zones and widgets live | In one holder in `ui/`, `EditorWidgets`, which a host remembers and gives to `CodeEditorLayout(widgets)`. Not on `CodeEditorState` | `core/` has no composables, and two layouts of one document may show different widgets |
| Their place | An offset, moved with each `DocumentChange` as a decoration's is. A zone is on the line its offset is on; a zone or widget whose text is deleted stays where that text was. `loadText` drops it, as it does a decoration. Text inserted right at its offset leaves it, except at the start of a line (spike) | One rule for everything a host puts on the text |
| A zone's height | The host's in dp, or measured when it gives none | §9.8. Measured stays: it cost nothing the spike could measure |
| What a zone costs | A zone off screen is not composed. Its state is the host's to keep, as a `LazyColumn` item's is | The rendering rules (`AGENTS.md`) |
| The gutter's glyphs | A field of `DecorationStyle`, a painter with a tint and a description, in a lane that is there only while a decoration has one | A breakpoint moves with its line already, if it is a decoration |
| Gutter clicks | One callback with the line and which part was hit. It returns whether the host took the click; if not, the editor does what it does today | A line number that sets a breakpoint must not also select the line |
| Pointer events | One callback for press, move, leave and context menu, with a target. It returns whether the host took the event | One place to look. A sealed target, open, so that 0.18 can add to it |
| What a move event costs | Hit testing for a move runs only when a host listens, and at most once a frame | The mouse moves more often than keys are pressed |
| Key events | A callback with Compose's `KeyEvent`, before a chord, a popup or a binding; true takes the key. Text from a soft keyboard is not a key and does not come here | "A key event the host sees before the bindings and can take" (§9.8) |
| Paste | A callback after the paste, with the text and the ranges it landed in, one for each caret. It cannot refuse or change the text | Monaco's `onDidPaste`. Changing what is pasted is another feature |
| Commands that are keys only | They become `EditorCommand`s, and their keys move from `KeyTable` to `EditorKeyBindings.Default`, so a host can rebind them. Tab, Shift+Tab, Enter, Escape, the clipboard and caret movement stay fixed | Their keys do not change. Tab means too many things to be one binding |
| Beyond §9.8's list | `AddNextOccurrence`, `FindNext` and `FindPrevious` become commands too | A palette without them would have gaps a user notices |
| A command's label | `EditorStrings.commandLabel(command)`, over one property for each label. Null for a command that needs an argument a palette cannot ask for (`InsertSnippet`, `ScrollTo`, `Reveal`, `ScrollLines`, `FoldLevel`) | The JSON form and the languages work on properties. The web's labels come from the same table and stop being English only |
| The palette | `EditorCommand.ShowCommandPalette`, on F1 and Ctrl/Cmd+Shift+P. It lists what can run now, with its key, filtered with `CompletionFilter` in a card like `SymbolPickerCard`. A host's own entries are `EditorMenuItem`s, as in the menus; on the web, the actions of `addAction` | The pieces exist |
| The split view's shape | `CodeEditorState.createView()` gives another `CodeEditorState` over the same document. Text, undo history, tokens, decorations and content listeners are shared, and so are diagnostics, which move from the layout to the document so that two views do not ask the service twice; selections, viewport, focus, navigation, ghost text and view state are its own | `CodeEditorLayout(state)` and all that takes a state work on it unchanged. A new type would need a second layout function |
| A view's end | `CodeEditorState.closeView()`, for a state from `createView()`; on any other it does nothing | The document moves its views' selections, so it holds them: without an end, a dropped view stays as long as the document (spike) |
| What stays each view's | Inlay hints, asked for about the lines on its screen, and the occurrences of its caret, which leave the document's decorations | Shared, the last view to ask wins in both (spike) |
| Undo in a split view | One history. Undo in either view undoes the last edit, wherever it was made, and places the selections in the view that asked | Monaco's |
| A language server and a split view | `LspLanguageService` stays attached to one of the states, and follows edits made in either | One document is opened once |
| `placeholder` | `EditorOptions.placeholder`, drawn over the empty text, not injected into it | It must not be selected, copied or read as the text |
| A refused key | A message at the caret when typing, deleting or pasting is refused, from `EditorOptions.readOnlyMessage` or else `EditorStrings`. Announced in the screen-reader mode. Movement and copying show nothing | Monaco's `readOnlyMessage` |
| Tiers | Experimental: what makes a zone or a widget, and `createView`. Everything else is stable | §9.9 builds on the first with DOM nodes, and `createView` has no user yet |
| `EditorWidgets` itself | The type is not marked; its members are | A stable function must not take a marked type, or every caller of `CodeEditorLayout` has to opt in (§21.1, `InlineCompletionProvider`) |

### `:editor`, new

| Symbol | Tier | Item |
| --- | --- | --- |
| `class EditorWidgets`, `rememberEditorWidgets()` | Stable; the members below are not | §9.8 view zones |
| `EditorWidgets.addViewZone(offset, above, height, content)`, `addContentWidget(offset, placement, content)`, `addOverlayWidget(corner, content)`, each returning a handle with `remove()` | Experimental | §9.8 view zones, widgets |
| `CodeEditorLayout(widgets)`, a parameter at the end, null by default | Stable | §9.8 view zones |
| `data class GutterGlyph(painter, tint, contentDescription)` and `DecorationStyle.gutterGlyph` | Stable | §9.8 gutter |
| `enum class GutterPart { Glyph, LineNumber, FoldMarker, Annotation }`, open; `CodeEditorLayout(onGutterClick)` | Stable | §9.8 gutter |
| `data class EditorPointerEvent(kind, target, position, …)`; `sealed class EditorPointerTarget` (`Text`, `Gutter`, `Decoration`, `Widget`, `None`), open; `CodeEditorLayout(onPointerEvent)` | Stable | §9.8 events |
| `CodeEditorLayout(onEditorKeyEvent)` | Stable | §9.8 events |
| `data class PasteEvent(text, ranges)`; `CodeEditorLayout(onPaste)` | Stable | §9.8 events |
| `EditorCommand.MoveLines(down)`, `CopyLines(down)`, `DeleteLines`, `DeleteWord(forward)`, `AddCursor(below)`, `AddNextOccurrence`, `SelectAll`, `Indent`, `Outdent`, `FindNext`, `FindPrevious`, `ShowCommandPalette` | Stable | §9.8 palette |
| `EditorStrings.commandLabel(command)`, a property for each label, the palette's own strings and the read-only message, in every language the editor ships and in `docs/i18n/en-US.json` | Stable | §9.8 palette |
| `CodeEditorLayout(commandPaletteItems)` | Stable | §9.8 palette |
| `CodeEditorState.createView()`, `closeView()` | Experimental | §9.8 split view |
| `EditorOptions.placeholder`, `EditorOptions.readOnlyMessage` | Stable | §9.8 empty and read-only |

### `:languages` and `:languages-lsp`, new

| Symbol | Item |
| --- | --- |
| No new symbol | |

### `:editor-web` and the npm package, new

The Kotlin side is `@InternalAardinkApi` (§21.1). In `index.d.ts`:

| Symbol | Tier | Item |
| --- | --- | --- |
| `AardinkEditor.changeViewZones`, `addContentWidget`, `layoutContentWidget`, `removeContentWidget`, `addOverlayWidget`, `removeOverlayWidget` | `@experimental` | §9.8 web |
| `addGlyphMarginWidget`, `removeGlyphMarginWidget`; the options `glyphMargin` and a decoration's `glyphMarginClassName`, as a DOM node on its line (spike) | `@experimental` | §9.8 web |
| `onMouseDown`, `onMouseMove`, `onMouseLeave`, `onContextMenu`, `onKeyDown`, `onKeyUp`, `onDidPaste`, each returning `{ dispose() }`; `getTargetAtClientPoint` | Stable | §9.8 web |
| `trigger` ids: `editor.action.quickCommand`, and Monaco's for each new command | Stable | §9.8 web |
| Options `placeholder`, `readOnlyMessage` | Stable | §9.8 web |
| `setModel` and `createEditor` take a model that another editor shows | Stable | §9.8 split view |

### Breaking

| Symbol | Change | Item |
| --- | --- | --- |
| `HoverDocPopup`, `SignatureHelpPopup`, `CodeActionMenu`, `EditorAttributionBadge` | Removed, after their deprecation in 0.16. A host that shows one copies it | §21.1 second review |
| The 17 aliases under `com.aardarch.aardink.languages.internal` | Removed, after their deprecation in 0.16. Import from `languages.builtin` | §21 |
| F1, Ctrl/Cmd+Shift+P | Bound, where a host or the browser had them | §9.8 palette |
| `EditorKeyBindings.Default` | Lists the keys that moved from the fixed table. No key changes what it does | §9.8 palette |
| `setModel` on the web, with a model another editor shows | Shows it, where it threw | §9.8 split view |
| A refused key in a read-only editor | Shows a message, where nothing happened | §9.8 empty and read-only |
| Nothing else is meant to break | `CodeEditorLayout`, `EditorOptions` and `DecorationStyle` gain parameters with defaults, and `EditorCommand` gains members: growth the policy allows, listed in the migration guide | |

### Not in 0.17

- Monaco's classes and enums for the events' data (`KeyCode`, `MouseTargetType` as an enum, `Range`):
  0.18 (§9.9).
- Refusing or rewriting a paste, and drop events.
- A palette over files or symbols, prefixes such as `>` and `@`, and a history of recent commands.
- Zones and widgets in the diff editor, unless they work there with no work of their own.
- Two views of one document in two windows or processes.
- Peek views: 0.20 (§9.11), which may build on zones.

### If the wave overruns

In this order, each to the next minor: overlay widgets, the split view, the paste event. The removals,
view zones, content widgets, the gutter, pointer and key events and the palette are the release.

### Notes for the build

- The removals take their tests with them: two in `MarkdownDocUiTest`, and the badge's mark in
  `EditorStringsTest`'s list of allowed literals. `AGENTS.md`'s line on the aliases goes too.
- `checkAbiAgainstRelease` compares with `v0.16.0`, the first release with tiers. It must accept the
  removals because they were deprecated there, and nothing else as gone.
- `EditorKeyBindingsTableTest` pins the key table: its diff is the list of keys that moved, plus the two
  that are new.
- A test fails when an `EditorCommand` has no label and is not on the short list of those without one.
- New strings in Brazilian Portuguese and Swedish are translated in the branch, and the changelog says
  which no native speaker has read.
- Roborazzi scenes for a zone, a content widget, a glyph and the palette; `perf.mjs --zones --gate` in CI
  at the plain run's limits, and zones in `:editor:jvmPerfTest`.
- `:sample`, `:sample-desktop` and `:sample-web` each show a zone and a split view.
- `docs/MIGRATION_0.17.md` is written as built, and README's "Upgrading?" note gains it. The ABI dumps,
  `index.d.ts`, `ExportsTemplate.kt` and `:sample-web`'s `Exports.kt` stay in step.

### As built

The work follows the ledger, with these differences and additions.

| Ledger | Built | Why |
| --- | --- | --- |
| "a handle with `remove()`" | `class EditorWidget`. `addContentWidget`'s placement is `enum class ContentWidgetPlacement`, and `EditorPointerEvent.kind` is a nested `enum class Kind` | The ledger left the three types without a name |
| `EditorWidgets` | Also has members for `:editor-web`, all `@InternalAardinkApi`: `keepsGlyphLane`, `onPlaced`, `targetAt`, `textArea`, `lineTops` and `textHasKeys` | The web places DOM elements where the editor puts its lines, and the two are separate modules |
| Not in the ledger | `CodeEditorState.leaveByTab()`, `@InternalAardinkApi`, for `:editor-web` | On the web, Compose keeps Tab from the browser, so the bridge moves the focus, and has to know whether tab focus mode is on |
| `glyphMargin` | Off by default, where Monaco's is on | The lane is there while a glyph is, as in Kotlin |
| `onMouseDown`, `onKeyDown` and the others | DOM listeners that run before Compose's. `preventDefault()` keeps the event from the editor, where Monaco's goes on. A diff editor's sides call no mouse listeners | It is the web's counterpart of returning true |
| `onKeyDown` | Not called for keys typed in the palette, the pickers, the rename dialog or a menu | They hold the keys, not the text |
| Web labels | From `EditorStrings.commandLabel`, in the editor's `locale`. Nine ids read differently in English | One table for the palette and `getAction` |
| Ctrl/Cmd+D | Always the editor's, also with nothing to add | A binding takes its key. The browser's bookmark dialog no longer opens |
| `restoreViewState`, Page Up, Page Down | Work in pixels when there are zones | The spike's list |

What stays limited, each found while building:

- The minimap's slider counts rows, so tall zones put it slightly off.
- Typing in a zone that is scrolled away does not scroll back to it, and only Tab in tab focus mode moves the
  focus from the text into a zone.
- An editor as tall as its text counts a zone at its estimate until it is measured.
- Edits made while no layout shows the document are not followed by its zones and widgets.
- The diff editor takes no widgets.
- On the web, the page's elements cover what the editor draws on its canvas: the completion list, the hover
  card and the menus.
- On the web, Escape does not close the right-click menu when the text did not have the focus before the
  right click. It is not new in 0.17.

`perf.mjs --zones` with 250 zones is level with the plain run on the dev machine: key to idle p95 19.6 ms against
19.9, and scroll frame p95 18.1 ms in both. On the JVM, key to idle p95 is 10.4 ms with zones and 12.9 without.

The bundle: `aardink-web.wasm` is 1,937,011 bytes gzipped, 2.75 % over 0.16.0's and 14,170 over the ceiling. The
owner accepted that on 2026-12-27, and it is recorded in `tools/vite-smoke/bundle-size.json`: the new ceiling is
1,975,751.

### The bundle before 0.17

As `v0.16.0`'s release commit recorded it (`tools/vite-smoke/bundle-size.json`), against 0.15.0's:

| File | Gzipped, 0.15.0 | Gzipped, 0.16.0 | Change | Gated |
| --- | --- | --- | --- | --- |
| `aardink-web.wasm` | 1,885,079 | 1,885,139 | +60 bytes | Yes; new ceiling 1,922,841 |
| `skiko.wasm` | 3,063,455 | 3,063,455 | | Yes; ceiling 3,124,724 |
| `skiko.mjs` | 82,030 | 82,030 | | No |
| `aardink-web.import-object.mjs` | 10,890 | 10,890 | | No |
| `js-skiko-reexport-symbols.mjs` | 9,248 | 9,248 | | No |
| `aardink-web.mjs` | 1,096 | 1,096 | | No |
| `aardink-web.js-builtins.mjs` | 607 | 607 | | No |
| All | 5,052,405 | 5,052,465 | +60 bytes | |

- 0.17 has 37,702 bytes gzipped before its gate fails, and may well need more: 0.9, the last version to
  change line layout, added about 145 KB, the language server bridge among it. 0.15 needed 18,995.
- The spike added 5,811 bytes, which leaves 31,891.
- So the size is measured after the spike and after each unit of work. Going over the ceiling is a decision
  made with the approval of this ledger, with the number in it, and not a `--record` in passing.

## 13. Verification

- **Per PR:** `pwsh ./scripts/pre-push.ps1 -NoFix`, CI green on `main` before the next merge, the
  current version's ledger line approved, ABI dumps updated. A version built on one branch, as 0.8
  and 0.9 are, runs the same check after each unit of work, before the next starts.
- **Performance:** `node tools/vite-smoke/perf.mjs --gate` on every PR; the results go in the PR
  description. From 0.10, the JVM and Android gates too.
- **Behaviour:** `commonTest` on JVM and wasm, the Compose UI tests, the Robolectric
  `InputConnection` test, the Vite smoke test. Each new `LanguageService` method gets a built-in
  implementation with a test and a web provider with a smoke test.
- **Pixels:** Roborazzi, with a scene for every new piece of chrome (tooltip, peek, ruler,
  swatches, guides).
