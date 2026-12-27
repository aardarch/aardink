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

// Serves the production build (`vite build` output) and drives it in headless Chrome:
// the in-page checks in src/main.js must all pass, no request may fail (a missing .wasm or
// font shows up here), and a screenshot is written to dist/smoke.png for a human to eyeball.
//
//   pnpm install && pnpm smoke          # CHROME_BIN overrides the Chrome location

import { createHash } from 'node:crypto';
import { readdirSync, readFileSync } from 'node:fs';
import { MOUNT, startHarness, withoutTouch } from './harness.mjs';
import { startLoopbackLsp } from './loopback-lsp.mjs';

// Which binaries ran, so a failure on CI can be compared with a local build of the same commit.
for (const file of readdirSync('dist/assets').filter((f) => f.endsWith('.wasm'))) {
  console.log(`${file} sha256 ${createHash('sha256').update(readFileSync(`dist/assets/${file}`)).digest('hex').slice(0, 16)}`);
}

// The step under way, so a page error says what set it off: an uncaught error reaches the page
// on its own schedule, and the list of failures is only printed at the end.
let phase;
let phaseStarted;
let harness;
function setPhase(name) {
  phase = name;
  phaseStarted = Date.now();
  console.log(`  .. ${name}`);
}

// A step that never finishes (a promise in the page that never settles) fails the run and says
// which step it was, instead of leaving pre-push waiting with nothing on screen.
const PHASE_LIMIT_MS = 120_000;
setInterval(() => {
  if (Date.now() - phaseStarted < PHASE_LIMIT_MS) return;
  console.error(`  stuck for ${PHASE_LIMIT_MS / 1000}s during ${phase}`);
  harness?.browser.process()?.kill();
  process.exit(1);
}, 1000).unref();

setPhase('starting Chrome');
harness = await startHarness();
const { browser, url } = harness;
const failures = [];
const notices = [];

// Upstream console output we cannot fix here. Printed, not fatal; revisit on each Compose/Kotlin bump.
const KNOWN_UPSTREAM = [
  // Logged by the Kotlin 2.4.20 glue the first time anything reads `wasmExports.memory`. The reader
  // is Compose Multiplatform resources' copyArrayBufferToWasmMemory (1.12.1, still in 1.13.0-alpha01),
  // which Res.readBytes uses to load the bundled font. Not in Aardink's code.
  /Accessing `memory` via `wasmExports` is deprecated/,
];

// What a step sets off on purpose, for as long as that step wants it. Not printed.
let expectedConsole = [];

/** Fails the run on what a page says went wrong. */
function watch(page) {
  page.on('requestfailed', (r) => failures.push(`request failed: ${r.url()} (${r.failure()?.errorText})`));
  page.on('response', (r) => { if (r.status() >= 400) failures.push(`HTTP ${r.status()}: ${r.url()}`); });
  page.on('pageerror', (e) => failures.push(`page error during ${phase}: ${e.stack || e.message}`));
  page.on('console', (m) => {
    if (m.type() !== 'error' && !m.text().startsWith('Aardink:')) return;
    if (expectedConsole.some((re) => re.test(m.text()))) return;
    (KNOWN_UPSTREAM.some((re) => re.test(m.text())) ? notices : failures).push(`console: ${m.text()}`);
  });
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

/**
 * A page with no touch screen, where completions show in the list that Enter reaches. It keeps what
 * `window.open` was called with and in what state, and tries one popup of its own before any
 * gesture: only if the blocker stops that does getting past it mean anything.
 */
async function desktopPage() {
  const page = await browser.newPage();
  await withoutTouch(page);
  await page.setViewport({ width: 900, height: 500 });
  watch(page);
  await page.evaluateOnNewDocument(() => {
    window.__popupWithoutGesture = window.open('about:blank') !== null;
    window.__opens = [];
    // The pointer event whose task this is, if any. Not window.event: Compose's listeners are in a
    // shadow tree, where that is always undefined.
    for (const type of ['pointerdown', 'mousedown', 'pointerup', 'mouseup', 'click']) {
      window.addEventListener(type, () => {
        window.__inTaskOf = type;
        setTimeout(() => { window.__inTaskOf = null; });
      }, true);
    }
    const open = window.open;
    window.open = function (url, target, features) {
      window.__opens.push({ url, target, features, active: navigator.userActivation.isActive, task: window.__inTaskOf ?? null });
      return open.call(this, url, target, features);
    };
  });
  await page.goto(url, { waitUntil: 'load' });
  await page.waitForFunction(() => window.__aardinkSmoke?.done, { timeout: 60000 });
  return page;
}

/** A provider's arguments and answer through the dispatcher, set off by the real mouse and by the editor's own schedule. */
async function dispatcherCheck(page) {
  setPhase('provider dispatcher');
  expectedConsole = [/^Aardink: a language provider failed: .*no diagnostics here/];
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, registerLanguage } = window.__aardink;
    window.__asked = [];
    await registerLanguage(
      { id: 'toy-dispatch', grammar: { tokenizer: { root: [[/\w+/, 'text']] } } },
      {
        provideHover: async (text, line, column) => {
          window.__asked.push({ text, line, column });
          return { contents: 'dispatched' };
        },
        provideDocumentSymbols: () => [{
          name: 'dispatched',
          kind: 11,
          range: { startLineNumber: 1, startColumn: 1, endLineNumber: 2, endColumn: 5 },
        }],
        // Rejected, and asked on the editor's own schedule: it costs that answer and nothing else.
        provideDiagnostics: () => Promise.reject(new Error('no diagnostics here')),
      },
    );
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'first line\nsecond line', language: 'toy-dispatch' });
  }, MOUNT);
  await sleep(1000);
  await page.mouse.move(150, 30);
  await page.mouse.move(151, 30);
  await page.waitForFunction(() => window.__asked.length > 0, { timeout: 5000 }).catch(() => {});
  const asked = await page.evaluate(() => window.__asked[0] ?? null);
  const symbols = await page.evaluate(() => window.__smokeEditor.getDocumentSymbols().map((symbol) => symbol.name));
  await page.mouse.move(800, 400);
  expectedConsole = [];
  return {
    'a provider gets the text and a place through the dispatcher':
      asked?.text === 'first line\nsecond line' && asked?.line === 2 && asked?.column > 1,
    'a provider\'s answer comes back through the dispatcher': symbols.includes('dispatched'),
  };
}

/**
 * provideInlayHints through the dispatcher, and text from it and from a decoration that is on screen
 * and not in the document. What is on screen is compared whole: nothing else moves on an editor
 * without focus, so an equal picture after it goes says the difference was that text.
 */
async function inlayHintCheck(page) {
  setPhase('inlay hints and decoration text');
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, registerLanguage } = window.__aardink;
    window.__hintsAsked = [];
    await registerLanguage(
      { id: 'toy-hints', grammar: { tokenizer: { root: [] } } },
      {
        provideInlayHints: async (text, range) => {
          window.__hintsAsked.push({ text, range });
          return [{ position: { lineNumber: 1, column: 5 }, label: ': WWWWWW' }];
        },
      },
    );
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'val x = 1\nsecond', language: 'toy-hints' });
  }, MOUNT);
  const shot = () => page.screenshot({ encoding: 'base64' });
  const settle = () => sleep(800);
  await settle();
  const plain = await shot();
  const stable = plain === await shot();
  const askedWhileOff = await page.evaluate(() => window.__hintsAsked.length);

  await page.evaluate(() => window.__smokeEditor.updateOptions({ inlayHints: { enabled: 'on' } }));
  await page.waitForFunction(() => window.__hintsAsked.length > 0, { timeout: 5000 }).catch(() => {});
  await settle();
  const hinted = await shot();
  const asked = await page.evaluate(() => window.__hintsAsked[0] ?? null);
  const hintedValue = await page.evaluate(() => window.__smokeEditor.getValue());
  await page.evaluate(() => window.__smokeEditor.updateOptions({ inlayHints: false }));
  await settle();
  const hintGone = await shot();

  await page.evaluate(() => {
    const range = { startLineNumber: 1, startColumn: 5, endLineNumber: 1, endColumn: 6 };
    const options = { before: { content: '<' }, after: { content: '>' }, inlineColor: '#ff0000' };
    window.__smokeIds = window.__smokeEditor.deltaDecorations([], [{ range, options }]);
  });
  await settle();
  const decorated = await shot();
  const decoratedValue = await page.evaluate(() => window.__smokeEditor.getValue());
  await page.evaluate(() => window.__smokeEditor.deltaDecorations(window.__smokeIds, []));
  await settle();
  const decorationGone = await shot();

  return {
    'nothing moves on screen by itself, so the pictures below can be compared': stable,
    'inlay hints are not asked for with the option off': askedWhileOff === 0,
    'provideInlayHints gets the text and a range through the dispatcher':
      asked?.text === 'val x = 1\nsecond' && asked?.range?.startLineNumber === 1 && asked?.range?.startColumn === 1 &&
      asked?.range?.endLineNumber === 2 && asked?.range?.endColumn === 7,
    'a hint is on screen and not in the document': hinted !== plain && hintedValue === 'val x = 1\nsecond',
    'turning the option off takes the hint away': hintGone === plain,
    'before and after are on screen and not in the document': decorated !== plain && decoratedValue === 'val x = 1\nsecond',
    'removing the decoration takes its text away': decorationGone === plain,
  };
}

/**
 * A host's provider with a language server behind it that declares inlay hints and never answers
 * the request: the provider's hint still has to reach the screen. The picture to compare with is
 * taken with the server connected, as what it publishes is on screen too.
 */
async function stuckServerHintCheck(page) {
  setPhase('inlay hints: a server stuck on the request');
  const server = await startLoopbackLsp('', { capabilities: { inlayHintProvider: true }, unanswered: ['textDocument/inlayHint'] });
  try {
    await page.evaluate(async (mount, serverUrl) => {
      window.__smokeEditor?.dispose();
      document.getElementById('check')?.remove();
      const { connectLanguageServer, createEditor, registerLanguage } = window.__aardink;
      await registerLanguage(
        { id: 'toy-stuck', grammar: { tokenizer: { root: [] } } },
        { provideInlayHints: () => [{ position: { lineNumber: 1, column: 5 }, label: ': WWWWWW' }] },
      );
      window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'val x = 1', language: 'toy-stuck' });
      window.__stuck = await connectLanguageServer(serverUrl, 'toy-stuck');
    }, MOUNT, server.url);
    await server.until(() => server.count('textDocument/didOpen') === 1);
    await sleep(800);
    const plain = await page.screenshot({ encoding: 'base64' });

    await page.evaluate(() => window.__smokeEditor.updateOptions({ inlayHints: true }));
    const asked = await server.until(() => server.count('textDocument/inlayHint') >= 1);
    await sleep(1800);
    const hinted = await page.screenshot({ encoding: 'base64' });
    await page.evaluate(() => window.__stuck.dispose());

    return {
      'a provider\'s hint reaches the screen past a server stuck on the request': asked && hinted !== plain,
    };
  } finally {
    await server.close();
  }
}

/** Long enough for a click at x 150 or 450 to land on the first or the second of two lenses on the top row. */
const LENS_TITLE = 'W'.repeat(30);

/** A language with two lenses over its first line, whose runs land in `window.__lensRuns`. */
async function lensEditor(page) {
  await page.evaluate(async (mount, title) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, registerLanguage } = window.__aardink;
    window.__lensesAsked = [];
    window.__lensRuns = [];
    const range = { startLineNumber: 1, startColumn: 1, endLineNumber: 1, endColumn: 4 };
    await registerLanguage(
      { id: 'toy-lens', grammar: { tokenizer: { root: [] } } },
      {
        provideCodeLenses: async (text) => {
          window.__lensesAsked.push(text);
          return [
            { range, command: { id: 'first', title, arguments: [1, 'two'] } },
            { range, command: { id: 'second', title } },
          ];
        },
        runCodeLensCommand: (id, args) => {
          window.__lensRuns.push({ id, args });
        },
      },
    );
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'fun main() {}\nsecond', language: 'toy-lens' });
  }, MOUNT, LENS_TITLE);
}

