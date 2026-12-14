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

// Adapts the Kotlin module's integer-handle exports (aardinkCreate, aardinkGetValue, ...) into
// the Monaco-shaped object described in index.d.ts.

export const version = '@VERSION@';

/** Monaco's flags for a completion's `insertText`. */
export const CompletionItemInsertTextRule = Object.freeze({ None: 0, KeepWhitespace: 1, InsertAsSnippet: 4 });

let kotlinModule;

function load() {
  // Memoised: every editor on the page shares one WebAssembly instance. A failed load is
  // forgotten, so the next call tries again rather than repeating one network blip for the
  // page's life.
  kotlinModule ??= import('./kotlin/aardink-web.mjs')
    .then((k) => {
      // Compose looks for resources relative to the page, not this package. A literal
      // new URL(..., import.meta.url) is also what makes a bundler (Vite) emit the font file.
      k.aardinkSetBundledFontUrl(
        new URL('./kotlin/composeResources/com.aardarch.aardink.web.res/font/jetbrains_mono_regular.ttf', import.meta.url).href,
      );
      return k;
    })
    .catch((error) => {
      kotlinModule = undefined;
      throw error;
    });
  return kotlinModule;
}

export function preloadAardink() {
  // The font too: an editor waits up to half a second for it rather than showing in another first.
  return load().then((k) => k.aardinkPreloadFont());
}

let generatedIds = 0;

/** The AardinkModel objects handed out, by URI, so that one model is always one object. */
const modelObjects = new Map();

/** The AardinkEditor objects by their Kotlin id, for an opener's `source`. */
const editorObjects = new Map();

/** The AardinkModel for the live model `uri`, or null for none (an empty or unknown URI). */
function modelObject(k, uri) {
  if (!uri) return null;
  const known = modelObjects.get(uri);
  if (known) return known;
  const first = JSON.parse(k.aardinkModelInfo(uri));
  if (first.disposed) return null;
  const info = () => JSON.parse(k.aardinkModelInfo(uri));
  const contentListeners = new Set();
  const disposeListeners = new Set();
  let disposed = false;
  k.aardinkOnWillDisposeModel(uri, () => {
    for (const listener of [...disposeListeners]) listener();
    disposed = true;
    modelObjects.delete(uri);
    contentListeners.clear();
    disposeListeners.clear();
  });
  // As Monaco's: a disposed model refuses to be used. Another model may have its URI by now, and this
  // object must not reach it.
  const live = () => {
    if (disposed) throw new Error(`Aardink: the model ${uri} is disposed`);
  };
  const model = {
    id: first.id,
    uri,
    getValue: () => (live(), k.aardinkModelGetValue(uri)),
    setValue: (text) => (live(), k.aardinkModelSetValue(uri, String(text))),
    getLanguageId: () => (live(), info().languageId),
    getLineCount: () => (live(), info().lineCount),
    getLineContent: (line) => (live(), k.aardinkModelGetLineContent(uri, line)),
    getVersionId: () => (live(), info().versionId),
    getAlternativeVersionId: () => (live(), info().alternativeVersionId),
    onDidChangeContent(listener) {
      live();
      if (contentListeners.size === 0) {
        k.aardinkOnDidChangeModelContent(uri, (json) => {
          const event = JSON.parse(json);
          for (const each of [...contentListeners]) each(event);
        });
      }
      contentListeners.add(listener);
      return {
        dispose() {
          contentListeners.delete(listener);
          if (contentListeners.size === 0 && !disposed) k.aardinkOnDidChangeModelContent(uri, null);
        },
      };
    },
    onWillDispose(listener) {
      disposeListeners.add(listener);
      return { dispose: () => disposeListeners.delete(listener) };
    },
    isDisposed: () => disposed,
    dispose: () => {
      if (!disposed) k.aardinkModelDispose(uri);
    },
  };
  modelObjects.set(uri, model);
  return model;
}

/** A model's URI from an AardinkModel, a Monaco-style Uri (by its toString()) or a string. */
function uriOf(model) {
  if (model == null) return '';
  if (typeof model === 'object' && typeof model.isDisposed === 'function' && model.isDisposed()) {
    throw new Error(`Aardink: the model ${model.uri} is disposed`);
  }
  return typeof model === 'object' && 'uri' in model ? String(model.uri) : String(model);
}

/**
 * Makes a model, as Monaco's `createModel(value, language, uri)`: a document apart from any editor,
 * shown by `createEditor(container, onChange, { model })` or `editor.setModel(model)`. See index.d.ts.
 */
export async function createModel(value, language, uri) {
  const k = await load();
  const info = JSON.parse(k.aardinkCreateModel(String(value ?? ''), language ?? null, uri == null ? null : String(uri)));
  if (info.error) throw new Error(`Aardink: ${info.error}`);
  return modelObject(k, info.uri);
}

/** The live model with `uri`, or null, as Monaco's `getModel`. */
export async function getModel(uri) {
  const k = await load();
  return modelObject(k, String(uri));
}

/** Every live model, editors' own included, as Monaco's `getModels`. */
export async function getModels() {
  const k = await load();
  return JSON.parse(k.aardinkModels()).map((uri) => modelObject(k, uri));
}

