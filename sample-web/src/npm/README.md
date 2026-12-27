# @aardarch/aardink-web

The [Aardink](https://github.com/aardarch/aardink) code editor for the browser: Compose
Multiplatform compiled to WebAssembly, behind a small Monaco-shaped API. It highlights Kotlin,
TypeScript, JSON, TOML, XML, HTML, CSS, Markdown and a dozen more languages, and any language you
register as a Monarch grammar. It has folding, find and replace, diagnostics, undo and redo, multiple cursors and column
selection, bracket-pair colours, a minimap and sticky scroll, a diff editor (`createDiffEditor`), and eight themes.
Its own words come in US and British English, Brazilian Portuguese and Swedish (`locale`), or from
a table of yours (`registerStrings`). It draws only the
lines on screen, so a keystroke costs the same in a 5,000-line file as in a 50-line one.

## Install

```sh
pnpm add @aardarch/aardink-web     # or: npm install @aardarch/aardink-web
pnpm add @aardarch/aardink-web@next   # the latest pre-release
```

The package is plain ES modules plus two `.wasm` files and a font. It needs a bundler that
understands `new URL('./file', import.meta.url)`, which Vite, webpack 5 and Rollup all do. Each
version is published from GitHub Actions with npm provenance.

## Use

```ts
import { createEditor, preloadAardink } from '@aardarch/aardink-web';

preloadAardink(); // optional: start loading the WebAssembly module and the font early

const editor = await createEditor(document.getElementById('editor')!, (text) => save(text), {
  value: source,
  language: 'xml',
  theme: 'vscode-dark',
  wordWrap: 'on',
  minimap: { enabled: true },
});

editor.updateOptions({ readOnly: true });
editor.setDiagnostics([
  { line: 3, startColumn: 5, endColumn: 9, message: 'Unknown tag', severity: 'error' },
]);
const stop = editor.onDidChangeCursor((line, column) => showPosition(line, column));
// The language's own diagnostics (shown until you call setDiagnostics; null goes back to them).
const off = editor.onDidChangeDiagnostics((markers) => showProblems(markers));
const savedAt = editor.getAlternativeVersionId(); // unsaved while it differs
editor.dispose();
```

`setValue` is for opening a file: it clears the undo history. A change the user should be able to
undo, such as an assistant's rewrite, goes through `replaceValue` (the whole text) or Monaco's
`executeEdits` (ranges). Either is one undo step that keeps the history before it, and changes
only what differs, so carets and folds in unchanged text stay put:

```ts
editor.replaceValue(rewritten); // undo() brings the old text back
editor.executeEdits('assistant', [
  { range: { startLineNumber: 3, startColumn: 1, endLineNumber: 3, endColumn: 9 }, text: '<button/>' },
]);
```

A language of your own is a Monarch grammar registered before use, optionally extending a built-in
language's completions, diagnostics and folding, with Monaco's `defineTheme` for its colours:

```ts
import { defineTheme, registerLanguage } from '@aardarch/aardink-web';

await registerLanguage(
  { id: 'toy', extends: 'xml', grammar: { tokenizer: { root: [[/\bshout\b/, 'keyword']] } } },
  {
    triggerCharacters: ['{'], // besides XML's
    provideCompletionItems: (text, line, column) => [{ label: 'shout', kind: 'element' }],
  },
);
await defineTheme('toy-dark', { base: 'vs-dark', inherit: true, rules: [{ token: 'keyword', foreground: 'ff00ff' }] });
```

Completion items take Monaco's `filterText`, `sortText`, `range`, `detail`, `commitCharacters` and
`kind` names or numbers too, and `inheritCompletions: false` in the definition leaves out the
extended language's completions (XML's are Android-flavoured) while keeping its diagnostics and
folding. Answer `{ suggestions, incomplete: false }` to be asked once per word and let the editor
narrow the list as letters are typed. A hover can carry an `example`, shown as code.

An XML dialect can describe its vocabulary as a `schema` instead of answering completions by hand:
elements by what they may hold, attributes, values, required attributes and documentation. The
editor completes, documents and checks from it:

```ts
await registerLanguage({
  id: 'toy-markup',
  extends: 'xml',
  grammar,
  schema: {
    roots: ['page'],
    elements: {
      page: { doc: 'A page.', children: ['text'] },
      text: { children: [], attributes: { value: { required: true }, align: { values: ['start', 'end'] } } },
    },
  },
});
```

A language can also take VS Code's `language-configuration.json`, as the object or its text, for
closing pairs, surrounding a selection and indentation on Enter:

```ts
await registerLanguage({ id: 'toy', grammar, configuration: await (await fetch('/toy.configuration.json')).text() });
```

The providers go beyond completions: `provideHover`, `provideDiagnostics`, `provideDocumentSymbols`,
`provideDocumentColors`, and, with the `inlayHints` and `codeLens` options on, `provideInlayHints`
and `provideCodeLenses` with `runCodeLensCommand` for a lens's click:

```ts
await registerLanguage(definition, {
  provideInlayHints: (text, range) => [{ position: { lineNumber: 3, column: 9 }, label: ': Int' }],
  provideCodeLenses: (text) => [
    { range: { startLineNumber: 1, startColumn: 1, endLineNumber: 1, endColumn: 1 }, command: { id: 'app.run', title: 'Run' } },
  ],
  runCodeLensCommand: (id, args) => run(id, args),
});
const editor = await createEditor(container, save, { language: 'toy', inlayHints: true, codeLens: true });
```

