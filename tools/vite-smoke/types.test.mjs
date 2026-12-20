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

// The npm package's typings against what they describe. index.d.ts and index.js are written by hand
// side by side, and index.d.ts is stable API (docs/API_STABILITY.md):
//
//   node --test types.test.mjs        # after pnpm install; reads the sources, so needs no Gradle build

import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';

const path = (relative) => fileURLToPath(new URL(relative, import.meta.url));
const read = (relative) => readFileSync(path(relative), 'utf8');

const typings = read('../../sample-web/src/npm/index.d.ts');
const script = read('../../sample-web/src/npm/index.js');
const template = read('../../editor-web/src/wasmJsTest/kotlin/com/aardarch/aardink/web/ExportsTemplate.kt');

/** The names `source` exports, as `{ values, types }`. An export in a form this does not know fails. */
function exportsOf(source, file) {
  const values = [];
  const types = [];
  for (const line of source.split(/\r?\n/).filter((l) => /^\s*export\b/.test(l))) {
    const match = /^export (?:declare )?(?:async )?(function|const|class|enum|interface|type) (\w+)/.exec(line);
    assert.ok(match, `${file}: an export types.test.mjs cannot read: ${line}`);
    (match[1] === 'interface' || match[1] === 'type' ? types : values).push(match[2]);
  }
  return { values: values.sort(), types: types.sort() };
}

const declared = exportsOf(typings, 'index.d.ts');
const exported = exportsOf(script, 'index.js');

test('index.d.ts and a page that uses it compile', () => {
  const tsc = spawnSync(process.execPath, [path('node_modules/typescript/bin/tsc'), '--project', path('types/tsconfig.json')], {
    encoding: 'utf8',
  });
  assert.equal(tsc.status, 0, `${tsc.error ?? ''}\n${tsc.stdout}${tsc.stderr}`);
});

test('the compiled page uses every export', () => {
  const consumer = read('types/consumer.ts');
  const unused = [...declared.values, ...declared.types].filter((name) => !new RegExp(`\\b${name}\\b`).test(consumer));
  assert.deepEqual(unused, [], 'add a use of these to types/consumer.ts');
});

test('index.d.ts declares what index.js exports, and nothing else', () => {
  assert.ok(exported.values.length > 0);
  assert.deepEqual(declared.values, exported.values);
});

test('every Kotlin export index.js calls is in the export template', () => {
  const calls = new Set([...script.matchAll(/\bk\.(aardink[A-Z]\w*)/g)].map((m) => m[1]));
  const available = new Set([...template.matchAll(/@JsExport\s+fun (aardink\w+)/g)].map((m) => m[1]));
  assert.ok(calls.size > 0 && available.size > 0);
  assert.deepEqual([...calls].filter((name) => !available.has(name)).sort(), []);
});