/**
 * registerInlineCompletionsProvider with real keys: asked once after a pause and with the text as it
 * is, ghost text on screen and not in the document, a bracket it repeats not doubled, Alt+] going
 * through what is on offer, Tab as one undo step, Escape, and Tab indenting again with nothing to show.
 */
async function inlineCompletionCheck(page) {
  setPhase('inline completions');
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, registerInlineCompletionsProvider, registerLanguage } = window.__aardink;
    window.__inlineAsked = [];
    await registerLanguage({ id: 'toy-ghost', grammar: { tokenizer: { root: [] } } }, {});
    window.__inlineProvider = await registerInlineCompletionsProvider('toy-ghost', {
      provideInlineCompletions: async (text, line, column) => {
        window.__inlineAsked.push({ text, line, column });
        return { items: [{ insertText: 'ar)' }, { insertText: 'az)' }] };
      },
    });
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'foo()\nsecond', language: 'toy-ghost' });
  }, MOUNT);
  const shot = () => page.screenshot({ encoding: 'base64' });
  const value = () => page.evaluate(() => window.__smokeEditor.getValue());
  const canAccept = () => page.evaluate(() => window.__smokeEditor.getAction('editor.action.inlineSuggest.commit').isSupported());
  await sleep(800);
  await page.mouse.click(300, 12);
  await page.evaluate(() => window.__smokeEditor.setPosition({ lineNumber: 1, column: 5 }));
  await sleep(100);
  const acceptBefore = await canAccept();

  await page.keyboard.type('b');
  const askedAtOnce = await page.evaluate(() => window.__inlineAsked.length);
  await sleep(100);
  const plain = await shot();
  await page.waitForFunction(() => window.__inlineAsked.length > 0, { timeout: 5000 }).catch(() => {});
  await sleep(300);
  const ghosted = await shot();
  const askedAfterPause = await page.evaluate(() => window.__inlineAsked.slice());
  const shownValue = await value();
  const acceptWhileShown = await canAccept();

  await page.keyboard.down('Alt');
  await page.keyboard.press(']');
  await page.keyboard.up('Alt');
  await sleep(200);
  const cycled = await shot();
  await page.keyboard.press('Tab');
  await sleep(200);
  const accepted = await value();
  const caret = await page.evaluate(() => window.__smokeEditor.getPosition());
  await page.keyboard.down('Control');
  await page.keyboard.press('z');
  await page.keyboard.up('Control');
  await sleep(600);
  const undone = await value();

  await page.evaluate(() => window.__smokeEditor.setPosition({ lineNumber: 1, column: 6 }));
  await page.keyboard.type('q');
  await page.waitForFunction(() => window.__inlineAsked.at(-1).text.includes('bq'), { timeout: 5000 }).catch(() => {});
  await sleep(300);
  const shownAgain = await canAccept();
  const canHide = () => page.evaluate(() => window.__smokeEditor.getAction('editor.action.inlineSuggest.hide').isSupported());
  const hideWhileShown = await canHide();
  await page.keyboard.press('Escape');
  await sleep(200);
  const afterEscape = await canAccept();
  const hideAfterEscape = await canHide();

  await page.keyboard.type('r');
  await page.waitForFunction(() => window.__inlineAsked.at(-1).text.includes('bqr'), { timeout: 5000 }).catch(() => {});
  await sleep(300);
  const shownForButton = await canAccept();
  const asksBeforeHide = await page.evaluate(() => window.__inlineAsked.length);
  const hid = await page.evaluate(() => window.__smokeEditor.trigger(null, 'editor.action.inlineSuggest.hide'));
  await sleep(600);
  const afterHide = await canAccept();
  const hideStaysGone = (await page.evaluate(() => window.__inlineAsked.length)) === asksBeforeHide;

  await page.evaluate(() => window.__inlineProvider.dispose());
  await sleep(300);
  const before = await value();
  await page.keyboard.press('Tab');
  await sleep(200);
  const indented = await value();

  return {
    'nothing can be accepted before anything shows': acceptBefore === false,
    'an inline completions provider is not asked on the key itself': askedAtOnce === 0,
    'it is asked after a pause, with the text and a 1-based place':
      askedAfterPause.length === 1 && askedAfterPause[0].text === 'foo(b)\nsecond' && askedAfterPause[0].line === 1 && askedAfterPause[0].column === 6,
    'ghost text is on screen and not in the document': ghosted !== plain && shownValue === 'foo(b)\nsecond' && acceptWhileShown === true,
    'Alt+] shows the next one': cycled !== ghosted,
    'Tab accepts what shows, with the bracket it repeats not doubled': accepted === 'foo(baz)\nsecond',
    'accepting leaves the caret at the end of what it added': caret?.lineNumber === 1 && caret?.column === 8,
    'accepting is one undo step': undone === 'foo(b)\nsecond',
    'typing something else drops it and asks again': shownAgain === true,
    'Escape dismisses it, and hide is there only while something shows':
      hideWhileShown === true && afterEscape === false && hideAfterEscape === false,
    'hide from a button dismisses it, and it stays gone until an edit asks':
      shownForButton === true && hid === true && afterHide === false && hideStaysGone,
    'Tab indents when nothing shows': indented !== before && indented.length > before.length,
  };
}

/**
 * A `{ snippet }` inline completion: the ghost shows what it expands to, Tab puts it in with its
 * first placeholder selected, and Tab again goes to the next stop rather than indenting.
 */
async function inlineSnippetCheck(page) {
  setPhase('inline snippet completions');
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, registerInlineCompletionsProvider, registerLanguage } = window.__aardink;
    window.__snippetAsked = 0;
    await registerLanguage({ id: 'toy-ghost-snippet', grammar: { tokenizer: { root: [] } } }, {});
    window.__inlineProvider = await registerInlineCompletionsProvider('toy-ghost-snippet', {
      provideInlineCompletions: async () => {
        window.__snippetAsked++;
        return { items: [{ insertText: { snippet: '(${1:x}, $2)$0' } }] };
      },
    });
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'f', language: 'toy-ghost-snippet' });
  }, MOUNT);
  const value = () => page.evaluate(() => window.__smokeEditor.getValue());
  const selection = () => page.evaluate(() => {
    const s = window.__smokeEditor.getSelections()[0];
    return { line: s.positionLineNumber, from: Math.min(s.selectionStartColumn, s.positionColumn), to: Math.max(s.selectionStartColumn, s.positionColumn) };
  });
  await sleep(800);
  await page.mouse.click(300, 12);
  await page.evaluate(() => window.__smokeEditor.setPosition({ lineNumber: 1, column: 2 }));
  await sleep(100);
  await page.keyboard.type('g');
  await page.waitForFunction(() => window.__snippetAsked > 0, { timeout: 5000 }).catch(() => {});
  await sleep(300);
  const shownValue = await value();
  await page.keyboard.press('Tab');
  await sleep(200);
  const accepted = await value();
  const first = await selection();
  await page.keyboard.press('Tab');
  await sleep(200);
  const afterTab = await value();
  const second = await selection();
  await page.evaluate(() => window.__inlineProvider.dispose());

  return {
    'a snippet inline completion shows without going in': shownValue === 'fg',
    'Tab puts a snippet in with its first placeholder selected':
      accepted === 'fg(x, )' && first?.line === 1 && first?.from === 4 && first?.to === 5,
    'Tab again goes to the snippet\'s next stop': afterTab === 'fg(x, )' && second?.from === 7 && second?.to === 7,
  };
}

/**
 * provideCodeLenses through the dispatcher, a row on screen and not in the document, and a real
 * click on each lens of the row coming back through runCodeLensCommand with the caret left alone.
 */
async function codeLensCheck(page) {
  setPhase('code lenses');
  await lensEditor(page);
  const shot = () => page.screenshot({ encoding: 'base64' });
  await sleep(800);
  const plain = await shot();
  const askedWhileOff = await page.evaluate(() => window.__lensesAsked.length);

  await page.evaluate(() => window.__smokeEditor.updateOptions({ codeLens: true }));
  await page.waitForFunction(() => window.__lensesAsked.length > 0, { timeout: 5000 }).catch(() => {});
  await sleep(800);
  const lensed = await shot();
  await page.evaluate(() => window.__smokeEditor.updateOptions({ codeLens: false }));
  await sleep(800);
  const gone = await shot();

  await page.evaluate(() => window.__smokeEditor.updateOptions({ codeLens: true }));
  await sleep(800);
  const state = () => page.evaluate(() => ({
    value: window.__smokeEditor.getValue(),
    caret: window.__smokeEditor.getPosition(),
    runs: window.__lensRuns.slice(),
  }));
  await page.evaluate(() => window.__smokeEditor.setPosition({ lineNumber: 2, column: 3 }));
  await page.mouse.click(150, 12);
  await sleep(300);
  await page.mouse.click(450, 12);
  await sleep(300);
  const clicked = await state();

  return {
    'code lenses are not asked for with the option off': askedWhileOff === 0,
    'provideCodeLenses gets the text through the dispatcher': (await page.evaluate(() => window.__lensesAsked[0])) === 'fun main() {}\nsecond',
    'a lens is on screen and not in the document': lensed !== plain && clicked.value === 'fun main() {}\nsecond',
    'a click on each lens of a row runs its own command, with its arguments':
      JSON.stringify(clicked.runs) === JSON.stringify([{ id: 'first', args: [1, 'two'] }, { id: 'second', args: [] }]),
    'a click on a lens leaves the caret where it was': clicked.caret?.lineNumber === 2 && clicked.caret?.column === 3,
    'turning the option off takes the row away': gone === plain,
  };
}

/** A tap on a page with a touch screen runs a lens as a click does. */
async function codeLensTapCheck(page) {
  setPhase('code lenses by touch');
  await lensEditor(page);
  await page.evaluate(() => window.__smokeEditor.updateOptions({ codeLens: true }));
  await page.waitForFunction(() => window.__lensesAsked.length > 0, { timeout: 5000 }).catch(() => {});
  await sleep(800);
  await page.touchscreen.tap(150, 12);
  await sleep(500);
  const runs = await page.evaluate(() => window.__lensRuns.slice());
  return { 'a tap on a lens runs it': runs.length === 1 && runs[0].id === 'first' };
}

/**
 * A language server's lenses through a real WebSocket: asked for, resolved, on screen, and a click
 * going back as workspace/executeCommand.
 */
async function serverCodeLensCheck(page) {
  setPhase('code lenses: a language server');
  const range = { start: { line: 0, character: 0 }, end: { line: 0, character: 3 } };
  const server = await startLoopbackLsp('', {
    capabilities: { codeLensProvider: { resolveProvider: true }, executeCommandProvider: { commands: ['server.run'] } },
    answers: {
      'textDocument/codeLens': () => [{ range, data: 7 }],
      'codeLens/resolve': (lens) => ({ ...lens, command: { title: LENS_TITLE, command: 'server.run', arguments: [lens.data] } }),
    },
  });
  try {
    await page.evaluate(async (mount, serverUrl) => {
      window.__smokeEditor?.dispose();
      document.getElementById('check')?.remove();
      const { connectLanguageServer, createEditor, registerLanguage } = window.__aardink;
      await registerLanguage({ id: 'toy-served-lens', grammar: { tokenizer: { root: [] } } });
      window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'fun main() {}', language: 'toy-served-lens', codeLens: true });
      window.__servedLens = await connectLanguageServer(serverUrl, 'toy-served-lens');
    }, MOUNT, server.url);
    const resolved = await server.until(() => server.count('codeLens/resolve') === 1);
    await sleep(800);
    await page.mouse.click(150, 12);
    const ran = await server.until(() => server.count('workspace/executeCommand') === 1);
    const sent = server.heard.find((message) => message.method === 'workspace/executeCommand')?.params;
    const heard = server.methods();
    await page.evaluate(() => window.__servedLens.dispose());
    return {
      'a server\'s lens is asked for after the document opens, and resolved with its data':
        resolved && heard.indexOf('textDocument/didOpen') < heard.indexOf('textDocument/codeLens') &&
        server.heard.find((message) => message.method === 'codeLens/resolve')?.params?.data === 7,
      'a click on a server\'s lens runs its command there': ran && sent?.command === 'server.run' && sent?.arguments?.[0] === 7,
    };
  } finally {
    await server.close();
  }
}

