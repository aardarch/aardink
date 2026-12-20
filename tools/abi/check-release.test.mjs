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
import { compareJvm, compareKlib, compareTypings, marksIn } from './check-release.mjs';

const read = (path) => readFileSync(new URL(`../../${path}`, import.meta.url), 'utf8');
const editor = read('editor/api/editor.klib.api');
const jvm = read('languages-lsp/api/jvm/languages-lsp.api');
const CORE = 'com.aardarch.aardink.core';

/** [editor] with [from] replaced, which must be there. */
function edited(from, to, dump = editor) {
  assert.ok(typeof from === 'string' ? dump.includes(from) : from.test(dump), `not in the dump: ${from}`);
  return dump.replace(from, to);
}

function compare(after, { marks = [], aliases = [], closed = [], before = editor, oldAliases = [], oldClosed = [], marksNow = [], hardNow = [], ...options } = {}) {
  return compareKlib(
    { dump: before, marks: new Map(marks), aliases: new Map(oldAliases), closed: new Set(oldClosed) },
    { dump: after, aliases: new Map(aliases), closed: new Set(closed), marks: new Map(marksNow), hard: new Set(hardNow) },
    options,
  );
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
    'a.b/Outer.<init>(IntRange,Int,List<String>,Fn)': 'Deprecated',
    'a.b/Outer.Companion.g(Map<String,Int>)': 'InternalAardinkApi',
    'a.b/top(String)': 'ExperimentalAardinkApi',
    'a.b/Old': 'Deprecated',
  });
  assert.deepEqual([...aliases], [['a.b/Old', 'c.d/N']]);
});

test('a mark on an enum entry, a parameter or a private alias is not the next declaration\'s', () => {
  const { marks, aliases, hard } = marksIn(`
package a.b
public enum class E {
    @Deprecated("old") A,
    B;
    public fun stays(): Int = 1
}
public fun kept(@Deprecated("x") a: Int) {}
public fun next() {}
@Deprecated("x", level = DeprecationLevel.ERROR)
public fun interface Old { fun go() }
@get:Deprecated("x") public val size: Int = 1
private typealias Hidden = c.d.N
`);
  assert.deepEqual(Object.fromEntries(marks), { 'a.b/Old': 'Deprecated', 'a.b/size': 'Deprecated' });
  assert.deepEqual([...hard], ['a.b/Old']);
  assert.deepEqual([...aliases], []);
});