/** Sets a model's language, as Monaco's `setModelLanguage`. */
export async function setModelLanguage(model, languageId) {
  const k = await load();
  k.aardinkModelSetLanguage(uriOf(model), String(languageId));
}

/** Monaco's `setModelMarkers(model, owner, markers)`, whether an editor shows the model or not. */
export async function setModelMarkers(model, owner, markers) {
  const k = await load();
  k.aardinkModelSetMarkers(uriOf(model), String(owner), JSON.stringify((markers ?? []).map(toKotlinDiagnostic)));
}

const createdListeners = new Set();

/** Calls `listener` with each new model, as Monaco's `onDidCreateModel`. */
export async function onDidCreateModel(listener) {
  const k = await load();
  if (createdListeners.size === 0) {
    k.aardinkOnDidCreateModel((json) => {
      const model = modelObject(k, JSON.parse(json).uri);
      if (model) for (const each of [...createdListeners]) each(model);
    });
  }
  createdListeners.add(listener);
  return {
    dispose() {
      createdListeners.delete(listener);
      if (createdListeners.size === 0) k.aardinkOnDidCreateModel(null);
    },
  };
}

const openers = [];

/**
 * Adds an opener, as Monaco's `registerEditorOpener`: a definition, a reference or a link in another
 * file goes to the openers in turn until one answers true (or a promise of it). See index.d.ts.
 */
export async function registerEditorOpener(opener) {
  const k = await load();
  if (openers.length === 0) {
    k.aardinkOnOpenEditor((editorId, uri, rangeJson) => {
      const source = editorObjects.get(editorId) ?? null;
      const range = JSON.parse(rangeJson);
      const position = range.startLineNumber === range.endLineNumber && range.startColumn === range.endColumn
        ? { lineNumber: range.startLineNumber, column: range.startColumn }
        : range;
      (async () => {
        for (const each of [...openers]) {
          try {
            if (await each.openCodeEditor(source, uri, position)) return;
          } catch (error) {
            console.error('Aardink: an editor opener failed', error);
          }
        }
      })();
    });
  }
  openers.push(opener);
  return {
    dispose() {
      const at = openers.indexOf(opener);
      if (at >= 0) openers.splice(at, 1);
      if (openers.length === 0) k.aardinkOnOpenEditor(null);
    },
  };
}

/** A selection with Monaco's range fields too: start is whichever end comes first. */
function withRange(s) {
  const forward = s.selectionStartLineNumber < s.positionLineNumber ||
    (s.selectionStartLineNumber === s.positionLineNumber && s.selectionStartColumn <= s.positionColumn);
  return {
    ...s,
    startLineNumber: forward ? s.selectionStartLineNumber : s.positionLineNumber,
    startColumn: forward ? s.selectionStartColumn : s.positionColumn,
    endLineNumber: forward ? s.positionLineNumber : s.selectionStartLineNumber,
    endColumn: forward ? s.positionColumn : s.selectionStartColumn,
  };
}

/** The fields of a Monaco `ISelection` the Kotlin side reads. */
function toKotlinSelection(s) {
  return {
    selectionStartLineNumber: s.selectionStartLineNumber,
    selectionStartColumn: s.selectionStartColumn,
    positionLineNumber: s.positionLineNumber,
    positionColumn: s.positionColumn,
  };
}

/** The fields of a Monaco edit operation the Kotlin side reads; a Monaco `Range` is a class, so copy them. */
function toKotlinEdit(edit) {
  const r = edit.range;
  return {
    range: { startLineNumber: r.startLineNumber, startColumn: r.startColumn, endLineNumber: r.endLineNumber, endColumn: r.endColumn },
    text: edit.text ?? null,
  };
}

/** Monaco's MarkerSeverity numbers, as the words the Kotlin side reads. */
const MARKER_SEVERITY = { 1: 'hint', 2: 'info', 4: 'warning', 8: 'error' };

/**
 * A diagnostic in the Kotlin side's shape, from ours or a Monaco marker: `startLineNumber` for
 * `line`, a numeric severity, `code` as `{ value, target }`, related information with a Uri.
 */
function toKotlinDiagnostic(d) {
  const code = d.code;
  const codeIsObject = code != null && typeof code === 'object';
  return {
    line: d.line ?? d.startLineNumber,
    startColumn: d.startColumn,
    endColumn: d.endColumn,
    endLineNumber: d.endLineNumber,
    message: d.message,
    severity: typeof d.severity === 'number' ? (MARKER_SEVERITY[d.severity] ?? 'info') : d.severity,
    source: d.source,
    code: code == null ? undefined : String(codeIsObject ? code.value : code),
    codeHref: d.codeHref ?? (codeIsObject && code.target != null ? String(code.target) : undefined),
    tags: d.tags,
    relatedInformation: d.relatedInformation?.map((r) => ({
      resource: String(r.resource ?? ''),
      message: r.message,
      startLineNumber: r.startLineNumber,
      startColumn: r.startColumn,
      endLineNumber: r.endLineNumber,
      endColumn: r.endColumn,
    })),
  };
}

/** A diagnostic the Kotlin side reports, with Monaco's `startLineNumber` beside `line`. */
function fromKotlinDiagnostic(d) {
  return { startLineNumber: d.line, ...d };
}

/** For debugging a grammar: the tokens of `text` in `languageId`, per line, as Monaco's tokenize gives them. */
export async function tokenize(text, languageId) {
  const k = await load();
  return JSON.parse(k.aardinkTokenize(languageId, text));
}