/**
 * A host's provider with a language server behind it that declares lenses and never answers the
 * request: the provider's lens still has to reach the screen, and a click on it the host.
 */
async function stuckServerLensCheck(page) {
  setPhase('code lenses: a server stuck on the request');
  const server = await startLoopbackLsp('', { capabilities: { codeLensProvider: {} }, unanswered: ['textDocument/codeLens'] });
  try {
    await lensEditor(page);
    await page.evaluate(async (serverUrl) => {
      window.__stuck = await window.__aardink.connectLanguageServer(serverUrl, 'toy-lens');
    }, server.url);
    await server.until(() => server.count('textDocument/didOpen') === 1);
    await page.evaluate(() => window.__smokeEditor.updateOptions({ codeLens: true }));
    const asked = await server.until(() => server.count('textDocument/codeLens') >= 1);
    await sleep(1800);
    await page.mouse.click(150, 12);
    await sleep(300);
    const runs = await page.evaluate(() => window.__lensRuns.slice());
    await page.evaluate(() => window.__stuck.dispose());
    return { 'a provider\'s lens reaches the screen and takes a click past a server stuck on the request': asked && runs.length === 1 };
  } finally {
    await server.close();
  }
}

/** Where the link in the hover card is: the pixels of the theme's link colour, found on a screenshot. */
async function linkPixel(page) {
  const png = await page.screenshot({ encoding: 'base64' });
  return page.evaluate(async (png) => {
    const image = new Image();
    image.src = `data:image/png;base64,${png}`;
    await image.decode();
    const canvas = document.createElement('canvas');
    canvas.width = image.width;
    canvas.height = image.height;
    const context = canvas.getContext('2d');
    context.drawImage(image, 0, 0);
    const { data } = context.getImageData(0, 0, image.width, image.height);
    const blue = [];
    for (let y = 0; y < image.height; y++) {
      for (let x = 0; x < image.width; x++) {
        const i = (y * image.width + x) * 4;
        if (data[i + 2] > 170 && data[i + 2] > data[i] + 60 && data[i + 1] > data[i]) blue.push([x, y]);
      }
    }
    if (blue.length === 0) return null;
    const middle = (values) => values.sort((a, b) => a - b)[Math.floor(values.length / 2)];
    return { x: middle(blue.map(([x]) => x)), y: middle(blue.map(([, y]) => y)), count: blue.length };
  }, png);
}

/**
 * Waits until what is drawn in `clip` differs from `before`, a screenshot of it, and then holds
 * still for two looks in a row; false after `timeout` ms. A completion list is drawn in a frame of
 * its own, later on a busy machine, and fills in as each provider answers: a fixed pause raced it.
 */
async function untilDrawnAndStill(page, clip, before, timeout = 5000) {
  let last = before;
  for (const end = Date.now() + timeout; Date.now() < end;) {
    await sleep(150);
    const now = await page.screenshot({ clip, encoding: 'base64' });
    if (now !== before && now === last) return true;
    last = now;
  }
  return false;
}

/**
 * connectLanguageServer against a real WebSocket: editors open before and created after it, what
 * the server knows reaching the text beside a host's providers, the end of a session, a connection
 * that drops and one that never comes up.
 */
/**
 * The same keys, in an editor with no language service, with and without a real server following
 * it: a server changes nothing about typing. It offers no completions here, as a list up would be
 * something else that Enter reaches.
 */
async function serverTypingCheck(page) {
  const checks = {};
  // With [server], null unless the server has opened the document before the first key: the
  // promise connectLanguageServer gives is kept once the connection is asked for, not once it is up.
  const typedIn = async (language, server) => {
    setPhase(`typing in ${language} ${server ? 'with' : 'without'} a server`);
    const opened = server?.count('textDocument/didOpen');
    await page.evaluate(async (mount, language, serverUrl) => {
      window.__smokeEditor?.dispose();
      document.getElementById('check')?.remove();
      window.__smokeEditor = await window.__aardink.createEditor(eval(mount), undefined, { value: '  word', language });
      window.__typingServer = serverUrl ? await window.__aardink.connectLanguageServer(serverUrl, language) : null;
    }, MOUNT, language, server?.url ?? null);
    if (server && !(await server.until(() => server.count('textDocument/didOpen') === opened + 1))) {
      await page.evaluate(() => {
        window.__typingServer?.dispose();
        window.__typingServer = null;
      });
      return null;
    }
    await sleep(500);
    await page.mouse.click(300, 12);
    await sleep(300);
    await page.evaluate(() => window.__smokeEditor.setPosition({ lineNumber: 1, column: 7 }));
    await sleep(100);
    // A key every 30 ms, faster than anyone types: with none between them, keys come faster than
    // a frame, and some land out of order, with Compose Multiplatform 1.12 too. That race is not
    // what this checks.
    await page.keyboard.type(" don't (a) [b] {c} \"d\"", { delay: 30 });
    await sleep(300);
    await page.keyboard.press('Enter');
    await sleep(100);
    await page.keyboard.type('next', { delay: 30 });
    await sleep(300);
    await page.evaluate(() => window.__smokeEditor.setSelections([{
      selectionStartLineNumber: 2, selectionStartColumn: 1, positionLineNumber: 2, positionColumn: 5,
    }]));
    await sleep(100);
    await page.keyboard.type('(');
    await sleep(300);
    const text = await page.evaluate(() => window.__smokeEditor.getValue());
    await page.evaluate(() => {
      window.__typingServer?.dispose();
      window.__typingServer = null;
    });
    await sleep(100);
    return text;
  };
  const server = await startLoopbackLsp('', { answers: { 'textDocument/completion': () => ({ isIncomplete: false, items: [] }) } });
  try {
    const expected = '  word don\'t (a) [b] {c} "d"\n(';
    // A language this page does not know (no service at all), and one it knows with none.
    for (const language of ['cobol', 'plaintext']) {
      const without = await typedIn(language, null);
      const opened = server.count('textDocument/didOpen');
      const served = await typedIn(language, server);
      checks[`typing in ${language} is as it says, with no server`] = without === expected;
      checks[`typing in ${language} is the same with a server, which had opened it before the first key`] =
        served !== null && served === without && server.count('textDocument/didOpen') === opened + 1;
    }
  } finally {
    await server.close();
  }
  return checks;
}

async function languageServerCheck(page) {
  const checks = {};
  const hoverLink = `${url}smoke-hover-link.txt`;
  const server = await startLoopbackLsp(hoverLink);
  const value = () => page.evaluate(() => window.__smokeEditor.getValue());
  try {
    setPhase('language server: editors before and after');
    await page.evaluate(async (mount, serverUrl) => {
      window.__smokeEditor?.dispose();
      document.getElementById('check')?.remove();
      const { connectLanguageServer, createEditor, registerLanguage } = window.__aardink;
      await registerLanguage(
        { id: 'toy-server', grammar: { tokenizer: { root: [[/\w+/, 'text']] } } },
        { triggerCharacters: ['@'], provideCompletionItems: () => [{ label: 'hosted', insertText: 'hosted' }] },
      );
      window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'open before', language: 'toy-server' });
      window.__diagnostics = [];
      window.__smokeEditor.onDidChangeDiagnostics((list) => window.__diagnostics.push(list.map((d) => d.message)));
      window.__connection = await connectLanguageServer(serverUrl, 'toy-server');
    }, MOUNT, server.url);
    await server.until(() => server.count('textDocument/didOpen') === 1);
    await page.evaluate(async () => {
      const box = document.createElement('div');
      box.id = 'second';
      box.style.cssText = 'position:fixed;right:0;bottom:0;width:10px;height:10px';
      document.body.append(box);
      window.__second = await window.__aardink.createEditor(box, undefined, { value: 'open after', language: 'toy-server' });
    });
    await server.until(() => server.count('textDocument/didOpen') === 2);
    const opened = server.heard.filter((m) => m.method === 'textDocument/didOpen').map((m) => m.params.textDocument);
    checks['a server hears of editors open already and created later'] = opened.length === 2 &&
      opened[0].text === 'open before' && opened[1].text === 'open after' && opened[0].uri !== opened[1].uri &&
      opened.every((d) => d.languageId === 'toy-server') && server.methods()[0] === 'initialize';

    setPhase('language server: diagnostics');
    await page.waitForFunction(() => window.__diagnostics.some((list) => list.includes('from the server, version 1')), { timeout: 5000 })
      .then(() => { checks['a server\'s diagnostics reach the editor, without an edit'] = true; })
      .catch(() => { checks['a server\'s diagnostics reach the editor, without an edit'] = false; });

    setPhase('language server: completions');
    await page.mouse.click(600, 20);
    // The text is one line, so below it is empty until a completion list is drawn there.
    const belowLine = { x: 0, y: 30, width: 900, height: 200 };
    const empty = await page.screenshot({ clip: belowLine, encoding: 'base64' });
    const listShown = () => untilDrawnAndStill(page, belowLine, empty);
    await page.keyboard.type('.');
    const asked = await server.until(() => server.count('textDocument/completion') >= 1);
    const methods = server.methods();
    checks['an edit reaches the server ahead of the completion it set off'] = asked &&
      methods.indexOf('textDocument/didChange') < methods.indexOf('textDocument/completion') && methods.includes('textDocument/didChange');
    await listShown();
    await page.keyboard.press('ArrowDown');
    await sleep(100);
    await page.keyboard.press('Enter');
    await sleep(300);
    checks['a server\'s completion is accepted into the text'] = (await value()) === 'open before.served';
    await page.keyboard.type('.');
    await listShown();
    await page.keyboard.press('Enter');
    await sleep(300);
    checks['a host\'s provider still answers, ahead of the server'] = (await value()) === 'open before.served.hosted';

    setPhase('language server: typing');
    await page.keyboard.type('\'');
    await sleep(100);
    checks['a language that closes nothing keeps a server\'s generic pairs out of typing'] = (await value()) === 'open before.served.hosted\'';
    await page.keyboard.press('Backspace');
    await sleep(100);

    setPhase('language server: hover');
    const hovers = server.count('textDocument/hover');
    await page.mouse.move(120, 12);
    await page.mouse.move(121, 12);
    await server.until(() => server.count('textDocument/hover') > hovers);
    await sleep(800);
    const link = await linkPixel(page);
    await page.evaluate(() => {
      window.__links = [];
      window.__stopLinks = window.__smokeEditor.onOpenLink((target) => window.__links.push(target));
    });
    checks['a server\'s hover reaches the editor, and the link in it the host'] = false;
    if (link) {
      await page.mouse.move(link.x, link.y);
      await sleep(100);
      await page.mouse.click(link.x, link.y);
      await sleep(300);
      const links = await page.evaluate(() => window.__links.slice());
      checks['a server\'s hover reaches the editor, and the link in it the host'] = links.length === 1 && links[0] === hoverLink;
      await page.evaluate(() => window.__stopLinks.dispose());
      // Following a link takes the card down, so it is brought back for the second click.
      await page.mouse.move(800, 400);
      await sleep(800);
      await page.mouse.move(120, 12);
      await page.mouse.move(121, 12);
      await sleep(1000);
      await page.mouse.move(link.x, link.y);
      await sleep(100);
      await page.mouse.click(link.x, link.y);
      const tab = await browser.waitForTarget((t) => t.url().includes('smoke-hover-link'), { timeout: 5000 }).catch(() => null);
      await (await tab?.page())?.close();
      const [open] = await page.evaluate(() => window.__opens.slice());
      checks['with no listener, a card\'s link opens a tab, past the popup blocker'] = tab !== null && open?.url === hoverLink && open?.active === true;
      console.log(`  .. a card's link: window.open ran with user activation ${open?.active}, in the task of ${open?.task}`);
      await page.bringToFront();
    }
    await page.mouse.move(800, 400);
    await sleep(500);

    setPhase('language server: dispose');
    const changes = server.count('textDocument/didChange');
    await page.evaluate(() => window.__connection.dispose());
    await server.until(() => server.count('exit') === 1 && server.connections() === 0);
    checks['dispose closes each document and shuts the server down'] =
      JSON.stringify(server.methods().slice(-4)) === JSON.stringify(['textDocument/didClose', 'textDocument/didClose', 'shutdown', 'exit']) &&
      server.connections() === 0;
    await page.mouse.click(600, 20);
    await page.keyboard.type('x');
    await sleep(300);
    checks['after dispose the editor goes on, and the server hears no more'] =
      (await value()) === 'open before.served.hostedx' && server.count('textDocument/didChange') === changes;

    setPhase('language server: a connection that drops');
    expectedConsole = [/^Aardink: the language server at .* closed the connection/];
    const reopened = server.count('textDocument/didOpen');
    await page.evaluate(async (serverUrl) => {
      window.__dropped = await window.__aardink.connectLanguageServer(serverUrl, 'toy-server');
    }, server.url);
    await server.until(() => server.count('textDocument/didOpen') === reopened + 2);
    await page.waitForFunction(() => window.__diagnostics.at(-1)?.some((m) => m.startsWith('from the server')), { timeout: 5000 }).catch(() => {});
    server.drop();
    await page.waitForFunction(() => window.__diagnostics.at(-1)?.length === 0, { timeout: 5000 })
      .then(() => { checks['a dropped server\'s squiggles go with it'] = true; })
      .catch(() => { checks['a dropped server\'s squiggles go with it'] = false; });
    // `.` was the server's trigger character, and went with it. The language's own stays.
    await page.keyboard.type('@');
    await listShown();
    await page.keyboard.press('Enter');
    await sleep(300);
    checks['after a drop the editor goes on with its language\'s own answers'] = (await value()) === 'open before.served.hostedx@hosted';
    await page.evaluate(() => window.__dropped.dispose());

    setPhase('language server: a connection that never comes up');
    expectedConsole = [/^Aardink: could not connect to the language server/, /WebSocket connection to .* failed/];
    await page.evaluate(async () => {
      window.__refused = await window.__aardink.connectLanguageServer('ws://127.0.0.1:1', 'toy-server');
      window.__badUrl = await window.__aardink.connectLanguageServer('ftp://example.invalid', 'toy-server');
    });
    await sleep(1000);
    await page.keyboard.type('y');
    await sleep(300);
    checks['a server that cannot be reached costs no editor'] = (await value()) === 'open before.served.hostedx@hostedy' &&
      await page.evaluate(() => {
        window.__refused.dispose();
        window.__badUrl.dispose();
        return true;
      });
    expectedConsole = [];
    await page.evaluate(() => {
      window.__second.dispose();
      document.getElementById('second').remove();
    });
  } finally {
    await server.close();
  }
  return checks;
}

