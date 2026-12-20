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
// changed. Allowed are what a minor may do (a parameter with a default at the end of a function no
// host overrides, a new member with a body) and anything that was deprecated, experimental or
// internal at that tag, which is read from the tag's own sources. A stable symbol that this version
// marks experimental or internal, or deprecates as an error, fails too: that is a removal without its
// minor of warning. After a patch's version, nothing stable or experimental may change.
//
//   node tools/abi/check-release.mjs [--since v0.14.0] [--until v0.15.0]
//
// Without --until it reads the working tree. The klib dumps are compared in full. The JVM and Android
// dumps show no defaults, so in them only the classes the klib dump does not have are, and that no
// name of the others is gone. A parameter's name is in no dump: renaming one breaks a host that
// names it, and only a review sees that. Nor is a new parameter's place among others of its type, or
// a default taken from a composable's parameter of a primitive or value type.
//
// The npm typings (sample-web/src/npm/index.d.ts) are compared too, by name: an export or an
// interface's member that is gone fails unless it was tagged @experimental or @deprecated at the tag.
// A declaration whose text changed is listed, for a review to say whether it still takes what it took.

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

/**
 * [type] as a mark's key has it. A source writes `(Int) -> Unit` where a dump writes `Function1<Int, Unit>`,
 * and Compose's dump makes a parameter with a default nullable: a function type is `Fn`, and `?` is left out.
 */
