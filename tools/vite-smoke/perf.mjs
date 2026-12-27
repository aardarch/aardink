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

// Latency measurements for the 0.6.0 performance gates (docs/AARDINK_0.6_PLAN.md §6, PR 7),
// on the W-10 reference document (5,000 lines of highlighted Kotlin) in headless Chrome.
// Writes dist/perf.json. Without --gate it only reports; with --gate it fails when a measurement
// misses its CI gate.
//
//   pnpm build && node perf.mjs [--gate] [--keys 30] [--lines 5000]
//
// Two more runs measure the same things with what the 0.9 inline layout and a language server add,
// each to a file of its own and each with --gate in CI since 0.10 (MODE_LIMITS, below):
//
//   node perf.mjs --hints [--gate] [--lines 5000]      dist/perf-hints.json
//   node perf.mjs --semantic [--gate] [--lines 5000]   dist/perf-semantic.json
//   node perf.mjs ... --profile                        also dist/perf*.cpuprofile, of the keys
//
// --diff mounts the diff editor, side by side, with the document as the modified text and the same
// document with every 20th line edited as the original, and types in the modified side. Besides the
// usual measurements it sets a different original and measures the diff landing: the time to the
// update event and the longest task and frame meanwhile. It writes dist/perf-diff.json.
//
//   node perf.mjs --diff [--gate] [--lines 5000]       dist/perf-diff.json
//
// --a11y is the reference run with the screen-reader mode on (accessibilitySupport: 'on', since 0.14):
// the text's semantics then say the caret line's status, and jumps and problems are announced, so
// each key works out more. It is gated at the reference run's limits.
//
//   node perf.mjs --a11y [--gate] [--lines 5000]       dist/perf-a11y.json
//
// --zones is the reference run with a view zone of the page's own below every 20th line, a content
// widget and an overlay widget (since 0.17), so rows of two heights are laid out and nodes of the page
// are placed on each scroll. It is gated at the reference run's limits.
//
//   node perf.mjs --zones [--gate] [--lines 5000]      dist/perf-zones.json
//
// --hints types in a registered language whose provideInlayHints answers 3 hints for each line it
// is asked about and whose provideCodeLenses puts a lens above every 20th line, with inlayHints and
// codeLens on, through the npm package's dispatcher. Its grammar is a small Kotlin one of its own
// (a registered language needs one), so compare it with a run of itself, not with dist/perf.json.
// --semantic connects the built-in Kotlin language to a WebSocket language server in this process
// that answers textDocument/semanticTokens/full (and full/delta, with one edit between the common
// start and end) with a token for every word of the document, with
// semanticHighlighting on. Its first answer is held until the editor is idle, and the frames and
// long tasks while it lands are measured on their own. A run with --lines other than 5,000 adds
// the size to the file name.

import { writeFileSync } from 'node:fs';
import { freshPage, largeKotlin, MOUNT, percentile, startHarness } from './harness.mjs';
import { startLoopbackLsp } from './loopback-lsp.mjs';

const args = process.argv.slice(2);
const gate = args.includes('--gate');
const keyCount = Number(args[args.indexOf('--keys') + 1]) || 30;
// The gates are defined on the 5,000-line reference document; other sizes are for comparison.
const lineCount = Number(args[args.indexOf('--lines') + 1]) || 5000;
const mode = args.includes('--hints')
  ? 'hints'
  : args.includes('--semantic')
    ? 'semantic'
    : args.includes('--diff')
      ? 'diff'
      : args.includes('--a11y')
        ? 'a11y'
        : args.includes('--zones')
          ? 'zones'
          : null;
// --profile records a CPU profile of the sequential keys, writes it to dist/perf-<mode>.cpuprofile
// (DevTools opens it) and prints the functions with the most time of their own.
const profile = args.includes('--profile');
if (args.filter((a) => ['--hints', '--semantic', '--diff', '--a11y', '--zones'].includes(a)).length > 1) throw new Error('--hints, --semantic, --diff, --a11y and --zones are separate runs');

// Mounts measured where mountToIdleMs is gated; the median of them is the value gated.
const MOUNT_SAMPLES = 3;

function median(values) {
  const sorted = [...values].sort((a, b) => a - b);
  const middle = Math.floor(sorted.length / 2);
  return sorted.length % 2 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2;
}