/**
 * What a link does in text: a Ctrl+click on a URL opens a tab past the popup blocker with no
 * listener, and goes to the listener with one, and only then. The check that the blocker was on at
 * all comes first, or the tab would prove nothing.
 */
async function linkCheck(page) {
  setPhase('links');
  const checks = {};
  const target = `${url}smoke-link.txt`;
  checks['the popup blocker is on, so the next checks mean something'] = !(await page.evaluate(() => window.__popupWithoutGesture));
  await page.evaluate(async (mount, target) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    window.__opens = [];
    window.__smokeEditor = await window.__aardink.createEditor(eval(mount), undefined, { value: target });
  }, MOUNT, target);
  await sleep(500);
  const ctrlClick = async () => {
    await page.mouse.move(150, 12);
    await page.keyboard.down('Control');
    await page.mouse.move(151, 12);
    await sleep(100);
    await page.mouse.click(151, 12);
    await page.keyboard.up('Control');
    await sleep(300);
  };

  await ctrlClick();
  const tab = await browser.waitForTarget((t) => t.url().includes('smoke-link'), { timeout: 5000 }).catch(() => null);
  await (await tab?.page())?.close();
  const opens = await page.evaluate(() => window.__opens.slice());
  checks['Ctrl+click on a URL opens a tab, past the popup blocker'] = tab !== null;
  checks['the tab opens with noopener, in the user\'s gesture'] = opens.length === 1 && opens[0].url === target &&
    opens[0].target === '_blank' && opens[0].features === 'noopener' && opens[0].active === true;
  console.log(`  .. window.open ran with user activation ${opens[0]?.active}, in the task of ${opens[0]?.task}`);

  const listened = await page.evaluate(() => {
    window.__links = [];
    window.__stopLinks = window.__smokeEditor.onOpenLink((link) => window.__links.push(link));
    return true;
  });
  await ctrlClick();
  const links = await page.evaluate(() => window.__links.slice());
  checks['a listener gets the link, and no tab opens'] = listened && links.length === 1 && links[0] === target &&
    (await page.evaluate(() => window.__opens.length)) === 1;

  await page.evaluate(() => {
    window.__stopLinks.dispose();
    window.__stopLinks.dispose();
  });
  await ctrlClick();
  const again = await browser.waitForTarget((t) => t.url().includes('smoke-link'), { timeout: 5000 }).catch(() => null);
  await (await again?.page())?.close();
  checks['with the listener gone, a link opens a tab again'] = again !== null && (await page.evaluate(() => window.__opens.length)) === 2 &&
    (await page.evaluate(() => window.__links.length)) === 1;
  return checks;
}

/**
 * Typing, an IME composition, a paste and a touch tap, the way a browser delivers them, into a
 * fresh editor filling the page.
 */
async function interactionChecks(page) {
  const checks = {};
  const value = () => page.evaluate(() => window.__smokeEditor.getValue());
  const settle = () => new Promise((r) => setTimeout(r, 300));
  const mountEditor = async (text) => {
    await page.evaluate(async (mount, text) => {
      window.__smokeEditor?.dispose();
      document.getElementById('check')?.remove();
      window.__smokeEditor = await window.__aardink.createEditor(eval(mount), undefined, { value: text });
    }, MOUNT, text);
    await new Promise((r) => setTimeout(r, 500));
  };

  // Touch first: once a (synthetic) mouse has been over the page, Compose's web input no longer
  // delivers Puppeteer's taps at all, for its own text field as much as for this editor.
  setPhase('touch tap');
  await mountEditor('line one\nline two');
  await page.touchscreen.tap(150, 36); // the second line
  await settle();
  await page.touchscreen.tap(150, 16); // then the first
  await settle();
  await page.keyboard.type('!');
  await settle();
  const [first, second] = (await value()).split('\n');
  checks['touch tap places the caret'] = first.includes('!') && !second.includes('!');

  setPhase('typing');
  await mountEditor('');
  await page.mouse.click(300, 20);
  await page.keyboard.type('abc');
  await settle();
  checks['typing'] = (await value()) === 'abc';

  const cdp = await page.createCDPSession();
  setPhase('IME composition');
  await cdp.send('Input.imeSetComposition', { text: 'に', selectionStart: 1, selectionEnd: 1 });
  await settle();
  await cdp.send('Input.insertText', { text: '日' });
  await settle();
  checks['IME composition'] = (await value()) === 'abc日';

  setPhase('paste');
  await page.evaluate(() => {
    const data = new DataTransfer();
    data.setData('text/plain', 'X\r\nY');
    document.activeElement.dispatchEvent(new ClipboardEvent('paste', { clipboardData: data, bubbles: true, cancelable: true }));
  });
  await settle();
  checks['paste (CRLF to LF)'] = (await value()) === 'abc日X\nY';

  setPhase('backspace');
  await page.keyboard.press('Backspace');
  await settle();
  checks['backspace'] = (await value()) === 'abc日X\n';

  // The find panel takes the keys while it is open, and Escape gives them back to the text.
  setPhase('find panel focus');
  await page.keyboard.down('Control');
  await page.keyboard.press('KeyF');
  await page.keyboard.up('Control');
  await settle();
  await page.keyboard.type('zz');
  await settle();
  const untouched = (await value()) === 'abc日X\n';
  await page.keyboard.press('Escape');
  await settle();
  await page.keyboard.type('q');
  await settle();
  checks['Ctrl+F types into the find field, Escape back into the text'] = untouched && (await value()) === 'abc日X\nq';

  setPhase('showFind focus');
  await page.evaluate(() => {
    document.activeElement?.blur();
    window.__smokeEditor.showFind();
  });
  await settle();
  await page.keyboard.type('zz');
  await settle();
  checks['showFind() from outside the editor takes the keys'] = (await value()) === 'abc日X\nq' &&
    (await page.evaluate(() => document.getElementById('check').contains(document.activeElement)));
  return checks;
}

/**
 * A registered language's trigger character (one the base language does not have) asks its
 * provider for completions when typed. Accepting one is left to the unit tests: this page has a
 * touch screen, so completions show in the strip above the keyboard, which Enter does not reach.
 */
/**
 * registerFont through the npm package: the bundled font, by the URL the page already loaded it
 * from, registered under another name and named by fontFamily; a URL that is not there rejects.
 */
async function fontCheck(page) {
  setPhase('registerFont');
  // A missing font's 404, if the server gives one, which the browser logs.
  expectedConsole = [/Failed to load resource/];
  const result = await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, registerFont } = window.__aardink;
    const url = performance.getEntriesByType('resource').map((entry) => entry.name).find((name) => name.includes('jetbrains_mono_regular'));
    if (!url) return { url: false };
    await registerFont('Smoke Mono', url);
    let rejected = false;
    await registerFont('Missing Mono', '/no-such-font.ttf').catch(() => { rejected = true; });
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'font', fontFamily: "'Smoke Mono', monospace" });
    return { url: true, rejected };
  }, MOUNT);
  await sleep(800);
  expectedConsole = [];
  const value = await page.evaluate(() => window.__smokeEditor.getValue());
  return {
    'registerFont takes a font by URL, and fontFamily names it': result.url && value === 'font',
    'registerFont rejects what is not a font (a page served for a missing file)': result.rejected === true,
  };
}

/**
 * 0.10's providers through the npm package: formatting and go to definition answer through the
 * dispatcher, and a language without provideRenameEdits offers no rename.
 */
async function providersCheck(page) {
  setPhase('0.10 providers');
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, registerLanguage } = window.__aardink;
    await registerLanguage(
      { id: 'toy-providers', grammar: { tokenizer: { root: [[/\w+/, 'text']] } } },
      {
        provideDocumentFormattingEdits: (text, options) => [{
          range: { startLineNumber: 1, startColumn: 1, endLineNumber: 1, endColumn: 1 },
          text: options.insertSpaces ? '// formatted\n' : '// tabs\n',
        }],
        provideDefinition: () => ({ range: { startLineNumber: 2, startColumn: 5, endLineNumber: 2, endColumn: 8 } }),
      },
    );
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'use foo\nfun foo', language: 'toy-providers' });
  }, MOUNT);
  await sleep(800);
  await page.evaluate(() => window.__smokeEditor.setPosition({ lineNumber: 1, column: 6 }));
  const defined = await page.evaluate(() => window.__smokeEditor.trigger(null, 'editor.action.revealDefinition'));
  await sleep(300);
  const position = await page.evaluate(() => window.__smokeEditor.getPosition());
  const formatted = await page.evaluate(() => window.__smokeEditor.format());
  const value = await page.evaluate(() => window.__smokeEditor.getValue());
  const rename = await page.evaluate(() => window.__smokeEditor.getAction('editor.action.rename').isSupported());
  return {
    'provideDefinition moves the caret to what it answers': defined === true && position.lineNumber === 2 && position.column >= 5,
    'provideDocumentFormattingEdits formats through format()': formatted === true && value.startsWith('// formatted\nuse foo'),
    'no provideRenameEdits, no rename': rename === false,
  };
}

