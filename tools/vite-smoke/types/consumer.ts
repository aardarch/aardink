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

// A page written in TypeScript against index.d.ts, using every name it exports: types.test.mjs
// compiles it (nothing runs it) and fails when an export is missing here. The typings are stable API
// (docs/API_STABILITY.md), so a line here that stops compiling is a break to list in the migration
// guide, not a line to change quietly.

import {
  CompletionItemInsertTextRule,
  connectLanguageServer,
  createDiffEditor,
  createEditor,
  createModel,
  defineTheme,
  getModel,
  getModels,
  onDidCreateModel,
  preloadAardink,
  registerEditorOpener,
  registerFont,
  registerInlineCompletionsProvider,
  registerLanguage,
  registerStrings,
  registerTheme,
  setModelLanguage,
  setModelMarkers,
  tokenize,
  version,
} from '@aardarch/aardink-web';
import type {
  AardinkAction,
  AardinkActionDescriptor,
  AardinkCharChange,
  AardinkCharacterPair,
  AardinkCodeAction,
  AardinkCodeLens,
  AardinkColorInformation,
  AardinkCompletionItem,
  AardinkCompletionList,
  AardinkConfigurationRegExp,
  AardinkContentChange,
  AardinkContentWidget,
  AardinkContentWidgetPosition,
  AardinkDecorationOptions,
  AardinkDecorationsCollection,
  AardinkDiagnostic,
  AardinkDiffEditor,
  AardinkDiffOptions,
  AardinkDocumentSymbol,
  AardinkEditOperation,
  AardinkEditor,
  AardinkEditorOpener,
  AardinkGlyphMarginWidget,
  AardinkHover,
  AardinkInlayHint,
  AardinkInlineCompletion,
  AardinkInlineCompletions,
  AardinkInlineCompletionsProvider,
  AardinkKeyboardEvent,
  AardinkLanguageConfiguration,
  AardinkLanguageDefinition,
  AardinkLanguageProviders,
  AardinkLineChange,
  AardinkLocation,
  AardinkModel,
  AardinkModelChangedEvent,
  AardinkModelContentChange,
  AardinkModelDeltaDecoration,
  AardinkMouseEvent,
  AardinkMouseTarget,
  AardinkOnEnterRule,
  AardinkOptions,
  AardinkOverlayWidget,
  AardinkPasteEvent,
  AardinkPosition,
  AardinkRange,
  AardinkRelatedInformation,
  AardinkSelection,
  AardinkSelectionChangeEvent,
  AardinkSignatureHelp,
  AardinkTextEdit,
  AardinkThemeData,
  AardinkViewState,
  AardinkViewZone,
  AardinkViewZoneChangeAccessor,
  AardinkWorkspaceEdit,
  AardinkWorkspaceSearch,
  AardinkXmlAttribute,
  AardinkXmlElement,
  AardinkXmlSchema,
} from '@aardarch/aardink-web';

const range: AardinkRange = { startLineNumber: 1, startColumn: 1, endLineNumber: 1, endColumn: 4 };
const position: AardinkPosition = { lineNumber: 1, column: 1 };
const selection: AardinkSelection = { selectionStartLineNumber: 1, selectionStartColumn: 1, positionLineNumber: 1, positionColumn: 4 };

const related: AardinkRelatedInformation = { resource: new URL('file:///a.kt'), message: 'declared here', ...range };
const diagnostic: AardinkDiagnostic = {
  ...range,
  message: 'unused',
  severity: 'warning',
  code: { value: 'W1', target: 'https://example.com/W1' },
  tags: [1],
  relatedInformation: [related],
};

// ── A language ──────────────────────────────────────────────────────────────

const color: AardinkXmlAttribute = { type: 'color', values: ['red', { value: 'blue', doc: 'Blue' }] };
const box: AardinkXmlElement = { doc: 'A box', attributes: { color }, children: [] };
const schema: AardinkXmlSchema = { roots: ['box'], elements: { box } };

