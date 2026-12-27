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

# Using Aardink in a web app

Aardink runs in the browser as Kotlin/Wasm through Compose Multiplatform. This page covers the
Kotlin side (`com.aardarch:aardink-editor-web`), turning it into an npm package, using that
package from a Vite app, and what the browser verification checklist found.

**Before adopting it, read [Known limitations](#known-limitations).**

> Compose Multiplatform for the web is **Beta**. Expect the rendering layer underneath Aardink
> to change between Compose releases.

## How the pieces fit

```text
your web app (Svelte/React/...)  ── calls ──▶  your JS exports  (aardinkCreate, aardinkSetValue, ...)
                                                     │  your wasmJs module: binaries.executable()
                                                     ▼
                                          AardinkWeb (com.aardarch:aardink-editor-web)
                                                     │
                                          CodeEditorLayout + languages (:editor, :languages)
```

There are two ways in:

- **Use the ready-built package.** `pnpm add @aardarch/aardink-web` installs `:sample-web`'s
  build from [npmjs.com](https://www.npmjs.com/package/@aardarch/aardink-web), published with
  every Aardink version from GitHub Actions with npm provenance; pre-releases go to the `next`
  tag (`pnpm add @aardarch/aardink-web@next`). It has the built-in languages and themes
  and the Monaco-shaped API below, and needs no Gradle or JDK. A language of your own can be
  registered from JavaScript as a Monarch grammar, with completions, hover and diagnostics
  answered by your own functions, and a theme as Monaco's `defineTheme` data; see
  [Your own languages and themes](#your-own-languages-and-themes). Start with
  [Building an npm package](#building-an-npm-package) for the API and
  [Vite](#vite) for the bundler set-up; skip the Gradle parts.
- **Build your own executable** when you need a grammar or language service written in Kotlin: a small Gradle wasmJs module that depends on `aardink-editor-web`, adds your
  languages and themes, and declares the `@JsExport` functions your page calls. That is what lets
  a product ship its own grammar without Aardink knowing about it. `:sample-web` in this
  repository is exactly such a module, and it is the one to copy.

## The Kotlin API: `AardinkWeb`

| Function | Does |
| --- | --- |
| `mount(containerId, initialText, options, registry, themes)` | Renders an editor into the element with that id (it fills the element) and returns a handle. |
| `getValue` / `setValue` | Read or replace the whole text. `setValue` clears undo history, like Monaco's, and keeps the text exactly as given (CR LF included). |
| `replaceValue(text)` | Replaces the whole text as one undo step that keeps the history, unlike `setValue`: for a rewrite the user can undo, such as an assistant's. Only what differs changes (lines compared, then characters), so carets, folds and diagnostics in unchanged text stay put. Reported as an `"edit"`; `undo` brings the old text back and `getAlternativeVersionId` its value then. Works in a read-only editor, as `setValue` does. Returns whether the text changed. |
| `executeEdits(edits, endSelections)` / `executeEditsJson` | Monaco's `executeEdits`: `WebEdit`s (`{ range, text }`, a 1-based, end-exclusive `WebRange`) applied as one undo step that keeps the history, each reduced to what it really changes. The selections are `endSelections` when given (positions in the text after the edits, as Monaco's `endCursorState`), else carried through the edits. `false` in a read-only editor, as in Monaco; edits that overlap throw. |
| `updateOptions(options)` / `patchOptions(json)` / `currentOptions` | Replace all options, or apply only the JSON keys given (Monaco's `updateOptions(partial)`). |
| `onChange(callback)` | Full text after each change, typed or programmatic; at most once per frame. One listener; `null` removes it. |
| `onContentChange(callback)` | Like `onChange`, with the text's version, what the change was (`"edit"`, `"undo"`, `"redo"` or `"flush"`) and the changes since the last call as JSON, in Monaco's `IModelContentChange` shape (`{ range, rangeOffset, rangeLength, text }`), each in the text the ones before it left. |
| `onCursorChange(callback)` | 1-based line and column. |
| `onSelectionChange(callback)` | Every change to the selections, as JSON `{ selections, reason, source }`: `reason` is `keyboard`, `pointer`, `edit`, `undo`, `redo`, `flush` or `api`, `source` Monaco's. |
| `onFocusChange(callback)` | `true` when the text gains the keyboard focus, `false` when it loses it. |
| `onOpenLink(callback)` | Every link opened in the editor, whatever its scheme; see [Links](#links). One listener; `null` removes it, and `http` and `https` links then open in a new tab. |
| `getPosition` / `setPosition(line, column)` | The primary caret, 1-based; `setPosition` places one caret without scrolling. |
| `revealLine(line, center)` / `revealPosition(line, column, center)` | Scroll a place into view, to the middle with `center`, without moving the caret. |
| `trigger(actionId, payloadJson)` / `canTrigger` / `actionLabel` | Monaco's `trigger`: an action the host added, or one of the editor's own by Monaco's id (`editor.action.formatDocument`, `editor.action.marker.next`, `editor.foldLevel2`, `editor.action.insertSnippet` with `{ snippet }`, ...). |
| `addCommand(keybinding, run)` / `addAction(id, label, keybindings, inContextMenu, run)` / `removeAction` | Monaco's `addCommand` and `addAction`: keys (`"CtrlCmd+S"`, `"Shift+F8"`, or Monaco's `KeyMod \| KeyCode` number) that run a host function ahead of the editor's own binding, and actions that `trigger` runs, with keys, a command palette entry and a right-click menu entry. |
| `addViewZone` / `layoutViewZone` / `removeViewZone`, `setContentWidget` / `removeContentWidget`, `setOverlayWidget` / `removeOverlayWidget`, `setGlyphMarginWidget` / `removeGlyphMarginWidget` | The page's own elements in and over the text; see [Your own elements in the editor](#your-own-elements-in-the-editor). |
| `targetAtJson(x, y)` | What is at a point of the editor, as Monaco's `IMouseTarget`. The npm package's mouse events are made from it. |
| `onDidPaste(callback)` | `{ text, ranges }` as JSON after each paste. One listener; `null` removes it. |
| `setDiagnostics(list)` / `setDiagnosticsJson(json)` | Squiggles and gutter markers, in Monaco-marker shape: 1-based lines and columns, `endColumn` exclusive. They replace the language's own diagnostics, which show until then; `null` (`"null"` in JSON) goes back to those. Either way they move with the text as it is edited. |
| `onDiagnosticsChange(callback)` | The language's own diagnostics, as a JSON array in the same shape, each time they are collected: 500 ms after the editor appears, after each pause in typing, and on `revalidate`. Not called while the host's list is shown. One listener; `null` removes it. |
| `revalidate` | Collects the language's own diagnostics again at once, without an edit: for when what they depend on outside the text has changed. They reach `onDiagnosticsChange`. Nothing happens while the host's list is shown. |
| `navigateTo(line, column)` | Scroll to and place the caret at a 1-based position, clamped to the document. |
| `showFind`, `undo`, `redo` | As named. `showFind` moves the keyboard focus to the find field. `undo`/`redo` return whether anything changed. |
| `canUndo`, `canRedo`, `pushUndoStop`, `getAlternativeVersionId` | Monaco's undo surface. Keep the alternative version id when saving: the text is unsaved while it differs, and undo brings it back. |
| `getSelections` / `setSelections` (and `…Json`) | Every selection in Monaco's `Selection` shape, the primary one first. |
| `setBaseline(text)` | The text the gutter's diff lane compares with, typically what was last saved; `""` turns it off. |
| `format(then)` | The language's formatter, as one undo step changing only what differs; `then` gets whether anything changed. |
| `focus` | Moves the keyboard focus to the editor. |
| `tokenize(languageId, text)` | For debugging a grammar: the tokens per line as JSON, in the shape of Monaco's `tokenize`. A grammar's comments and strings, being the editor's own, come back as `comment` and `string`, and the built-in languages' tokens under Monaco's standard names. |
| `dispose` / `isDisposed` | Stop the editor's work and take its element out of the container (the editor mounts into an element of its own inside it). Idempotent. The container itself is left for you to remove or reuse. The editor's memory is released entirely (W-1). |
| `preloadFont()` | Starts fetching the bundled font, so the first editor shows in it at once; `preloadAardink()` in the npm package calls it. |
| `registerLanguage(definitionJson, providers)` | Adds a language highlighted by a `DeclarativeGrammar` (a Monarch subset); `extends` takes a built-in language's service and folding, `inheritCompletions: false` leaves out its completions, `triggerCharacters` open the completion list, `schema` (an `XmlSchema` as JSON) gives an XML dialect completions, hover and checks from its vocabulary, and `configuration` (VS Code's `language-configuration.json`) gives it closing pairs, surrounding and Enter indentation. `WebLanguageProviders` answers completions (`{ suggestions, incomplete: false }` to be asked once per word), hover, diagnostics, document symbols, colours, inlay hints and code lenses as JSON, and runs a lens's command. Editors mounted with the default registry see it. |
| `registerLanguage(definitionJson, dispatcher)` | The same with one function answering for every provider, as the [export template](#the-export-template) has it. |
| `connectLanguageServer(url, languageId)` | Has the language server at a WebSocket URL follow every editor of a language; see [Language servers](#language-servers). Returns a `DisposableHandle`. |
| `registerInlineCompletionsProvider(languageId, provider)` | Ghost text from `provider(text, line, column)`, answering Monaco's `{ items }` as JSON, in every editor of a language; see [Inline completions](#inline-completions). Returns a `DisposableHandle`. |
| `getDocumentSymbolsJson`, `getSymbolPathAtJson`, `setDecorationsJson`, `getDecorationRangesJson`, `setDiagnosticsForOwner`, `getVisibleRangesJson`, `getScrollTop`, `setScrollTop`, `getScrollHeight`, `onScrollChange`, `layout` | The Kotlin side of the npm package's symbols, decorations, owners' markers and scrolling, in Monaco's shapes. |
| `createModel(text, languageId, uri)`, `modelByUri`, `models`, `disposeModel`, `getModelValue`, `setModelValue`, `setModelLanguage`, `setModelMarkersJson`, `onDidChangeModelContent`, `onWillDisposeModel`, `onDidCreateModel` | Models apart from editors, as Monaco's; see [Models](#models). An `AardinkModelHandle` has its `uri` and `id`. |
| `mount(containerId, model, options)`, `editorModel`, `setEditorModel`, `onDidChangeModel`, `saveViewStateJson`, `restoreViewStateJson`, `diffSetModels`, `onOpenEditor` | An editor showing a model (or none, for `null`), switching models, its view state, and the hook a place in another file goes to. |
| `registerTheme(name, themeJson)` | Adds a theme from VS Code theme JSON; its `tokenColors` scopes also colour grammars' token names by dotted prefix. |
| `setResourceUrl(path, url)` | Fetch a bundled resource (e.g. `BUNDLED_FONT_PATH`) from a URL of your choosing; see [Fonts](#fonts). |

`WebEditorOptions` fields: `language`, `theme`, `fontSize`, `wordWrap`, `readOnly`,
`showGutter`, `showLineNumbers`, `showFoldMarkers`, `minimap`, `stickyScroll`,
`bracketPairColorization`, `highlightCurrentLine`, `tabSize`, `insertSpaces`, `renderWhitespace`,
`quickSuggestions`, `overviewRuler`, `occurrencesHighlight`, `linkedEditing`, `colorDecorators`,
`breadcrumbs`, `fontLigatures`, `semanticHighlighting`, `inlayHints`, `codeLens`, `formatOnType`,
`lineNumbers`, `rulers`, `indentGuides`, `bracketPairGuides`, `cursorStyle`, `cursorBlinking`,
`smoothScrolling`, `scrollBeyondLastLine`, `wrappingIndent`, `wordWrapColumn`,
`cursorSurroundingLines`, `dragAndDrop`, `fontFamily`, `hoverDelay`, `hoverHidingDelay`,
`accessibilitySupport`, `tabFocusMode`, `ariaLabel`, `locale`. An unknown `language` falls back to plain
text and an unknown `theme` to `vscode-dark`. Built-in theme keys are in
`AardinkWeb.builtInThemes`. Changing `language` keeps the text, the selection and the undo history.

Typed and pasted text gets the document's line endings: those of the text's first line break
when it was set (a CR LF file stays CR LF), LF otherwise. Text a host passes to `setValue` is
kept verbatim.

## The export template

Copy
[`editor-web/src/wasmJsTest/kotlin/com/aardarch/aardink/web/ExportsTemplate.kt`](../editor-web/src/wasmJsTest/kotlin/com/aardarch/aardink/web/ExportsTemplate.kt)
into your executable module, change its package, and fill in its three marked places: your
language registry, your themes and your version string. It lives in Aardink's test sources
so every Aardink build proves it still compiles, and `ExportsTemplateTest` exercises it.
`:sample-web`'s `Exports.kt` is the running copy, and `:sample-web:verifyExportsMatchTemplate`
fails the build if the two ever export different functions. The template is not duplicated here
because a copy in a document would drift.

Editors, language server connections and inline completion providers cross the JS boundary as integer
ids. Every export is
prefixed `aardink` so it cannot collide with your module's own exports.

`aardinkRegisterLanguage` takes one dispatcher for all of a language's providers: a function of
`(method, text, argsJson)` answering with JSON through a Promise, or null for nothing. `method` is a
member of `WebLanguageProviders` (`completions`, `hover`, `diagnostics`, `documentSymbols`,
`documentColors`, `inlayHints`, `codeLenses`, `runCodeLensCommand`), and `argsJson` the provider's
other arguments as a JSON array: `[line, column]`, 1-based, for `completions` and `hover`, `[range]`,
Monaco's `IRange`, for `inlayHints`, `[id, args]` for `runCodeLensCommand`, whose `text` is empty and
whose answer is not read, and `[]` for the rest. An editor's providers get one more element last,
`{ "aardinkModel": uri }`, naming the model asked about; the npm package turns it into the model.
Answer null to a name you do not know.
That means no provider, and it is how a later version adds one with no change to your copy.

> With Kotlin 2.4.20, `@JsExport` functions declared in a *dependency* klib do end up in the
> consuming executable's exports. The template stays the recommended route anyway, because only
> your module knows your registry and themes.

## Building an npm package

`:sample-web` is the reference for this step; copy its `npmPackage` Gradle task and `src/npm/`
folder into your own module.

```pwsh
./gradlew :sample-web:npmPackage     # → sample-web/build/npm, the @aardarch/aardink-web package
```

The package contains the raw ES modules (`kotlin/aardink-web.mjs` and friends), both `.wasm`
files, Skiko and the bundled font. It also holds `index.js` and `index.d.ts`, which wrap the
integer-handle exports in a Monaco-shaped API:

```ts
import { createEditor } from '@aardarch/aardink-web';

const editor = await createEditor(container, (text) => save(text), {
  value: source, language: 'xml', theme: 'vscode-dark', wordWrap: 'on',
});
editor.updateOptions({ readOnly: true });
editor.setDiagnostics([{ line: 3, startColumn: 5, endColumn: 9, message: 'Unknown tag', severity: 'error' }]);
const stop = editor.onDidChangeCursor((line, column) => status(line, column));
const off = editor.onDidChangeDiagnostics((markers) => showProblems(markers));
editor.dispose();
```

`createEditor` is async: the first call loads the WebAssembly module, and `preloadAardink()` starts
that early. As recorded for 0.17 in
`tools/vite-smoke/bundle-size.json`:

| File | Raw | gzip | Brotli |
| --- | --- | --- | --- |
| `aardink-web.wasm` | 6.2 MB | 1.9 MB | 1.4 MB |
| `skiko.wasm` | 7.4 MB | 3.1 MB | 2.4 MB |
| Everything the package loads | 14.4 MB | 5.1 MB | 3.9 MB |

**Serve `.wasm` with Brotli** where the server or CDN can: it is 24% smaller than gzip for the
whole bundle (1.2 MB less), and browsers take it as they take gzip. Skiko is a prebuilt binary
with no size options in this Compose release; `wasm-opt -Oz` over it saves 1% gzipped, which
is not worth a build step of its own, and it carries no debug sections to strip.
`aardink-web.wasm` has been through binaryen already, in Kotlin's production build. CI fails when
either file grows more than 2% past the gzipped size recorded in
`tools/vite-smoke/bundle-size.json` (`node bundle-size.mjs`, and `--record` for a change meant to
grow it).

The bundled font is fetched only by an editor that shows in it (or by `preloadAardink()`), so a
page whose `fontFamily` names a registered font never downloads it. In 0.9 `aardink-web.wasm` grew
486 KB (9.6%) over 0.8.0, 145 KB gzipped, for every page whether or not it uses what 0.9 added; 222
KB of that, 63 KB gzipped, is `connectLanguageServer` and the language server bridge behind it. The package
depends on `@js-joda/core`, which Compose's date/time support imports. Its dependency list is copied
from the one Kotlin generates for the module, so it stays accurate.

### Vite

```js
// vite.config.js
export default defineConfig({
  // The dev-server pre-bundler rewrites the package into .vite/deps, which breaks the relative
  // new URL('./x.wasm', import.meta.url) references the loader relies on.
  optimizeDeps: { exclude: ['@aardarch/aardink-web'] },
  build: {
    target: 'es2022',
    chunkSizeWarningLimit: 3500,
    rolldownOptions: {
      // Skiko's Emscripten loader evals the JavaScript of Skiko extensions; Aardink loads none.
      onLog(level, log, handler) {
        if (log.code === 'EVAL' && log.id?.endsWith('/@aardarch/aardink-web/kotlin/skiko.mjs')) return;
        handler(level, log);
      },
    },
  },
});
```

`vite build` emits both `.wasm` files and the font as hashed assets. Without the `onLog` filter,
Vite 8 warns twice about a
direct `eval` in `skiko.mjs`. That code is in Emscripten's loader for Skiko extensions, which
Aardink does not use; the filter drops only those two warnings. [`tools/vite-smoke/`](../tools/vite-smoke/) is a complete,
minimal example. CI runs it on every change: `pnpm smoke` builds it and drives it in headless
Chrome, failing on any failed check or failed request.

### Your own languages and themes

```ts
import { createEditor, defineTheme, registerLanguage } from '@aardarch/aardink-web';

await registerLanguage(
  {
    id: 'mylang',
    extends: 'xml', // XML's completions, diagnostics and folding too
    grammar: {
      tokenPostfix: '.mylang',
      tokenizer: {
        root: [
          [/<\/?(layer|text)\b/, 'tag'],
          [/[a-z-]+(?==)/, 'attribute.name'],
          [/"[^"]*"/, 'attribute.value'],
        ],
      },
    },
    comments: { blockComment: ['<!--', '-->'] },
  },
  {
    triggerCharacters: ['{', '|', '@'], // besides XML's < / space : " =
    provideCompletionItems: (text, line, column) => [{ label: 'layer', kind: 'element' }],
    provideHover: (text, line, column) => ({ title: 'layer', contents: 'A group of elements.', example: '<layer>…</layer>' }),
    provideDiagnostics: async (text) => validate(text), // AardinkDiagnostic[]
  },
);
await defineTheme('mylang-dark', {
  base: 'vs-dark',
  inherit: true,
  rules: [{ token: 'tag.mylang', foreground: 'c586c0' }],
});
const editor = await createEditor(container, save, { language: 'mylang', theme: 'mylang-dark' });
```

- **Grammars** are a subset of Monaco's Monarch: states, rules of `[regex, action, next?]`,
  `cases`, capture groups (each with a token name, `{ token, next }` or `cases` of its own),
  `include`, `@rematch`, `switchTo`, `goBack`, `@brackets` with a top-level `brackets`,
  `defaultToken`, `ignoreCase`, `tokenPostfix` and `@name` regex attributes, each a group of its
  own as in Monarch, in rules and in `~` guards. A `cases` guard is
  `@default`, `@eos`, or a test as in Monarch: a subject of `$#` (the match, the default) or `$S0`,
  `$S1` and so on (the state's name and its dotted parts), then `@array`, `~regex`, `==text` or
  their opposites `!@`, `!~` and `!=`, so `$#==$S2` closes on the text that opened. `next` and
  `switchTo` can use `$#` and `$Sn` as well, as in `@string.$#`; if the grammar has no state of
  that name the stack stays as it is. `log` is accepted and ignored. A top-level `brackets` is
  checked only when an action uses `@brackets`; otherwise it is an ordinary string or array.
  Refused when the language is registered: lookbehind, because Kotlin/wasm's regex engine runs it
  at every position, and `$` in a token name, because names are fixed when the grammar is read.
  Choose between fixed names with `cases` where a Monaco grammar has `string.$S2`. `goBack` is
  refused in a capture group's action, and never goes back further than the match began.
  `nextEmbedded` hands the text to the grammar of the language registered with that id, before or
  after this one, until a rule of the state with `nextEmbedded: '@pop'` matches. With no such
  language the text stays on this grammar's rules, and a built-in language, having no grammar,
  cannot be embedded. Each grammar's tokens carry its own `tokenPostfix`. Not supported:
  `$1`-style capture groups in guards, `next` and `nextEmbedded`, and `$Sn` in a rule's regex,
  which stay literal text. The grammar highlights a line at a time, so an edit
  rescans only until the lines below are back in the state they were in.
- **Colours and font styles** follow token names by dotted prefix, as in Monaco: `tag.mylang`
  takes the theme's `tag.mylang` rule, else its `tag` rule, else the built-in themes' colour for
  Monaco's standard names (`keyword`, `tag`, `attribute.name`, `number`, `delimiter`, ...). A
  name with a `comment` or `string` part (`comment.doc`, `string.format`) is a comment or a string
  to the editor, as in Monaco: no bracket colours or matching inside it.
- **Providers** get the whole text and a 1-based position and may answer at once or with a
  Promise; a provider that throws or rejects gives no answer rather than breaking the editor.
- **Completions** take Monaco's item fields `label`, `insertText`, `insertTextRules`, `kind`,
  `detail`, `documentation`, `filterText`, `sortText` and `range`, in an array or in Monaco's
  `{ suggestions }`. The editor does not filter on its own: it asks again on each letter typed
  while the list is open, so a provider offers what fits what has been typed. An item with
  `filterText` is also dropped while what has been typed of it (from the start of its `range`, or
  of the word before the caret, to the caret) does not match it; with `sortText` on any item they
  are ordered by it. `range` (Monaco's `IRange`, or the `replace` of `{ insert, replace }`) names
  exactly what the item replaces; without it the editor replaces the word before the caret, back
  to the first of `< > { } ( ) [ ] " ' = , ; . @ | :` or whitespace, which is why `@accent` typed
  after `@` would otherwise need an `insertText` of `accent`. Kinds are `element`, `attribute`,
  `value`, `snippet`, `module`, `property`, `transform` (Monaco's `function`) and `colorRef`
  (`color`).
- **With `extends`**, the extended language's completions follow yours, less any with the same
  `kind` and `label` as one of yours. `inheritCompletions: false` in the definition leaves them
  out (XML's are Android-flavoured: `LinearLayout`, `android:*`, `match_parent`), keeping its
  diagnostics, folding and hover; answering `{ suggestions, exclusive: true }` leaves them out for
  one request. `triggerCharacters` on the providers open the list when typed, besides the extended
  language's, or in place of them with `inheritCompletions: false`.
- **Hover** is `{ title?, contents, example? }`: `contents` is Markdown (raw HTML shows as written),
  and `example` is shown as code below it. A link there, or in signature help, is live: see
  [Links](#links).
- **`revalidate()`** collects the language's diagnostics again at once, for when what your
  `provideDiagnostics` depends on outside the text has changed (another file, a setting).

### Links

A link opens by Ctrl/Cmd+click on a URL in the text, or by a click in a hover, signature help or
a completion's detail pane. `editor.onOpenLink(listener)` gets the target of every one, whatever its
scheme, and returns a disposable. Text in a card can come from a language server, so check a target
before following it: it may be `javascript:`.

With no listener, `http` and `https` links open in a new tab with `noopener`, and anything else does
nothing. The scheme is read as a browser reads it, in any case and past leading spaces and control
characters, so `  JavaScript:alert(1)` stays where it is and `HTTPS://example.com` opens.

The tab opens in the click itself, not after it, so a popup blocker lets it through. The smoke test
proves this in Chrome with its blocker on; Firefox and Safari have not been tried.

### Inline completions

Ghost text is what an assistant shows at the caret: dim, in the line, and not in the document until
it is accepted.

```js
import { registerInlineCompletionsProvider } from '@aardarch/aardink-web';

const registration = await registerInlineCompletionsProvider('kotlin', {
  async provideInlineCompletions(text, line, column) {
    const next = await askTheAssistant(text, line, column);
    return { items: [{ insertText: next }] };
  },
});
```

It is its own call, not one of `registerLanguage`'s providers, as Monaco's is: it works for a built-in
language, and for one registered later. Asked once typing pauses, with the whole text and a 1-based
place, and not for each key. While something shows, typing what it says shortens it and asks nothing;
typing anything else drops it, and it is asked again after the next pause. An answer for text that has
moved on is dropped. There is no cancellation token, so your work behind it goes on: that is yours to
cut short.

Leave out `range` if all you know is what comes next. Text that repeats what follows the caret is not
doubled: with `foo(|)`, `bar)` shows `bar` in front of the bracket, and `)` alone shows nothing, as
does anything else the document has already from the caret on. Monaco's default range is the word
at the caret and the rest of the line, and it shows nothing for text that does not hold them; here,
the rest of the line alone is tried, and then the text goes in at the caret. With a `range`, this is
as Monaco has it: `insertText` must hold all the range, in order, and an empty one is a plain
insertion, so a bracket it repeats there is meant, and doubled. An item whose `range` is not one in
the text, past its last line or reversed, is left out.

| Key | Action id | Does |
| --- | --- | --- |
| Tab | `editor.action.inlineSuggest.commit` | Accepts, as one undo step, with the caret at the end of what it added, and asks for what comes next |
| Alt+] | `editor.action.inlineSuggest.showNext` | The next on offer; with none showing, asks now. `addCommand` on the same key comes first |
| Alt+[ | `editor.action.inlineSuggest.showPrevious` | The previous on offer |
| Escape | `editor.action.inlineSuggest.hide` | Dismisses, ahead of closing the find panel, and it stays gone until the next edit asks. An open completion list closes first. `addCommand` on the same key comes first |

Tab indents as usual when nothing shows, and Escape goes on to what else is open. A phone has neither
key, so give it buttons that run `trigger(null, 'editor.action.inlineSuggest.commit')` and
`trigger(null, 'editor.action.inlineSuggest.hide')`, enabled by `getAction(...).isSupported()`.
Accepting scrolls to the caret, as Tab does; hiding leaves the view where it is, as Escape does.

Nothing shows in a read-only editor, with a selection or several carets, while a snippet is being
filled in, or while an input method composes: on Android that can be each word as it is typed,
depending on the keyboard. An open completion list at the caret hides ghost text, as Monaco's does, and
takes Tab; when the list goes, ghost text that is still good comes back. The strip above a phone's
keyboard does not hide it. Undo drops what shows, and does not ask.

Left out of Monaco's shape: `additionalTextEdits`,
`command`, `handleItemDidShow` and the other callbacks, and `context`.

### Language servers

```js
import { connectLanguageServer, createEditor } from '@aardarch/aardink-web';

const server = await connectLanguageServer('wss://example.com/lsp', 'kotlin');
const editor = await createEditor(container, undefined, { language: 'kotlin' });
// ...
server.dispose();
```

The server follows every model of that language, whether an editor shows it or not: those made
already, those made later, and those switched to it with `updateOptions` or `setModelLanguage`. Each
is a document of its own to the server, under the model's URI (a model with none, as an editor's own
has, gets a generated `file:///aardink/model-1.kt`), kept up to date edit by edit, and closed when the
model is disposed. A language this page does
not know still works: an editor asked for `python` shows plain text, and a server connected for
`python` follows it. The WebSocket carries one JSON-RPC message per frame, with no `Content-Length`
headers, so a server that speaks LSP on stdin and stdout needs a bridge in front of it.

What the server knows joins what the language has:

| | Who answers |
| --- | --- |
| A language from `registerLanguage` | The host's providers first, then the server, then the language it extends. `exclusive` and `inheritCompletions: false` leave out the extended language's completions, not the server's. |
| A built-in language | The server first, then the language. |
| Enter, closing pairs and surrounding a selection | The language alone, even where it does nothing. A server never changes what typing does, so an editor with no language service, such as plain text or a language this page does not know, types as it does without one. |
| Completions, diagnostics, code actions, references, links, colours | Both, as above. |
| Folding | The server, if it folds; otherwise the language. |
| Trigger characters | Both. A server that declares none adds none. |

Connecting a second server to a language adds to the first, which answers first.

A registered language's own providers answer first, then the server, and the language it extends
last: a language registered with `extends: 'json'` takes a real JSON server's formatter and outline
ahead of the built-in JSON's.

Diagnostics a server pushes show after the same pause in typing as any others. A push never cuts
that pause short, so `provideDiagnostics` runs no more often for having a server connected.

`connectLanguageServer` resolves once the connection has been asked for, not once it is up, so a
server that is slow to start holds nothing up. It never rejects on the server's account. A server
that cannot be reached, or that drops later, is said on the console, and the editors go on with
their language's own service, its squiggles gone. Nothing reconnects by itself: call it again for
that. `dispose()` closes each document, sends `shutdown` and `exit`, and leaves the editors running.
Disposing an editor closes its own model's document and leaves the connection up.

A rename that reaches other files, and `workspace/applyEdit`, apply when every file is a live model,
each as one undo step, and are refused otherwise; file operations (create, rename, delete) are refused.
A definition or reference in another file goes to the page's openers: see [Models](#models).

## Models

```js
import { createEditor, createModel, registerEditorOpener } from '@aardarch/aardink-web';

const models = new Map();
for (const [uri, text] of files) models.set(uri, await createModel(text, undefined, uri));
const editor = await createEditor(container, undefined, { model: models.get(first) });

const views = new Map();
function open(model) {
  views.set(editor.getModel(), editor.saveViewState());
  editor.setModel(model);
  editor.restoreViewState(views.get(model) ?? null);
}

registerEditorOpener({
  openCodeEditor(source, uri, place) {
    const model = models.get(uri);
    if (!model) return false;
    open(model);
    source.setPosition({ lineNumber: place?.lineNumber ?? place?.startLineNumber ?? 1, column: place?.column ?? place?.startColumn ?? 1 });
    return true;
  },
});
```

A model is a document apart from any editor, as Monaco's `ITextModel`: its text, undo history,
language, markers and decorations stay with it while no editor shows it. `createModel(value, language,
uri)` takes the language given, else the one whose `extensions` or `filenames` match the URI, else plain
text; a model without a URI is `inmemory://model/N`. An editor created with `value` makes a model of
its own, disposed with the editor or when `setModel` replaces it; `model: null` makes an editor with
none, empty and read-only.

A model can show in several editors at once, as a split view: one text, undo history, markers and
decorations, with selections, scroll and folds for each editor. Undo in either editor undoes the last
edit, wherever it was made. `setModel` and `createEditor({ model })` throw for a disposed model, and
disposing a model leaves every editor that shows it with none. The
options, find, the baseline and the listeners belong to the editor and stay across `setModel`, and
`onDidChangeModel` hears of each switch. `saveViewState()` holds the selections, the scroll and the
folds; keep one per model, and give it back after `setModel`.

A language's providers get the model asked about as their last argument, and a rename or code action
may return edits to other models with a `resource` (a model, its URI, or an object whose `toString()`
is one): they apply when every one is a live model, each as one undo step, or not at all.

### Option names coming from Monaco

| Monaco | Aardink | Notes |
| --- | --- | --- |
| `value` | `value` | `createEditor` only; afterwards `setValue`. |
| `language` | `language` | `kotlin`, `typescript`, `json`, `toml`, `xml`, `html`, `css`, `markdown`, `plaintext`, plus any you register. |
| `theme` | `theme` | Aardink's theme keys, or your own (see the template). Monaco's `vs`, `vs-dark`, `hc-black` and `hc-light` work too. |
| `fontSize` | `fontSize` | CSS pixels; line height scales with it. |
| `wordWrap` (`'on'`, `'off'`, `'wordWrapColumn'`, `'bounded'`), `wordWrapColumn` | The same | Same values. `'off'` by default from 0.10, as Monaco's. Both `'wordWrapColumn'` and `'bounded'` wrap at the column or the edge, whichever comes first. |
| `wrappingIndent` | The same | `'none'` by default, where Monaco's is `'same'`. |
| `readOnly`, `readOnlyMessage` | The same | The message is plain text, a string or `{ value }`. It shows at the caret when an edit is refused; `''` shows none. |
| `placeholder` | The same | |
| `lineNumbers` (`'on'`, `'off'`, `'relative'`, `'interval'`) | The same, or `showLineNumbers` | Monaco's function form is not taken. |
| `rulers`, `guides: { indentation, bracketPairs }` | The same | Off by default, where Monaco's indentation guides are on. A ruler's colour is the theme's `editorRuler.foreground`; `bracketPairs: 'active'` shows them all. |
| `cursorStyle`, `cursorBlinking`, `cursorSurroundingLines`, `smoothScrolling` | The same | `'phase'` and `'expand'` blink as `'smooth'`. `smoothScrolling` animates the editor's own scrolls, not the wheel. |
| `scrollBeyondLastLine`, `dragAndDrop` | The same | Off by default, where Monaco's are on. |
| `hover: { delay, hidingDelay }` | The same | Milliseconds. `delay` is 500 by default, where Monaco's is 300; `hidingDelay` 300, as Monaco's. |
| `formatOnType` | The same | With `provideOnTypeFormattingEdits` or a language server. Off by default, as Monaco's. |
| `folding` | `showFoldMarkers` | Boolean. |
| `glyphMargin` | The same | Keeps room in the gutter for glyphs. Off by default, where Monaco's is on: the room is then there only while a glyph is. `showGutter: false` hides the whole gutter. |
| `minimap: { enabled }` | `minimap` | The same object, or a boolean. Blocks rather than characters, as with Monaco's `renderCharacters: false`. |
| `stickyScroll: { enabled }` | `stickyScroll` | The same object, or a boolean. |
| `bracketPairColorization: { enabled }` | `bracketPairColorization` | The same object, or a boolean. |
| `renderLineHighlight` | `renderLineHighlight` / `highlightCurrentLine` | Anything but `'none'` highlights each caret's line. |
| `tabSize`, `insertSpaces` | `tabSize`, `insertSpaces` | |
| Multi-cursor and column selection | The same keys and mouse | Alt+click, Ctrl/Cmd+D, Ctrl+Shift+L, Ctrl+Alt+Up/Down, Shift+Alt+drag, Ctrl+Shift+Alt+arrows. |
| Keys with Alt and a character | The same | Read by the key's place on the keyboard, as Monaco reads them (Shift+Alt+A, Alt+]). Option on a Mac, and AltGr, still type their characters where no binding takes the key. |
| VS Code's Find in Files (Ctrl/Cmd+Shift+F) | `onSearchWorkspace(listener)`, returning a disposable | Called with `{ query, isRegex, isCaseSensitive, matchWholeWord }`, the query being the selection on one line, else the find panel's. Also the find panel's "Search all files" button and `trigger(null, 'workbench.action.findInFiles')`. Without a listener the key is the page's. |
| `model.onDidChangeContent` | `onDidChangeContent` | Receives the full text, at most once per frame, and `{ versionId, isUndoing, isRedoing, isFlush, changes }`. `changes` are Monaco's `IModelContentChange`s, each in the text the ones before it left, so applying them in order rebuilds the text. |
| `onDidChangeCursorSelection` | The same | `{ selection, secondarySelections, reason, source }`; `reason` is a word (`'keyboard'`, `'pointer'`, `'edit'`, `'undo'`, `'redo'`, `'flush'`, `'api'`). |
| `onDidFocusEditorText`, `onDidBlurEditorText` | The same | |
| `getPosition`, `setPosition` | The same | `setPosition` does not scroll. |
| `revealLine`, `revealLineInCenter`, `revealRange`, `revealRangeInCenter` | The same | Scroll without moving the caret; a range by its start. |
| `trigger(source, handlerId, payload)` | The same | Your actions, and the editor's own by Monaco's ids (see `index.d.ts`). |
| `addCommand(keybinding, handler)` | The same | `'CtrlCmd+S'`-style text, or Monaco's `KeyMod \| KeyCode` number for a letter, digit, function, navigation or punctuation key. Runs ahead of the editor's own binding. |
| `addAction(descriptor)`, `getAction(id)` | The same | `keybindings`, and `contextMenuGroupId` for a right-click menu entry. The command palette lists every action. `getAction` also knows the editor's own, labelled in the editor's `locale`. |
| The command palette (F1) | F1 and Ctrl/Cmd+Shift+P, or `trigger(null, 'editor.action.quickCommand')` | Firefox keeps Ctrl+Shift+P for a private window, so name F1 to its users. `addCommand('F1', …)` takes the key. |
| `changeViewZones`, `addContentWidget`, `addOverlayWidget`, `addGlyphMarginWidget` | The same | See [Your own elements in the editor](#your-own-elements-in-the-editor). |
| `onMouseDown`, `onMouseMove`, `onMouseLeave`, `onContextMenu`, `getTargetAtClientPoint` | The same | `target.type` is Monaco's number. `event.preventDefault()` also keeps the event from the editor, where Monaco's goes on. A diff editor's sides call none of them. |
| `onKeyDown`, `onKeyUp` | The same | No `keyCode`: read `code`, or `key`. Called while the text has the focus. |
| `onDidPaste` | The same | `text` and every caret's range in `ranges`, beside Monaco's `range`. |
| `quickSuggestions` | `quickSuggestions` | A boolean, or Monaco's `{ other, comments, strings }` of which `other` decides; off by default. |
| `getSelections` / `setSelections` | The same | Monaco's `Selection` fields. |
| `model.canUndo`, `canRedo`, `pushStackElement`, `getAlternativeVersionId` | `canUndo`, `canRedo`, `pushUndoStop`, `getAlternativeVersionId` | |
| `editor.executeEdits(source, edits, endCursorState)` | `executeEdits` | The same arguments; `endCursorState` as an array of selections (a computer function is not called). Each edit is reduced to what it really changes, so carets inside an edit whose text is mostly unchanged stay put. Each call is an undo step of its own, as with `pushUndoStop` before and after. |
| `model.pushEditOperations` over `getFullModelRange()`, to replace the text undoably | `replaceValue(text)` | One call; only what differs changes. `setValue` stays for opening a file. |
| `getAction('editor.action.formatDocument').run()` | `format()` | Resolves with whether anything changed. |
| `monaco.editor.tokenize` | `tokenize` | Same arguments and shape: a grammar's own names, and Monaco's names for the built-in languages' tokens (`keyword.flow`, `comment.doc`, `string.escape`, ...). |
| `monaco.editor.setModelMarkers` | `setDiagnostics` | Monaco's `IMarkerData` as it is: `startLineNumber` to `endLineNumber`, `MarkerSeverity` numbers, `code` (or `{ value, target }`), `tags`, `relatedInformation`. `null` shows the language's own again. |
| `monaco.languages.register` + `setMonarchTokensProvider` | `registerLanguage` | One call: `{ id, grammar, extends?, comments? }`, plus providers. |
| `monaco.editor.defineTheme` | `defineTheme` / `registerTheme` | Monaco's `{ base, inherit, rules, colors }`, or VS Code theme JSON. A rule's `foreground`, `fontStyle` and `background` apply. `colors` takes the chrome's keys too: minimap, scrollbar slider, indent guides, ruler, widget background, foreground and border, inlay hints, code lenses, ghost text. |
| `monaco.editor.onDidChangeMarkers` | `onDidChangeDiagnostics` | The language's own diagnostics, as marker objects. |
| Re-running a model's validation | `revalidate()` | Monaco has no single call; this asks the language's diagnostics again without an edit. |
| `revealPositionInCenterIfOutsideViewport` | `revealPosition` | Also places the caret there. A position already on screen does not scroll; one off screen comes to the middle of the view. |
| `renderWhitespace` | `renderWhitespace` | `'none'`, `'boundary'`, `'selection'` (the default), `'trailing'`, `'all'`; the colour is the theme's `editorWhitespace.foreground`. |
| `registerCompletionItemProvider(id, { triggerCharacters, provideCompletionItems })` | `registerLanguage`'s providers | `triggerCharacters` and `provideCompletionItems` on the same object; items with `filterText`, `sortText`, `range`, `detail`, `commitCharacters` and Monaco's `kind` names or numbers. Answer `{ suggestions, incomplete: false }` to be asked once per word, Monaco's behaviour; without it your provider is asked on each letter, as in 0.6. |
| Completion snippets (`insertTextRules: InsertAsSnippet`) | `insertTextRules` | `CompletionItemInsertTextRule.InsertAsSnippet`: tab stops, placeholders, choices and the `TM_` variables; Tab and Shift+Tab step through them. `KeepWhitespace` as in Monaco. |
| `deltaDecorations`, `createDecorationsCollection` | The same | `isWholeLine`, `hoverMessage`, `overviewRuler.color`, `minimap.color`, and `before` and `after` (`{ content }`, on one row, and nothing else of them) as Monaco's; `glyphMarginClassName`, a class for an element beside each line of the range; colours (`backgroundColor`, `borderColor`, `underlineColor`, `gutterColor`, `inlineColor`, CSS hex) where Monaco takes a CSS class. `inlineColor` stands for `inlineClassName`: it colours the range's characters, and `before` and `after`, which are faint without it. That text is not in the document, and moves with the range. |
| `overviewRulerLanes` | `overviewRulerLanes` | Above 0 shows the ruler; off by default. |
| `occurrencesHighlight`, `linkedEditing`, `colorDecorators` | The same | Off by default. |
| `fontLigatures` | The same | On by default. |
| `'semanticHighlighting.enabled'` | `semanticHighlighting` | A boolean under this plain key, off by default. Monaco's dotted `'semanticHighlighting.enabled'` key is not read, so rename it when moving options over. Colours from a language server, or from `registerLanguage`'s `provideDocumentSemanticTokens`, over the syntax's. Token types come named as a theme colours them (`type.class`, `variable.parameter`, `function.method`), so a theme rule named `class` does not match. |
| `inlayHints: { enabled }` | The same, or a boolean | Off by default, where Monaco's is on. `'on'` and `'off'` as Monaco's; no key is watched, so `'onUnlessPressed'` and `'offUnlessPressed'` mean those. |
| `codeLens` | The same | Off by default, where Monaco's is on. |
| `languages.registerCodeLensProvider` | `registerLanguage`'s `provideCodeLenses(text)`, `resolveCodeLens(text, lens)` and `runCodeLensCommand(id, args)` | Answers `[{ range, command: { id, title, arguments? } }]`, with no `{ lenses }` around them. A lens without a `command` goes to `resolveCodeLens` as the answer comes, at most 100 of them, and is left out if it still has none. There is no command registry: a click or a tap calls `runCodeLensCommand` with the command's `id` and `arguments`, as JSON has them, and the caret stays. A lens sits in a row above the line its `range` starts on, starting where the line's text does; several on a line share the row, split by ` \| ` as Monaco's are. Asked after a pause in typing, about the whole text. With `extends` or a language server, every source's lenses are shown, less a later source's with the same position and title; a server that has not answered within a second does not hold yours back. A server's lens is resolved when it comes near the view, holding its row until then, and a resolve that is slow or never answered holds back neither the rows nor any other lens's title. Its click goes to the server as `workspace/executeCommand`, if it listed that command. |
| `languages.registerInlineCompletionsProvider` | `registerInlineCompletionsProvider(languageId, { provideInlineCompletions(text, line, column) })`, returning a Promise of a disposable | Answers Monaco's `{ items: [{ insertText, range? }] }`, or the array alone. An `insertText` of `{ snippet }` shows what it expands to and goes in as a snippet, so Tab then steps through its stops. See [Inline completions](#inline-completions). |
| `editor.action.inlineSuggest.commit`, `showNext`, `showPrevious`, `hide` | The same ids, in `trigger` and `getAction` | `isSupported()` on `commit` and `hide` says whether anything shows. `trigger` is not there: `showNext` with nothing showing asks. |
| `languages.registerInlayHintsProvider` | `registerLanguage`'s `provideInlayHints(text, range)` | Answers `[{ position, label }]`, with no `{ hints }` around them; `label` is a string, on one row. `range` is whole lines around the view, asked after a pause in typing, in scrolling past what it last asked about, or after a fold opens or closes; a long closed fold on screen makes that a few calls at once, one for the lines on either side of it. With `extends` or a language server, every source's hints are shown, the first's where two are at one position; a server that has not answered within a second does not hold yours back. |
| `getVisibleRanges`, `getScrollTop`, `setScrollTop`, `getScrollHeight`, `onDidScrollChange`, `layout` | The same | CSS pixels. `layout()` measures the container again; the editor follows its size anyway. |
| `monaco.editor.setModelMarkers(model, owner, markers)` | `setModelMarkers(owner, markers)`, or `setDiagnostics(markers, owner)` | Each owner's markers are shown with every other owner's and the language's own. |
| `registerDefinitionProvider`, `registerReferenceProvider` | `registerLanguage`'s `provideDefinition(text, line, column)`, `provideReferences(text, line, column)` | Monaco's `Location` (or `LocationLink`), one or an array. A location without `uri` is in this text; one with a `uri` is another file's, which goes to the openers of `registerEditorOpener`. |
| `registerDocumentFormattingEditProvider`, `registerDocumentRangeFormattingEditProvider` | `provideDocumentFormattingEdits(text, options)`, `provideDocumentRangeFormattingEdits(text, range, options)` | Monaco's `TextEdit`s; `options` is `{ tabSize, insertSpaces }`. With `extends`, the base language formats when yours changes nothing. |
| `registerSignatureHelpProvider` | `provideSignatureHelp(text, line, column)` | Monaco's `SignatureHelpResult` or the `SignatureHelp` in it. Asked whenever the caret is in a call's arguments, so `signatureHelpTriggerCharacters` is accepted and not needed. |
| `registerCodeActionProvider` | `provideCodeActions(text, range, { markers })` | `{ actions }` or the array; `markers` are those of your `provideDiagnostics`' last answer that touch the range. An action with an edit to another file (a `resource`) is offered when this editor's text is a model with a URI, and left out otherwise. The other files are looked up when it is chosen: if each is a live model the edits are made, theirs and then this text's; if one is not, or this text changed since the action was offered, choosing it changes nothing and its command does not run. Its `command` goes to `runCodeLensCommand`, after its edits: there is one command runner for lenses and actions. |
| `registerRenameProvider` | `provideRenameEdits(text, line, column, newName)`, `resolveRenameLocation(text, line, column)` | A `WorkspaceEdit` for this text and for other live models; one reaching a file that is no live model, or `{ rejectReason }`, renames nothing. F2 is offered only with `provideRenameEdits`. |
| `registerFoldingRangeProvider` | `provideFoldingRanges(text)` | `[{ start, end, kind? }]`, 1-based lines. They replace the language's own folds. |
| `registerDocumentSemanticTokensProvider` | `provideDocumentSemanticTokens(text)` with `getLegend()` (or `legend`) | `{ data }`, a `Uint32Array` or an array, coloured over the syntax with `semanticHighlighting`. Types are named as a theme colours a language server's: `class` as `type.class`, `parameter` as `variable.parameter`. |
| `CompletionItemProvider.resolveCompletionItem` | `resolveCompletionItem(item)` | Called with the item as you gave it when it is selected in the list; its `documentation` and `detail` replace the item's. |
| `languages.registerDocumentSymbolProvider`, `registerColorProvider` | `registerLanguage`'s `provideDocumentSymbols`, `provideDocumentColors` | Read the result with `getDocumentSymbols()` and `getSymbolPathAt(position)`, the caret-to-preview mapping. |
| `KeyMod.chord(...)` | The same, or `'CtrlCmd+K CtrlCmd+S'` | In `addCommand` and `addAction`. |
| `fontFamily` | The same | The first name in the list given to `registerFont`; see [Your own font](#your-own-font). |
| `ariaLabel` | The same | What a screen reader calls the editor, over whatever `locale` gives. |
| The locale Monaco loads its messages in | `locale`, `registerStrings` | Per editor, and changed by `updateOptions`; see [Languages](#languages). |
| `automaticLayout` | None | The editor always follows its container's size. |

## Your own elements in the editor

Monaco's view zones and widgets work with your own DOM elements. They are experimental: what they take may
change in a minor version.

```ts
const box = document.createElement('div');
box.textContent = 'Should this return a Long?';

let zoneId: string;
editor.changeViewZones((accessor) => {
  zoneId = accessor.addZone({ afterLineNumber: 5, heightInPx: 60, domNode: box });
});
// later
editor.changeViewZones((accessor) => accessor.removeZone(zoneId));
```

| Kind | Added with | Where it is |
| --- | --- | --- |
| View zone | `changeViewZones` | In rows of its own between two lines. The lines below move down |
| Content widget | `addContentWidget` | Over the text at a position, and scrolls with it |
| Overlay widget | `addOverlayWidget` | In a corner, or where its style puts it. It stays there as the text scrolls |
| Glyph | A decoration's `glyphMarginClassName`, or `addGlyphMarginWidget` | In the gutter, on its line |

The editor places each element as it scrolls, and keeps it on its line as the text is edited. A breakpoint is
a decoration and a mouse listener:

```ts
editor.createDecorationsCollection([
  { range: { startLineNumber: 9, startColumn: 1, endLineNumber: 9, endColumn: 1 }, options: { glyphMarginClassName: 'breakpoint' } },
]);
editor.onMouseDown(({ target }) => {
  if (target.type === 2) toggleBreakpoint(target.position.lineNumber); // 2 is the glyphs' lane
});
```

What to know:

- The elements lie over the canvas that the editor draws on. Its completion list, hover card and menus are on
  the canvas, so an element covers them where they meet.
- A zone's height is what you give it (`heightInPx` or `heightInLines`, one line by default). It does not
  follow the element's size: change the object and call `layoutZone(id)`.
- Zones go when `setModel` shows another model, and stay after `setValue`. Widgets stay in both cases.
- The sides of a diff editor show no zones or widgets.

## A diff editor

```ts
import { createDiffEditor } from '@aardarch/aardink-web';

const diff = await createDiffEditor(container, {
  original: savedText,
  modified: currentText,
  language: 'typescript',
  hideUnchangedRegions: { enabled: true, contextLineCount: 3 },
});
diff.onDidUpdateDiff(() => console.log(diff.getLineChanges()));
diff.getModifiedEditor().onDidChangeContent((text) => save(text));
```

It takes Monaco's diff options (`renderSideBySide`, `renderSideBySideInlineBreakpoint`,
`ignoreTrimWhitespace`, `maxComputationTime`, `originalEditable`, `hideUnchangedRegions`,
`renderIndicators`, `enableSplitViewResizing`) with `createEditor`'s options for both sides. It is
created with two texts, which `setOriginalValue` and `setModifiedValue` replace; `setModel({ original,
modified })` shows two models from `createModel` instead (the diff editor's own are disposed then), and
`getModel()` gives the two shown. `getLineChanges()` answers in Monaco's `ILineChange` shape, 1-based, with
an end line of 0 on the side of an insertion or a deletion. `goToDiff('next')`, F7 and `trigger` with
Monaco's ids (`editor.action.accessibleDiffViewer.next` and the rest) move through the changes, and
`revertChange(index)` puts one back as one undo step.

Each side is an ordinary `AardinkEditor`, but the diff editor owns what it shows: a side's host
diagnostics, baseline, find state, `onOpenLink` and `onSearchWorkspace` are not shown, and disposing a
side does nothing. `dispose()` the diff editor to end both.

## Languages

```ts
import { createEditor, registerStrings } from '@aardarch/aardink-web';

const editor = await createEditor(container, undefined, { value, locale: navigator.language });

// A language the editor does not have, or changes to one it has, in the JSON form.
const german = await registerStrings('de', { cut: 'Ausschneiden', copy: 'Kopieren' });
editor.updateOptions({ locale: 'de-DE' });
```

`locale` is a BCP 47 tag for the editor's own menus, dialogs and announcements, on the editor and the
diff editor; `null`, the default, is US English. The editor has British English (`en-GB`, `en-AU`,
`en-IE`, `en-NZ`, `en-ZA`), Brazilian Portuguese (`pt`, `pt-BR`) and Swedish (`sv`), and a tag it does
not have falls back by dropping its last subtag (`sv-FI` is Swedish), then to US English. The browser's
language is not read unless the page passes `navigator.language`.

`registerStrings(tag, strings)` adds a table for a tag, as an object or its JSON text, in the form of
[`docs/i18n/en-US.json`](i18n/en-US.json): a key for each string, `{name}` placeholders, and objects of
plural categories (`one`, `few`, `many`, `other`...) picked by the tag's plural rules. It serves the tag
and the tags below it, over the editor's own language for the locale; open editors change at once, and
`dispose()` takes it away. `ariaLabel` still names the editor. [I18N.md](I18N.md) has the whole form.

## Fonts

The browser canvas has no system fonts, so `aardink-editor-web` bundles **JetBrains Mono
Regular** (SIL Open Font License 1.1; see `editor-web/JETBRAINS_MONO_OFL.txt`) as a Compose
resource. Skia synthesizes the bold and italic the editor occasionally uses.

Compose looks for resources relative to the **page**, not the module, which a package installed
under `node_modules` never satisfies. So `index.js` points the font at its own copy with a literal
`new URL(..., import.meta.url)`, which is also what makes Vite emit the file. Outside the npm
package, call `aardinkSetBundledFontUrl(url)` before the first `aardinkCreate`, or serve
`composeResources/` next to the page. If the font cannot be loaded at all, the editor still works:
it logs `Aardink: could not load the bundled JetBrains Mono ...` and falls back to the default
monospace font.

A new editor waits up to half a second for the font before it shows, rather than appearing in the
fallback and then jumping to JetBrains Mono (W-9); `preloadAardink()` starts the fetch early, so
usually it waits for nothing. If the font takes longer, the editor shows in the fallback and
switches when the font arrives.

### Your own font

A font the page loads with CSS (`@font-face`) is not one the editor can draw with: it draws on a
canvas, with the fonts it was given. Give it one with `registerFont(name, urlOrBytes)`, a TrueType
or OpenType file by URL or as its bytes, and name it in the `fontFamily` option, Monaco's CSS font
list:

```js
import { createEditor, registerFont } from '@aardarch/aardink-web';

await registerFont('Fira Code', '/fonts/FiraCode-Regular.ttf');
const editor = await createEditor(container, undefined, { fontFamily: "'Fira Code', monospace" });
```

The first name in the list that was registered is the font; with none, the bundled JetBrains Mono.
An editor in a registered font does not fetch the bundled one, so register the font before the
first `createEditor` and skip `preloadAardink()` to keep it off the page. Editors already naming a
font change to it when it is registered. What is not a TrueType or
OpenType file (a server's error page in place of a missing file, say) is refused. From Kotlin,
`AardinkWeb.registerFont(name, bytes)`; the template's export is `aardinkRegisterFont`.

## Host page CSS

- **Size the container.** The editor fills it. For a full-height editor on phones use
  `height: 100dvh` rather than `100vh`, which ignores the browser's own toolbars.
- **The editor follows its container's size**, also when only the container changes: a
  splitter dragged, or a container that was `display: none` when the editor was mounted and is
  shown later. Compose measures on the window's `resize` event, so the editor sends one
  (at most once a frame) whenever its container's size changes; a page's own `resize` listeners
  see those too.
- **The soft keyboard (W-5).** With
  `<meta name="viewport" content="width=device-width, initial-scale=1, interactive-widget=resizes-content">`
  the page shrinks when the keyboard opens, so the editor (and its keyboard toolbar) stay above
  it; without it, the keyboard covers the bottom of the page. The editor keeps the caret in view
  either way, and the browser's hidden input element follows the caret.
- **Do not move a mounted editor's container** to another place in the DOM. From Compose
  Multiplatform 1.13, an editor whose element leaves the document is torn down. Framework
  features that re-parent DOM nodes (a Svelte `{#key}` block, React portals moving between
  parents) do that: mount the editor where it stays, or dispose it and mount a new one.

## Browser requirements

Wasm GC and exception handling: Chrome/Edge 119+, Firefox 120+, Safari 18.2+.

## Performance

Measured with `tools/vite-smoke/perf.mjs` in headless Chrome 154 on a desktop machine, on
highlighted Kotlin with the language's own diagnostics running (the 0.6.0 code, 2026-09-27).
Expect slower on phones.

- **Idle:** the time from the event until frames have come at display rate for a third of a
  second, so it includes every frame the event causes, re-highlighting too.
- **Keys lost:** a 30-character burst typed at 10 keys a second, about 120 words a minute.

| Document | Mount → idle | Key → idle, p50 / p95 | Key → change callback, p95 | `setValue` → idle | Keys lost at 10 keys/s |
| --- | --- | --- | --- | --- | --- |
| 50 lines (2 KB) | 26 ms | 9.6 / 32.7 ms | 9.4 ms | 8 ms | 0 of 30 |
| 250 lines (8 KB) | 74 ms | 10.6 / 24.0 ms | 8.6 ms | 14 ms | 0 of 30 |
| 1,000 lines (33 KB) | 101 ms | 8.2 / 23.3 ms | 7.8 ms | 19 ms | 0 of 30 |
| 5,000 lines (163 KB), two runs | 62–70 ms | 7.8–9.9 / 16.9–21.6 ms | 3.3–6.0 ms | 11–18 ms | 0 of 30 |

A keystroke costs the same in any size of document: the editor lays out and draws only the lines
on screen, the input method sees a window of text around the caret rather than the whole
document, and the first highlighting pass over a large document runs in slices of about 8 ms, so
frames keep coming while it works. No main-thread task over 50 ms occurs anywhere in these runs:
mounting, typing, `setValue` or scrolling.

The tails are the language's diagnostics: they run half a second after each pause in typing, as
for a user, and `perf.mjs` pauses longer than that between keys, so a key sometimes arrives while
a slice of them is running and waits for it. Before automatic diagnostics (PR 7 of the 0.6 plan),
the 5,000-line document measured 8.6 / 18.9 ms per key and 2.6 ms to the change callback.
Measurements on a busy machine (a build running alongside) show single 50–60 ms tasks and p95s
past 30 ms; the table is from an otherwise idle one.

The minimap (`minimap: { enabled: true }`) adds 0.1 to 0.5 ms of main-thread work per frame while
scrolling the 5,000-line document, and scrolling stays at 60 frames a second: it draws the text as
blocks into tiles of 256 lines, kept until a line in them changes, and draws only the tiles on
screen.

For comparison, 0.5 (one `BasicTextField` holding the whole document) took 3.2 s to settle after
mounting the same 5,000 lines, 3.7 s after each keystroke, and lost 15 to 29 of 30 keys typed at
10 keys a second.

CI runs `perf.mjs --gate` on every push; a measurement past its gate fails the build. The gates
(400 ms to mount, 50 ms p95 per key, no lost keys, 2 ms per frame for the minimap) are looser
than the targets above to absorb shared-runner noise.

The layout behind 0.9's inline text was measured on its own before the features using it were built:
key-to-idle p95 with it switched off was within 3% of 0.8.0 on the same machine, and with three hints
a line and a lens every 20 lines within 1% of that again
([the spike's report](spikes/0.9-inline-layout.md#s2-and-s9-results) has the figures and what they
do not settle). `perf.mjs --hints` measures the reference document with real hints and lenses from a
registered language's providers, and `perf.mjs --semantic` with semantic tokens from a language
server on a local WebSocket, each to a file of its own; neither is part of `--gate` yet.

Measured with those on the built 0.9, with nothing opted in, key-to-idle and key-to-change are
within 1% and 5% of 0.8.0 on the same machine. Semantic highlighting from a server adds about
210 ms to key-to-idle on the reference document, with a task of about 73 ms as each answer lands.
Hints and lenses on a 60,000-line document take key-to-idle to about 215 ms, against 20 ms at 5,000
lines. Keys typed at a steady pace still show within 6 ms in both. The figures are in the roadmap's
§15.1.

## Verification checklist

Automated items run against the production build: `pnpm checklist` in `tools/vite-smoke/`
covers W-1, part of W-2, W-3, W-7, W-8 and W-10 (`node checklist.mjs W-2 W-10` runs a subset), and
`pnpm perf` measures latency and lost keys. The rest need real devices or a person.

| ID | Check | Result |
| --- | --- | --- |
| W-1 | Mount + dispose 100×, memory | **Released entirely.** After garbage collection settles, 100 editors mounted and disposed leave the JS heap at 10.7 → 10.8 MB, the wasm memory (Skia's) at 16.4 MB, and no canvas reachable; `checklist.mjs --gate W-1` fails CI otherwise. Compose Multiplatform 1.12 kept ~320 KB per editor, and 1.13.0 as released ~350 KB, although it disposes a viewport whose element leaves the DOM ([compose-multiplatform-core#3242](https://github.com/JetBrains/compose-multiplatform-core/pull/3242)): Skiko never deletes a WebGL context from Emscripten's `GL.contexts`, which holds the canvas and the whole Compose window, and each Compose window makes a typeface of its own from a font's bytes, in wasm memory, and never frees it (about one font file per editor). `dispose()` deletes the context's registration, and one typeface per font serves every editor. |
| W-2 | IME composition: CJK, macOS dead keys, Android Chrome Gboard | **Automated part passes:** `checklist.mjs W-2` drives composition through the DevTools protocol (`Input.imeSetComposition` / `Input.insertText`), the path Chrome's own IME bridge uses: kana → kanji, a second composition, a simulated dead key and Pinyin-style letters all commit exactly (4/4). **Real IMEs still manual:** Windows/macOS CJK, macOS dead keys and press-and-hold, Android Chrome with Gboard. |
| W-3 | Paste: 100 KB latency, CRLF, Firefox permission prompt | A 101 KB paste reports its change after ~21 ms. Typed and pasted text gets the document's line endings (CR LF in a CR LF file, LF otherwise). The editor takes pasted text from the browser's `paste` event, which needs no permission; Firefox and Safari: **manual**. |
| W-4 | Selection: mouse drag, Shift+arrows, double-click, touch handles | **Manual.** |
| W-5 | Mobile soft keyboard: viewport resize, toolbar placement | **Manual** (needs a phone). |
| W-6 | Focus: click-to-focus; Tab stays in the field; Ctrl+F/Ctrl+S are not the browser's | Click-to-focus works (the checklist types after a click). Tab and browser shortcuts: **manual**. |
| W-7 | Wheel over the editor must not scroll the page | Contained: a 600 px wheel over the editor leaves the page's `scrollY` at 0. |
| W-8 | devicePixelRatio and zoom | At DPR 2 the canvas has a 2000×1200 backing store for 1000×600 CSS px, and text and squiggles are sharp. A change of density or font scale (zoom, another screen) lays every line out again (`EditorViewTest`). Browser zoom by hand: **manual**. |
| W-9 | No flicker when Compose fetches a fallback font for a missing glyph | **Manual.** A new editor waits up to 500 ms for the bundled font instead of showing a first frame in the default monospace; `preloadAardink()` fetches it early. |
| W-10 | Typing latency, 5,000-line file | At 163 KB of Kotlin a keystroke settles in 8–10 ms (p50), no key is lost at 10 keys/s, and the initial highlighting pass causes no long task. `perf.mjs` measures it and CI gates it; see [Performance](#performance). |

## Known limitations

- An editor whose element leaves the document is torn down (Compose Multiplatform 1.13 does it
  on its own), so a mounted editor's container cannot be moved; see [Host page CSS](#host-page-css).
- The console shows "Accessing `memory` via `wasmExports` is deprecated" once, when the editor
  loads its font. Kotlin 2.4.20's glue logs it the first time anything reads `wasmExports.memory`,
  and Compose Multiplatform's resources library (1.12.1, unchanged in 1.13.0-alpha01) reads it to
  copy a fetched file into WebAssembly memory. It is harmless and goes away with a Compose
  Multiplatform release that uses `kotlin.wasm.unsafe` instead.
- Bold and italic come from the bundled font's own
  faces where it has them; otherwise the text renderer slants or thickens the regular face.
- A language server connection does not reconnect, and the host hears of its end only on the
  console; `showMessage`, `logMessage` and `$/progress` from a server go nowhere.
- The page's own elements (view zones, widgets) cover the completion list, hover card and menus where
  they meet, since those are drawn on the canvas.
- When the text does not have the focus before a right click, Escape does not close the menu that opens; a
  click outside it does.
- The page has no save, so a server is never sent `willSave` or `didSave`. A server that reports
  only when a file is saved shows nothing.
- Semantic highlighting from a language server asks for the whole document after each edit, and its
  answer is parsed in one piece: on a 5,000-line file each answer holds the page for about 70 ms as
  it lands, and a key pressed then waits for it. Code lenses are asked about the whole document too,
  so on a file of tens of thousands of lines the editor takes about 200 ms to settle after a key.
  Both are off by default (`semanticHighlighting`, `codeLens`).
- The items marked **manual** in the checklist above still wait for real devices.