/**
 * 0.10's keys on the web: Ctrl+Shift+F and trigger('workbench.action.findInFiles') hand the
 * selection to onSearchWorkspace, and stop once its listener is gone; Shift+Alt+A, an Alt key
 * Compose's web input would type, comments the selection.
 */
async function searchAndAltKeyCheck(page) {
  setPhase('workspace search and Alt keys');
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor } = window.__aardink;
    window.__searches = [];
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'hello world', language: 'typescript' });
    window.__stopSearch = window.__smokeEditor.onSearchWorkspace((search) => window.__searches.push(search));
  }, MOUNT);
  const value = () => page.evaluate(() => window.__smokeEditor.getValue());
  await sleep(800);
  await page.mouse.click(300, 12);
  await page.evaluate(() => window.__smokeEditor.setSelections([{
    selectionStartLineNumber: 1, selectionStartColumn: 7, positionLineNumber: 1, positionColumn: 12,
  }]));
  await sleep(100);
  await page.keyboard.down('Control');
  await page.keyboard.down('Shift');
  await page.keyboard.press('KeyF');
  await page.keyboard.up('Shift');
  await page.keyboard.up('Control');
  await sleep(300);
  const byKey = await page.evaluate(() => window.__searches.slice());
  const triggered = await page.evaluate(() => window.__smokeEditor.trigger(null, 'workbench.action.findInFiles'));
  await page.evaluate(() => window.__stopSearch.dispose());
  await sleep(300);
  const afterDispose = await page.evaluate(() => window.__smokeEditor.trigger(null, 'workbench.action.findInFiles'));
  const searches = await page.evaluate(() => window.__searches.length);

  await page.keyboard.down('Shift');
  await page.keyboard.down('Alt');
  await page.keyboard.press('KeyA');
  await page.keyboard.up('Alt');
  await page.keyboard.up('Shift');
  await sleep(300);
  const commented = await value();
  return {
    'Ctrl+Shift+F hands the selection to onSearchWorkspace':
      byKey.length === 1 && byKey[0].query === 'world' && byKey[0].isRegex === false,
    'trigger(workbench.action.findInFiles) runs it, and not once its listener is disposed':
      triggered === true && afterDispose === false && searches === 2,
    'Shift+Alt+A comments the selection': commented.includes('/*') && commented.includes('world') && !commented.includes('A'),
  };
}

async function triggerCheck(page) {
  setPhase('trigger characters');
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    window.__asked = [];
    const { createEditor, registerLanguage } = window.__aardink;
    await registerLanguage(
      { id: 'toy-trigger', grammar: { tokenizer: { root: [] } } },
      {
        triggerCharacters: ['{'],
        provideCompletionItems: (text, line, column) => {
          window.__asked.push(`${line}:${column}`);
          return [];
        },
      },
    );
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: '', language: 'toy-trigger' });
  }, MOUNT);
  await new Promise((r) => setTimeout(r, 500));
  await page.mouse.click(300, 20);
  await page.keyboard.type('{');
  await new Promise((r) => setTimeout(r, 500));
  const asked = await page.evaluate(() => window.__asked.slice());
  return { 'a registered trigger character asks for completions': asked.includes('1:2') };
}

/**
 * The extreme pixels of a colour in a screenshot of the page: how far left and right a pure red
 * (a removed line's background in the theme below) and a pure green (an inserted line's) reach.
 */
async function diffPixels(page) {
  const png = await page.screenshot({ encoding: 'base64' });
  return page.evaluate(async (png) => {
    const image = new Image();
    image.src = `data:image/png;base64,${png}`;
    await image.decode();
    const canvas = document.createElement('canvas');
    canvas.width = image.width;
    canvas.height = image.height;
    const context = canvas.getContext('2d');
    context.drawImage(image, 0, 0);
    const { data } = context.getImageData(0, 0, image.width, image.height);
    const extent = { width: image.width, red: null, green: null };
    for (let y = 0; y < image.height; y++) {
      for (let x = 0; x < image.width; x++) {
        const i = (y * image.width + x) * 4;
        const colour = data[i] > 200 && data[i + 1] < 60 && data[i + 2] < 60 ? 'red'
          : data[i + 1] > 200 && data[i] < 60 && data[i + 2] < 60 ? 'green' : null;
        if (!colour) continue;
        const seen = (extent[colour] ??= { min: x, max: x, count: 0 });
        seen.min = Math.min(seen.min, x);
        seen.max = Math.max(seen.max, x);
        seen.count++;
      }
    }
    return extent;
  }, png);
}

/**
 * createDiffEditor: Monaco's line changes, the next and previous change, a revert, the update event,
 * typing into the modified side, both sides as editors, the side-by-side and inline views (by the
 * colour of their lines, from the theme's diffEditor keys), and dispose.
 */
async function diffCheck(page) {
  setPhase('diff editor');
  const original = ['one', 'two', 'three', 'four', 'five', 'six', 'seven', 'eight'].join('\n');
  const modified = ['one', '2', 'three', 'four', 'five', 'six', 'seven', 'eight', 'nine'].join('\n');
  const state = await page.evaluate(async (mount, original, modified) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createDiffEditor, defineTheme } = window.__aardink;
    await defineTheme('toy-diff', {
      base: 'vs-dark',
      inherit: true,
      rules: [],
      colors: {
        'diffEditor.removedLineBackground': '#ff0000',
        'diffEditor.insertedLineBackground': '#00ff00',
        'diffEditor.removedTextBackground': '#ff0000',
        'diffEditor.insertedTextBackground': '#00ff00',
      },
    });
    const updates = { count: 0 };
    const box = eval(mount);
    // A breakpoint below the page's width: side by side.
    const diff = await createDiffEditor(box, { original, modified, theme: 'toy-diff', language: 'plaintext', renderSideBySideInlineBreakpoint: 300 });
    window.__smokeDiff = diff;
    window.__diffUpdates = updates;
    const subscription = diff.onDidUpdateDiff(() => updates.count++);
    const stray = diff.onDidUpdateDiff(() => {});
    stray.dispose();
    window.__diffSubscription = subscription;
    const started = performance.now();
    while (updates.count === 0 && performance.now() - started < 10000) await new Promise((resolve) => setTimeout(resolve, 20));
    return { changes: diff.getLineChanges(), updates: updates.count };
  }, MOUNT, original, modified);
  const checks = {};
  const [first, second] = state.changes;
  checks['a diff editor reports its changes as Monaco\'s ILineChange'] = state.changes.length === 2 &&
    first.originalStartLineNumber === 2 && first.originalEndLineNumber === 2 && first.modifiedStartLineNumber === 2 && first.modifiedEndLineNumber === 2 &&
    first.charChanges?.length >= 1 && first.charChanges[0].originalStartLineNumber === 2 && first.charChanges[0].originalStartColumn === 1 &&
    first.charChanges[0].modifiedEndColumn === 2;
  checks['an insertion ends at 0 in the original and has no character changes'] = second.originalStartLineNumber === 8 &&
    second.originalEndLineNumber === 0 && second.modifiedStartLineNumber === 9 && second.modifiedEndLineNumber === 9 && second.charChanges === undefined;

  await sleep(500);
  const sideBySide = await diffPixels(page);
  checks['side by side: removed lines on the left, inserted on the right'] = !!sideBySide.red && !!sideBySide.green &&
    sideBySide.red.max < sideBySide.width * 0.6 && sideBySide.green.min > sideBySide.width * 0.4;

  const sides = await page.evaluate(() => {
    const diff = window.__smokeDiff;
    const left = diff.getOriginalEditor();
    const right = diff.getModifiedEditor();
    left.setPosition({ lineNumber: 3, column: 2 });
    right.setSelections([{ selectionStartLineNumber: 1, selectionStartColumn: 1, positionLineNumber: 1, positionColumn: 4 }]);
    return {
      left: left.getValue(),
      right: right.getValue(),
      leftPosition: left.getPosition(),
      rightSelection: right.getSelections()[0],
      distinct: left !== right,
      leftReadOnlyEdit: left.executeEdits('smoke', [{ range: { startLineNumber: 1, startColumn: 1, endLineNumber: 1, endColumn: 1 }, text: 'x' }]),
    };
  });
  checks['both sides are editors: their text, caret and selection'] = sides.left.startsWith('one\ntwo') && sides.right.endsWith('nine') &&
    sides.leftPosition.lineNumber === 3 && sides.rightSelection.endColumn === 4 && sides.distinct;
  checks['the original is read-only'] = sides.leftReadOnlyEdit === false;

  // goToDiff and trigger: the caret of the modified side goes to a change.
  const moves = await page.evaluate(() => {
    const diff = window.__smokeDiff;
    const right = diff.getModifiedEditor();
    right.setPosition({ lineNumber: 1, column: 1 });
    const lines = [];
    diff.goToDiff('next'); lines.push(right.getPosition().lineNumber);
    diff.goToDiff('next'); lines.push(right.getPosition().lineNumber);
    diff.goToDiff('next'); lines.push(right.getPosition().lineNumber);
    diff.goToDiff('previous'); lines.push(right.getPosition().lineNumber);
    right.trigger('smoke', 'editor.action.accessibleDiffViewer.prev', null); lines.push(right.getPosition().lineNumber);
    const triggered = diff.getOriginalEditor().trigger('smoke', 'workbench.action.compareEditor.nextChange', null);
    return { lines, triggered, action: right.getAction('editor.action.diffReview.next')?.isSupported() };
  });
  checks['goToDiff and the diff editor\'s trigger ids go through the changes, round at the ends'] =
    JSON.stringify(moves.lines) === JSON.stringify([2, 9, 2, 9, 2]) && moves.triggered === true && moves.action === true;

  // A key into the modified side: the diff is worked out again.
  const before = await page.evaluate(() => window.__diffUpdates.count);
  await page.mouse.click(700, 40);
  await sleep(300);
  await page.keyboard.down('Control');
  await page.keyboard.press('End');
  await page.keyboard.up('Control');
  await page.keyboard.type('!');
  await page.waitForFunction((n) => window.__diffUpdates.count > n, { timeout: 10000 }, before);
  const typed = await page.evaluate(() => ({
    value: window.__smokeDiff.getModifiedEditor().getValue(),
    original: window.__smokeDiff.getOriginalEditor().getValue(),
    last: window.__smokeDiff.getLineChanges().at(-1),
  }));
  if (!typed.value.endsWith('nine!')) console.log('  typed into the diff editor:', JSON.stringify(typed));
  checks['typing in the modified side lands a new diff'] = typed.value.endsWith('nine!') && typed.original.endsWith('eight') &&
    typed.last.modifiedEndLineNumber === 9 && typed.last.charChanges === undefined;

  // Reverting the first change puts the original's line back, as one undo step.
  const reverted = await page.evaluate(() => {
    const diff = window.__smokeDiff;
    const right = diff.getModifiedEditor();
    const ok = diff.revertChange(0);
    const text = right.getValue();
    const refused = diff.revertChange(99);
    right.undo();
    return { ok, text, refused, undone: right.getValue() };
  });
  checks['revertChange puts the original\'s lines back, as an undo step'] = reverted.ok === true && reverted.text.split('\n')[1] === 'two' &&
    reverted.refused === false && reverted.undone.split('\n')[1] === '2';

  // New text, from the host: the update event fires and the changes follow.
  const replaced = await page.evaluate(async () => {
    const diff = window.__smokeDiff;
    const updates = window.__diffUpdates;
    const n = updates.count;
    diff.setOriginalValue(diff.getModifiedEditor().getValue());
    while (updates.count === n) await new Promise((resolve) => setTimeout(resolve, 20));
    const same = diff.getLineChanges().length;
    const m = updates.count;
    diff.setModifiedValue('something\nelse');
    while (updates.count === m) await new Promise((resolve) => setTimeout(resolve, 20));
    return { same, now: diff.getLineChanges().length };
  });
  checks['setOriginalValue and setModifiedValue land a new diff, and no changes for equal text'] = replaced.same === 0 && replaced.now === 1;

  // Inline, by option and by the breakpoint.
  await page.evaluate(async () => {
    const diff = window.__smokeDiff;
    diff.setOriginalValue('one\ntwo\nthree\nfour');
    diff.setModifiedValue('one\n2\nthree\nfour');
    const updates = window.__diffUpdates;
    const n = updates.count;
    while (updates.count === n) await new Promise((resolve) => setTimeout(resolve, 20));
    diff.updateOptions({ renderSideBySide: false });
  });
  await sleep(1000);
  const inline = await diffPixels(page);
  checks['renderSideBySide: false shows the removed line above the inserted, across the width'] = !!inline.red && !!inline.green &&
    inline.red.max > inline.width * 0.8 && inline.green.max > inline.width * 0.8;
  await page.evaluate(() => window.__smokeDiff.updateOptions({ renderSideBySide: true, renderSideBySideInlineBreakpoint: 5000 }));
  await sleep(1000);
  const narrow = await diffPixels(page);
  checks['a container under renderSideBySideInlineBreakpoint shows inline'] = !!narrow.red && narrow.red.max > narrow.width * 0.8;
  await page.evaluate(() => window.__smokeDiff.updateOptions({ renderSideBySideInlineBreakpoint: 300, hideUnchangedRegions: { enabled: true, contextLineCount: 1 }, originalEditable: true }));
  await sleep(1000);
  const back = await diffPixels(page);
  checks['updateOptions takes the diff editor\'s options back to side by side'] = !!back.red && back.red.max < back.width * 0.6;

  // Dispose: both sides, the elements, and a second call.
  const disposed = await page.evaluate(async () => {
    const diff = window.__smokeDiff;
    const left = diff.getOriginalEditor();
    const box = document.getElementById('check');
    diff.dispose();
    diff.dispose();
    await new Promise((resolve) => setTimeout(resolve, 300));
    let leftThrows = false;
    try { left.getValue(); } catch { leftThrows = true; }
    const left2 = (() => { try { diff.getLineChanges(); return false; } catch { return true; } })();
    const emptied = box.querySelector('[data-aardink-editor]') === null;
    box.remove();
    return { leftThrows, left2, emptied };
  });
  checks['dispose ends both sides and takes the viewport out'] = disposed.leftThrows && disposed.left2 && disposed.emptied;
  return checks;
}