/**
 * A Monarch grammar as JSON: RegExp literals (/.../) become their source, as the Kotlin side reads
 * regexes from strings; everything else is kept.
 */
function monarchToJson(value) {
  if (value instanceof RegExp) return value.source;
  if (Array.isArray(value)) return value.map(monarchToJson);
  if (value && typeof value === 'object') {
    return Object.fromEntries(Object.entries(value).map(([key, item]) => [key, monarchToJson(item)]));
  }
  return value;
}

/** A language configuration's RegExp literals, for JSON.stringify: VS Code's `{ pattern, flags }`. */
function regexAsPattern(key, value) {
  return value instanceof RegExp ? { pattern: value.source, flags: value.flags } : value;
}

/** The decorations owner deltaDecorations sets; each collection has its own. */
const DELTA_OWNER = 'delta';

/**
 * What the Kotlin side asks by name, and the host's function that answers it, read at each call. A
 * new provider is one line here; a name not here has no provider, and gets null.
 */
const PROVIDERS = new Map([
  ['completions', (providers) => providers.provideCompletionItems],
  ['hover', (providers) => providers.provideHover],
  ['diagnostics', (providers) => providers.provideDiagnostics &&
    ((text, ...rest) => Promise.resolve(providers.provideDiagnostics(text, ...rest)).then((list) => (list == null ? null : list.map(toKotlinDiagnostic))))],
  ['documentSymbols', (providers) => providers.provideDocumentSymbols],
  ['documentColors', (providers) => providers.provideDocumentColors],
  ['inlayHints', (providers) => providers.provideInlayHints],
  ['codeLenses', (providers) => providers.provideCodeLenses],
  // A click is about a command, so no text comes with it.
  ['runCodeLensCommand', (providers) => providers.runCodeLensCommand && ((_text, id, args, ...rest) => providers.runCodeLensCommand(id, args, ...rest))],
  ['formatOnType', (providers) => providers.provideOnTypeFormattingEdits],
  ['definition', (providers) => providers.provideDefinition],
  ['references', (providers) => providers.provideReferences],
  ['formatDocument', (providers) => providers.provideDocumentFormattingEdits],
  ['formatRange', (providers) => providers.provideDocumentRangeFormattingEdits],
  ['signatureHelp', (providers) => providers.provideSignatureHelp],
  // Monaco's context: the markers as Monaco has them.
  ['codeActions', (providers) => providers.provideCodeActions &&
    ((text, range, markers, ...rest) => providers.provideCodeActions(text, range, { markers: markers.map(fromKotlinDiagnostic) }, ...rest))],
  ['rename', (providers) => providers.provideRenameEdits],
  ['resolveRename', (providers) => providers.resolveRenameLocation],
  ['foldingRanges', (providers) => providers.provideFoldingRanges],
  // A Uint32Array's JSON is an object, so the numbers go as an array.
  ['semanticTokens', (providers) => providers.provideDocumentSemanticTokens &&
    ((text, ...rest) => Promise.resolve(providers.provideDocumentSemanticTokens(text, ...rest))
      .then((tokens) => (tokens == null ? null : { ...tokens, data: Array.from(tokens.data ?? []) })))],
  ['resolveCompletionItem', (providers) => providers.resolveCompletionItem && ((_text, item, ...rest) => providers.resolveCompletionItem(item, ...rest))],
  ['resolveCodeLens', (providers) => providers.resolveCodeLens],
]);

/**
 * A provider's arguments, with the trailing `{ aardinkModel: uri }` the Kotlin side adds turned into
 * the AardinkModel asked about: a provider gets the model as its last argument.
 */
function withModel(k, args) {
  const last = args[args.length - 1];
  if (last && typeof last === 'object' && typeof last.aardinkModel === 'string') {
    return [...args.slice(0, -1), modelObject(k, last.aardinkModel)];
  }
  return args;
}

/** Monaco's legend of a semantic tokens provider: `getLegend()`, or a `legend` given as data. */
function semanticLegend(providers) {
  if (!providers.provideDocumentSemanticTokens) return undefined;
  return typeof providers.getLegend === 'function' ? providers.getLegend() : providers.legend;
}

/** A provider's answer (a value or a Promise of one) as the Promise of JSON the Kotlin side awaits. */
function answer(provider, ...args) {
  if (!provider) return Promise.resolve(null);
  return Promise.resolve()
    .then(() => provider(...args))
    .then((value) => (value == null ? null : JSON.stringify(value, resourceAsUri)));
}

/** A workspace edit's `resource` as its URI string: an AardinkModel, a Monaco-style Uri or a string. */
function resourceAsUri(key, value) {
  if (key !== 'resource' || value == null || typeof value !== 'object') return value;
  return typeof value.uri === 'string' ? value.uri : String(value);
}

/**
 * Adds a language highlighted by a Monarch grammar, for createEditor's `language` option. See
 * index.d.ts for the definition and the providers.
 */
