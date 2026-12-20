<!--
  Copyright 2026 Aardarch

  Licensed under the Apache License, Version 2.0 (the "License");
  you may not use this file except in compliance with the License.
  You may obtain a copy of the License at

      https://www.apache.org/licenses/LICENSE-2.0

  Unless required by applicable law or agreed to in writing, software
  distributed under the License is distributed on an "AS IS" BASIS,
  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
  See the License for the specific language governing permissions and
  limitations under the License.
-->

# API stability

What you can rely on when you move from one version of Aardink to the next. It holds from 0.16, for
the four Maven libraries and the npm package. Versions stay 0.x; there is no 1.0 planned.

## The three tiers

| Tier | How to tell | What it promises |
| --- | --- | --- |
| Stable | No mark | Your code keeps compiling from one minor to the next, with the same meaning, unless the minor before deprecated what it uses |
| Experimental | `@ExperimentalAardinkApi`; `@experimental` in `index.d.ts` | It may change or go in any minor, without a deprecation. The migration guide says so when it does |
| Internal | `@InternalAardinkApi` | Nothing. It is public only so that Aardink's own modules can reach it |

A type nested in another has the outer type's tier, unless it carries a mark of its own.

Both marks are compiler errors until you opt in, so you cannot use such a symbol by accident:

```kotlin
@OptIn(ExperimentalAardinkApi::class)
```

or, for a whole module, in its `build.gradle.kts`:

```kotlin
kotlin {
    compilerOptions {
        optIn.add("com.aardarch.aardink.ExperimentalAardinkApi")
    }
}
```

New is not the same as experimental. A symbol is experimental when a planned version is known to
change its shape, or when only its first user has tried it.

## What stable means

The promise is about source, not binaries: recompile against each version you ship with. A library
compiled against one minor may not run with another.

A **patch** (0.16.0 to 0.16.1) changes no stable or experimental symbol.

A **minor** (0.16 to 0.17) may still do these things to a stable symbol, and the migration guide lists
each one that you could notice:

- add a parameter with a default at the end of a constructor or a function, unless it is a member you
  can override (below);
- add a member with a default body to an interface;
- add a member to an enum or a sealed class that is *open* (below);
- add a property to a data class.

### Members you override

A member of an interface or an open class that you implement or override keeps its parameters: a new
one would stop your override from compiling. Such a type grows by a new member with a default body.
That holds for `LanguageService`, `IncrementalTokenizer`, `FoldingProvider`, `DiffProvider`,
`EditorStrings`, `LspTransport` and `LspClientHost`.

If your class already has a member with the name and parameters of a new one, it must say `override`
from then on. The migration guide lists each new member.

### Data classes

Construct them, and call `copy`, with named arguments, and read their properties by name. All three
are stable. Positional arguments after the first, and destructuring (`val (a, b) = …`), are not
covered.

```kotlin
EditorOptions(readOnly = true, softWrap = true)   // stable
```

### Enums and sealed classes

Each is either *closed* or *open*, and its documentation says which.

- **Closed:** no member is added without a deprecation cycle, so a `when` over all its members is safe.
- **Open:** a minor may add a member. Write an `else`.

```kotlin
when (diagnostic.severity) {
    DiagnosticSeverity.Error -> showError()
    else -> showNote()   // DiagnosticSeverity is open
}
```

### Default keys

`EditorKeyBindings.Default` is stable on both key sets, macOS's and the others'. A default key that
changes is listed in the migration guide.

### Built-in languages

The types under `languages.builtin` and the values of `BuiltInLanguages` are stable. What a built-in
language does is not: its file extensions and file names, the tokens it gives a text, and its
diagnostics and completions may change in a minor, as a language is corrected or one is split from
another. The migration guide lists a change of extension or file name.

`DefaultClientCapabilities` likewise grows with each minor, as the editor learns to use more of a
language server. Pass your own if you need a fixed set.

## Deprecation

A stable symbol is deprecated for at least one whole minor before it is removed or changes its meaning:

1. A minor marks it `@Deprecated`, as a warning, with a `ReplaceWith` where there is a replacement. The
   changelog names it under "Deprecated".
2. A later minor removes it, and the changelog names it under "Removed".

In the npm package the symbol is tagged `@deprecated` in `index.d.ts` and warns once on the console.

## The npm package

`index.d.ts` is the contract, under the same tiers. What is not declared there, such as the files
under `kotlin/`, is internal.

The Kotlin API of `aardink-editor-web` is internal too. If you build your own bundle from the export
template, what you can rely on is the template's set of `aardink…` functions.