/**
 * A grammar and a theme registered from JavaScript, in Monaco's shapes, colour the text: the
 * keyword `shout` in the theme's magenta, counted by pixel in a screenshot of the editor.
 */
async function grammarCheck(page) {
  setPhase('registered grammar');
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, defineTheme, registerLanguage } = window.__aardink;
    await defineTheme('toy-dark', { base: 'vs-dark', inherit: true, rules: [{ token: 'keyword', foreground: 'ff00ff' }] });
    await registerLanguage({ id: 'toy', grammar: { tokenizer: { root: [[/\bshout\b/, 'keyword'], [/\w+/, 'text']] } } });
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'shout quietly shout', language: 'toy', theme: 'toy-dark', fontSize: 24 });
  }, MOUNT);
  await new Promise((r) => setTimeout(r, 1500));
  const png = await page.screenshot({ clip: { x: 0, y: 0, width: 600, height: 60 }, encoding: 'base64' });
  const magenta = await page.evaluate(async (png) => {
    const image = new Image();
    image.src = `data:image/png;base64,${png}`;
    await image.decode();
    const canvas = document.createElement('canvas');
    canvas.width = image.width;
    canvas.height = image.height;
    const context = canvas.getContext('2d');
    context.drawImage(image, 0, 0);
    const { data } = context.getImageData(0, 0, image.width, image.height);
    let count = 0;
    for (let i = 0; i < data.length; i += 4) if (data[i] > 180 && data[i + 1] < 90 && data[i + 2] > 180) count++;
    return count;
  }, png);
  return { 'registered grammar and theme colour the text': magenta > 50 };
}

/**
 * Tab focus mode, between fields of the page: Tab and Shift+Tab leave the text and come back to its caret,
 * a view zone's field on the way, with the mode set by the option and by Ctrl+M. With real keys, as it is
 * the browser that moves the focus.
 */
async function tabFocusCheck(page) {
  setPhase('tab focus mode');
  const mount = (options) => page.evaluate(async (mount, options) => {
    window.__smokeEditor?.dispose();
    window.__smokeDiff?.dispose();
    document.getElementById('check')?.remove();
    const box = eval(mount);
    box.innerHTML = '<input id="tab-before"><div id="tab-editor" style="height:300px"></div><input id="tab-after">';
    window.__smokeEditor = await window.__aardink.createEditor(document.getElementById('tab-editor'), undefined, options);
  }, MOUNT, options).then(() => sleep(500));
  const press = async (key, modifier) => {
    if (modifier) await page.keyboard.down(modifier);
    await page.keyboard.press(key);
    if (modifier) await page.keyboard.up(modifier);
    await sleep(200);
  };
  const focused = () => page.evaluate(() => {
    const active = document.activeElement;
    return active.id || (active.closest('#tab-editor') ? 'editor' : active.tagName);
  });
  const value = () => page.evaluate(() => window.__smokeEditor.getValue());
  const checks = {};

  await mount({ value: 'abc', tabFocusMode: true });
  await page.focus('#tab-before');
  await press('Tab');
  await press('x');
  checks['Tab from the page goes to the text, ready to type'] = (await focused()) === 'editor' && (await value()) === 'xabc';
  await press('ArrowRight');
  await press('Tab');
  checks['with tabFocusMode, Tab leaves for the next field and types nothing'] =
    (await focused()) === 'tab-after' && (await value()) === 'xabc';
  await press('Tab', 'Shift');
  await press('y');
  checks['Shift+Tab comes back to the caret'] = (await focused()) === 'editor' && (await value()) === 'xaybc';
  await press('Tab', 'Shift');
  checks['Shift+Tab leaves for the field before'] = (await focused()) === 'tab-before';

  await page.evaluate(() => window.__smokeEditor.changeViewZones((accessor) => {
    const zone = document.createElement('div');
    zone.innerHTML = '<input id="tab-zone">';
    accessor.addZone({ afterLineNumber: 1, heightInPx: 40, domNode: zone });
  }));
  await sleep(300);
  await press('Tab');
  await press('Tab');
  const inZone = await focused();
  await press('Tab');
  checks['Tab goes through a view zone\'s field on its way out'] = inZone === 'tab-zone' && (await focused()) === 'tab-after';

  await mount({ value: 'abc' });
  await page.focus('#tab-before');
  await press('Tab');
  await press('Tab');
  const indented = (await focused()) === 'editor' && (await value()) === '    abc';
  // Ctrl+Shift+M on macOS.
  if (process.platform === 'darwin') await page.keyboard.down('Shift');
  await press('m', 'Control');
  if (process.platform === 'darwin') await page.keyboard.up('Shift');
  await press('Tab');
  checks['Tab indents until Ctrl+M, and leaves after it'] = indented && (await focused()) === 'tab-after' && (await value()) === '    abc';
  return checks;
}

/**
 * Focus going between the editor and the page's own fields: the editor reports the blur, leaves the focus
 * and the typing where the user went, and focus() and a click bring it back. With real clicks and keys.
 */
async function pageFocusCheck(page) {
  setPhase('page focus');
  const mount = (options, diff = false) => page.evaluate(async (mount, options, diff) => {
    window.__smokeEditor?.dispose();
    window.__smokeEditor = null;
    window.__smokeDiff?.dispose();
    window.__smokeDiff = null;
    document.getElementById('check')?.remove();
    const box = eval(mount);
    box.innerHTML = '<input id="focus-field"><div id="focus-editor" style="height:300px"></div>';
    const host = document.getElementById('focus-editor');
    const { createEditor, createDiffEditor } = window.__aardink;
    if (diff) window.__smokeDiff = await createDiffEditor(host, options);
    else window.__smokeEditor = await createEditor(host, undefined, options);
    window.__focusEvents = [];
    const parts = diff
      ? { original: window.__smokeDiff.getOriginalEditor(), modified: window.__smokeDiff.getModifiedEditor() }
      : { text: window.__smokeEditor };
    for (const [name, editor] of Object.entries(parts)) {
      editor.onDidFocusEditorText(() => window.__focusEvents.push(`${name} focus`));
      editor.onDidBlurEditorText(() => window.__focusEvents.push(`${name} blur`));
    }
  }, MOUNT, options, diff).then(() => sleep(500));
  const run = (f) => page.evaluate(f).then(() => sleep(300));
  const press = (key) => page.keyboard.press(key).then(() => sleep(200));
  const clickEditor = async (fromLeft, y) => {
    const box = await (await page.$('#focus-editor')).boundingBox();
    await page.mouse.click(box.x + (fromLeft < 0 ? box.width + fromLeft : fromLeft), box.y + y);
    await sleep(300);
  };
  const clickField = () => page.click('#focus-field').then(() => sleep(300));
  const inField = () => page.evaluate(() => document.activeElement.id === 'focus-field');
  const inEditor = () => page.evaluate(() => document.activeElement.closest('#focus-editor') !== null);
  const field = () => page.evaluate(() => document.getElementById('focus-field').value);
  const value = () => page.evaluate(() => window.__smokeEditor.getValue());
  const events = () => page.evaluate(() => window.__focusEvents.splice(0).join(', '));
  const checks = {};

  await mount({ value: 'abc' });
  await clickEditor(200, 10);
  await clickField();
  checks['a click on a field of the page blurs the editor'] = (await events()) === 'text focus, text blur' && (await inField());
  await press('x');
  // What the page changes in the editor does not bring the focus back to it.
  await run(() => window.__smokeEditor.setValue('new'));
  await run(() => window.__smokeEditor.updateOptions({ readOnly: true }));
  await run(() => window.__smokeEditor.updateOptions({ readOnly: false }));
  await press('y');
  checks['the field keeps the focus and the typing'] =
    (await inField()) && (await field()) === 'xy' && (await value()) === 'new' && (await events()) === '';
  await run(() => window.__smokeEditor.focus());
  await press('z');
  checks['focus() brings the focus back from a field'] =
    (await inEditor()) && (await value()) === 'znew' && (await events()) === 'text focus';
  await run(() => {
    document.getElementById('focus-field').focus();
    window.__smokeEditor.focus();
  });
  await press('w');
  checks['focus() right after a field took the focus is not undone'] =
    (await value()) === 'zwnew' && (await events()) === 'text blur, text focus';

  await mount({ value: 'abc', readOnly: true });
  await run(() => window.__smokeEditor.focus());
  const readOnlyFocused = (await inEditor()) && (await events()) === 'text focus';
  await clickField();
  await run(() => window.__smokeEditor.focus());
  checks['focus() reaches a read-only editor'] =
    readOnlyFocused && (await inEditor()) && (await events()) === 'text blur, text focus';

  await mount({ value: Array.from({ length: 100 }, (_, i) => `line ${i}`).join('\n') });
  await clickEditor(200, 10);
  await clickField();
  await clickEditor(-6, 150);
  await press('x');
  checks['typing goes to the text after a click on the scrollbar'] = (await value()).startsWith('line 0x\n');

  await mount({ original: 'abc', modified: 'abd', originalEditable: true, renderSideBySideInlineBreakpoint: 300 }, true);
  await run(() => window.__smokeDiff.getModifiedEditor().focus());
  await press('1');
  await clickField();
  await run(() => window.__smokeDiff.getOriginalEditor().focus());
  await press('2');
  await run(() => window.__smokeDiff.getModifiedEditor().focus());
  await press('3');
  const sides = await page.evaluate(() =>
    [window.__smokeDiff.getOriginalEditor(), window.__smokeDiff.getModifiedEditor()].map((side) => side.getValue()).join());
  checks['focus() goes to the side of a diff it was called on'] = sides === '2abc,13abd';
  return checks;
}