export async function registerLanguage(definition, providers = {}) {
  const k = await load();
  const grammar = monarchToJson(definition.grammar ?? {});
  if (definition.comments) grammar.comments = definition.comments;
  const error = k.aardinkRegisterLanguage(
    JSON.stringify({
      id: definition.id,
      extends: definition.extends,
      displayName: definition.displayName,
      extensions: definition.extensions,
      filenames: definition.filenames,
      inheritCompletions: definition.inheritCompletions,
      schema: definition.schema,
      configuration: JSON.parse(JSON.stringify(definition.configuration ?? null, regexAsPattern)),
      // On the providers, as on Monaco's completion provider; the Kotlin side reads it with the definition.
      triggerCharacters: providers.triggerCharacters,
      autoFormatTriggerCharacters: providers.provideOnTypeFormattingEdits ? providers.autoFormatTriggerCharacters : undefined,
      semanticTokensLegend: semanticLegend(providers),
      // Which providers there are: whether there is one decides whether a rename is offered and whose folds show.
      provided: [...PROVIDERS.keys()].filter((name) => PROVIDERS.get(name)(providers)),
      grammar,
    }),
    (method, text, argsJson) => answer(PROVIDERS.get(method)?.(providers), text, ...withModel(k, JSON.parse(argsJson))),
  );
  if (error) throw new Error(`Aardink: ${error}`);
}

/**
 * Has the language server at a WebSocket URL follow every editor of a language. See index.d.ts: it
 * resolves once asked, not once connected, and a server that cannot be reached costs no editor.
 */
export async function connectLanguageServer(url, languageId) {
  const k = await load();
  const id = k.aardinkConnectLanguageServer(String(url), languageId);
  return { dispose: () => k.aardinkDisconnectLanguageServer(id) };
}

/**
 * Has `provider.provideInlineCompletions` offer ghost text in every editor of a language, as Monaco's
 * registerInlineCompletionsProvider. See index.d.ts.
 */
export async function registerInlineCompletionsProvider(languageId, provider) {
  const k = await load();
  const id = k.aardinkRegisterInlineCompletionsProvider(
    languageId,
    (text, line, column) => answer((...args) => provider.provideInlineCompletions(...args), text, line, column),
  );
  return { dispose: () => k.aardinkDisposeInlineCompletionsProvider(id) };
}

/**
 * Adds a theme for createEditor's `theme` option, from Monaco's defineTheme data or VS Code theme
 * JSON, each as it is: the Kotlin side tells them apart by Monaco's `rules`.
 */
export async function registerTheme(name, theme) {
  const k = await load();
  const error = k.aardinkRegisterTheme(name, JSON.stringify(theme));
  if (error) throw new Error(`Aardink: ${error}`);
}

/** Monaco's name for registerTheme. */
export const defineTheme = registerTheme;

/**
 * Adds strings for the `locale` option, for a BCP 47 tag, in the JSON form of docs/i18n/en-US.json:
 * an object, or its JSON text.
 */
export async function registerStrings(tag, strings) {
  const k = await load();
  const json = typeof strings === 'string' ? strings : JSON.stringify(strings);
  const id = k.aardinkRegisterStrings(String(tag), json);
  if (!id) throw new Error(`Aardink: the strings for '${tag}' are not a JSON object`);
  return { dispose: () => k.aardinkDisposeStrings(id) };
}

/**
 * Adds a font for the `fontFamily` option, from a URL (fetched) or a font file's bytes (an
 * ArrayBuffer or a typed array). Resolves once the editors can use it; rejects for what is not a
 * TrueType or OpenType font.
 */
export async function registerFont(name, urlOrBytes) {
  const k = await load();
  let bytes = urlOrBytes;
  if (typeof urlOrBytes === 'string' || urlOrBytes instanceof URL) {
    const response = await fetch(urlOrBytes);
    if (!response.ok) throw new Error(`Aardink: could not fetch the font ${name}: ${response.status}`);
    bytes = await response.arrayBuffer();
  }
  const view = ArrayBuffer.isView(bytes) ? new Int8Array(bytes.buffer, bytes.byteOffset, bytes.byteLength) : new Int8Array(bytes);
  const error = k.aardinkRegisterFont(name, view);
  if (error) throw new Error(`Aardink: ${error}`);
}

/** Monaco's names for the built-in themes, as Aardink's. */
const MONACO_THEMES = { vs: 'vscode-light', 'vs-dark': 'vscode-dark' };

/**
 * Keeps only the fields the Kotlin side knows, translating Monaco's wordWrap ('on', 'off',
 * 'wordWrapColumn', 'bounded'), its { enabled } objects for minimap and stickyScroll (a plain
 * boolean works too), its guides, its hover delays and its lineNumbers.
 */