const word: AardinkConfigurationRegExp = { pattern: '^\\s*end', flags: 'i' };
const brace: AardinkCharacterPair = ['{', '}'];
const onEnter: AardinkOnEnterRule = { beforeText: /\{$/, afterText: word, action: { indent: 'indentOutdent' } };
const configuration: AardinkLanguageConfiguration = {
  comments: { lineComment: '//', blockComment: ['/*', '*/'] },
  brackets: [brace],
  autoClosingPairs: [brace, { open: '"', close: '"', notIn: ['string'] }],
  onEnterRules: [onEnter],
  folding: { markers: { start: '#region', end: '#endregion' } },
};
const language: AardinkLanguageDefinition = { id: 'boxes', extends: 'xml', grammar: {}, schema, configuration };

const item: AardinkCompletionItem = {
  label: 'box',
  kind: 'element',
  insertText: '<box>$0</box>',
  insertTextRules: CompletionItemInsertTextRule.InsertAsSnippet | CompletionItemInsertTextRule.KeepWhitespace,
  range: { insert: range, replace: range },
};
const list: AardinkCompletionList = { suggestions: [item], incomplete: false };
const hover: AardinkHover = { title: 'box', contents: 'A **box**' };
const symbol: AardinkDocumentSymbol = { name: 'box', kind: 4, range, children: [] };
const swatch: AardinkColorInformation = { range, color: { red: 1, green: 0, blue: 0, alpha: 1 } };
const hint: AardinkInlayHint = { position, label: 'width:', tooltip: { value: 'In *dp*' } };
const lens: AardinkCodeLens = { range, command: { id: 'run', title: 'Run', arguments: [1] } };
const location: AardinkLocation = { uri: 'file:///a.kt', range };
const signature: AardinkSignatureHelp = {
  signatures: [{ label: 'f(a)', parameters: [{ label: [2, 3] }] }],
  activeSignature: 0,
  activeParameter: 0,
};
const textEdit: AardinkTextEdit = { range, text: null };
const workspaceEdit: AardinkWorkspaceEdit = { edits: [{ resource: 'file:///a.kt', textEdit }] };
const action: AardinkCodeAction = { title: 'Remove', kind: 'quickfix', isPreferred: true, edit: workspaceEdit };

const providers: AardinkLanguageProviders = {
  triggerCharacters: ['<'],
  provideCompletionItems: async (text, line, column) => (text.length > line + column ? list : [item]),
  provideHover: () => hover,
  provideDiagnostics: (text) => (text ? [diagnostic] : []),
  provideDocumentSymbols: () => [symbol],
  provideDocumentColors: () => [swatch],
  provideInlayHints: (_text, about) => (about.startLineNumber === 1 ? [hint] : null),
  provideCodeLenses: async () => [lens],
  runCodeLensCommand: (id, args) => console.log(id, args.length),
  provideDefinition: () => location,
  provideReferences: () => [location],
  provideDocumentFormattingEdits: (_text, options) => (options.insertSpaces ? [textEdit] : null),
  provideSignatureHelp: () => ({ value: signature }),
  provideCodeActions: (_text, _range, context) => (context.markers.length ? { actions: [action] } : null),
  provideRenameEdits: (_text, _line, _column, newName) => (newName ? workspaceEdit : { rejectReason: 'empty' }),
  provideFoldingRanges: () => [{ start: 1, end: 3, kind: 'region' }],
  resolveCodeLens: (_text, unresolved) => unresolved,
};

const ghost: AardinkInlineCompletion = { insertText: { snippet: 'for ($1) {}' }, range };
const ghosts: AardinkInlineCompletions = { items: [ghost] };
const assistant: AardinkInlineCompletionsProvider = { provideInlineCompletions: async (_text, line) => (line > 1 ? ghosts : [ghost]) };

const theme: AardinkThemeData = { base: 'vs-dark', rules: [{ token: 'tag', foreground: 'ff0000' }], colors: {} };

// ── An editor ───────────────────────────────────────────────────────────────

const options: AardinkOptions = {
  value: '<box/>',
  language: 'boxes',
  theme: 'boxes-dark',
  wordWrap: 'on',
  highlightCurrentLine: true,
  overviewRuler: true,
  minimap: { enabled: true },
  locale: null,
};

function watch(editor: AardinkEditor): () => void {
  const stops = [
    editor.onDidChangeContent((text: string, change: AardinkContentChange) => {
      const first: AardinkModelContentChange | undefined = change.changes[0];
      console.log(text.length, change.versionId, first?.text);
    }),
    editor.onDidChangeCursorSelection((event: AardinkSelectionChangeEvent) => console.log(event.selection.positionColumn, event.reason)),
    editor.onDidScrollChange((event) => console.log(event.scrollTop)),
  ];
  const search = editor.onSearchWorkspace((found: AardinkWorkspaceSearch) => console.log(found.query, found.isRegex));
  return () => {
    for (const stop of stops) stop();
    search.dispose();
  };
}

function edit(editor: AardinkEditor): boolean {
  const operation: AardinkEditOperation = { range, text: 'new', forceMoveMarkers: true };
  const style: AardinkDecorationOptions = { backgroundColor: '#ff0', after: { content: ' ok' }, hoverMessage: ['a', { value: 'b' }] };
  const decoration: AardinkModelDeltaDecoration = { range, options: style };
  const decorations: AardinkDecorationsCollection = editor.createDecorationsCollection([decoration]);
  const ids: string[] = decorations.append([decoration]);
  const descriptor: AardinkActionDescriptor = { id: 'boxes.run', label: 'Run', keybindings: ['CtrlCmd+R'], run: (on) => on.focus() };
  editor.addAction(descriptor).dispose();
  const found: AardinkAction | null = editor.getAction('editor.action.formatDocument');
  void found?.run();
  const view: AardinkViewState | null = editor.saveViewState();
  editor.restoreViewState(view);
  editor.setModelMarkers('boxes', [diagnostic]);
  editor.setSelections([selection]);
  return ids.length > 0 && editor.executeEdits('boxes', [operation], [selection]);
}

// ── Zones, widgets and events ───────────────────────────────────────────────

function surfaces(editor: AardinkEditor): void {
  editor.updateOptions({ placeholder: 'Type here', readOnlyMessage: { value: 'Locked' }, glyphMargin: true });
  const domNode = document.createElement('div');
  const zone: AardinkViewZone = { afterLineNumber: 1, heightInLines: 2, domNode };
  editor.changeViewZones((accessor: AardinkViewZoneChangeAccessor) => {
    const id = accessor.addZone(zone);
    accessor.layoutZone(id);
    accessor.removeZone(id);
  });
  const place: AardinkContentWidgetPosition = { position: { lineNumber: 1, column: 1 }, preference: [2, 1] };
  const content: AardinkContentWidget = {
    getId: () => 'boxes.content',
    getDomNode: () => domNode,
    getPosition: () => place,
  };
  editor.addContentWidget(content);
  editor.layoutContentWidget(content);
  editor.removeContentWidget(content);
  const overlay: AardinkOverlayWidget = { getId: () => 'boxes.overlay', getDomNode: () => domNode, getPosition: () => ({ preference: 0 }) };
  editor.addOverlayWidget(overlay);
  editor.removeOverlayWidget(overlay);
  const glyph: AardinkGlyphMarginWidget = {
    getId: () => 'boxes.glyph',
    getDomNode: () => domNode,
    getPosition: () => ({ range: { startLineNumber: 1, startColumn: 1, endLineNumber: 1, endColumn: 1 } }),
  };
  editor.addGlyphMarginWidget(glyph);
  editor.removeGlyphMarginWidget(glyph);
  const listeners = [
    editor.onMouseDown(({ event, target }: AardinkMouseEvent) => {
      if (target.type === 2) event.preventDefault();
    }),
    editor.onMouseMove(({ target }) => console.log(target.position?.lineNumber)),
    editor.onMouseLeave(() => undefined),
    editor.onContextMenu(({ event }) => event.preventDefault()),
    editor.onKeyDown((event: AardinkKeyboardEvent) => console.log(event.code)),
    editor.onKeyUp((event) => console.log(event.key)),
    editor.onDidPaste((event: AardinkPasteEvent) => console.log(event.range.startLineNumber, event.text)),
  ];
  for (const each of listeners) each.dispose();
  const target: AardinkMouseTarget | null = editor.getTargetAtClientPoint(1, 1);
  console.log(target?.type);
}

// ── The page ────────────────────────────────────────────────────────────────

export async function page(container: HTMLElement): Promise<void> {
  await preloadAardink();
  await registerLanguage(language, providers);
  await registerTheme('boxes-dark', theme);
  await defineTheme('boxes-vscode', { type: 'dark', tokenColors: [] });
  await registerFont('Mono', new URL('https://example.com/mono.ttf'));
  const strings = await registerStrings('nl', { find: 'Zoeken' });
  const completions = await registerInlineCompletionsProvider('boxes', assistant);
  const server = await connectLanguageServer('wss://example.com/lsp', 'kotlin');

  const created = await onDidCreateModel((model: AardinkModel) => console.log(model.uri));
  const openKotlin: AardinkEditorOpener = { openCodeEditor: (source, resource) => source !== null && String(resource).endsWith('.kt') };
  const opener = await registerEditorOpener(openKotlin);
  const original = await createModel('<box/>', 'boxes', 'file:///original.xml');
  const modified = (await getModel('file:///modified.xml')) ?? (await createModel('<box></box>'));
  await setModelLanguage(modified, 'boxes');
  await setModelMarkers(modified, 'boxes', [diagnostic]);
  console.log(version, (await getModels()).length, (await tokenize('<box/>', 'boxes'))[0]?.[0]?.type);

  const editor: AardinkEditor = await createEditor(container, (text) => console.log(text), options);
  const changed = editor.onDidChangeModel((event: AardinkModelChangedEvent) => console.log(String(event.oldModelUrl), String(event.newModelUrl)));
  changed.dispose();
  const stop = watch(editor);
  edit(editor);
  surfaces(editor);

  const diffOptions: AardinkDiffOptions = { renderSideBySide: true, hideUnchangedRegions: { enabled: true } };
  const diff: AardinkDiffEditor = await createDiffEditor(container, diffOptions);
  diff.setModel({ original, modified });
  const changes: AardinkLineChange[] = diff.getLineChanges();
  const characters: AardinkCharChange[] | undefined = changes[0]?.charChanges;
  console.log(characters?.length);

  stop();
  diff.dispose();
  editor.dispose();
  for (const handle of [strings, completions, server, created, opener]) handle.dispose();
}