/** Mounts an editor with a listener of each kind, a zone with a field in it, a widget and two glyphs. */
async function mountSurfaces(page) {
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    window.__smokeDiff?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor } = window.__aardink;
    const box = eval(mount);
    const value = Array.from({ length: 200 }, (_, i) => `line ${i + 1}`).join('\n');
    const editor = await createEditor(box, undefined, { value });
    window.__smokeEditor = editor;
    const seen = (window.__seen = { down: [], move: [], leave: 0, menu: [], keyDown: [], keyUp: [], paste: [], ran: 0 });
    window.__take = { down: false, menu: false, key: null };
    editor.onMouseDown(({ event, target }) => {
      seen.down.push({ type: target.type, line: target.position?.lineNumber, detail: event.detail, right: event.rightButton, id: target.detail });
      if (window.__take.down) event.preventDefault();
    });
    editor.onMouseMove(({ target }) => seen.move.push(target.type));
    editor.onMouseLeave(() => seen.leave++);
    editor.onContextMenu(({ event, target }) => {
      seen.menu.push(target.type);
      if (window.__take.menu) event.preventDefault();
    });
    editor.onKeyDown((event) => {
      seen.keyDown.push(event.code);
      if (event.code === window.__take.key) event.preventDefault();
    });
    editor.onKeyUp((event) => seen.keyUp.push(event.code));
    editor.onDidPaste((event) => seen.paste.push(event));
    editor.addAction({ id: 'smoke.palette', label: 'Zebra crossing', run: () => { seen.ran++; } });

    const zone = document.createElement('div');
    zone.id = 'smoke-zone';
    zone.style.background = '#fd0';
    zone.innerHTML = '<input id="smoke-field" style="margin:10px">';
    editor.changeViewZones((accessor) => {
      window.__zone = accessor.addZone({ afterLineNumber: 5, heightInPx: 60, domNode: zone });
    });
    const tip = document.createElement('div');
    tip.id = 'smoke-tip';
    tip.style.cssText = 'width:90px;height:24px;background:#0df';
    editor.addContentWidget({
      getId: () => 'smoke.tip',
      getDomNode: () => tip,
      getPosition: () => ({ position: { lineNumber: 8, column: 3 }, preference: [2] }),
    });
    editor.createDecorationsCollection([
      { range: { startLineNumber: 2, startColumn: 1, endLineNumber: 2, endColumn: 1 }, options: { glyphMarginClassName: 'smoke-glyph' } },
    ]);
  }, MOUNT);
  await page.waitForFunction(() => {
    const shown = (e) => e?.style.visibility === 'visible';
    return shown(document.getElementById('smoke-zone')) && shown(document.getElementById('smoke-tip')) && shown(document.querySelector('.smoke-glyph'));
  }, { timeout: 10000 });
  await sleep(300);
}

/**
 * The page's own elements in an editor, and what the page hears before the editor: the mouse, the keys and
 * a paste. With real input, as each is about which of the two gets it.
 */
async function surfacesCheck(page) {
  setPhase('zones, widgets and events');
  await mountSurfaces(page);
  const box = (selector) => page.evaluate((s) => {
    const { left, top, width, height } = document.querySelector(s).getBoundingClientRect();
    return { left, top, width, height };
  }, selector);
  const seen = () => page.evaluate(() => window.__seen);
  const value = () => page.evaluate(() => window.__smokeEditor.getValue());
  const selection = () => page.evaluate(() => window.__smokeEditor.getSelections()[0]);
  const target = (x, y) => page.evaluate((a, b) => window.__smokeEditor.getTargetAtClientPoint(a, b), x, y);
  const checks = {};

  const zone = await box('#smoke-zone');
  const glyph = await box('.smoke-glyph');
  const above = await target(300, zone.top - 5);
  const under = await target(300, zone.top + zone.height + 5);
  checks['a zone is between its line and the next'] = zone.height === 60 && above.position.lineNumber === 5 && under.position.lineNumber === 6;

  const start = await value();
  await page.mouse.click(zone.left + 40, zone.top + 20);
  await page.keyboard.type('abc');
  await sleep(200);
  const field = await page.evaluate(() => document.getElementById('smoke-field').value);
  const during = await seen();
  checks['a field in a zone takes the keys, and the editor does not'] = field === 'abc' && (await value()) === start && during.keyDown.length === 0;
  checks['a press in a zone is told as the zone'] = during.down.at(-1)?.type === 8;

  await page.mouse.click(300, glyph.top + 10);
  await page.keyboard.type('x');
  await sleep(200);
  const typed = await seen();
  checks['a click on the text takes the keys back'] = (await value()) === start.replace('line 2\n', 'line 2x\n');
  checks['onMouseDown and the key listeners hear of it'] = typed.down.at(-1).line === 2 && typed.keyDown.join() === 'KeyX' && typed.keyUp.join() === 'KeyX';

  await page.evaluate(() => { window.__take.key = 'KeyY'; });
  await page.keyboard.type('yz');
  await sleep(200);
  checks['a key the page prevents is not typed'] = (await value()) === start.replace('line 2\n', 'line 2xz\n');

  await page.mouse.click(glyph.left + 8, glyph.top + 10);
  await sleep(100);
  checks['a click on a glyph is told as the glyph margin'] = (await seen()).down.at(-1).type === 2;

  const numbers = glyph.left + 40;
  await page.evaluate(() => { window.__take.down = true; });
  await page.mouse.click(numbers, glyph.top + 10);
  await sleep(500);
  const kept = await selection();
  await page.evaluate(() => { window.__take.down = false; });
  await page.mouse.click(numbers, glyph.top + 10);
  await sleep(300);
  const selected = await selection();
  checks['a press the page prevents does nothing in the editor, and another selects the line'] =
    kept.startLineNumber === kept.endLineNumber && selected.startLineNumber === 2 && selected.endLineNumber === 3;

  const clip = { x: 300, y: 250, width: 400, height: 240 };
  const shot = async () => createHash('sha256').update(await page.screenshot({ clip })).digest('hex');
  await page.mouse.move(320, 260);
  await sleep(300);
  const quiet = await shot();
  await page.evaluate(() => { window.__take.menu = true; });
  await page.mouse.click(320, 260, { button: 'right' });
  await sleep(500);
  const closed = await shot();
  await page.evaluate(() => { window.__take.menu = false; });
  await page.mouse.click(320, 260, { button: 'right' });
  await sleep(500);
  const open = await shot();
  await page.mouse.click(700, 420);
  await sleep(300);
  checks['onContextMenu can keep the menu closed'] = quiet === closed && open !== closed && (await seen()).menu.length === 2;

  const before = await box('#smoke-zone');
  await page.mouse.move(before.left + 300, before.top + 30);
  await page.mouse.wheel({ deltaY: 40 });
  await sleep(500);
  const scrolled = await box('#smoke-zone');
  const top = await page.evaluate(() => window.__smokeEditor.getScrollTop());
  checks['the wheel over a zone scrolls the editor, and the zone with it'] = top === 40 && Math.abs(before.top - scrolled.top - 40) < 1;
  await page.evaluate(() => window.__smokeEditor.setScrollTop(2000));
  await sleep(300);
  const hidden = await page.evaluate(() => document.getElementById('smoke-zone').style.visibility);
  await page.evaluate(() => window.__smokeEditor.setScrollTop(0));
  await sleep(300);
  checks['a zone scrolled away is out of sight'] = hidden === 'hidden' && Math.abs((await box('#smoke-zone')).top - zone.top) < 1;

  await page.mouse.click(300, glyph.top + 10);
  await sleep(200);
  await page.evaluate(() => {
    const data = new DataTransfer();
    data.setData('text/plain', 'P\nQ');
    document.activeElement.dispatchEvent(new ClipboardEvent('paste', { clipboardData: data, bubbles: true, cancelable: true }));
  });
  await sleep(300);
  const [paste] = (await seen()).paste;
  checks['onDidPaste says where the text went'] = paste?.text === 'P\nQ' && paste.range.startLineNumber === 2 && paste.range.endLineNumber === 3 && paste.range.endColumn === 2;

  await page.keyboard.press('F1');
  await sleep(400);
  await page.keyboard.type('zebra');
  await sleep(400);
  await page.keyboard.press('Enter');
  await sleep(400);
  checks['F1 opens the palette, which runs an action of the page\'s'] = (await seen()).ran === 1;
  checks['the palette\'s keys are not the text\'s'] = !(await seen()).keyDown.includes('KeyB');

  await page.mouse.move(300, 400);
  await sleep(100);
  await page.evaluate(() => { document.getElementById('check').style.width = '500px'; });
  await sleep(300);
  await page.mouse.move(700, 400);
  await sleep(200);
  const moves = await seen();
  checks['onMouseMove and onMouseLeave follow the mouse'] = moves.move.length > 0 && moves.move.includes(8) && moves.leave > 0;
  return checks;
}

/** One model in two editors side by side: one text and history, a caret for each. */
async function splitCheck(page) {
  setPhase('split view');
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, createModel } = window.__aardink;
    const box = eval(mount);
    box.style.display = 'flex';
    const [left, right] = [0, 1].map(() => {
      const half = document.createElement('div');
      half.style.cssText = 'width:50%;height:100%';
      box.append(half);
      return half;
    });
    const model = await createModel('one\ntwo\nthree');
    window.__smokeEditor = await createEditor(left, undefined, { model });
    window.__second = await createEditor(right, undefined, { model });
    window.__second.setPosition({ lineNumber: 3, column: 6 });
  }, MOUNT);
  await sleep(1000);
  await page.mouse.click(300, 18);
  await page.keyboard.type('!');
  await sleep(300);
  const state = () => page.evaluate(() => [window.__smokeEditor, window.__second].map((e) => ({
    text: e.getValue(), at: e.getPosition(),
  })));
  const typed = await state();
  await page.mouse.click(750, 18);
  await page.keyboard.down('Control');
  await page.keyboard.press('KeyZ');
  await page.keyboard.up('Control');
  await sleep(300);
  const undone = await state();
  const alone = await page.evaluate(() => {
    window.__smokeEditor.dispose();
    window.__second.setValue('still here');
    const text = window.__second.getValue();
    window.__smokeEditor = window.__second;
    return text;
  });
  return {
    'a model in two editors is one text, with a caret in each':
      typed.every((e) => e.text === 'one!\ntwo\nthree') && typed[0].at.lineNumber === 1 && typed[1].at.lineNumber === 3 && typed[1].at.column === 6,
    'undo in one takes back what was typed in the other': undone.every((e) => e.text === 'one\ntwo\nthree'),
    'one of them goes and the other stays': alone === 'still here',
  };
}

/**
 * A language configuration from JavaScript, RegExp literals included: typing over a selection
 * surrounds it, and Enter follows a rule whose regex has a flag.
 */
/**
 * Models: createModel with a language found by a file name, an editor showing one, setModel and back
 * with a view state, a provider told which model it is asked about, and F12 to a place in another
 * model handed to an editor opener, which shows it.
 */