function toKotlinOptions(options) {
  const out = {};
  for (const key of ['language', 'fontSize', 'readOnly', 'showGutter', 'showLineNumbers', 'showFoldMarkers', 'tabSize', 'insertSpaces', 'highlightCurrentLine', 'renderWhitespace']) {
    if (options[key] !== undefined) out[key] = options[key];
  }
  if (options.theme !== undefined) out.theme = MONACO_THEMES[options.theme] ?? options.theme;
  if (options.wordWrap !== undefined) {
    const bounded = options.wordWrap === 'wordWrapColumn' || options.wordWrap === 'bounded';
    out.wordWrap = options.wordWrap === 'on' || options.wordWrap === true || bounded;
    out.wordWrapColumn = bounded ? options.wordWrapColumn ?? 80 : null;
  } else if (options.wordWrapColumn !== undefined) {
    out.wordWrapColumn = options.wordWrapColumn;
  }
  if (options.lineNumbers !== undefined) {
    // A function, Monaco's other form, cannot cross to the Kotlin side: it counts as 'on'.
    out.lineNumbers = typeof options.lineNumbers === 'string' ? options.lineNumbers : 'on';
  }
  if (options.guides !== undefined && options.guides !== null) {
    if (options.guides.indentation !== undefined) out.indentGuides = !!options.guides.indentation;
    // Monaco's 'active' shows only the caret's pair; here it shows them all.
    if (options.guides.bracketPairs !== undefined) out.bracketPairGuides = !!options.guides.bracketPairs;
  }
  if (options.hover !== undefined && options.hover !== null) {
    // Whole milliseconds within an Int: the Kotlin side takes one, and more would fail to decode.
    const ms = (value) => Math.min(2147483647, Math.max(0, Math.round(value)));
    if (Number.isFinite(options.hover.delay)) out.hoverDelay = ms(options.hover.delay);
    if (Number.isFinite(options.hover.hidingDelay)) out.hoverHidingDelay = ms(options.hover.hidingDelay);
  }
  if (options.rulers !== undefined) {
    // Monaco's { column, color } rulers keep their column; one colour comes from the theme.
    out.rulers = (options.rulers ?? []).map((r) => (typeof r === 'number' ? r : r?.column)).filter((c) => Number.isInteger(c));
  }
  for (const key of ['cursorStyle', 'cursorBlinking', 'wrappingIndent', 'cursorSurroundingLines', 'fontFamily']) {
    if (options[key] !== undefined) out[key] = options[key];
  }
  if (options.accessibilitySupport !== undefined) out.accessibilitySupport = String(options.accessibilitySupport);
  if (options.tabFocusMode !== undefined) out.tabFocusMode = !!options.tabFocusMode;
  if (options.ariaLabel !== undefined) out.ariaLabel = options.ariaLabel === null ? null : String(options.ariaLabel);
  if (options.locale !== undefined) out.locale = options.locale === null ? null : String(options.locale);
  for (const key of ['smoothScrolling', 'scrollBeyondLastLine', 'dragAndDrop']) {
    if (options[key] !== undefined) out[key] = !!options[key];
  }
  if (options.renderLineHighlight !== undefined) out.highlightCurrentLine = options.renderLineHighlight !== 'none';
  if (options.quickSuggestions !== undefined) {
    // Monaco's { other, comments, strings }: the editor opens the list in code, so `other` decides.
    const value = options.quickSuggestions;
    const other = typeof value === 'object' && value !== null ? value.other : value;
    out.quickSuggestions = other !== false && other !== 'off' && other !== undefined;
  }
  if (options.overviewRulerLanes !== undefined) out.overviewRuler = options.overviewRulerLanes > 0;
  if (options.overviewRuler !== undefined) out.overviewRuler = !!options.overviewRuler;
  if (options.occurrencesHighlight !== undefined) out.occurrencesHighlight = options.occurrencesHighlight !== false && options.occurrencesHighlight !== 'off';
  if (options.fontLigatures !== undefined) out.fontLigatures = options.fontLigatures !== false && options.fontLigatures !== 'off';
  for (const key of ['linkedEditing', 'colorDecorators', 'breadcrumbs', 'semanticHighlighting', 'codeLens', 'formatOnType']) {
    if (options[key] !== undefined) out[key] = !!options[key];
  }
  if (options.inlayHints !== undefined) {
    // Monaco's { enabled: 'on' | 'off' | 'onUnlessPressed' | 'offUnlessPressed' }; a key held down is not
    // read, so those two are their first word. A plain boolean works too.
    const value = options.inlayHints;
    const enabled = typeof value === 'object' && value !== null ? value.enabled ?? 'on' : value;
    out.inlayHints = !!enabled && enabled !== 'off' && enabled !== 'offUnlessPressed';
  }
  for (const key of ['minimap', 'stickyScroll', 'bracketPairColorization']) {
    const value = options[key];
    if (value !== undefined) out[key] = typeof value === 'object' && value !== null ? value.enabled !== false : !!value;
  }
  return out;
}

export async function createEditor(container, onChange, options = {}) {
  const k = await load();
  if (!container.id) container.id = `aardink-editor-${++generatedIds}`;
  const optionsJson = JSON.stringify(toKotlinOptions(options));
  // As Monaco: `model: null` is an editor with no model; a model of its own only when none is named.
  const id = 'model' in options
    ? k.aardinkCreateWithModel(container.id, uriOf(options.model), optionsJson)
    : k.aardinkCreate(container.id, options.value ?? '', optionsJson);
  if (id === 0) throw new Error('Aardink: the model is disposed or shown in another editor');
  return buildEditor(k, id, onChange, () => k.aardinkDispose(id));
}

/**
 * The AardinkEditor for the Kotlin handle `id`. `stop` ends what the handle belongs to: for an editor
 * of its own that is the handle, for a side of a diff editor nothing, as the diff editor ends both.
 */