test('a marked function is found whatever its parameters look like in the dump', () => {
  const layout = /\nfinal fun com\.aardarch\.aardink\.ui\/CodeDiffEditorLayout\(.*/;
  const { marks } = marksIn(read('editor/src/commonMain/kotlin/com/aardarch/aardink/ui/CodeDiffEditorLayout.kt'));
  assert.equal(compare(edited(layout, '')).failures.length, 1);
  assert.deepEqual(compare(edited(layout, ''), { marks: [...marks] }).failures, []);
});

test('a mark on a class or a property is not a function\'s of the same name', () => {
  const after = edited(LINE, '');
  assert.equal(compare(after, { marks: [[`${CORE}/Diagnostic.lineIn`, 'Deprecated']] }).failures.length, 1);
});

test('a member a host overrides may not gain a parameter, default or not', () => {
  const grown = (from) => edited(from, (line) => line.replace(/\)(?=: )/, ', kotlin/Int = ...)'));
  for (const member of [/\n    abstract suspend fun completions\(.*/, /\n    open fun surroundingClose\(.*/, /\n    open fun completionItem\(.*EditorStrings\.completionItem.*/]) {
    const { failures } = compare(grown(member));
    assert.equal(failures.length, 1, String(member));
    assert.match(failures[0], /a member a host overrides/);
  }
  // A final member grows as a constructor does.
  const final = compare(grown(LINE));
  assert.deepEqual([final.failures.length, final.notes.length], [0, 1]);
});

test('a stable symbol that is newly marked fails, once the last release had the tiers', () => {
  const marksNow = [[`${CORE}/CodeDocument`, 'InternalAardinkApi']];
  assert.deepEqual(compare(editor, { marksNow }).failures, []);
  const { failures } = compare(editor, { marksNow, tiers: true });
  assert.deepEqual(failures, [`newly InternalAardinkApi, and stable in the last release: ${CORE}/CodeDocument`]);
  // Marked at the tag already: nothing new.
  assert.deepEqual(compare(editor, { marksNow, marks: marksNow, tiers: true }).failures, []);
  // A warning is the first step of a removal; an error is the removal.
  const member = `${CORE}/Diagnostic.lineIn(CodeDocument)`;
  assert.deepEqual(compare(editor, { marksNow: [[member, 'Deprecated']], tiers: true }).failures, []);
  assert.equal(compare(editor, { marksNow: [[member, 'Deprecated']], hardNow: [member], tiers: true }).failures.length, 1);
});

test('a type that was closed at the tag stays closed, for a subclass declared anywhere', () => {
  const entry = edited(/(    enum entry LF \/\/ .*)/, `$1\n    enum entry CR // ${CORE}/LineEnding.CR|null[0]`);
  assert.equal(compare(entry, { oldClosed: [`${CORE}/LineEnding`] }).failures.length, 1);
  const subclass = `${editor}\nfinal class ${CORE}/Probe : ${CORE}/EditorCommand { // ${CORE}/Probe|null[0]\n}\n`;
  assert.deepEqual(compare(subclass).failures, []);
  assert.equal(compare(subclass, { closed: [`${CORE}/EditorCommand`] }).failures.length, 1);
});

test('an alias that is gone fails unless it was deprecated', () => {
  const oldAliases = [[`${CORE}/Old`, 'a.b/New']];
  assert.equal(compare(editor, { oldAliases }).failures.length, 1);
  assert.equal(compare(editor, { oldAliases, aliases: [[`${CORE}/Old`, 'a.b/Other']] }).failures.length, 1);
  assert.deepEqual(compare(editor, { oldAliases, aliases: oldAliases }).failures, []);
  assert.deepEqual(compare(editor, { oldAliases, marks: [[`${CORE}/Old`, 'Deprecated']] }).failures, []);
});

test('a nested class the klib dump has is compared there, not line by line in the JVM dump', () => {
  const editorJvm = read('editor/api/jvm/editor.api');
  const none = new Map();
  const grown = edited('public final class com/aardarch/aardink/ui/KeyboardToolbarItem$Character : com/aardarch/aardink/ui/KeyboardToolbarItem {\n\tpublic static final field $stable I\n\tpublic fun <init> (C)V', (m) => m.replace('(C)V', '(CI)V'), editorJvm);
  // Without its `copy`, as a class that is not a data class, only the line's id names it.
  const klib = edited(/\n        final fun copy\(kotlin\/Char = \.\.\.\): com\.aardarch\.aardink\.ui\/KeyboardToolbarItem\.Character .*/, '');
  assert.ok(!klib.includes('ui/KeyboardToolbarItem.Character '));
  assert.deepEqual(compareJvm(editorJvm, grown, klib, none, none), []);
});

test('the typings: a member that is gone fails unless it was tagged', () => {
  const before = `
/** An editor. */
export interface Editor {
  /** Its text. */
  getValue(): string;
  /**
   * Its view.
   *
   * @experimental
   */
  saveViewState(): object | null;
  options: {
    inner: number;
  };
}
/** @experimental */
export interface Diff {
  goTo(target: string): void;
}
export function create(
  container: HTMLElement,
): Promise<Editor>;
`;
  assert.deepEqual(compareTypings(before, before), { failures: [], notes: [] });
  assert.deepEqual(compareTypings(before, before.replace('  getValue(): string;\n', '')).failures, ['gone: Editor.getValue']);
  assert.deepEqual(compareTypings(before, before.replace('  saveViewState(): object | null;\n', '')).failures, []);
  assert.deepEqual(compareTypings(before, before.replace('  goTo(target: string): void;\n', '')).failures, []);
  assert.deepEqual(compareTypings(before, before.replace(/export function create[\s\S]*/, '')).failures, ['gone: create']);
  const changed = compareTypings(before, before.replace('inner: number', 'inner: string'));
  assert.deepEqual(changed, { failures: [], notes: ['changed, to review: Editor.options'] });
  // A stable member that gains the tag has lost its promise.
  const tagged = before.replace('/** Its text. */', '/** Its text. @experimental */');
  assert.deepEqual(compareTypings(before, tagged, { tiers: true }).failures, ['newly tagged, and stable in the last release: Editor.getValue']);
  assert.equal(compareTypings(before, `${before}export const version: string;\n`, { patch: true }).failures.length, 1);
});
