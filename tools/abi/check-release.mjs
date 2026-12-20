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

// The public API against the last release's (docs/API_STABILITY.md). `checkAbiAll` compares the build
// with the committed dumps, so a removal passes once its dump is committed; this compares the dumps
// with the same files at the last release's tag, and fails on a stable symbol that is gone or
// changed. Allowed are what a minor may do (a parameter with a default at the end, a new member
// with a body) and anything that was deprecated, experimental or internal at that tag, which is read
// from the tag's own sources. After a patch's version, nothing stable or experimental may change.
//
//   node tools/abi/check-release.mjs [--since v0.14.0] [--until v0.15.0]
//
// Without --until it reads the working tree. The klib dumps are compared in full. The JVM and Android
// dumps show no defaults, so in them only the classes the klib dump does not have are, and that no
// name of the others is gone. A parameter's name is in no dump: renaming one breaks a host that
// names it, and only a review sees that.

import { execFileSync } from 'node:child_process';
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath, pathToFileURL } from 'node:url';

const ROOT = fileURLToPath(new URL('../../', import.meta.url));
const MODULES = ['editor', 'languages', 'languages-lsp', 'editor-web'];
const MARKS = ['Deprecated', 'ExperimentalAardinkApi', 'InternalAardinkApi'];

// ── Kotlin sources ──────────────────────────────────────────────────────────

/** [source] with comments and string contents blanked, so that its braces and words can be read. */
function blank(source) {
  return source.replace(/\/\*[\s\S]*?\*\/|\/\/[^\n]*|"""[\s\S]*?"""|"(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\\n])*'/g, (m) => m.replace(/[^\n]/g, ' '));
}

/** The end of the bracket that opens at [from]. */
function closing(text, from) {
  const open = text[from];
  const close = { '(': ')', '{': '}', '<': '>' }[open];
  let depth = 0;
  for (let i = from; i < text.length; i++) {
    if (text[i] === open) depth++;
    else if (text[i] === close && !(close === '>' && text[i - 1] === '-') && --depth === 0) return i;
  }
  return text.length;
}

/** The parts of [list] between its top-level commas. */
export function split(list) {
  const parts = [];
  let depth = 0;
  let start = 0;
  for (let i = 0; i < list.length; i++) {
    if ('(<{['.includes(list[i])) depth++;
    else if (')>}]'.includes(list[i]) && list[i - 1] !== '-') depth--;
    else if (list[i] === ',' && depth === 0) {
      parts.push(list.slice(start, i).trim());
      start = i + 1;
    }
  }
  parts.push(list.slice(start).trim());
  return parts.filter((part) => part !== '');
}

/** A type's simple names, as both a source and a dump spell them: `List<TextEdit>?`. */
const simpleType = (type) => type.replace(/\s*=.*$/s, '').replace(/[\w.]+\/|\b[a-z]\w*\.(?=\w)/g, '').replace(/\s+/g, '');

const DECLARATION = /\b(class|interface|object|fun|val|var|typealias|constructor)\b/;

/**
 * What [source] marks with [MARKS] and the aliases it declares. A mark is `pkg/Class.member`, with
 * `(types)` after a function's or a constructor's name, as [klibSymbol] writes them.
 */
export function marksIn(source) {
  const text = blank(source);
  const pkg = /^package\s+([\w.]+)/m.exec(text)?.[1] ?? '';
  const marks = new Map();
  const aliases = new Map();
  for (const m of text.matchAll(/\btypealias\s+(\w+)\s*=\s*([\w.]+)/g)) {
    aliases.set(`${pkg}/${m[1]}`, m[2].replace(/\.(?=[^.]*$)/, '/'));
  }
  // The classes around each place: [start of body, end, name].
  const scopes = [];
  for (const m of text.matchAll(/\b(?:class|interface|object)\b(?:\s+(\w+))?/g)) {
    if (!m[1] && !/companion\s+$/.test(text.slice(0, m.index))) continue;
    let i = m.index + m[0].length;
    // Past the type parameters, the constructor and the supertypes to the body, if there is one.
    while (i < text.length && text[i] !== '{') {
      if (text[i] === '(' || text[i] === '<') i = closing(text, i);
      else if (text[i] === '\n' && /^\s*(?:@|\}|\w+\s+\w|\n)/.test(text.slice(i)) && !/[:,]\s*$/.test(text.slice(0, i)) && !/^\s*(?:where|by)\b/.test(text.slice(i))) break;
      i++;
    }
    if (text[i] === '{') scopes.push([i, closing(text, i), m[1] ?? 'Companion']);
  }
  for (const m of text.matchAll(new RegExp(`@(${MARKS.join('|')})\\b`, 'g'))) {
    let i = m.index + m[0].length;
    if (text[i] === '(') i = closing(text, i) + 1;
    let found;
    // Past the other annotations, with their arguments, to the declaration's own keyword.
    for (;;) {
      const next = /^\s*@[\w.]+/.exec(text.slice(i));
      if (!next) break;
      i += next[0].length;
      if (text[i] === '(') i = closing(text, i) + 1;
    }
    const keyword = DECLARATION.exec(text.slice(i));
    if (!keyword) continue;
    i += keyword.index + keyword[0].length;
    const outer = scopes.filter(([from, to]) => from < m.index && m.index < to).map(([, , name]) => name);
    const path = (name) => `${pkg}/${[...outer, name].join('.')}`;
    if (keyword[1] === 'constructor' || keyword[1] === 'fun') {
      let name = '<init>';
      if (keyword[1] === 'fun') {
        const head = /^\s*(?=<)/.exec(text.slice(i));
        if (head) i = closing(text, i + head[0].length) + 1;
        const open = text.indexOf('(', i);
        name = text.slice(i, open).trim().split('.').pop();
        i = open;
      } else i = text.indexOf('(', i);
      const types = split(text.slice(i + 1, closing(text, i))).map((p) => simpleType(p.replace(/^[^:]*:/, '')));
      found = `${path(name)}(${types.join(',')})`;
    } else {
      found = path(/^\s*(?:<[^>]*>\s*)?(?:[\w<>]+\.)*(\w+)/.exec(text.slice(i))?.[1] ?? '');
    }
    if (!marks.has(found)) marks.set(found, m[1]);
  }
  return { marks, aliases };
}