function buildEditor(k, id, onChange, stop) {

  // The Kotlin side holds one listener of each kind; fan out to any number here.
  const contentListeners = new Set();
  const cursorListeners = new Set();
  const diagnosticsListeners = new Set();
  const selectionListeners = new Set();
  const focusListeners = new Set();
  const blurListeners = new Set();
  k.aardinkOnContentChange(id, (text, versionId, kind, changesJson) => {
    if (contentListeners.size === 0) return;
    const event = {
      versionId,
      isUndoing: kind === 'undo',
      isRedoing: kind === 'redo',
      isFlush: kind === 'flush',
      changes: JSON.parse(changesJson),
    };
    contentListeners.forEach((listener) => listener(text, event));
  });
  k.aardinkOnCursorChange(id, (line, column) => cursorListeners.forEach((listener) => listener(line, column)));
  k.aardinkOnSelectionChange(id, (json) => {
    if (selectionListeners.size === 0) return;
    const { selections, reason, source } = JSON.parse(json);
    const all = selections.map(withRange);
    const event = { selection: all[0], secondarySelections: all.slice(1), reason, source };
    selectionListeners.forEach((listener) => listener(event));
  });
  k.aardinkOnFocusChange(id, (focused) => (focused ? focusListeners : blurListeners).forEach((listener) => listener()));
  k.aardinkOnDiagnosticsChange(id, (json) => {
    if (diagnosticsListeners.size === 0) return;
    const diagnostics = JSON.parse(json).map(fromKotlinDiagnostic);
    diagnosticsListeners.forEach((listener) => listener(diagnostics));
  });
  if (onChange) contentListeners.add(onChange);

  let disposed = false;
  const modelListeners = new Set();
  // What the last host action run returned, so getAction().run() can wait for it: the Kotlin
  // side calls `run` as a () -> Unit and drops the value.
  let actionResult;

  const scrollListeners = new Set();
  k.aardinkOnScrollChange(id, (json) => {
    if (!scrollListeners.size) return;
    const event = JSON.parse(json);
    for (const listener of scrollListeners) listener(event);
  });

  // Unlike the listeners above, the Kotlin side hears of these only while there is one: with none it
  // opens http and https links itself. It does that in the click, which a popup blocker wants.
  const linkListeners = new Set();
  const openLink = (target) => linkListeners.forEach((listener) => listener(target));
  const searchListeners = new Set();
  const searchWorkspace = (json) => {
    const args = JSON.parse(json);
    searchListeners.forEach((listener) => listener(args));
  };

  // Decorations: those set through deltaDecorations, with their ids, and each collection's own.
  let deltaDecorations = [];
  let nextDecorationId = 1;
  let nextCollection = 1;

  const editor = {
    getValue: () => k.aardinkGetValue(id),
    setValue: (text) => k.aardinkSetValue(id, text),
    replaceValue: (text) => k.aardinkReplaceValue(id, text),
    executeEdits(source, edits, endCursorState) {
      // `source` only names the edit in Monaco; a cursor-state computer function is not called.
      const selections = Array.isArray(endCursorState) && endCursorState.length ? endCursorState.map(toKotlinSelection) : null;
      const result = k.aardinkExecuteEdits(id, JSON.stringify(edits.map(toKotlinEdit)), JSON.stringify(selections));
      if (result === 'read-only') return false;
      if (result) throw new Error(`Aardink: ${result}`);
      return true;
    },
    updateOptions: (patch) => k.aardinkUpdateOptions(id, JSON.stringify(toKotlinOptions(patch))),
    onDidChangeContent(listener) {
      contentListeners.add(listener);
      return () => contentListeners.delete(listener);
    },
    onDidChangeCursor(listener) {
      cursorListeners.add(listener);
      return () => cursorListeners.delete(listener);
    },
    onDidChangeCursorSelection(listener) {
      selectionListeners.add(listener);
      return () => selectionListeners.delete(listener);
    },
    onDidFocusEditorText(listener) {
      focusListeners.add(listener);
      return () => focusListeners.delete(listener);
    },
    onDidBlurEditorText(listener) {
      blurListeners.add(listener);
      return () => blurListeners.delete(listener);
    },
    getPosition: () => JSON.parse(k.aardinkGetPosition(id)),
    setPosition: (position) => k.aardinkSetPosition(id, position.lineNumber, position.column),
    revealLine: (line) => k.aardinkRevealLine(id, line, false),
    revealLineInCenter: (line) => k.aardinkRevealLine(id, line, true),
    revealRange: (range) => k.aardinkRevealRange(id, range.startLineNumber, range.startColumn, false),
    revealRangeInCenter: (range) => k.aardinkRevealRange(id, range.startLineNumber, range.startColumn, true),
    trigger: (source, handlerId, payload) => k.aardinkTrigger(id, handlerId, JSON.stringify(payload ?? null)),
    addCommand(keybinding, handler) {
      const commandId = k.aardinkAddCommand(id, String(keybinding), () => handler());
      return commandId || null;
    },
    addAction(descriptor) {
      const keybindings = (descriptor.keybindings ?? []).map(String);
      k.aardinkAddAction(id, descriptor.id, descriptor.label, keybindings.join('\n'), descriptor.contextMenuGroupId != null, () => {
        actionResult = descriptor.run(editor);
      });
      return { dispose: () => k.aardinkRemoveAction(id, descriptor.id) };
    },
    getAction(actionId) {
      const label = k.aardinkActionLabel(id, actionId);
      if (!label) return null;
      return {
        id: actionId,
        label,
        isSupported: () => k.aardinkCanTrigger(id, actionId),
        run() {
          actionResult = undefined;
          try {
            k.aardinkTrigger(id, actionId, 'null');
          } catch (e) {
            return Promise.reject(e);
          }
          const result = actionResult;
          actionResult = undefined;
          // Settles with a host action's own promise; one of the editor's own has only started.
          return Promise.resolve(result).then(() => undefined);
        },
      };
    },
    setDiagnostics(diagnostics, owner) {
      if (owner !== undefined && owner !== null) {
        k.aardinkSetModelMarkers(id, String(owner), JSON.stringify((diagnostics ?? []).map(toKotlinDiagnostic)));
      } else {
        k.aardinkSetDiagnostics(id, JSON.stringify(diagnostics == null ? null : diagnostics.map(toKotlinDiagnostic)));
      }
    },
    setModelMarkers: (owner, markers) => k.aardinkSetModelMarkers(id, String(owner), JSON.stringify((markers ?? []).map(toKotlinDiagnostic))),
    getVisibleRanges: () => JSON.parse(k.aardinkGetVisibleRanges(id)),
    getScrollTop: () => k.aardinkGetScrollTop(id),
    setScrollTop: (top) => k.aardinkSetScrollTop(id, Number(top)),
    getScrollHeight: () => k.aardinkGetScrollHeight(id),
    onDidScrollChange(listener) {
      scrollListeners.add(listener);
      return () => scrollListeners.delete(listener);
    },
    onSearchWorkspace(listener) {
      if (searchListeners.size === 0) k.aardinkOnSearchWorkspace(id, searchWorkspace);
      searchListeners.add(listener);
      return {
        dispose() {
          searchListeners.delete(listener);
          if (searchListeners.size === 0 && !disposed) k.aardinkOnSearchWorkspace(id, null);
        },
      };
    },
    onOpenLink(listener) {
      if (linkListeners.size === 0) k.aardinkOnOpenLink(id, openLink);
      linkListeners.add(listener);
      return {
        dispose() {
          linkListeners.delete(listener);
          if (linkListeners.size === 0 && !disposed) k.aardinkOnOpenLink(id, null);
        },
      };
    },
    layout: () => k.aardinkLayout(id),
    onDidChangeDiagnostics(listener) {
      diagnosticsListeners.add(listener);
      return () => diagnosticsListeners.delete(listener);
    },
    revalidate: () => k.aardinkRevalidate(id),
    deltaDecorations(oldIds, newDecorations) {
      // Monaco's ids, kept here in the order the Kotlin side keeps the ranges, which follow the edits.
      // A range it no longer has (setValue drops them all) is a decoration gone, not one to restore.
      const ranges = JSON.parse(k.aardinkGetDecorationRanges(id, DELTA_OWNER));
      const removed = new Set(oldIds ?? []);
      const kept = [];
      deltaDecorations.forEach((decoration, i) => {
        if (ranges[i] !== undefined && !removed.has(decoration.id)) kept.push({ ...decoration, range: ranges[i] });
      });
      const added = (newDecorations ?? []).map((decoration) => ({ id: `aardink-decoration-${nextDecorationId++}`, ...decoration }));
      deltaDecorations = kept.concat(added);
      k.aardinkSetDecorations(id, DELTA_OWNER, JSON.stringify(deltaDecorations.map(({ range, options }) => ({ range, options }))));
      return added.map((decoration) => decoration.id);
    },
    createDecorationsCollection(decorations) {
      const owner = `collection-${nextCollection++}`;
      let items = [];
      const plain = (list) => (list ?? []).map(({ range, options }) => ({ range, options }));
      const write = () => {
        k.aardinkSetDecorations(id, owner, JSON.stringify(items));
        return items.map((_, i) => `${owner}-${i}`);
      };
      // The items as the Kotlin side has them now: their ranges moved along with the edits, and
      // none it has dropped (setValue drops them all).
      const sync = () => {
        const ranges = collection.getRanges();
        items = items.slice(0, ranges.length).map((item, i) => ({ ...item, range: ranges[i] }));
      };
      const collection = {
        get length() {
          return collection.getRanges().length;
        },
        getRanges: () => JSON.parse(k.aardinkGetDecorationRanges(id, owner)),
        set(list) {
          items = plain(list);
          return write();
        },
        append(list) {
          sync();
          items = items.concat(plain(list));
          return write();
        },
        clear() {
          items = [];
          write();
        },
      };
      if (decorations) collection.set(decorations);
      return collection;
    },
    getDocumentSymbols: () => JSON.parse(k.aardinkGetDocumentSymbols(id)),
    getSymbolPathAt: (position) => JSON.parse(k.aardinkGetSymbolPathAt(id, position.lineNumber, position.column)),
    revealPosition: (line, column) => k.aardinkRevealPosition(id, line, column),
    setBaseline: (text) => k.aardinkSetBaseline(id, text ?? ''),
    format: () => new Promise((resolve) => k.aardinkFormat(id, resolve)),
    focus: () => k.aardinkFocus(id),
    getSelections: () => JSON.parse(k.aardinkGetSelections(id)).map(withRange),
    setSelections: (selections) => k.aardinkSetSelections(id, JSON.stringify(selections.map(toKotlinSelection))),
    canUndo: () => k.aardinkCanUndo(id),
    canRedo: () => k.aardinkCanRedo(id),
    pushUndoStop: () => k.aardinkPushUndoStop(id),
    getAlternativeVersionId: () => k.aardinkGetAlternativeVersionId(id),
    showFind: () => k.aardinkShowFind(id),
    undo: () => k.aardinkUndo(id),
    redo: () => k.aardinkRedo(id),
    getModel: () => modelObject(k, k.aardinkGetModel(id)),
    setModel(model) {
      const error = k.aardinkSetModel(id, uriOf(model));
      if (error) throw new Error(`Aardink: ${error}`);
    },
    onDidChangeModel(listener) {
      if (modelListeners.size === 0 && !disposed) {
        k.aardinkOnDidChangeModel(id, (json) => {
          const event = JSON.parse(json);
          for (const each of [...modelListeners]) each(event);
        });
      }
      modelListeners.add(listener);
      return {
        dispose() {
          modelListeners.delete(listener);
          if (modelListeners.size === 0 && !disposed) k.aardinkOnDidChangeModel(id, null);
        },
      };
    },
    saveViewState: () => JSON.parse(k.aardinkSaveViewState(id)),
    restoreViewState(state) {
      if (state) k.aardinkRestoreViewState(id, JSON.stringify(state));
    },
    dispose() {
      if (disposed) return;
      disposed = true;
      editorObjects.delete(id);
      modelListeners.clear();
      contentListeners.clear();
      cursorListeners.clear();
      diagnosticsListeners.clear();
      selectionListeners.clear();
      focusListeners.clear();
      blurListeners.clear();
      scrollListeners.clear();
      linkListeners.clear();
      searchListeners.clear();
      stop();
    },
  };
  editorObjects.set(id, editor);
  return editor;
}