// Target: what 0.6.0 aims for, recorded in WEB_INTEGRATION.md. Gate: what CI enforces with
// --gate, looser to absorb shared-runner noise. null = informational only.
const BASE_LIMITS = {
  mountToIdleMs: { target: 200, gate: 400 },
  keyToIdleP50Ms: { target: 16, gate: null },
  keyToIdleP95Ms: { target: 33, gate: 50 },
  keyToChangeP95Ms: { target: 20, gate: null },
  setValueToIdleMs: { target: 150, gate: null },
  scrollFrameP95Ms: { target: 20, gate: null }, // 60 Hz with jitter, no dropped frames
  // Main-thread time per frame the minimap adds while scrolling (Chrome's TaskDuration, with minus without).
  minimapFrameCostMs: { target: 2, gate: 2 },
  minimapScrollFrameP95Ms: { target: 20, gate: null },
  droppedKeysSequential: { target: 0, gate: 0, unit: 'keys' },
  droppedKeysAtBurst: { target: 0, gate: 0, unit: 'keys' },
};

// The two modes are gated too (since 0.10), on what they add: --hints by the same limits, typing
// with hints and lenses on; --semantic by the frames while the server's first answer lands, the
// work that once took a frame of over 100 ms. Its mount includes connecting to the server, which
// is the network's, and its set-value includes the server asking again.
const MODE_LIMITS = {
  hints: {},
  a11y: {},
  zones: {},
  // The landing's longest task (67-96 ms here) is not the diff. A profile of the landing (--diff --profile,
  // which also writes dist/perf-diff-landing.trace.json) puts it at the very start: the new original's full
  // tokenization, whose first slices cannot be paced, because each rule's first regex find runs on through
  // the text to its next match (RegexTokenizer.scan). The diff itself is a 13 ms task and publishing its
  // marks and rows another 20 ms. So it stays gated at 100 ms until those first finds are bounded. Key to idle is informational: the diff lands 300 ms after the key, as the 20 smooth frames that end
  // a key's time are ending, so the frame it takes either falls inside a key's window or after it.
  diff: {
    // Two editors and the first diff to mount (the diff lands 370 ms after the mount here).
    mountToIdleMs: { target: 200, gate: null },
    keyToIdleP95Ms: { target: 33, gate: null },
    diffLandLongestTaskMs: { target: 50, gate: 100 },
  },
  semantic: {
    mountToIdleMs: { target: 200, gate: null },
    semanticLandLongestTaskMs: { target: 0, gate: 50 },
    semanticLandLongestFrameMs: { target: 33, gate: 50 },
  },
};
const LIMITS = { ...BASE_LIMITS, ...(mode ? MODE_LIMITS[mode] : {}) };

// ── --semantic: the language server, and the tokens it answers with ─────────────
const SEMANTIC_TYPES = ['function', 'type', 'parameter', 'property', 'variable'];

/** The text of `uri` as the server has heard it, kept up message by message. */
function mirrorOf(server) {
  const texts = new Map();
  let read = 0;
  const offsetOf = (text, { line, character }) => {
    let at = 0;
    for (let i = 0; i < line; i++) at = text.indexOf('\n', at) + 1;
    return at + character;
  };
  return (uri) => {
    for (; read < server.heard.length; read++) {
      const message = server.heard[read];
      const document = message.params?.textDocument;
      if (message.method === 'textDocument/didOpen') texts.set(document.uri, document.text);
      if (message.method !== 'textDocument/didChange' || !texts.has(document.uri)) continue;
      let text = texts.get(document.uri);
      for (const change of message.params.contentChanges) {
        text = change.range
          ? text.slice(0, offsetOf(text, change.range.start)) + change.text + text.slice(offsetOf(text, change.range.end))
          : change.text;
      }
      texts.set(document.uri, text);
    }
    return texts.get(uri) ?? '';
  };
}

/** The functions in a CPU [profile] with the most self time, idle and the profiler's own left out. */
function printHotFunctions(profile, file) {
  const self = new Map();
  const interval = (profile.endTime - profile.startTime) / Math.max(1, profile.samples.length) / 1000;
  const byId = new Map(profile.nodes.map((node) => [node.id, node]));
  for (const id of profile.samples) {
    const frame = byId.get(id).callFrame;
    const name = `${frame.functionName || '(anonymous)'} ${frame.url.split('/').pop()}`;
    self.set(name, (self.get(name) ?? 0) + interval);
  }
  const busy = [...self].filter(([name]) => !/^\((idle|program|garbage collector)\)/.test(name));
  const total = busy.reduce((sum, [, ms]) => sum + ms, 0);
  console.log(`CPU profile of the keys in ${file}: ${total.toFixed(0)} ms busy; most time of their own:`);
  for (const [name, ms] of busy.sort((a, b) => b[1] - a[1]).slice(0, 25)) {
    console.log(`  ${ms.toFixed(1).padStart(8)} ms  ${(100 * ms / total).toFixed(1).padStart(5)}%  ${name.slice(0, 110)}`);
  }
  const gc = self.get('(garbage collector) ') ?? 0;
  console.log(`  ${gc.toFixed(1).padStart(8)} ms  in the garbage collector`);
}

