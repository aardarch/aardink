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

# Migrating from Aardink 0.15 to 0.16

0.16 adds no feature. It says which symbols you can rely on from one version to the next:
[API_STABILITY.md](API_STABILITY.md). [AARDINK_ROADMAP.md](AARDINK_ROADMAP.md) has the API ledger in
§21.

## At a glance

| Change | Who it reaches | What to do |
| --- | --- | --- |
| The diff editor, inline completions, view states and strings from JSON are experimental | Code that uses them | Opt in: [Experimental API](#experimental-api) |
| The built-in tokenizers, services and folding providers move to `languages.builtin` | Code that names one, such as `KotlinTokenizer` | Change the import, by 0.17: [Built-in languages](#built-in-languages) |
| `RegexTokenizer`, `BaseLanguageService`, `TagValidator` and `EditorDispatchers` are internal | Code that extends or uses one | Opt in, or stop using it: [Internal API](#internal-api) |
| The Kotlin API of `aardink-editor-web` is internal | Modules with a copy of the export template | Add the opt-in line: [Web export template](#web-export-template) |
| `LspLanguageService.typeDefinition`, `implementation` and `declaration` are experimental | Code that calls them | Opt in: [Experimental API](#experimental-api) |
| What `CodeEditorLayout` and `CodeEditorState` use between them, `CodeDocument`'s `insert`, `delete` and `replaceAll`, and `LspMessage` and `LspError` are internal | Code that calls them | Use what is beside them: [Internal API](#internal-api) |
| `HoverDocPopup`, `SignatureHelpPopup`, `CodeActionMenu` and `EditorAttributionBadge` are deprecated | Code that shows one | Copy it, by 0.17: [Deprecated composables](#deprecated-composables) |
| `Diagnostic`'s constructor with a `lineNumber` is removed | Code that still passes the line, which has been a deprecation warning since 0.7 | Drop the argument: [Diagnostics](#diagnostics) |

New, and breaking nothing: the npm typings declare `highlightCurrentLine` and `overviewRuler`, and tag
what is experimental with `@experimental`. Pages need no change. Tagged beside the diff editor, inline
completions, view states and `registerStrings` is every place where a URI is a string and Monaco's is
a `Uri` (`model.uri`, `onDidChangeModel`'s event, an editor opener's `resource`), and the selection
event's `reason`, a word where Monaco's is a number. Write `String(model.uri)` and the code holds
whichever it becomes.

## Experimental API

These may change or go in any minor version, so the compiler now asks you to say that you know:

- the diff editor: `CodeDiffEditorLayout`, `DiffEditorState`, `rememberDiffEditorState`,
  `DiffEditorOptions`, `TextDiff`, `TextDiffOptions`, `TextDiffResult`, `LineChange` and `CharChange`;
- inline completions: `InlineCompletion`, and the method of `InlineCompletionProvider`;
- view states: `EditorViewState`, `saveViewState` and `restoreViewState`;
- strings from JSON: `EditorStrings.fromJson` and `JsonEditorStrings`;
- `LspLanguageService.typeDefinition`, `implementation` and `declaration`, which a later version makes
  members of `LanguageService`.

```kotlin
@OptIn(ExperimentalAardinkApi::class)
@Composable
fun Review(original: CodeEditorState, modified: CodeEditorState) {
    CodeDiffEditorLayout(rememberDiffEditorState(original, modified))
}
```

Or once for a module, in `build.gradle.kts`:

```kotlin
kotlin {
    compilerOptions {
        optIn.add("com.aardarch.aardink.ExperimentalAardinkApi")
    }
}
```

`CodeEditorLayout` itself is stable, and needs no opt-in unless you pass it an inline completion
provider.

## Built-in languages

```kotlin
// 0.15
import com.aardarch.aardink.languages.internal.kotlin.KotlinTokenizer

// 0.16
import com.aardarch.aardink.languages.builtin.KotlinTokenizer
```

The old names still work in 0.16, with a deprecation warning whose quick fix changes the import. They
are removed in 0.17. The types that moved are `CssTokenizer`, `HtmlTokenizer`, `JsonTokenizer`,
`KotlinTokenizer`, `MarkdownTokenizer`, `TomlTokenizer`, `TypeScriptTokenizer`, `XmlTokenizer`,
`HtmlLanguageService`, `JsonLanguageService`, `KotlinLanguageService`, `TomlLanguageService`,
`XmlLanguageService`, `BraceFoldingProvider`, `MarkdownFoldingProvider`, `TagFoldingProvider` and
`TomlFoldingProvider`.

The aliases keep source compiling, not binaries: a library built against 0.15 that names one of these
types must be rebuilt.

## Internal API

`RegexTokenizer`, `BaseLanguageService` and `TagValidator` change with each fix to a tokenizer or a
service. For a language of your own, implement `IncrementalTokenizer` and `LanguageService`, or
describe it with a `DeclarativeGrammar`.

`EditorDispatchers` is for Aardink's own modules. Name the dispatcher you want instead.

Also internal, each with a stable way to do the same:

| Internal | Use |
| --- | --- |
| `CodeEditorState.pendingNavigation`, `clearNavigation`, `Navigation` | `navigateTo(offset, select)` |
| `CodeEditorState.pendingRename`, `clearRename`, `Rename` | `requestRename(offset)` |
| `CodeEditorState.externalEditVersion` | `addContentListener`, or `textVersion` in a composable |
| `CodeEditorState.scheduleTokenization` | Nothing: the state schedules its own passes |
| `CodeDocument.insert`, `delete`, `replaceAll` | `CodeEditorState.executeEdits`, `applyTextEdits`, `replaceText` or `loadText`. An edit made on the document was in no undo step and reached no listener |
| `LspMessage`, `LspError` | `LspClient.sendRequest` and `sendNotification`; a failed request is an `LspRequestException`. A transport or a test server of your own writes its JSON-RPC envelope as a `JsonObject` |

To keep using one, opt in with `@OptIn(InternalAardinkApi::class)`. Any version may then break it.

## Deprecated composables

`HoverDocPopup`, `SignatureHelpPopup` and `CodeActionMenu` are not what `CodeEditorLayout` shows: it
has had popups of its own since 0.6, and these no longer match them. `EditorAttributionBadge` is from
before the library was under the Apache License. All four are deprecated and are removed in 0.17. If
you show one yourself, copy its source into your project.

## Web export template

If your module has a copy of `ExportsTemplate.kt`, add the import and the opt-in:

```kotlin
@file:OptIn(ExperimentalJsExport::class, ExperimentalWasmJsInterop::class, InternalAardinkApi::class)

import com.aardarch.aardink.InternalAardinkApi
```

The npm package is not affected.

## Diagnostics

The editor works the line out from the range.

```kotlin
// 0.15
Diagnostic(range, lineNumber, "Unknown tag", DiagnosticSeverity.Error, source = "xml")

// 0.16
Diagnostic(range, "Unknown tag", DiagnosticSeverity.Error, source = "xml")
```

To read the line of a diagnostic, use `diagnostic.lineIn(document)`.