const keyType = (type) => {
  const simple = simpleType(type.replace(/^(?:\s*(?:vararg|noinline|crossinline)\b)+/, ''));
  if (/^(?:@\w+)*(?:suspend)?\(/.test(simple) && simple.includes('->')) return 'Fn';
  if (/^(?:Suspend)?Function\d+</.test(simple)) return 'Fn';
  return simple.replace(/\?$/, '');
};

const MODIFIERS = 'public|private|internal|protected|open|abstract|final|sealed|data|enum|value|inline|suspend|override|operator|infix|expect|actual|const|lateinit|external|tailrec|annotation|inner|companion';
// The declaration an annotation is on: its keyword, after modifiers only. An enum entry or a
// parameter has none, and the next declaration's keyword is not theirs.
const DECLARATION = new RegExp(`^\\s*(?:(?:${MODIFIERS})\\s+)*(fun\\s+interface|class|interface|object|fun|val|var|typealias|constructor)\\b`);

/**
 * The type an alias stands for, which starts at [from] in [text]: to the end of its line, or of the
 * lines a bracket or an arrow holds together. Without spaces or a function type's parameter names,
 * which a host's code does not depend on.
 */
function aliasType(text, from) {
  let depth = 0;
  let i = from;
  for (; i < text.length; i++) {
    if ('(<['.includes(text[i])) depth++;
    else if (')>]'.includes(text[i]) && text[i - 1] !== '-') depth--;
    else if (text[i] === '\n' && depth <= 0 && !/->\s*$/.test(text.slice(from, i)) && !/^\s*->/.test(text.slice(i))) break;
  }
  return text.slice(from, i).replace(/\s+/g, '').replace(/(?<=[(,])\w+:/g, '').replace(/,(?=\))/g, '');
}

const CLOSED = /\/\*\*(?:(?!\*\/)[\s\S])*?\bClosed: no member is added(?:(?!\*\/)[\s\S])*\*\/\s*(?:@\S+\s+)*public (?:enum|sealed) class (\w+)/g;

/**
 * What [source] marks with [MARKS], the public aliases it declares and the types it calls closed. A
 * mark is `pkg/Class.member`, with `(types)` after a function's or a constructor's name, as
 * [klibSymbol] writes them. `hard` has the marks that are `@Deprecated` at the error or the hidden
 * level. `declared` has every public alias with its type; `aliases` only those that are another
 * class's name, which is where a moved class went. `closed` has a nested type under its outer one's
 * name, as the dump does.
 */
export function marksIn(source) {
  const text = blank(source);
  const pkg = /^package\s+([\w.]+)/m.exec(text)?.[1] ?? '';
  const marks = new Map();
  const hard = new Set();
  const aliases = new Map();
  const declared = new Map();
  for (const m of text.matchAll(/^([^\n]*?)\btypealias\s+(\w+)\s*(<[^=\n]*>)?\s*=\s*/gm)) {
    // An alias no host can see keeps no host's code compiling.
    if (/\b(?:private|internal)\b/.test(m[1])) continue;
    const type = aliasType(text, m.index + m[0].length);
    declared.set(`${pkg}/${m[2]}`, type);
    if (!m[3] && /^[\w.]+$/.test(type)) aliases.set(`${pkg}/${m[2]}`, type.replace(/\.(?=[^.]*$)/, '/'));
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
  const outerAt = (index) => scopes.filter(([from, to]) => from < index && index < to).map(([, , name]) => name);
  // The sentence is in a comment, which [text] has blanked: [source] has it, at the same place.
  const closed = new Set();
  for (const m of source.matchAll(CLOSED)) closed.add(`${pkg}/${[...outerAt(m.index), m[1]].join('.')}`);
  for (const m of text.matchAll(new RegExp(`@(?:get:|property:)?(${MARKS.join('|')})\\b`, 'g'))) {
    let i = m.index + m[0].length;
    let level = '';
    if (text[i] === '(') {
      level = text.slice(i, closing(text, i));
      i = closing(text, i) + 1;
    }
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
    i += keyword[0].length;
    const outer = outerAt(m.index);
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
      const types = split(text.slice(i + 1, closing(text, i))).map((p) => keyType(p.replace(/^[^:]*:/, '')));
      found = `${path(name)}(${types.join(',')})`;
    } else {
      found = path(/^\s*(?:<[^>]*>\s*)?(?:[\w<>]+\.)*(\w+)/.exec(text.slice(i))?.[1] ?? '');
    }
    if (!marks.has(found)) marks.set(found, m[1]);
    if (m[1] === 'Deprecated' && /DeprecationLevel\.(?:ERROR|HIDDEN)|\blevel\s*=\s*(?:ERROR|HIDDEN)\b/.test(level)) hard.add(found);
  }
  return { marks, aliases, declared, hard, closed };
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

/**
 * What became of [old] among [candidates], the new dump's symbols at its path: `{ how, symbol }`, or
 * null. `how` is `same`, `grown` or `overridable` (grown, and a host may override it).
 */
function successor(old, candidates, hasDefaults) {
  const was = callable(old.text);
  if (!was) {
    const symbol = candidates.find((c) => c.text === old.text || (old.text.includes('final ') && modifiers(c.text) === modifiers(old.text)));
    return symbol ? { how: 'same', symbol } : null;
  }
  for (const c of candidates) {
    const is = callable(c.text);
    if (!is || is.after !== was.after || (is.before !== was.before && !(was.before.includes('final ') && modifiers(is.before) === modifiers(was.before)))) continue;
    const kept = was.parameters.every((p, i) => is.parameters[i] === p || withoutDefault(is.parameters[i] ?? '') === p);
    if (!kept) continue;
    const added = is.parameters.slice(was.parameters.length);
    if (added.length === 0) return { how: 'same', symbol: c };
    // A host that overrides it no longer does: such a member grows by a new member with a body.
    if (old.within && /^(?:open|abstract) /.test(old.text)) return { how: 'overridable', symbol: c };
    if (is.composable ? hasDefaults(c.path, added.length) : added.every((p) => p.endsWith(' = ...'))) return { how: 'grown', symbol: c };
  }
  return null;
}

/** [symbol] as [marksIn] writes it. */
function klibSymbol(symbol) {
  const call = callable(symbol.text);
  return call ? `${symbol.path}(${call.parameters.map(keyType).join(',')})` : symbol.path.replace(/\.<(?:get|set)-[^>]*>$/, '');
}

/**
 * The mark that covers [symbol]: its own, or that of a class around it. A function's own mark has its
 * parameters, so one on a class or a property of the function's name is not the function's.
 */
function markOf(symbol, marks) {
  const key = klibSymbol(symbol);
  const own = marks.get(key);
  if (own) return own;
  let path = symbol.path.replace(/\.<(?:get|set)-[^>]*>$/, '');
  if (key.includes('(')) {
    if (path.lastIndexOf('.') < path.indexOf('/')) return undefined;
    path = path.slice(0, path.lastIndexOf('.'));
  }
  for (; ; path = path.slice(0, path.lastIndexOf('.'))) {
    if (marks.has(path)) return marks.get(path);
    if (path.lastIndexOf('.') < path.indexOf('/')) return undefined;
  }
}

const DEMOTIONS = ['ExperimentalAardinkApi', 'InternalAardinkApi'];

/** [text] as a pattern that matches only itself: a name can hold `$`, and a backticked one anything. */
const literal = (text) => text.replace(/[.*+?^${}()|[\]\\/-]/g, '\\$&');

/**
 * Compares two klib dumps. `before` and `after` are each `{ dump, marks, hard, aliases, declared, closed }`. A
 * symbol is excused by the old side's marks; a type is closed if either side says so, so that taking
 * the sentence out does not open it. With [tiers], which is whether the old side had the tiers at all
 * (0.16 is the first that does), a stable symbol the new side marks fails. Returns `{ failures, notes }`.
 */
export function compareKlib(before, after, { patch = false, tiers = false, hasDefaults = () => false } = {}) {
  const failures = [];
  const notes = [];
  // Where a class went since the tag. An alias the tag had already was no class there: its name is in
  // no dump, and a mark at it is the alias's own, not its target's.
  const had = before.declared ?? before.aliases ?? new Map();
  const moves = [...after.aliases].filter(([from]) => !had.has(from));
  const renamed = (text) => {
    let out = text;
    for (const [from, to] of moves) {
      const at = new RegExp(`${literal(from)}(?![\\w])|${literal(from.replace('/', '.'))}(?![\\w])`, 'g');
      out = out.replace(at, (m) => (m.includes('/') ? to : to.replace('/', '.')));
    }
    return out;
  };
  const old = klibSymbols(renamed(before.dump));
  const now = klibSymbols(after.dump);
  const byPath = new Map();
  for (const symbol of now.values()) byPath.set(symbol.path, [...(byPath.get(symbol.path) ?? []), symbol]);
  const marks = new Map([...before.marks].map(([path, mark]) => [renamed(path), mark]));
  const closed = new Set([...(before.closed ?? [])].map(renamed).concat([...(after.closed ?? [])]));
  const marksNow = after.marks ?? new Map();
  const hardNow = after.hard ?? new Set();

  // An alias that is gone or names another type, and was not deprecated: no dump has aliases. Every
  // alias, a function type's too, and not only those that say where a class went.
  const declaredNow = after.declared ?? after.aliases;
  for (const [from, to] of before.declared ?? before.aliases ?? []) {
    if (marks.get(from) || declaredNow.get(from) === renamed(to) || declaredNow.get(from) === to) continue;
    failures.push(`${declaredNow.has(from) ? 'changed' : 'gone'}: typealias ${from} = ${to}`);
  }

  const demoted = new Set();
  for (const symbol of old.values()) {
    const unchanged = now.get(symbol.id)?.text === symbol.text;
    const became = unchanged ? { how: 'same', symbol: now.get(symbol.id) } : successor(symbol, byPath.get(symbol.path) ?? [], hasDefaults);
    // What a host's call reaches now: the symbol itself, or the one that grew from it under a new id.
    const next = now.get(symbol.id) ?? became?.symbol;
    // Still there, and stable at the tag: marking it now takes the promise back with no warning.
    if (tiers && next && !markOf(symbol, marks)) {
      const mark = markOf(next, marksNow);
      const key = klibSymbol(next);
      const what = DEMOTIONS.includes(mark) ? mark : hardNow.has(key) ? 'Deprecated as an error' : undefined;
      // Said once, for the class or the member that carries the mark.
      const carrier = marksNow.has(key) ? key : [...marksNow.keys()].filter((path) => symbol.path === path || symbol.path.startsWith(`${path}.`)).sort((a, b) => a.length - b.length)[0];
      if (what && !demoted.has(carrier)) {
        demoted.add(carrier);
        failures.push(`newly ${what}, and stable in the last release: ${carrier}`);
      }
    }
    if (unchanged) continue;
    const mark = markOf(symbol, marks);
    if (patch ? mark === 'InternalAardinkApi' : mark) {
      notes.push(`${mark}: ${symbol.text}`);
      continue;
    }
    // Its class is gone and said so already.
    if (symbol.within && !byPath.has(symbol.within.path)) continue;
    if (became?.how === 'same' && !patch) continue;
    if (became?.how === 'grown' && !patch) notes.push(`recompile: ${symbol.path} has a new parameter with a default`);
    else if (became?.how === 'overridable') failures.push(`a new parameter on a member a host overrides: ${symbol.text}`);
    else failures.push(`${byPath.has(symbol.path) ? 'changed' : 'gone'}: ${symbol.text}`);
  }
  const oldPaths = new Set([...old.values()].map((s) => s.path));
  for (const symbol of now.values()) {
    if (oldPaths.has(symbol.path) && !(/\babstract\b/.test(symbol.text) && !old.has(symbol.id))) continue;
    const within = symbol.within && oldPaths.has(symbol.within.path) ? symbol.within : undefined;
    // A closed sealed class's new subclass, wherever it is declared.
    const supertypes = /\b(?:class|object)\b[^:]*:(.*)$/.exec(symbol.text)?.[1];
    const parent = !oldPaths.has(symbol.path) && supertypes ? split(supertypes).find((type) => closed.has(type.replace(/<.*$/, '')) && type !== within?.path) : undefined;
    if (parent && !patch && !markOf({ text: '', path: parent }, marks)) failures.push(`a new member of a closed type: ${symbol.path}`);
    if (!within || markOf(within, marks)) {
      // A patch changes nothing experimental either: only what was internal may grow.
      if (patch && markOf(symbol, marks) !== 'InternalAardinkApi') failures.push(`new in a patch: ${symbol.text}`);
      continue;
    }
    if (patch) failures.push(`new in a patch: ${symbol.text}`);
    else if (/^abstract /.test(symbol.text) && /\b(?:interface|abstract class|open class)\b/.test(within.text)) {
      failures.push(`a new member without a body: ${symbol.text} in ${within.path}`);
    } else if ((/^enum entry /.test(symbol.text) || /\b(?:class|object)\b/.test(symbol.text) && symbol.text.includes(`: ${within.path}`)) && closed.has(within.path)) {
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
    if ([...marks.keys()].some((mark) => path === mark || path.startsWith(`${mark}.`))) continue;
    // Moved, with an alias at the old name: the klib comparison follows it.
    if ([...aliases.keys()].some((alias) => path === alias || path.startsWith(`${alias}.`))) continue;
    // A nested class's own line in the klib dump has its short name; its path is in the line's id.
    const common = klibDump.includes(`${path} `) || klibDump.includes(`// ${path}|`) || /Kt$|\$(?:Default|WhenMappings)/.test(name);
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
  const hard = new Set();
  const aliases = new Map();
  const declared = new Map();
  const closed = new Set();
  const sources = files.filter((f) => /\/src\/\w*Main\/.*\.kt$/.test(f));
  const texts = ref ? readAll(ref, sources) : sources.map(read);
  for (const source of texts) {
    if (!MARKS.some((mark) => source.includes(`@${mark}`)) && !source.includes('typealias ') && !source.includes('Closed: no member is added')) continue;
    const found = marksIn(source);
    found.marks.forEach((mark, path) => marks.set(path, mark));
    found.aliases.forEach((to, from) => aliases.set(from, to));
    found.declared.forEach((to, from) => declared.set(from, to));
    found.hard.forEach((path) => hard.add(path));
    found.closed.forEach((path) => closed.add(path));
  }
  return { module, marks, hard, aliases, declared, closed, texts, klib: read(`${module}/api/${module}.klib.api`), jvm: ['jvm', 'android'].map((t) => [t, read(`${module}/api/${t}/${module}.api`)]) };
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

// ── The npm typings ─────────────────────────────────────────────────────────

const TYPINGS = 'sample-web/src/npm/index.d.ts';

/**
 * What a `.d.ts` file declares, as a map from `Name` or `Interface.member` to
 * `{ text, tagged, experimental }`: the declaration on one line, whether its comment, or its
 * interface's, has `@experimental` or `@deprecated`, and whether it has the first. It reads the file as this repository writes it: exports at the margin, an
 * interface's members two spaces in.
 */
export function typingsIn(source) {
  const declared = new Map();
  const lines = source.split(/\r?\n/);
  let comment = '';
  let commentEnd = -1;
  let outer;
  let last;
  for (let i = 0; i < lines.length; i++) {
    const line = lines[i];
    const opens = /^( {0,2})\/\*\*/.exec(line);
    if (opens) {
      let end = i;
      while (!lines[end].includes('*/') && end < lines.length - 1) end++;
      comment = lines.slice(i, end + 1).join('\n');
      commentEnd = end;
      last = undefined;
      i = end;
      continue;
    }
    const experimental = commentEnd === i - 1 && /@experimental\b/.test(comment);
    const tagged = experimental || (commentEnd === i - 1 && /@deprecated\b/.test(comment));
    const top = /^export (?:declare )?(interface|function|const|type) (\w+)/.exec(line);
    const member = outer && /^ {2}(?:readonly )?(\w+)\??\s*[(:<]/.exec(line);
    if (top) {
      outer = top[1] === 'interface' ? { name: top[2], tagged, experimental } : undefined;
      last = { text: line.trim(), tagged, experimental };
      declared.set(top[2], last);
    } else if (member) {
      last = { text: line.trim(), tagged: tagged || outer.tagged, experimental: experimental || outer.experimental };
      declared.set(`${outer.name}.${member[1]}`, last);
    } else if (/^\}/.test(line)) {
      outer = undefined;
      last = undefined;
    } else if (last && line.trim() !== '') {
      last.text += ` ${line.trim()}`;
    }
  }
  return declared;
}

/** The typings at the tag against the typings now: `{ failures, notes }`, as [compareKlib]'s. */
export function compareTypings(before, after, { patch = false, tiers = false } = {}) {
  const failures = [];
  const notes = [];
  const was = typingsIn(before);
  const is = typingsIn(after);
  for (const [name, old] of was) {
    const now = is.get(name);
    if (old.tagged && !patch) {
      if (!now || now.text !== old.text) notes.push(`experimental or deprecated: ${name}`);
      continue;
    }
    // Its interface is gone and said so already.
    if (name.includes('.') && !is.has(name.split('.')[0])) continue;
    if (!now) failures.push(`gone: ${name}`);
    // Tagging it @deprecated is the warning a removal starts with; @experimental takes the promise back.
    else if (tiers && now.experimental && !old.experimental && !(name.includes('.') && is.get(name.split('.')[0])?.experimental && !was.get(name.split('.')[0])?.tagged)) {
      failures.push(`newly experimental, and stable in the last release: ${name}`);
    } else if (now.text !== old.text) (patch ? failures : notes).push(`changed, to review: ${name}`);
  }
  if (patch) for (const name of is.keys()) if (!was.has(name)) failures.push(`new in a patch: ${name}`);
  return { failures, notes };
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
  const sides = MODULES.map((module) => [side(module, since), side(module, until)]);
  // 0.16 is the first release with the tiers: against an older one, every mark is new.
  const tiers = sides.some(([before]) => before.texts.some((source) => source.includes('annotation class ExperimentalAardinkApi')));
  for (const [before, after] of sides) {
    const module = before.module;
    const { failures, notes } = compareKlib({ ...before, dump: before.klib }, { ...after, dump: after.klib }, { patch, tiers, hasDefaults: defaultsIn(after.texts) });
    // A module's first release has no dump at the tag; any other module without one is a wrong tag.
    if (before.klib === '' && after.klib !== '') notes.push(`no dump at ${since}: nothing of :${module} was compared`);
    for (const [i, [target, dump]] of before.jvm.entries()) {
      const marks = new Map([...before.marks].filter(([path]) => !path.includes('(')));
      for (const failure of compareJvm(dump, after.jvm[i][1], before.klib, marks, after.aliases)) failures.push(`${target}: ${failure}`);
    }
    console.log(`:${module}: ${failures.length} broken, ${notes.length} allowed`);
    for (const note of notes) console.log(`    ${note.slice(0, 200)}`);
    for (const failure of failures) console.log(`  x ${failure.slice(0, 300)}`);
    failed += failures.length;
  }
  const show = (ref) => {
    if (!ref) return existsSync(ROOT + TYPINGS) ? readFileSync(ROOT + TYPINGS, 'utf8') : '';
    try {
      return execFileSync('git', ['-C', ROOT, 'show', `${ref}:${TYPINGS}`], { encoding: 'utf8', maxBuffer: 1 << 28, stdio: ['ignore', 'pipe', 'ignore'] });
    } catch {
      return '';
    }
  };
  const typings = compareTypings(show(since), show(until), { patch, tiers: /@experimental\b/.test(show(since)) });
  console.log(`index.d.ts: ${typings.failures.length} broken, ${typings.notes.length} to read`);
  for (const note of typings.notes) console.log(`    ${note}`);
  for (const failure of typings.failures) console.log(`  x ${failure}`);
  failed += typings.failures.length;
  if (failed > 0) {
    console.log('\nA stable symbol stays for one minor after it is deprecated: docs/API_STABILITY.md.');
    process.exitCode = 1;
  }
}

if (import.meta.url === pathToFileURL(process.argv[1] ?? '').href) main(process.argv.slice(2));