async function modelsCheck(page) {
  setPhase('models');
  const state = await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    window.__smokeDiff?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, createModel, getModels, registerEditorOpener, registerLanguage } = window.__aardink;
    const asked = [];
    await registerLanguage(
      { id: 'toy-models', filenames: ['Toyfile'], extensions: ['.toym'], grammar: { tokenizer: { root: [] } } },
      {
        provideDefinition: (_text, _line, _column, model) => {
          asked.push(model?.uri);
          return { uri: 'file:///work/b.toym', range: { startLineNumber: 2, startColumn: 1, endLineNumber: 2, endColumn: 4 } };
        },
      },
    );
    const a = await createModel('call far\nsecond', undefined, 'file:///work/Toyfile');
    const b = await createModel('one\nfar away', undefined, 'file:///work/b.toym');
    const editor = await createEditor(eval(mount), undefined, { model: a });
    window.__smokeEditor = editor;
    editor.setSelections([{ selectionStartLineNumber: 2, selectionStartColumn: 2, positionLineNumber: 2, positionColumn: 4 }]);
    const saved = editor.saveViewState();
    editor.setModel(b);
    const switched = editor.getValue();
    editor.setModel(a);
    editor.restoreViewState(saved);
    await new Promise((r) => setTimeout(r, 300));
    const restored = editor.getSelections()[0];
    const opened = [];
    await registerEditorOpener({
      openCodeEditor(source, uri, place) {
        opened.push({ same: source === editor, uri, line: place?.startLineNumber ?? place?.lineNumber });
        source.setModel(b);
        return true;
      },
    });
    editor.setSelections([{ selectionStartLineNumber: 1, selectionStartColumn: 7, positionLineNumber: 1, positionColumn: 7 }]);
    window.__models = { asked, opened, a, b };
    return {
      languages: [a.getLanguageId(), b.getLanguageId()],
      switched,
      restored: [restored.positionLineNumber, restored.positionColumn],
      listed: (await getModels()).filter((m) => m === a || m === b).length,
      sameObject: editor.getModel() === a,
    };
  }, MOUNT);
  await page.mouse.click(300, 20);
  await page.evaluate(() => window.__smokeEditor.setSelections([{ selectionStartLineNumber: 1, selectionStartColumn: 7, positionLineNumber: 1, positionColumn: 7 }]));
  await page.keyboard.press('F12');
  await page.waitForFunction(() => window.__models.opened.length > 0, { timeout: 10000 }).catch(() => {});
  const after = await page.evaluate(() => ({
    asked: window.__models.asked,
    opened: window.__models.opened,
    shows: window.__smokeEditor.getModel()?.uri,
  }));
  const stale = await page.evaluate(async () => {
    const { createModel } = window.__aardink;
    const old = await createModel('old', 'plaintext', 'file:///work/stale.txt');
    old.dispose();
    const replacement = await createModel('new', 'plaintext', 'file:///work/stale.txt');
    let refused = false;
    try {
      old.setValue('through a stale object');
    } catch {
      refused = true;
    }
    old.dispose();
    const kept = !replacement.isDisposed() && replacement.getValue() === 'new';
    replacement.dispose();
    return { refused, kept };
  });
  return {
    'a model\'s language comes from its file name or extension': state.languages.join() === 'toy-models,toy-models',
    'setModel shows another model\'s text': state.switched === 'one\nfar away',
    'a view state brings the selection back': state.restored.join() === '2,4',
    'getModels lists the models, one object each': state.listed === 2 && state.sameObject,
    'a provider is told which model it is asked about': after.asked.includes('file:///work/Toyfile'),
    'F12 to another model goes to the opener, which shows it':
      after.opened[0]?.same === true && after.opened[0]?.uri === 'file:///work/b.toym' && after.opened[0]?.line === 2 && after.shows === 'file:///work/b.toym',
    'a disposed model\'s object refuses to be used, and leaves a new model under its uri alone': stale.refused && stale.kept,
  };
}

async function configurationCheck(page) {
  setPhase('language configuration');
  const value = () => page.evaluate(() => window.__smokeEditor.getValue());
  const select = (line, startColumn, endColumn) => page.evaluate((line, startColumn, endColumn) => {
    window.__smokeEditor.setSelections([{
      selectionStartLineNumber: line, selectionStartColumn: startColumn, positionLineNumber: line, positionColumn: endColumn,
    }]);
  }, line, startColumn, endColumn);
  await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    document.getElementById('check')?.remove();
    const { createEditor, registerLanguage } = window.__aardink;
    await registerLanguage({
      id: 'toy-configuration',
      grammar: { tokenizer: { root: [] } },
      configuration: {
        autoClosingPairs: [['(', ')']],
        onEnterRules: [{ beforeText: /^NOTE/i, action: { indent: 'none', appendText: '> ' } }],
      },
    });
    window.__smokeEditor = await createEditor(eval(mount), undefined, { value: 'note\nword', language: 'toy-configuration' });
  }, MOUNT);
  await new Promise((r) => setTimeout(r, 500));
  await page.mouse.click(300, 20);
  await select(2, 1, 5);
  await page.keyboard.type('(');
  await new Promise((r) => setTimeout(r, 300));
  const surrounded = await value();
  await select(1, 5, 5);
  await page.keyboard.press('Enter');
  await new Promise((r) => setTimeout(r, 300));
  const entered = await value();
  return {
    'a configuration surrounds a selection': surrounded === 'note\n(word)',
    'a configuration\'s RegExp rule decides Enter': entered === 'note\n> \n(word)',
  };
}

/**
 * The `locale` option and `registerStrings`, read where a screen reader reads them: Compose mirrors
 * the editor's semantics into a shadow root, where the text is a `textbox` named by `editorName`.
 * The name follows `locale` at creation and through `updateOptions`, strings registered for the tag
 * while the editor shows it, their disposal, and `null`; `ariaLabel` wins over all of them. The diff
 * editor takes `locale` too. Strings that are not a JSON object are refused.
 */
async function localeCheck(page) {
  setPhase('locale');
  const result = await page.evaluate(async (mount) => {
    window.__smokeEditor?.dispose();
    window.__smokeDiff?.dispose();
    window.__smokeDiff = undefined;
    document.getElementById('check')?.remove();
    const { createEditor, createDiffEditor, registerStrings } = window.__aardink;
    const box = eval(mount);
    const pause = (ms = 300) => new Promise((r) => setTimeout(r, ms));
    // The names of the textboxes under the mount, through the shadow roots Compose mirrors into.
    const names = () => {
      const found = [];
      const walk = (root) => {
        for (const e of root.querySelectorAll('*')) {
          if (e.getAttribute('role') === 'textbox') found.push(e.getAttribute('aria-label'));
          if (e.shadowRoot) walk(e.shadowRoot);
        }
      };
      walk(box);
      return found;
    };
    const seen = {};
    const editor = await createEditor(box, undefined, { value: 'one', locale: 'pt-BR' });
    window.__smokeEditor = editor;
    await pause(1000);
    seen.portuguese = names();
    editor.updateOptions({ locale: 'sv-SE' });
    await pause();
    seen.swedish = names();
    const fromObject = await registerStrings('sv', { editorName: 'Min kodredigerare', foldedLines: { one: '{count} rad', other: '{count} rader' } });
    await pause();
    seen.registered = names();
    const fromText = await registerStrings('sv-SE', '{"editorName": "Närmare taggen"}');
    await pause();
    seen.closerTag = names();
    fromText.dispose();
    fromText.dispose();
    await pause();
    seen.closerDisposed = names();
    editor.updateOptions({ ariaLabel: 'Fråga' });
    await pause();
    seen.ariaLabel = names();
    fromObject.dispose();
    editor.updateOptions({ ariaLabel: null, locale: null });
    await pause();
    seen.none = names();
    editor.setValue('two');
    seen.value = editor.getValue();
    editor.dispose();
    window.__smokeEditor = undefined;
    const diff = await createDiffEditor(box, { original: 'a', modified: 'b', locale: 'pt' });
    await pause(1000);
    seen.diff = names();
    diff.updateOptions({ locale: 'en-GB' });
    await pause();
    seen.diffBack = names();
    diff.dispose();
    seen.refused = await registerStrings('sv', '[1]').then(() => false, (e) => /not a JSON object/.test(e.message));
    return seen;
  }, MOUNT);
  const only = (list, name) => Array.isArray(list) && list.length > 0 && list.every((n) => n === name);
  return {
    'locale names the editor in its language': only(result.portuguese, 'Editor de código'),
    'updateOptions changes the locale': only(result.swedish, 'Kodredigerare'),
    'registerStrings renames an open editor, by a tag above its locale': only(result.registered, 'Min kodredigerare'),
    'strings registered for the locale itself win over its parent tag\'s': only(result.closerTag, 'Närmare taggen'),
    'disposing them gives the parent tag\'s back': only(result.closerDisposed, 'Min kodredigerare'),
    'ariaLabel wins over registered strings': only(result.ariaLabel, 'Fråga'),
    'a null locale is US English again': only(result.none, 'Code editor') && result.value === 'two',
    'the diff editor takes the locale on both sides': only(result.diff, 'Editor de código') && only(result.diffBack, 'Code editor'),
    'registerStrings refuses what is not a JSON object': result.refused === true,
  };
}

try {
  const page = await browser.newPage();
  await page.setViewport({ width: 900, height: 500, hasTouch: true });
  watch(page);

  setPhase('in-page checks');
  await page.goto(url, { waitUntil: 'load' });
  await page.waitForFunction(() => window.__aardinkSmoke?.done, { timeout: 60000 });
  const report = await page.evaluate(() => window.__aardinkSmoke);
  // A few frames so the light theme and the diagnostic are painted before the screenshot.
  await new Promise((resolve) => setTimeout(resolve, 1000));
  setPhase('screenshot of the in-page checks');
  await page.screenshot({ path: 'dist/smoke.png' });

  console.log(`@aardarch/aardink-web ${report.version}`);
  for (const [name, ok] of Object.entries(report.checks)) console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}`);
  if (report.error) failures.push(`in-page error: ${report.error}`);
  const failedChecks = Object.entries(report.checks).filter(([, ok]) => !ok).map(([name]) => name);
  if (failedChecks.length) failures.push(`failed checks: ${failedChecks.join(', ')}`);
  if (Object.keys(report.checks).length < 5) failures.push('not every check ran');
  const interactions = await interactionChecks(page);
  for (const [name, ok] of Object.entries(interactions)) console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}`);
  const grammar = {
    ...(await triggerCheck(page)),
    ...(await grammarCheck(page)),
    ...(await configurationCheck(page)),
    ...(await codeLensTapCheck(page)),
  };
  Object.assign(interactions, grammar);
  for (const [name, ok] of Object.entries(grammar)) console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}`);
  setPhase('a page with no touch screen');
  const desktop = await desktopPage();
  const editorChecks = {
    ...(await dispatcherCheck(desktop)),
    ...(await inlayHintCheck(desktop)),
    ...(await stuckServerHintCheck(desktop)),
    ...(await codeLensCheck(desktop)),
    ...(await serverCodeLensCheck(desktop)),
    ...(await stuckServerLensCheck(desktop)),
    ...(await inlineCompletionCheck(desktop)),
    ...(await inlineSnippetCheck(desktop)),
    ...(await languageServerCheck(desktop)),
    ...(await serverTypingCheck(desktop)),
    ...(await linkCheck(desktop)),
    ...(await searchAndAltKeyCheck(desktop)),
    ...(await providersCheck(desktop)),
    ...(await fontCheck(desktop)),
    ...(await diffCheck(desktop)),
    ...(await modelsCheck(desktop)),
    ...(await splitCheck(desktop)),
    ...(await surfacesCheck(desktop)),
    ...(await tabFocusCheck(desktop)),
    ...(await pageFocusCheck(desktop)),
    ...(await localeCheck(desktop)),
  };
  Object.assign(interactions, editorChecks);
  for (const [name, ok] of Object.entries(editorChecks)) console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}`);
  const failedInteractions = Object.entries(interactions).filter(([, ok]) => !ok).map(([name]) => name);
  if (failedInteractions.length) failures.push(`failed interactions: ${failedInteractions.join(', ')}`);
} finally {
  setPhase('closing Chrome');
  await harness.close();
}

if (notices.length) {
  console.log('Known upstream messages (not failures):');
  notices.forEach((n) => console.log(`  ${n}`));
}
if (failures.length) {
  console.error(failures.map((f) => `  ${f}`).join('\n'));
  process.exit(1);
}
console.log('Vite smoke test passed; screenshot at dist/smoke.png');