/** A semantic token for every word of `text`, encoded as LSP's relative integers. */
function semanticTokensOf(text) {
  const data = [];
  let previousLine = 0;
  text.split('\n').forEach((line, number) => {
    let previousStart = 0;
    let index = 0;
    for (const word of line.matchAll(/[A-Za-z_]\w*/g)) {
      data.push(number - previousLine, number === previousLine ? word.index - previousStart : word.index, word[0].length);
      data.push(index++ % SEMANTIC_TYPES.length, 0);
      previousLine = number;
      previousStart = word.index;
    }
  });
  return data;
}

const semantic = {
  server: null,
  release: () => {},
  answers: [],
  deltas: [],
  results: new Map(),
  /** Keeps [data] under a new result id, and only the last few, as a server would. */
  keep(data) {
    const id = String(this.results.size + this.deltas.length + this.answers.length);
    this.results.set(id, data);
    if (this.results.size > 4) this.results.delete(this.results.keys().next().value);
    return id;
  },
};
if (mode === 'semantic') {
  let releaseFirst;
  const firstHeld = new Promise((resolve) => { releaseFirst = resolve; });
  semantic.release = releaseFirst;
  semantic.server = await startLoopbackLsp('', {
    diagnostics: false,
    // Nothing but sync and semantic tokens: typing in a comment must not ask for completions.
    capabilities: {
      completionProvider: undefined,
      hoverProvider: undefined,
      definitionProvider: undefined,
      semanticTokensProvider: { legend: { tokenTypes: SEMANTIC_TYPES, tokenModifiers: [] }, full: { delta: true } },
    },
    answers: {
      'textDocument/semanticTokens/full': async (params) => {
        if (semantic.answers.length === 0) await firstHeld;
        const data = semanticTokensOf(semantic.mirror(params.textDocument.uri));
        semantic.answers.push({ tokens: data.length / 5, kb: Math.round(JSON.stringify(data).length / 1024) });
        return { resultId: semantic.keep(data), data };
      },
      // As a real server answers: the one edit between the common start and end of the numbers.
      'textDocument/semanticTokens/full/delta': async (params) => {
        const data = semanticTokensOf(semantic.mirror(params.textDocument.uri));
        const previous = semantic.results.get(params.previousResultId);
        if (!previous) return { resultId: semantic.keep(data), data };
        let start = 0;
        while (start < previous.length && start < data.length && previous[start] === data[start]) start++;
        let end = 0;
        while (end < previous.length - start && end < data.length - start && previous[previous.length - 1 - end] === data[data.length - 1 - end]) end++;
        const edit = { start, deleteCount: previous.length - start - end, data: data.slice(start, data.length - end) };
        semantic.deltas.push(edit.data.length);
        return { resultId: semantic.keep(data), edits: [edit] };
      },
    },
  });
  semantic.mirror = mirrorOf(semantic.server);
}

const harness = await startHarness();
const results = {};
const text = largeKotlin(lineCount);

/** [text] with a comment added to every [step]th line from line [first] on: what the diff run's original differs by. */
const editedLines = (text, step, first) => text.split('\n').map((line, i) => (i % step === first ? line + ' // edited' : line)).join('\n');

