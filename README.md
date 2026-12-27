# Aardink

A Compose Multiplatform code editor with VS Code's keys and Monaco's API shape: multiple cursors,
incremental highlighting, folding, find and replace, diagnostics, completions, inlay hints, code
lens, ghost text for an assistant, language servers, a minimap and sticky scroll. It runs on
Android, desktop (JVM) and the browser (Wasm) from one codebase, and
draws only the lines on screen, so a keystroke costs the same in a 5,000-line file as in a
50-line one.

[![Maven Central](https://img.shields.io/maven-central/v/com.aardarch/aardink.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/com.aardarch/aardink)
[![npm](https://img.shields.io/npm/v/@aardarch/aardink-web.svg?label=npm)](https://www.npmjs.com/package/@aardarch/aardink-web)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
[![minSdk](https://img.shields.io/badge/minSdk-26-brightgreen.svg)](#requirements)
[![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20JVM%20%7C%20Wasm-blue.svg)](#requirements)

> **Upgrading?** From 0.16, [`docs/MIGRATION_0.17.md`](docs/MIGRATION_0.17.md); from 0.15, [`docs/MIGRATION_0.16.md`](docs/MIGRATION_0.16.md); from 0.14,
> [`docs/MIGRATION_0.15.md`](docs/MIGRATION_0.15.md); from 0.13,
> [`docs/MIGRATION_0.14.md`](docs/MIGRATION_0.14.md); from 0.12,
> [`docs/MIGRATION_0.13.md`](docs/MIGRATION_0.13.md); from 0.10 or 0.11,
> [`docs/MIGRATION_0.12.md`](docs/MIGRATION_0.12.md); from 0.9,
> [`docs/MIGRATION_0.10.md`](docs/MIGRATION_0.10.md); from 0.8,
> [`docs/MIGRATION_0.9.md`](docs/MIGRATION_0.9.md); from 0.7,
> [`docs/MIGRATION_0.8.md`](docs/MIGRATION_0.8.md); from 0.6,
> [`docs/MIGRATION_0.7.md`](docs/MIGRATION_0.7.md); from 0.5, which had a different text field
> underneath the editor, [`docs/MIGRATION_0.6.md`](docs/MIGRATION_0.6.md) first. Each has every
> change with a before and after. What you can rely on from one version to the next is in
> [`docs/API_STABILITY.md`](docs/API_STABILITY.md), and what comes next in
> [`docs/AARDINK_ROADMAP.md`](docs/AARDINK_ROADMAP.md).

## Features

| | Android | Desktop | Web |
| --- | :---: | :---: | :---: |
| Syntax highlighting, incremental, for Kotlin, TypeScript, JSON, TOML, XML, HTML (with CSS and JavaScript inside), CSS, SCSS, LESS, Markdown, YAML, Properties, INI, Shell, Python, SQL, Java, Groovy, Dockerfile and Diff | ✓ | ✓ | ✓ |
| Your own language: a tokenizer in Kotlin, or a Monarch grammar as data (`DeclarativeGrammar`), one grammar embedding another | ✓ | ✓ | ✓ |
| … or registered from JavaScript, with Monaco's providers in JavaScript: completions, hover, diagnostics, inlay hints, code lenses, definition, references, formatting, signature help, code actions, rename, folding and semantic tokens | | | ✓ |
| VS Code's `language-configuration.json`: closing pairs, surrounding a selection, Enter indentation | ✓ | ✓ | ✓ |
| An XML dialect from a schema: completions by nesting, hover, checks (`XmlSchemaLanguageService`) | ✓ | ✓ | ✓ |
| A dialect over a built-in language, keeping its checks and formatting (`CompositeLanguageService`) | ✓ | ✓ | ✓ |
| Folding, find and replace (in a selection, preserving case, with history and a preview), go to line, a workspace search handed to the host | ✓ | ✓ | ✓ |
| VS Code's view options: relative line numbers, caret styles, indent and bracket-pair guides, rulers, smooth scrolling, wrapping indent, drag and drop | ✓ | ✓ | ✓ |
| Format on type; high-contrast themes; your own font on the web | ✓ | ✓ | ✓ |
| Multiple cursors and column selection | ✓ | ✓ | ✓ |
| Undo grouped as Monaco does, `alternativeVersionId` for dirty tracking | ✓ | ✓ | ✓ |
| Content and selection events with ranges; commands for a host's buttons (`EditorCommand`) | ✓ | ✓ | ✓ |
| Completions, hover, signature help and quick fixes at the caret | ✓ | ✓ | ✓ |
| Markdown in hover, signature help and completion documentation, with live links and highlighted code | ✓ | ✓ | ✓ |
| A detail pane beside the completion list for the selected item | | ✓ | without touch |
| Inlay hints, text before and after a decoration, code lens rows above a line | ✓ | ✓ | ✓ |
| Semantic highlighting over the syntax's colours | ✓ | ✓ | ✓ |
| Ghost text from an assistant (inline completions): Tab to accept, Alt+] for the next | ✓ | ✓ | ✓ |
| Completions filtered and ordered by the editor, quick suggestions, commit characters | ✓ | ✓ | ✓ |
| Diagnostics (squiggles and gutter markers), from the language or the host, with codes, tags and hints | ✓ | ✓ | ✓ |
| F8 through the problems; a squiggle's message under the mouse or a tap | ✓ | ✓ | ✓ |
| Go to definition, find references, format document or selection | ✓ | ✓ | ✓ |
| Bracket-pair colours and matching, current-line highlight | ✓ | ✓ | ✓ |
| Minimap and sticky scroll | ✓ | ✓ | ✓ |
| Document symbols: Go to Symbol, breadcrumbs, the symbols around the caret for a preview | ✓ | ✓ | ✓ |
| Decorations from the host, an overview ruler, occurrence highlights | ✓ | ✓ | ✓ |
| Colour swatches with a picker; linked editing of tag pairs; links opened with Ctrl+click | ✓ | ✓ | ✓ |
| Keybindings as data, with the host's overrides; Ctrl+K chords; region markers and indentation folding | ✓ | ✓ | ✓ |
| Zoom: pinch, Ctrl+wheel, Ctrl+= and Ctrl+-; Material 3 colours from the app's scheme | ✓ | ✓ | ✓ |
| Diff editor (`CodeDiffEditorLayout`, `createDiffEditor`): side by side or inline, aligned under soft wrap, F7 through the changes, revert and accept, unchanged regions folded | ✓ | ✓ | ✓ |
| Your own content in the text: view zones between lines, widgets at a place or in a corner, icons in the gutter with clicks (experimental) | ✓ | ✓ | DOM elements |
| A command palette (F1), with your own entries | with a keyboard | ✓ | ✓ |
| Two editors on one document, for a split view (experimental) | ✓ | ✓ | `setModel`, `createEditor` |
| Diff lane against a saved baseline, with deleted lines marked | ✓ | ✓ | ✓ |
| `TextDiff`: the lines and characters that differ between two texts | ✓ | ✓ | ✓ |
| VS Code's keyboard shortcuts (Cmd on macOS) | with a keyboard | ✓ | ✓ |
| Input methods: composition, and a phone keyboard's autocorrect and voice input | ✓ | ✓ | ✓ |
| Touch: selection handles, text menu | ✓ | | ✓ |
| Magnifier while dragging a handle | ✓ | | |
| Keyboard toolbar above the soft keyboard: the language's characters, caret arrows, undo, redo, and your own buttons | ✓ | | on touch devices |
| Touch menu and right-click menu, with your own items | ✓ | ✓ | ✓ |
| Language servers (`aardink-languages-lsp`): every feature above that a server declares, kept in step edit by edit | streams | streams | WebSocket, `connectLanguageServer` |
| Themes: `EditorTheme` data classes, eight built in, VS Code theme JSON, or Monaco's `defineTheme` data | ✓ | ✓ | ✓ |
| The editor's own words in British English, Brazilian Portuguese or Swedish, or your own table (`EditorStrings`, or JSON with CLDR plurals); chrome that mirrors right to left over left-to-right code ([`docs/I18N.md`](docs/I18N.md)) | ✓ | ✓ | `locale`, `registerStrings` |

Code lens rows and multi-line ghost text add rows inside a line's layout. On Android that is tested
under Robolectric with real text layout, not yet on a physical device or with Gboard and Samsung
Keyboard.

## Modules

Aardink publishes four artifacts on Maven Central:

- **`com.aardarch:aardink`** — the editor library: composables, state,
  theming, and the language-service interfaces.
- **`com.aardarch:aardink-languages`** — built-in language definitions
  (Kotlin, TypeScript, JSON, TOML, XML, HTML, CSS, SCSS, LESS, Markdown, YAML, Properties, INI,
  Shell, Python, SQL, Java, Groovy, Dockerfile, Diff, plain text).
- **`com.aardarch:aardink-languages-lsp`** — a bridge to an external
  Language Server over JSON-RPC (stream transport on JVM/Android, WebSocket in the browser).
- **`com.aardarch:aardink-editor-web`** — browser only: mounts the editor into a DOM element
  behind a small JavaScript-friendly API. See [Using Aardink in a web app](#using-aardink-in-a-web-app).

and one package on npm, **`@aardarch/aardink-web`**: the ready-built browser editor for any
JavaScript app, with the same version number.

The `editor` module is intentionally language-agnostic. Pull in
`aardink-languages` for the bundled definitions, or implement your own via
`LanguageDefinition` + `LanguageRegistry`.

Each is a Kotlin Multiplatform publication: a Gradle Module Metadata root plus one
artifact per target. Declaring `com.aardarch:aardink` resolves to `aardink-android`,
`aardink-jvm` or `aardink-wasm-js` automatically, the same way `kotlinx.coroutines`
works — you do not name the target yourself.

## Requirements

| Platform | Requirement |
| --- | --- |
| Android | `minSdk` 26, `compileSdk` 37 |
| Desktop (JVM) | JDK 21. Add `kotlinx-coroutines-swing` — `CodeEditorState` defaults its scope to `Dispatchers.Main`, which on the JVM has no implementation without it |
| Browser (Wasm) | Chrome/Edge 119+, Firefox 120+, Safari 18.2+ (WasmGC + exception handling) |

Kotlin with Compose Multiplatform (Material 3) on every target.

## Installation

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

// app/build.gradle.kts
dependencies {
    // Use the current version from the Maven Central badge above.
    implementation("com.aardarch:aardink:<version>")
    implementation("com.aardarch:aardink-languages:<version>")
}
```

## Quick start

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.aardarch.aardink.core.rememberCodeEditorState
import com.aardarch.aardink.languages.LanguageRegistry
import com.aardarch.aardink.ui.CodeEditorLayout
import com.aardarch.aardink.ui.EditorOptions
import com.aardarch.aardink.ui.EditorThemes
import com.aardarch.aardink.ui.LocalEditorTheme

@Composable
fun MyEditor() {
    val kotlinLanguage = LanguageRegistry.withBuiltIns().byId("kotlin")!!
    val state = rememberCodeEditorState(
        initialText = "fun main() = println(\"Hello, Aardink\")",
        tokenizer = kotlinLanguage.tokenizer,
    )

    CompositionLocalProvider(LocalEditorTheme provides EditorThemes.VsCodeDark) {
        CodeEditorLayout(
            state = state,
            languageService = kotlinLanguage.languageService,
            foldingProvider = kotlinLanguage.foldingProvider,
            options = EditorOptions(showMinimap = true, stickyScroll = true),
        )
    }
}
```

With a language service and no `diagnostics` argument, the editor collects the service's
diagnostics itself. Read the text with `state.text`, the selections with `state.selections`, and
edit with `state.applyTextEdits(...)`. `state.addContentListener { changes -> … }` reports every
edit with its range; `state.execute(EditorCommand.Format)` and the other commands drive a
toolbar, `state.availableCommands` enabling its buttons. See the [`sample/`](sample/) module for
a runnable example.

### A diff editor

The diff editor is [experimental](docs/API_STABILITY.md): opt in with
`@OptIn(ExperimentalAardinkApi::class)`.

```kotlin
val original = rememberCodeEditorState(initialText = savedText, tokenizer = BuiltInLanguages.Kotlin.tokenizer)
val modified = rememberCodeEditorState(initialText = currentText, tokenizer = BuiltInLanguages.Kotlin.tokenizer)
val diff = rememberDiffEditorState(original, modified)
CodeDiffEditorLayout(
    state = diff,
    modifier = Modifier.fillMaxSize(),
    options = DiffEditorOptions(hideUnchangedRegions = true),
)
```

Side by side it shows the original on the left, read-only unless `originalEditable`, and keeps the
two sides aligned with filler rows, under soft wrap too. Narrower than 900 dp, or with
`renderSideBySide = false`, it is one editor with the deleted lines as rows above. F7 and Shift+F7
go through the changes; the gutter's arrow and the context menu revert one. `diff.changes` holds
the changes, and `TextDiff.compute(a, b)` works them out for any two texts.

### Your own content in the editor

A comment thread below a line, a card at a word, or a button in the corner is a composable you give to
`EditorWidgets`. It is [experimental](docs/API_STABILITY.md) too.

```kotlin
val widgets = rememberEditorWidgets()
CodeEditorLayout(state = state, widgets = widgets)

// In a click handler, say:
val thread = widgets.addViewZone(state.selection.end) { CommentThread() }
// later: thread.remove()
```

The zone gets rows of its own, as high as its content, and stays on its line as the text is edited.
[`docs/MIGRATION_0.17.md`](docs/MIGRATION_0.17.md#new-a-hosts-own-content) shows breakpoints in the gutter
and a split view.

## Using Aardink in a web app

The browser build is a WebAssembly module behind a Monaco-shaped API, published on npm as
[`@aardarch/aardink-web`](https://www.npmjs.com/package/@aardarch/aardink-web) with the built-in
languages and themes:

```sh
pnpm add @aardarch/aardink-web
```

```ts
import { createEditor } from '@aardarch/aardink-web';

const editor = await createEditor(container, (text) => save(text), { value: source, language: 'xml' });
```

For a grammar or language service of your own written in Kotlin, build the module yourself
instead: a small Gradle wasmJs module that depends on `aardink-editor-web`, with
[`sample-web/`](sample-web/) as the reference. [`docs/WEB_INTEGRATION.md`](docs/WEB_INTEGRATION.md)
covers both routes: the export template, npm packaging, Vite configuration, and a Monaco option
mapping.

A language of your own can be registered from JavaScript as a Monarch grammar, with completions,
hover, diagnostics, inlay hints and code lenses answered by JavaScript functions, VS Code's
`language-configuration.json` for typing, and a theme as Monaco's `defineTheme` data.
`connectLanguageServer(url, languageId)` adds a language server over a WebSocket, and
`registerInlineCompletionsProvider` an assistant's ghost text.

> **On the web:** a keystroke settles in about 10 ms, and nearly always under 35 ms, whatever the size of the document (measured
> in [`docs/WEB_INTEGRATION.md`](docs/WEB_INTEGRATION.md#performance)). A disposed editor is
> released entirely, so mounting one per view is fine.

## Theming

Themes are plain data classes. Wrap your editor in a
`CompositionLocalProvider(LocalEditorTheme provides …)` to apply a theme,
or pass one directly to `CodeEditorLayout`. The library ships a set of
ready-made themes via `EditorThemes` (e.g. `VsCodeDark`, `MidnightOcean`).
Custom themes are just `EditorTheme(...)` instances.

## Extending with a custom language

To add a new language, implement these interfaces from the `editor` module:

- `IncrementalTokenizer` — syntax highlighting, and `commentSyntax` for toggling comments
- `FoldingProvider` — code folding
- `LanguageService` *(optional)* — completions, diagnostics, hover, signature help, quick fixes,
  definitions, references, formatting, document symbols, inlay hints, code lenses and semantic
  tokens; each method added in 0.8 and 0.9 has a default, so a service implements what it knows

Bundle them as a `LanguageDefinition` and register with `LanguageRegistry`.
The [`languages/`](languages/) module is a working reference.

An assistant's ghost text (experimental: opt in with `@OptIn(ExperimentalAardinkApi::class)`) is not
part of a language: pass an `InlineCompletionProvider` to
`CodeEditorLayout(inlineCompletionProvider = …)`. A language server's service is
`LspLanguageService` from `aardink-languages-lsp`, attached to the editor's state with `attach(state)`
so the server follows every edit, with `LspFoldingProvider(service)` as the folding provider for its
folds.

For a dialect of a built-in language, `LanguageDefinition.extending(BuiltInLanguages.Xml, myService)`
puts your service over the base's, keeping its checks, indentation and formatting. For an XML
dialect, describe its elements and attributes once as an `XmlSchema` (JSON) and
`XmlSchemaLanguageService(XmlSchema.parse(json))` gives completions, hover and checks from it.

For highlighting alone, no tokenizer code is needed: `DeclarativeTokenizer(DeclarativeGrammar.parse(json))`
highlights from a Monarch grammar (Monaco's format) as JSON, a line at a time and incrementally.
Its tokens are `NamedTokenType`s named by the grammar, which an `EditorTheme` colours by the
longest dotted prefix it has an entry for, as Monaco's themes do. A grammar can hand part of the
text to another with `nextEmbedded`, resolved by `DeclarativeTokenizer(grammar) { id -> … }`.
`LanguageConfiguration.parse(json)` reads VS Code's `language-configuration.json`, and
`definition.withConfiguration(configuration)` gives a grammar-only language its closing pairs,
surrounding and Enter indentation.

## Sample apps

```pwsh
./gradlew :sample:installDebug                       # Android
./gradlew :sample-desktop:run                        # Desktop (JVM)
./gradlew :sample-web:wasmJsBrowserDevelopmentRun    # Browser
```

Each GitHub release also attaches the Android APK and a static build of the browser sample.

To render screenshots of the start screen and every sample page, in every bundled theme,
into [`screenshots/`](screenshots/) (no device or emulator needed):

```pwsh
./scripts/capture-screenshots.ps1
```

The same script renders the desktop and web editor in 16:9 widescreen, as `desktop-<theme>-<language>.png`.

## Building from source

```pwsh
./gradlew :editor:jvmTest :languages:jvmTest :languages-lsp:jvmTest    # JVM unit tests
./gradlew :editor:wasmJsBrowserTest :editor-web:wasmJsBrowserTest    # Browser tests (needs Chrome)
./gradlew checkAbiAll                                                  # Public ABI check
./gradlew :editor:spotlessApply :languages:spotlessApply :languages-lsp:spotlessApply :editor-web:spotlessApply   # Auto-format
./gradlew publishToMavenLocal                                          # Publish all libraries to ~/.m2
./gradlew :sample-web:npmPackage                                       # Build the npm package
```

For the full build/test/release workflow — including the `scripts/pre-push.ps1`
end-to-end check — see [AGENTS.md](AGENTS.md).

## Contributing

Contributions are welcome. Please read:

- [CONTRIBUTING.md](CONTRIBUTING.md) — how to propose changes
- [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) — community expectations
- [SECURITY.md](SECURITY.md) — reporting vulnerabilities

## Versioning

Aardink follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html), and its versions stay
0.x: each release raises the minor and may break the public API, with every break in that
version's migration guide; a patch never breaks it. Release notes live in
[CHANGELOG.md](CHANGELOG.md), and what comes next in
[docs/AARDINK_ROADMAP.md](docs/AARDINK_ROADMAP.md).

## License

Aardink is licensed under the [Apache License, Version 2.0](LICENSE).