/** What a diff editor's own options say, in the Kotlin side's shape, with the editor options both sides share. */
function toKotlinDiffOptions(options) {
  const out = toKotlinOptions(options);
  for (const key of ['renderSideBySide', 'ignoreTrimWhitespace', 'originalEditable', 'renderIndicators', 'enableSplitViewResizing']) {
    if (options[key] !== undefined) out[key] = !!options[key];
  }
  for (const key of ['renderSideBySideInlineBreakpoint', 'maxComputationTime']) {
    if (options[key] !== undefined) out[key] = Math.max(0, Math.round(Number(options[key])));
  }
  if (options.hideUnchangedRegions !== undefined && options.hideUnchangedRegions !== null) {
    // Monaco's { enabled, contextLineCount, minimumLineCount, revealLineCount }: the first two are read.
    const value = options.hideUnchangedRegions;
    const hidden = {};
    if (typeof value === 'object') {
      if (value.enabled !== undefined) hidden.enabled = !!value.enabled;
      if (value.contextLineCount !== undefined) hidden.contextLineCount = Math.max(1, Math.round(Number(value.contextLineCount)));
    } else {
      hidden.enabled = !!value;
    }
    out.hideUnchangedRegions = hidden;
  }
  return out;
}

/**
 * Mounts a diff editor that fills `container`: two editors, side by side or inline, with what differs
 * between their texts marked. See index.d.ts.
 */