Hover, completion documentation and signature help are Markdown, shown in a card and, for the
selected completion, in a pane beside the list. A link there, or Ctrl/Cmd+click on a URL in the
text, opens `http` and `https` in a new tab; listen to decide for yourself, and check the target
first, since text from a language server can hold a `javascript:` link:

```ts
const links = editor.onOpenLink((target) => {
  if (target.startsWith('https://')) window.open(target, '_blank', 'noopener');
});
```

Ghost text, as an assistant offers it, comes from a provider of its own, for any language. Tab
accepts, Alt+] and Alt+[ go through what is on offer, and Escape hides it; a phone runs
`editor.action.inlineSuggest.commit` and `.hide` from buttons through `trigger`:

```ts
import { registerInlineCompletionsProvider } from '@aardarch/aardink-web';

await registerInlineCompletionsProvider('kotlin', {
  provideInlineCompletions: async (text, line, column) => ({ items: [{ insertText: await suggest(text, line, column) }] }),
});
```

A language server reached over a WebSocket follows every model of a language, adding what it
knows to what the language has; with `semanticHighlighting: true` its semantic tokens colour the
text too:

```ts
import { connectLanguageServer } from '@aardarch/aardink-web';

const server = await connectLanguageServer('wss://example.com/lsp', 'kotlin');
// ...
server.dispose(); // closes each document and shuts the server down
```

The socket carries one JSON-RPC message per frame, so a server that speaks over stdin and stdout
needs a bridge in front of it. Nothing reconnects by itself, and a server never changes what typing
does: Enter, closing pairs and surrounding stay the language's.

Several files behind one editor work as in Monaco: models made apart from editors, `setModel` to
switch, a view state per model to come back where the reader was, and an opener for Go to Definition
into another file. Two editors can show one model, as a split view.

```ts
import { createEditor, createModel, registerEditorOpener } from '@aardarch/aardink-web';

const a = await createModel(textA, undefined, 'file:///src/a.kt');
const b = await createModel(textB, undefined, 'file:///src/b.kt');
const editor = await createEditor(container, undefined, { model: a });

const saved = editor.saveViewState();
editor.setModel(b);
// ...
editor.setModel(a);
editor.restoreViewState(saved);

await registerEditorOpener({
  openCodeEditor(source, uri) {
    const model = uri === b.uri ? b : null;
    if (model) source.setModel(model);
    return model != null;
  },
});
```

The editor answers to your keys and actions as Monaco's does, and tells you what changed:

```ts
editor.addCommand('CtrlCmd+S', save);
editor.addAction({ id: 'app.preview', label: 'Preview', keybindings: ['F5'], contextMenuGroupId: 'app', run: preview });
editor.trigger('toolbar', 'editor.action.formatDocument');
editor.onDidChangeContent((text, { changes }) => mirror.apply(changes));
editor.onDidChangeCursorSelection(({ selection, reason }) => syncPreview(selection, reason));
editor.revealLineInCenter(42);
```

Your own elements go between the lines, over the text or in the gutter, as Monaco's view zones, widgets and
glyphs do. These calls are experimental:

```ts
editor.changeViewZones((accessor) => accessor.addZone({ afterLineNumber: 5, heightInPx: 60, domNode: commentBox }));
editor.onMouseDown(({ target }) => {
  if (target.type === 2) toggleBreakpoint(target.position.lineNumber); // 2 is the lane for glyphs
});
```

F1 opens a command palette, with the actions of `addAction` in it.

The editor fills its container, so give the container a size. `createEditor` is async because
the first call loads the WebAssembly module (about 14 MB, 5 MB gzipped); every editor on the
page shares that one module. If that load fails, the call rejects and the next call loads again
(though Chrome keeps a failed module download until the page is reloaded). See
[`index.d.ts`](./index.d.ts) for the full API, and the
[integration guide](https://github.com/aardarch/aardink/blob/main/docs/WEB_INTEGRATION.md) for how
Monaco's options and calls map onto it.

## Vite

```js
// vite.config.js
import { defineConfig } from 'vite';

export default defineConfig({
  // The dev-server pre-bundler would move the package into .vite/deps and break the
  // new URL(..., import.meta.url) references the loader relies on.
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

Without the `onLog` filter, Vite 8 warns twice about a direct `eval` in `skiko.mjs`. That code is in Emscripten's
loader for Skiko extensions, which Aardink does not use; the filter drops only those two warnings. Serve `.wasm` with
`Content-Type: application/wasm`.

## The page

- Mount an editor where it stays: do not move its container to another place in the DOM, as a
  Svelte `{#key}` block or a React portal can. Dispose it and mount a new one instead.
- On phones, `<meta name="viewport" content="width=device-width, initial-scale=1, interactive-widget=resizes-content">`
  keeps the editor above the soft keyboard.

## Browser support

Chrome and Edge 119+, Firefox 120+, Safari 18.2+: the module needs WebAssembly garbage
collection and exception handling.

## Known limitations

Read these before adopting the package; the
[integration guide](https://github.com/aardarch/aardink/blob/main/docs/WEB_INTEGRATION.md) has
the measurements and the device checklist.

- **Do not move a mounted editor's container** elsewhere in the page: an editor whose element
  leaves the document is torn down. Mount a new one there instead.
- Your own elements in the editor cover its completion list, hover card and menus where they meet.
- The page has no save, so a language server never hears `willSave` or `didSave`.

## Licence

Apache-2.0. The bundled JetBrains Mono font is under the SIL Open Font License 1.1; see
`JETBRAINS_MONO_OFL.txt`.