// ── Dumps ───────────────────────────────────────────────────────────────────

/** Lines that are the compilers' own and no host can name. */
const GENERATED = /stableprop|\$stable\b|\$serializer|childSerializers|write\$Self|\$\$serializer|<get-entries>|\.component\d+\|/;

/** A klib dump as a map from a declaration's id to its text, its container and where it is. */
export function klibSymbols(dump) {
  const symbols = new Map();
  const around = [];
  for (const line of dump.split(/\r?\n/)) {
    const m = /^(\s*)(.*?)\s*(\{?)\s*\/\/ ([^|]+\/[^|]+)\|(.*)$/.exec(line);
    if (!m || GENERATED.test(line)) continue;
    const depth = m[1].length / 4;
    around.length = depth;
    const symbol = { text: m[2], path: m[4], id: `${m[4]}|${m[5]}`, within: around[depth - 1] };
    around[depth] = symbol;
    symbols.set(symbol.id, symbol);
  }
  return symbols;
}

/** A function's or constructor's text as `{ before, parameters, after }`, or null for anything else. */
function callable(text) {
  if (!/\b(?:fun|constructor)\b/.test(text) || /\binterface\b/.test(text)) return null;
  const from = /(?:<init>|\/\w+|\bfun (?:<.*?> )?(?:\([^)]*\)\.)?[\w<>-]+)(?=\()/.exec(text);
  if (!from) return null;
  const open = from.index + from[0].length;
  const end = closing(text, open);
  let parameters = split(text.slice(open + 1, end));
  // A composable's own parameters end at the Composer the compiler adds.
  const composer = parameters.findIndex((p) => p.startsWith('androidx.compose.runtime/Composer'));
  if (composer >= 0) parameters = parameters.slice(0, composer);
  return { before: text.slice(0, open), parameters, after: text.slice(end + 1), composable: composer >= 0 };
}

const withoutDefault = (parameter) => parameter.replace(/ = \.\.\.$/, '');
const modifiers = (text) => text.replace(/\bfinal\b/g, 'open');

/** What became of [old] among [candidates], the new dump's symbols at its path: `same`, `grown` or null. */
function successor(old, candidates, hasDefaults) {
  const was = callable(old.text);
  if (!was) return candidates.some((c) => c.text === old.text || (old.text.includes('final ') && modifiers(c.text) === modifiers(old.text))) ? 'same' : null;
  for (const c of candidates) {
    const is = callable(c.text);
    if (!is || is.after !== was.after || (is.before !== was.before && !(was.before.includes('final ') && modifiers(is.before) === modifiers(was.before)))) continue;
    const kept = was.parameters.every((p, i) => is.parameters[i] === p || withoutDefault(is.parameters[i] ?? '') === p);
    if (!kept) continue;
    const added = is.parameters.slice(was.parameters.length);
    if (added.length === 0) return 'same';
    if (is.composable ? hasDefaults(c.path, added.length) : added.every((p) => p.endsWith(' = ...'))) return 'grown';
  }
  return null;
}

/** [symbol] as [marksIn] writes it. */
function klibSymbol(symbol) {
  const call = callable(symbol.text);
  return call ? `${symbol.path}(${call.parameters.map(simpleType).join(',')})` : symbol.path.replace(/\.<(?:get|set)-[^>]*>$/, '');
}

/** The mark that covers [symbol]: its own, or that of a class around it. */
function markOf(symbol, marks) {
  const own = marks.get(klibSymbol(symbol));
  if (own) return own;
  for (let path = symbol.path; ; path = path.slice(0, path.lastIndexOf('.'))) {
    if (marks.has(path)) return marks.get(path);
    if (path.lastIndexOf('.') < path.indexOf('/')) return undefined;
  }
}

/**
 * Compares two klib dumps. `before` and `after` are each `{ dump, marks, aliases, closed }`; the marks
 * are the old side's and the aliases and closed types the new side's. Returns `{ failures, notes }`.
 */
export function compareKlib(before, after, { patch = false, hasDefaults = () => false } = {}) {
  const failures = [];
  const notes = [];
  const renamed = (text) => {
    let out = text;
    for (const [from, to] of after.aliases) {
      const at = new RegExp(`${from.replace(/[.]/g, '\\.')}(?![\\w])|${from.replace('/', '.').replace(/[.]/g, '\\.')}(?![\\w])`, 'g');
      out = out.replace(at, (m) => (m.includes('/') ? to : to.replace('/', '.')));
    }
    return out;
  };
  const old = klibSymbols(renamed(before.dump));
  const now = klibSymbols(after.dump);
  const byPath = new Map();
  for (const symbol of now.values()) byPath.set(symbol.path, [...(byPath.get(symbol.path) ?? []), symbol]);
  const marks = new Map([...before.marks].map(([path, mark]) => [renamed(path), mark]));

  for (const symbol of old.values()) {
    if (now.get(symbol.id)?.text === symbol.text) continue;
    const mark = markOf(symbol, marks);
    if (patch ? mark === 'InternalAardinkApi' : mark) {
      notes.push(`${mark}: ${symbol.text}`);
      continue;
    }
    // Its class is gone and said so already.
    if (symbol.within && !byPath.has(symbol.within.path)) continue;
    const became = successor(symbol, byPath.get(symbol.path) ?? [], hasDefaults);
    if (became === 'same' && !patch) continue;
    if (became === 'grown' && !patch) notes.push(`recompile: ${symbol.path} has a new parameter with a default`);
    else failures.push(`${byPath.has(symbol.path) ? 'changed' : 'gone'}: ${symbol.text}`);
  }
  const oldPaths = new Set([...old.values()].map((s) => s.path));
  for (const symbol of now.values()) {
    if (oldPaths.has(symbol.path) && !(/\babstract\b/.test(symbol.text) && !old.has(symbol.id))) continue;
    const within = symbol.within && oldPaths.has(symbol.within.path) ? symbol.within : undefined;
    if (!within || markOf(within, marks)) {
      if (patch && !markOf(symbol, marks)) failures.push(`new in a patch: ${symbol.text}`);
      continue;
    }
    if (patch) failures.push(`new in a patch: ${symbol.text}`);
    else if (/^abstract /.test(symbol.text) && /\b(?:interface|abstract class|open class)\b/.test(within.text)) {
      failures.push(`a new member without a body: ${symbol.text} in ${within.path}`);
    } else if ((/^enum entry /.test(symbol.text) || /\b(?:class|object)\b/.test(symbol.text) && symbol.text.includes(`: ${within.path}`)) && after.closed.has(within.path)) {
      failures.push(`a new member of a closed type: ${symbol.path}`);
    }
  }
  return { failures, notes: [...new Set(notes)] };
}

/** A JVM dump as a map from a class to its lines and whether the klib dump has it. */
function jvmClasses(dump) {
  const classes = new Map();
  for (const block of dump.split(/\r?\n(?=public )/)) {
    const name = /^public .*?(?:class|interface|@interface) ([\w/$]+)/.exec(block)?.[1];
    if (!name) continue;
    const lines = block.split(/\r?\n/).filter((l) => /^(?:public|\t)/.test(l) && !GENERATED.test(l) && !/\bsynthetic\b/.test(l));
    classes.set(name, lines.map((l) => l.trim()));
  }
  return classes;
}

const memberName = (line) => /(?:fun|field) (\S+)/.exec(line)?.[1]?.replace(/-[\w-]{7}$/, '');

/** What of [before]'s JVM dump is gone, beyond what [klibDump], the old klib dump, already covers. */
export function compareJvm(before, after, klibDump, marks, aliases) {
  const failures = [];
  const now = jvmClasses(after);
  for (const [name, lines] of jvmClasses(before)) {
    const path = name.replace(/\/(?=[^/]*$)/, '#').replaceAll('/', '.').replace('#', '/').replaceAll('$', '.');
    const outer = path.replace(/\..*$/, (tail) => tail);
    if ([...marks.keys()].some((mark) => outer === mark || outer.startsWith(`${mark}.`))) continue;
    // Moved, with an alias at the old name: the klib comparison follows it.
    if ([...aliases.keys()].some((alias) => path === alias || path.startsWith(`${alias}.`))) continue;
    const common = klibDump.includes(`${path} `) || /Kt$|\$(?:Default|WhenMappings)/.test(name);
    const is = now.get(name);
    if (!is) {
      if (!common) failures.push(`gone: ${lines[0]}`);
      continue;
    }
    const names = new Set(is.map(memberName));
    for (const line of lines) {
      const member = memberName(line);
      if (common ? member && !names.has(member) && !klibMentions(klibDump, path, member) : !is.includes(line)) failures.push(`gone: ${name} ${line}`);
    }
  }
  return failures;
}

/** Whether the klib dump has the member the JVM calls [member], which may be a property's getter. */
function klibMentions(klibDump, path, member) {
  const property = member.replace(/^(?:get|set)/, '').replace(/^./, (c) => c.toLowerCase());
  return [member, property].some((name) => klibDump.includes(`${path}.${name}|`)) || /^(?:component\d+|copy|<init>|values|valueOf|box-impl|unbox-impl)/.test(member);
}

// ── The repository ──────────────────────────────────────────────────────────

const git = (...args) => execFileSync('git', ['-C', ROOT, ...args], { encoding: 'utf8', maxBuffer: 1 << 28 });

/** One side: the dumps and the sources' marks, at [ref] or, for null, in the working tree. */
function side(module, ref) {
  const read = (path) => {
    if (!ref) return existsSync(ROOT + path) ? readFileSync(ROOT + path, 'utf8') : '';
    try {
      return execFileSync('git', ['-C', ROOT, 'show', `${ref}:${path}`], { encoding: 'utf8', maxBuffer: 1 << 28, stdio: ['ignore', 'pipe', 'ignore'] });
    } catch {
      return '';
    }
  };
  const files = ref
    ? git('ls-tree', '-r', '--name-only', ref, `${module}/src`).split('\n')
    : readdirSync(`${ROOT}${module}/src`, { recursive: true }).map((f) => `${module}/src/${f.replaceAll('\\', '/')}`);
  const marks = new Map();
  const aliases = new Map();
  const closed = new Set();
  const sources = files.filter((f) => /\/src\/\w*Main\/.*\.kt$/.test(f));
  const texts = ref ? readAll(ref, sources) : sources.map(read);
  for (const source of texts) {
    if (MARKS.some((mark) => source.includes(`@${mark}`)) || source.includes('typealias ')) {
      const found = marksIn(source);
      found.marks.forEach((mark, path) => marks.set(path, mark));
      found.aliases.forEach((to, from) => aliases.set(from, to));
    }
    const pkg = /^package\s+([\w.]+)/m.exec(source)?.[1];
    for (const m of source.matchAll(/\/\*\*(?:(?!\*\/)[\s\S])*?\bClosed: no member is added(?:(?!\*\/)[\s\S])*\*\/\s*(?:@\S+\s+)*public (?:enum|sealed) class (\w+)/g)) closed.add(`${pkg}/${m[1]}`);
  }
  return { module, marks, aliases, closed, texts, klib: read(`${module}/api/${module}.klib.api`), jvm: ['jvm', 'android'].map((t) => [t, read(`${module}/api/${t}/${module}.api`)]) };
}

/** Many files at [ref] in one git process. */
function readAll(ref, files) {
  const out = execFileSync('git', ['-C', ROOT, 'cat-file', '--batch'], { input: files.map((f) => `${ref}:${f}\n`).join(''), maxBuffer: 1 << 28 });
  const texts = [];
  let at = 0;
  for (const _ of files) {
    const line = out.indexOf(10, at);
    const size = Number(out.toString('utf8', at, line).split(' ')[2]);
    texts.push(out.toString('utf8', line + 1, line + 1 + size));
    at = line + 1 + size + 1;
  }
  return texts;
}

/** Whether the last [count] parameters of the function at [path] have defaults in [texts]: Compose's dump does not say. */
function defaultsIn(texts) {
  return (path, count) => {
    const name = path.split(/[/.]/).pop();
    return texts.some((source) => {
      const text = blank(source);
      return [...text.matchAll(new RegExp(`\\bfun (?:[\\w.]+\\.)?${name}\\(`, 'g'))].some((m) => {
        const open = m.index + m[0].length - 1;
        const parameters = split(text.slice(open + 1, closing(text, open)));
        return parameters.length >= count && parameters.slice(-count).every((p) => / = /.test(p) || /=/.test(p));
      });
    });
  };
}

const numbers = (version) => /(\d+)\.(\d+)\.(\d+)/.exec(version).slice(1).map(Number);
const newer = (a, b) => a.map((n, i) => n - b[i]).find((d) => d !== 0) ?? 0;

function main(args) {
  const option = (name) => (args.includes(name) ? args[args.indexOf(name) + 1] : undefined);
  const until = option('--until');
  const version = numbers(until ?? /^VERSION_NAME=(.*)$/m.exec(readFileSync(`${ROOT}gradle.properties`, 'utf8'))[1]);
  const since =
    option('--since') ??
    git('tag', '--merged', 'HEAD')
      .split(/\s+/)
      .filter((tag) => /^v\d+\.\d+\.\d+$/.test(tag) && newer(numbers(tag), version) < 0)
      .sort((a, b) => newer(numbers(a), numbers(b)))
      .pop();
  if (!since) throw new Error('No release tag to compare with: fetch the tags (git fetch --tags), or pass --since');
  const last = numbers(since);
  const patch = last[0] === version[0] && last[1] === version[1];
  console.log(`The public API since ${since}${patch ? ', which a patch may not change' : ''}`);

  let failed = 0;
  for (const module of MODULES) {
    const before = side(module, since);
    const after = side(module, until);
    const { failures, notes } = compareKlib({ dump: before.klib, marks: before.marks }, { dump: after.klib, aliases: after.aliases, closed: after.closed }, { patch, hasDefaults: defaultsIn(after.texts) });
    for (const [i, [target, dump]] of before.jvm.entries()) {
      const marks = new Map([...before.marks].filter(([path]) => !path.includes('(')));
      for (const failure of compareJvm(dump, after.jvm[i][1], before.klib, marks, after.aliases)) failures.push(`${target}: ${failure}`);
    }
    console.log(`:${module}: ${failures.length} broken, ${notes.length} allowed`);
    for (const note of notes) console.log(`    ${note.slice(0, 200)}`);
    for (const failure of failures) console.log(`  x ${failure.slice(0, 300)}`);
    failed += failures.length;
  }
  if (failed > 0) {
    console.log('\nA stable symbol stays for one minor after it is deprecated: docs/API_STABILITY.md.');
    process.exitCode = 1;
  }
}

if (import.meta.url === pathToFileURL(process.argv[1] ?? '').href) main(process.argv.slice(2));