export async function createDiffEditor(container, options = {}) {
  const k = await load();
  if (!container.id) container.id = `aardink-editor-${++generatedIds}`;
  const [diffId, originalId, modifiedId] = JSON.parse(
    k.aardinkCreateDiff(container.id, options.original ?? '', options.modified ?? '', JSON.stringify(toKotlinDiffOptions(options))),
  );
  // A side's dispose ends only what the host registered on it: the diff editor ends both sides.
  const originalEditor = buildEditor(k, originalId, undefined, () => {});
  const modifiedEditor = buildEditor(k, modifiedId, undefined, () => {});

  const updateListeners = new Set();
  k.aardinkOnDidUpdateDiff(diffId, () => updateListeners.forEach((listener) => listener()));

  let disposed = false;
  return {
    getOriginalEditor: () => originalEditor,
    getModifiedEditor: () => modifiedEditor,
    setOriginalValue: (text) => k.aardinkDiffSetValues(diffId, String(text), null),
    setModifiedValue: (text) => k.aardinkDiffSetValues(diffId, null, String(text)),
    getLineChanges: () => JSON.parse(k.aardinkDiffLineChanges(diffId)),
    onDidUpdateDiff(listener) {
      updateListeners.add(listener);
      return { dispose: () => updateListeners.delete(listener) };
    },
    goToDiff: (target) => {
      k.aardinkDiffGoTo(diffId, target !== 'previous');
    },
    revertChange: (index) => k.aardinkDiffRevert(diffId, index),
    getModel: () => ({ original: originalEditor.getModel(), modified: modifiedEditor.getModel() }),
    setModel(model) {
      const error = k.aardinkDiffSetModel(diffId, uriOf(model?.original), uriOf(model?.modified));
      if (error) throw new Error(`Aardink: ${error}`);
    },
    updateOptions: (patch) => k.aardinkDiffUpdateOptions(diffId, JSON.stringify(toKotlinDiffOptions(patch))),
    dispose() {
      if (disposed) return;
      disposed = true;
      updateListeners.clear();
      originalEditor.dispose();
      modifiedEditor.dispose();
      k.aardinkDiffDispose(diffId);
    },
  };
}
