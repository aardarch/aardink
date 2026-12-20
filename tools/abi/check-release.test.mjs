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

// check-release.mjs on the committed dumps, each broken in one way:
//
//   node --test tools/abi/check-release.test.mjs

import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { compareJvm, compareKlib, marksIn } from './check-release.mjs';

const read = (path) => readFileSync(new URL(`../../${path}`, import.meta.url), 'utf8');
const editor = read('editor/api/editor.klib.api');
const jvm = read('languages-lsp/api/jvm/languages-lsp.api');
const CORE = 'com.aardarch.aardink.core';

/** [editor] with [from] replaced, which must be there. */
function edited(from, to, dump = editor) {
  assert.ok(typeof from === 'string' ? dump.includes(from) : from.test(dump), `not in the dump: ${from}`);
  return dump.replace(from, to);
}

function compare(after, { marks = [], aliases = [], closed = [], before = editor, ...options } = {}) {
  return compareKlib({ dump: before, marks: new Map(marks) }, { dump: after, aliases: new Map(aliases), closed: new Set(closed) }, options);
}

const LINE = /\n    final fun lineIn\(.*/;

test('the same dump has nothing to say', () => {
  assert.deepEqual(compare(editor), { failures: [], notes: [] });
});

test('a stable function that is gone fails, and a marked one does not', () => {
  const after = edited(LINE, '');
  assert.equal(compare(after).failures.length, 1);
  assert.match(compare(after).failures[0], /^gone: final fun lineIn/);
  assert.deepEqual(compare(after, { marks: [[`${CORE}/Diagnostic.lineIn(CodeDocument)`, 'Deprecated']] }).failures, []);
  assert.deepEqual(compare(after, { marks: [[`${CORE}/Diagnostic`, 'ExperimentalAardinkApi']] }).failures, []);
  // A mark on another overload does not cover this one.
  assert.equal(compare(after, { marks: [[`${CORE}/Diagnostic.lineIn(Int)`, 'Deprecated']] }).failures.length, 1);
});

test('a parameter at the end is allowed with a default and fails without one', () => {
  const grown = (parameter) =>
    edited(/(constructor <init>\(kotlin\/String), kotlin\/String\) (\/\/ com\.aardarch\.aardink\.core\/CommentProbe)/, `$1, kotlin/String${parameter}) $2X`, probe);
  const probe = `${editor}\nfinal class ${CORE}/CommentProbe { // ${CORE}/CommentProbe|null[0]\n    constructor <init>(kotlin/String, kotlin/String) // ${CORE}/CommentProbe.<init>|<init>(a){}[0]\n}\n`;
  const ids = (dump) => dump.replace('<init>|<init>(a){}[0]', '<init>|<init>(b){}[0]').replace('CommentProbeX', 'CommentProbe');
  const ok = compare(ids(grown(', kotlin/Int = ...')), { before: probe });
  assert.deepEqual([ok.failures.length, ok.notes.length], [0, 1]);
  assert.equal(compare(ids(grown(', kotlin/Int')), { before: probe }).failures.length, 1);
});

test('a lost default and a changed result fail', () => {
  assert.equal(compare(edited(/(\.core\/InlineCompletion\b[\s\S]*?constructor <init>\(kotlin\/String, kotlin\.ranges\/IntRange\?) = \.\.\./, '$1')).failures.length, 1);
  assert.equal(compare(edited(/(\n    final fun lineIn\(.*?\)): kotlin\/Int/, '$1: kotlin/Long')).failures.length, 1);
});

test('a class that is gone is one failure, unless an alias to its new name is left', () => {
  const block = /\nfinal class com\.aardarch\.aardink\.core\/CodeDocument [\s\S]*?\n\}/.exec(editor)[0];
  const gone = compare(editor.replace(block, ''));
  assert.equal(gone.failures.length, 1);
  const moved = editor.replaceAll('com.aardarch.aardink.core/CodeDocument', 'com.aardarch.aardink.text/CodeDocument').replaceAll('com.aardarch.aardink.core.CodeDocument', 'com.aardarch.aardink.text.CodeDocument');
  assert.ok(compare(moved).failures.length > 1);
  const alias = [[`${CORE}/CodeDocument`, 'com.aardarch.aardink.text/CodeDocument']];
  assert.deepEqual(compare(moved, { aliases: alias }).failures, []);
  // The alias vouches for the name only: what the class lost still shows.
  assert.equal(compare(edited(/\n    final fun offsetToLineCol\(.*/, '', moved), { aliases: alias }).failures.length, 1);
});

test('an interface may gain a member with a body and not one without', () => {
  const member = (kind) => edited(/(abstract interface com\.aardarch\.aardink\.core\/LanguageService \{.*)/, `$1\n    ${kind} fun probe() // ${CORE}/LanguageService.probe|probe(){}[0]`);
  assert.deepEqual(compare(member('open')).failures, []);
  assert.equal(compare(member('abstract')).failures.length, 1);
});

test('a closed enum may not gain a member and an open one may', () => {
  const after = edited(/(    enum entry LF \/\/ .*)/, `$1\n    enum entry CR // ${CORE}/LineEnding.CR|null[0]`);
  assert.deepEqual(compare(after).failures, []);
  assert.equal(compare(after, { closed: [`${CORE}/LineEnding`] }).failures.length, 1);
});

test('a patch changes nothing but the internal', () => {
  const after = edited(LINE, '');
  assert.equal(compare(after, { patch: true, marks: [[`${CORE}/Diagnostic`, 'Deprecated']] }).failures.length, 1);
  assert.deepEqual(compare(after, { patch: true, marks: [[`${CORE}/Diagnostic`, 'InternalAardinkApi']] }).failures, []);
  assert.equal(compare(editor, { patch: true, before: after }).failures.length, 1);
});

test('a class only the JVM has is compared by the JVM dump', () => {
  const klib = read('languages-lsp/api/languages-lsp.klib.api');
  const none = new Map();
  assert.deepEqual(compareJvm(jvm, jvm, klib, none, none), []);
  const without = jvm.replace(/\npublic final class [\w/]*StreamLspTransport [\s\S]*?\n\}/, '');
  assert.notEqual(without, jvm);
  assert.equal(compareJvm(jvm, without, klib, none, none).length, 1);
  const other = edited('<init> (Ljava/io/InputStream;Ljava/io/OutputStream;)V', '<init> (Ljava/io/InputStream;)V', jvm);
  assert.equal(compareJvm(jvm, other, klib, none, none).length, 1);
});

test('marks are read with their class, their overload and other annotations between', () => {
  const { marks, aliases } = marksIn(`
package a.b
/** Not @Deprecated("x") fun comment() */
@ExperimentalAardinkApi
@Suppress("A(B")
public data class Outer(val x: Int) {
    @Deprecated("gone", ReplaceWith("f(1)"))
    constructor(range: IntRange, n: Int, list: List<kotlin.String> = emptyList(), done: (Int) -> Unit = {}) : this(n)
    public companion object {
        @InternalAardinkApi public fun <T> List<T>.g(a: Map<String, Int>?): Int = 1
    }
}
@ExperimentalAardinkApi
@Composable
fun top(a: String) {}
@Deprecated("moved", ReplaceWith("N", "c.d.N"))
typealias Old = c.d.N
`);
  assert.deepEqual(Object.fromEntries(marks), {
    'a.b/Outer': 'ExperimentalAardinkApi',
    'a.b/Outer.<init>(IntRange,Int,List<String>,(Int)->Unit)': 'Deprecated',
    'a.b/Outer.Companion.g(Map<String,Int>?)': 'InternalAardinkApi',
    'a.b/top(String)': 'ExperimentalAardinkApi',
    'a.b/Old': 'Deprecated',
  });
  assert.deepEqual([...aliases], [['a.b/Old', 'c.d/N']]);
});