try {
  const page = await freshPage(harness);
  results.chrome = await harness.browser.version();
  results.package = await page.evaluate(() => window.__aardinkSmoke.version);
  results.documentKb = Math.round(text.length / 1024);
  results.keys = keyCount;
  if (mode) results.mode = mode;

  // What the editor is mounted as: the reference run's built-in Kotlin, or what a mode adds to it.
  let language = 'kotlin';
  let modeOptions = {};
  if (mode === 'a11y') {
    modeOptions = { accessibilitySupport: 'on' };
  } else if (mode === 'hints') {
    language = 'perf-hints';
    modeOptions = { inlayHints: true, codeLens: true };
    await page.evaluate(async () => {
      window.__perfHints = { hintCalls: 0, hints: 0, lensCalls: 0, lenses: 0 };
      await window.__aardink.registerLanguage({
        id: 'perf-hints',
        grammar: {
          keywords: ['package', 'data', 'class', 'val', 'fun'],
          tokenizer: {
            root: [
              [/\/\/.*/, 'comment'],
              [/\/\*/, 'comment', '@comment'],
              [/"([^"\\]|\\.)*"/, 'string'],
              [/0[xX][0-9a-fA-F]+|\d+/, 'number'],
              [/[A-Za-z_]\w*/, { cases: { '@keywords': 'keyword', '@default': 'identifier' } }],
            ],
            comment: [[/\*\//, 'comment', '@pop'], [/./, 'comment']],
          },
        },
      }, {
        // Three on each line asked about: at its start, in its middle and at its end.
        provideInlayHints: (text, range) => {
          const lines = text.split('\n');
          const hints = [];
          for (let line = range.startLineNumber; line <= Math.min(range.endLineNumber, lines.length); line++) {
            const length = lines[line - 1].length;
            for (const column of [1, Math.floor(length / 2) + 1, length + 1]) hints.push({ position: { lineNumber: line, column }, label: ': Int' });
          }
          window.__perfHints.hintCalls++;
          window.__perfHints.hints += hints.length;
          return hints;
        },
        // A lens above every 20th line, the first on line 20, below the comment on line 6 that is typed on.
        provideCodeLenses: (text) => {
          const lenses = [];
          const lineCount = text.split('\n').length;
          for (let line = 20; line <= lineCount; line += 20) {
            const range = { startLineNumber: line, startColumn: 1, endLineNumber: line, endColumn: 1 };
            lenses.push({ range, command: { id: 'perf.lens', title: `${line} references` } });
          }
          window.__perfHints.lensCalls++;
          window.__perfHints.lenses += lenses.length;
          return lenses;
        },
        runCodeLensCommand: () => {},
      });
    });
  } else if (mode === 'semantic') {
    modeOptions = { semanticHighlighting: true };
    await page.evaluate(async (url) => {
      window.__perfServer = await window.__aardink.connectLanguageServer(url, 'kotlin');
    }, semantic.server.url);
  }

  // Instrumentation lives in the page: key events are timed from their own timeStamp to the
  // point where frames are smooth again (settled, below), so a key's time includes its layout
  // and paint however many frames later that work lands.
  await page.evaluate(() => {
    window.__perf = { keys: [], longTasks: [] };
    // Resolves with the time from `start` until the editor is idle: the first of 20 short frames
    // in a row (a third of a second at 60 Hz, longer than the 150 ms tokenize debounce). All the
    // work an edit or a mount causes, including frames that land later such as re-highlighting,
    // is inside that time; a fixed double requestAnimationFrame would stop before it.
    window.__perf.settled = (start) => new Promise((resolve) => {
      let last = performance.now();
      let frames = 0;
      let smooth = 0;
      let smoothSince = 0;
      requestAnimationFrame(function tick(now) {
        const interval = now - last;
        last = now;
        frames++;
        if (frames > 1 && interval < 34) {
          if (smooth++ === 0) smoothSince = now;
          if (smooth === 20) return resolve(smoothSince - start);
        } else {
          smooth = 0;
        }
        requestAnimationFrame(tick);
      });
    });
    new PerformanceObserver((list) => list.getEntries().forEach((e) => window.__perf.longTasks.push(e.duration))).observe({ type: 'longtask' });
    window.addEventListener('keydown', (e) => {
      const entry = { ts: e.timeStamp, change: null, paint: null };
      window.__perf.keys.push(entry);
      window.__perf.settled(entry.ts).then((ms) => { entry.paint = ms; });
    }, { capture: true });
  });

  // ── Mount → idle ────────────────────────────────────────────────────────────
  // --diff: the original is the document with every 20th line edited; keys go to the modified side.
  // Where the mount is gated, it is mounted MOUNT_SAMPLES times and gated on the median: one cold
  // mount on a shared runner has gone from 140 ms to over 500 ms with nothing changed. Each mount
  // but the last is disposed; the last one is the editor the rest of the run types in. Where the
  // mount is only reported (--diff, --semantic), it is mounted once, as before.
  const original = mode === 'diff' ? editedLines(text, 20, 0) : null;
  const mountOnce = (keep) => page.evaluate(async (text, mount, language, modeOptions, original, keep) => {
    const onChange = () => {
      const pending = window.__perf.keys.find((k) => k.change === null && !k.dropped);
      if (pending) pending.change = performance.now() - pending.ts;
    };
    const start = performance.now();
    if (original === null) {
      window.__perfEditor = await window.__aardink.createEditor(eval(mount), onChange, { value: text, language, ...modeOptions });
    } else {
      // Side by side, whatever the width of the page.
      window.__perfDiff = await window.__aardink.createDiffEditor(eval(mount), {
        original, modified: text, language, renderSideBySideInlineBreakpoint: 300, ...modeOptions,
      });
      window.__perfEditor = window.__perfDiff.getModifiedEditor();
      window.__perfEditor.onDidChangeContent(() => onChange());
      window.__perfDiffUpdates = { count: 0, firstMs: null };
      window.__perfDiff.onDidUpdateDiff(() => {
        window.__perfDiffUpdates.count++;
        window.__perfDiffUpdates.firstMs ??= performance.now() - start;
      });
    }
    const ms = await window.__perf.settled(start);
    if (!keep) {
      window.__perfEditor.dispose();
      window.__perfEditor = undefined;
      document.getElementById('check').remove();
    }
    return ms;
  }, text, MOUNT, language, modeOptions, original, keep);
  const mountSamples = LIMITS.mountToIdleMs.gate === null ? 1 : MOUNT_SAMPLES;
  const mounts = [];
  for (let i = 0; i < mountSamples; i++) {
    const keep = i === mountSamples - 1;
    mounts.push(await mountOnce(keep));
    if (!keep && mode === 'hints') await page.evaluate(() => Object.keys(window.__perfHints).forEach((k) => { window.__perfHints[k] = 0; }));
  }
  results.mountToIdleMs = median(mounts);
  results.mountToIdleSamplesMs = mounts;

  // ── --zones: the page's own nodes in and over the text ──────────────────────
  // The first zone is below line 20, so the typed line stays where the reference run has it.
  if (mode === 'zones') {
    results.zones = await page.evaluate((lines) => {
      const editor = window.__perfEditor;
      const node = (label) => Object.assign(document.createElement('div'), { textContent: label });
      let count = 0;
      editor.changeViewZones((accessor) => {
        for (let line = 20; line <= lines; line += 20) {
          accessor.addZone({ afterLineNumber: line, heightInLines: 2.5, domNode: node(`Zone below ${line}`) });
          count++;
        }
      });
      const content = node('Content widget');
      editor.addContentWidget({ getId: () => 'perf.content', getDomNode: () => content, getPosition: () => ({ position: { lineNumber: 12, column: 1 }, preference: [2] }) });
      const overlay = node('Overlay');
      editor.addOverlayWidget({ getId: () => 'perf.overlay', getDomNode: () => overlay, getPosition: () => ({ preference: 0 }) });
      return count;
    }, lineCount);
  }

  // Let the initial tokenization finish (it runs in chunks above 64 KB) before typing.
  await new Promise((r) => setTimeout(r, 3000));

  // ── --diff: a diff landing, measured on its own ─────────────────────────────
  // The first diff came with the mount. A different original (its edits 10 lines on) is a whole
  // new diff of 250 changes: the time from setting it to the update event, and every long task
  // and frame until the editor is idle again.
  if (mode === 'diff') {
    if (await page.evaluate(() => window.__perfDiffUpdates.count === 0)) throw new Error('The first diff never landed');
    results.diffMountToFirstDiffMs = await page.evaluate(() => window.__perfDiffUpdates.firstMs);
    results.diffChanges = await page.evaluate(() => window.__perfDiff.getLineChanges().length);
    const landingProfiler = profile ? await page.createCDPSession() : null;
    if (landingProfiler) {
      await landingProfiler.send('Profiler.enable');
      await landingProfiler.send('Profiler.setSamplingInterval', { interval: 100 });
      await landingProfiler.send('Profiler.start');
      await page.tracing.start({ path: 'dist/perf-diff-landing.trace.json', categories: ['devtools.timeline'] });
    }
    const landed = await page.evaluate(async (next) => {
      const updates = window.__perfDiffUpdates;
      const landing = { from: performance.now(), frames: [], longTasks: [], recording: true };
      new PerformanceObserver((list) => list.getEntries().forEach((e) => {
        if (landing.recording && e.startTime >= landing.from) landing.longTasks.push(e.duration);
      })).observe({ type: 'longtask' });
      let last = landing.from;
      requestAnimationFrame(function tick(now) {
        landing.frames.push(now - last);
        last = now;
        if (landing.recording) requestAnimationFrame(tick);
      });
      const before = updates.count;
      let landedAt = null;
      const subscription = window.__perfDiff.onDidUpdateDiff(() => { landedAt ??= performance.now() - landing.from; });
      window.__perfDiff.setOriginalValue(next);
      while (updates.count === before) await new Promise((resolve) => setTimeout(resolve, 5));
      const idle = await window.__perf.settled(landing.from);
      landing.recording = false;
      subscription.dispose();
      return {
        update: landedAt,
        idle,
        longestTask: Math.max(0, ...landing.longTasks),
        longestFrame: Math.max(0, ...landing.frames.slice(1)),
        changes: window.__perfDiff.getLineChanges().length,
      };
    }, editedLines(text, 20, 10));
    if (landingProfiler) {
      await page.tracing.stop();
      const { profile: recorded } = await landingProfiler.send('Profiler.stop');
      writeFileSync('dist/perf-diff-landing.cpuprofile', JSON.stringify(recorded));
      printHotFunctions(recorded, 'dist/perf-diff-landing.cpuprofile');
      await landingProfiler.detach();
    }
    results.diffLandToUpdateMs = landed.update;
    results.diffLandToIdleMs = landed.idle;
    results.diffLandLongestTaskMs = landed.longestTask;
    results.diffLandLongestFrameMs = landed.longestFrame;
    if (landed.changes < 200) throw new Error(`The new diff has ${landed.changes} changes, not about 250`);
    await new Promise((r) => setTimeout(r, 1000));
  }

  // ── --semantic: the first answer landing, measured on its own ───────────────
  // Every frame and long task from the moment it is let go until the editor is idle with its
  // colours on screen. Long tasks are Chrome's, of 50 ms and more; the longest frame shows a
  // slice of work that went over its budget even when it stayed under that.
  if (mode === 'semantic') {
    const asked = await semantic.server.until(() => semantic.server.count('textDocument/semanticTokens/full') > 0);
    if (!asked && text.length <= 2 * 1024 * 1024) throw new Error('The editor never asked the server for semantic tokens');
    results.semanticAskedOnMount = asked;
    if (asked) {
      const before = await page.screenshot({ encoding: 'base64' });
      await page.evaluate(() => {
        const landing = { from: performance.now(), frames: [], longTasks: [], recording: true };
        window.__perf.landing = landing;
        new PerformanceObserver((list) => list.getEntries().forEach((e) => {
          if (landing.recording && e.startTime >= landing.from) landing.longTasks.push(e.duration);
        })).observe({ type: 'longtask' });
        let last = landing.from;
        requestAnimationFrame(function tick(now) {
          landing.frames.push(now - last);
          last = now;
          if (landing.recording) requestAnimationFrame(tick);
        });
      });
      semantic.release();
      // Shown is when the picture changes; the screenshots between cost the page little, and the
      // time to idle is counted from when it is let go, not from there.
      const started = Date.now();
      let shown = false;
      while (!shown && Date.now() - started < 60000) {
        await new Promise((r) => setTimeout(r, 250));
        shown = (await page.screenshot({ encoding: 'base64' })) !== before;
      }
      if (!shown) throw new Error('The semantic tokens never showed');
      const landed = await page.evaluate(async () => {
        const landing = window.__perf.landing;
        const idle = await window.__perf.settled(landing.from);
        landing.recording = false;
        return { idle, longestTask: Math.max(0, ...landing.longTasks), longestFrame: Math.max(0, ...landing.frames.slice(1)) };
      });
      results.semanticLandToIdleMs = landed.idle;
      results.semanticLandLongestTaskMs = landed.longestTask;
      results.semanticLandLongestFrameMs = landed.longestFrame;
      results.semanticAnswerTokens = semantic.answers[0].tokens;
      results.semanticAnswerKb = semantic.answers[0].kb;
      await new Promise((r) => setTimeout(r, 1000));
    }
  }

  // ── Keystroke → idle, keystroke → onChange ──────────────────────────────────
  // Keys go one at a time, each waiting for its frame plus a pause, so none overlaps a previous
  // key's work; the burst below is what measures typing faster than the editor keeps up.
  const documentLength = () => page.evaluate(() => window.__perfEditor.getValue().length);
  // Line 6 is a line comment: typing there exercises layout and highlighting without opening
  // the completion dropdown, which would take keys of its own.
  // The diff's modified side is the right half of the page.
  await page.mouse.click(mode === 'diff' ? 800 : 600, 114);
  // Focusing starts the text-input session, and End costs a frame of its own; let both settle.
  await new Promise((r) => setTimeout(r, 1500));
  await page.keyboard.press('End');
  await new Promise((r) => setTimeout(r, 1500));
  await page.evaluate(() => { window.__perf.keys = []; }); // End changes no text
  // A mode's runs must type where the reference run does, on the comment, or a lens moving it
  // would have them measure other work. A fixed pixel only finds it if nothing moved it.
  const TYPED_LINE = 6;
  const lineAt = (number) => page.evaluate((n) => window.__perfEditor.getValue().split('\n')[n - 1], number);
  const typedLineBefore = mode ? await lineAt(TYPED_LINE) : null;
  if (mode) {
    const caret = await page.evaluate(() => window.__perfEditor.getPosition());
    if (caret.lineNumber !== TYPED_LINE || !typedLineBefore.trimStart().startsWith('//')) {
      throw new Error(`The caret is on line ${caret.lineNumber}, not the comment on line ${TYPED_LINE}: '${typedLineBefore}'`);
    }
  }
  const lengthBefore = await documentLength();
  const letters = 'abcdefghijklmnopqrstuvwxyz ';
  const profiler = profile ? await page.createCDPSession() : null;
  if (profiler) {
    await profiler.send('Profiler.enable');
    await profiler.send('Profiler.setSamplingInterval', { interval: 100 });
    await profiler.send('Profiler.start');
  }
  for (let i = 0; i < keyCount; i++) {
    await page.keyboard.type(letters[i % letters.length]);
    // Every key gets a frame; a key the editor lost never gets a change callback, so give up
    // on the callback after 5 s and count the key as dropped.
    await page.waitForFunction(() => {
      const last = window.__perf.keys.at(-1);
      if (last && last.change === null && performance.now() - last.ts > 5000) last.dropped = true;
      return last && last.paint !== null && (last.change !== null || last.dropped);
    }, { timeout: 60000, polling: 'raf' });
    // Isolate the keys: none should start inside the previous key's work. The burst below is
    // what measures typing faster than the editor keeps up.
    await new Promise((r) => setTimeout(r, 400));
  }
  if (profiler) {
    const { profile: recorded } = await profiler.send('Profiler.stop');
    const name = `dist/perf${mode ? `-${mode}` : ''}${lineCount === 5000 ? '' : `-${lineCount}`}.cpuprofile`;
    writeFileSync(name, JSON.stringify(recorded));
    printHotFunctions(recorded, name);
    await profiler.detach();
  }
  if (mode) {
    const typed = Array.from({ length: keyCount }, (_, i) => letters[i % letters.length]).join('');
    if ((await lineAt(TYPED_LINE)) !== typedLineBefore + typed) {
      throw new Error(`The typed text is not at the end of line ${TYPED_LINE}: '${await lineAt(TYPED_LINE)}'`);
    }
  }
  const allKeys = await page.evaluate(() => window.__perf.keys);
  const keys = allKeys.filter((k) => k.change !== null);
  results.droppedKeysSequential = allKeys.length - keys.length;
  const grewBy = (await documentLength()) - lengthBefore;
  if (grewBy !== keys.length) {
    throw new Error(`${keys.length} keys reported a change but the document grew by ${grewBy}`);
  }
  const paints = keys.map((k) => k.paint).sort((a, b) => a - b);
  const changes = keys.map((k) => k.change).sort((a, b) => a - b);
  results.keyToIdleP50Ms = percentile(paints, 50);
  results.keyToIdleP95Ms = percentile(paints, 95);
  results.keyToChangeP95Ms = percentile(changes, 95);

  // ── Dropped keys: a 30-key burst at 10 keys/s (about 120 words a minute) ─────
  // At 0.5 a key that arrives while the previous key's whole-document layout is still running
  // can be lost. Every key must land.
  const burst = 'the quick brown fox jumps over';
  const lengthBeforeBurst = await documentLength();
  await page.keyboard.type(burst, { delay: 100 });
  let grown = -1;
  for (let settled = 0; settled < 3;) { // wait until the length stops changing for 3 s
    await new Promise((r) => setTimeout(r, 1000));
    const now = (await documentLength()) - lengthBeforeBurst;
    settled = now === grown ? settled + 1 : 0;
    grown = now;
  }
  results.droppedKeysAtBurst = burst.length - grown;

  // ── setValue → idle ─────────────────────────────────────────────────────────
  results.setValueToIdleMs = await page.evaluate(async (text) => {
    const start = performance.now();
    window.__perfEditor.setValue(text);
    return window.__perf.settled(start);
  }, largeKotlin(lineCount + 1));
  await new Promise((r) => setTimeout(r, 3000));

  // ── Scrolling: frame intervals while wheeling through the document ──────────
  // Also the main thread's busy time per frame (Chrome's TaskDuration), to weigh the minimap.
  const cdp = await page.createCDPSession();
  await cdp.send('Performance.enable');
  const taskSeconds = async () => (await cdp.send('Performance.getMetrics')).metrics.find((m) => m.name === 'TaskDuration').value;
  const scrollThrough = async () => {
    await page.evaluate(() => {
      window.__perf.frames = [];
      let last = performance.now();
      window.__perf.recording = true;
      (function tick(now) {
        window.__perf.frames.push(now - last);
        last = now;
        if (window.__perf.recording) requestAnimationFrame(tick);
      })(last);
    });
    const busyBefore = await taskSeconds();
    await page.mouse.move(400, 300);
    for (let i = 0; i < 90; i++) {
      await page.mouse.wheel({ deltaY: 120 });
      await new Promise((r) => setTimeout(r, 16));
    }
    const frames = await page.evaluate(() => {
      window.__perf.recording = false;
      return window.__perf.frames.slice(1); // the first delta is the loop's start
    });
    return { frames, busyPerFrameMs: ((await taskSeconds()) - busyBefore) * 1000 / frames.length };
  };
  const plain = await scrollThrough();
  results.scrollFrameP95Ms = percentile([...plain.frames].sort((a, b) => a - b), 95);

  // ── The minimap: what it adds to each frame of the same scroll ──────────────
  await page.evaluate(() => window.__perfEditor.revealPosition(1, 1));
  await page.evaluate(() => window.__perfEditor.updateOptions({ minimap: { enabled: true } }));
  await new Promise((r) => setTimeout(r, 1500));
  const withMinimap = await scrollThrough();
  results.minimapFrameCostMs = Math.max(0, withMinimap.busyPerFrameMs - plain.busyPerFrameMs);
  results.minimapScrollFrameP95Ms = percentile([...withMinimap.frames].sort((a, b) => a - b), 95);
  results.longestTaskMs = await page.evaluate(() => Math.max(0, ...window.__perf.longTasks));
  if (mode === 'hints') {
    Object.assign(results, await page.evaluate(() => window.__perfHints));
    if (results.hintCalls === 0 || results.lensCalls === 0) throw new Error('The editor never asked for hints or lenses');
  }
  if (mode === 'semantic') {
    results.semanticRequests = semantic.server.count('textDocument/semanticTokens/full');
    results.semanticDeltaRequests = semantic.server.count('textDocument/semanticTokens/full/delta');
  }
  await page.close();
} finally {
  await harness.close();
  await semantic.server?.close();
}

const failures = [];
console.log(`@aardarch/aardink-web ${results.package} in ${results.chrome}, ${results.documentKb} KB Kotlin, ${results.keys} keys`);
for (const [name, limit] of Object.entries(LIMITS)) {
  const value = results[name];
  const unit = limit.unit ?? 'ms';
  const verdict = value <= limit.target ? 'meets target' : limit.gate !== null && value > limit.gate ? 'OVER GATE' : 'over target';
  if (limit.gate !== null && value > limit.gate) failures.push(name);
  console.log(`  ${name.padEnd(22)} ${value.toFixed(1).padStart(8)} ${unit.padEnd(4)}  target ${limit.target}${limit.gate !== null ? `, gate ${limit.gate}` : ''}   ${verdict}`);
}
if (results.mountToIdleSamplesMs.length > 1) {
  console.log(`  ${'mountToIdleSamplesMs'.padEnd(22)} ${results.mountToIdleSamplesMs.map((ms) => ms.toFixed(1)).join(', ')}  (median gated)`);
}
console.log(`  ${'longestTaskMs'.padEnd(22)} ${results.longestTaskMs.toFixed(1).padStart(8)} ms`);
if (mode) {
  const extra = mode === 'diff'
    ? ['diffMountToFirstDiffMs', 'diffChanges', 'diffLandToUpdateMs', 'diffLandToIdleMs', 'diffLandLongestTaskMs', 'diffLandLongestFrameMs']
    : mode === 'hints'
      ? ['hintCalls', 'hints', 'lensCalls', 'lenses']
      : mode === 'zones'
        ? ['zones']
        : ['semanticLandToIdleMs', 'semanticLandLongestTaskMs', 'semanticLandLongestFrameMs', 'semanticAnswerTokens', 'semanticAnswerKb', 'semanticRequests', 'semanticDeltaRequests'];
  for (const name of extra) {
    if (results[name] !== undefined) console.log(`  ${name.padEnd(26)} ${Number(results[name]).toFixed(name.endsWith('Ms') ? 1 : 0).padStart(8)}`);
  }
  if (mode === 'semantic' && !results.semanticAskedOnMount) console.log('  the document is over the 2 MiB analysis limit, so nothing was asked for and nothing landed');
  const output = `dist/perf-${mode}${lineCount === 5000 ? '' : `-${lineCount}`}.json`;
  writeFileSync(output, `${JSON.stringify({ ...results, limits: LIMITS, date: new Date().toISOString() }, null, 2)}\n`);
  console.log(`Wrote ${output}`);
} else {
  writeFileSync('dist/perf.json', `${JSON.stringify({ ...results, limits: LIMITS, date: new Date().toISOString() }, null, 2)}\n`);
  console.log('Wrote dist/perf.json');
}

if (gate && failures.length) {
  console.error(`Performance gate failed: ${failures.join(', ')}`);
  process.exit(1);
}
