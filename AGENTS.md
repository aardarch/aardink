# Aardink — Agent Instructions

Aardink is a standalone Compose Multiplatform code editor library published as
`com.aardarch:aardink` on Maven Central. It targets Android, JVM (desktop) and wasmJs
(browser) from one common source set.

## Project Layout

Every library is Kotlin Multiplatform. Source lives in `commonMain` unless it genuinely
cannot -- `src/main/java` no longer exists anywhere.

```text
editor/          # The library module -- the published artifact (com.aardarch:aardink)
  src/commonMain/kotlin/com/aardarch/aardink/
    core/        # CodeEditorState, CodeDocument, tokens (TokenStore, with a semantic layer over the syntax's),
                 #   diagnostics tracking, find, folding, inlay hints, code lenses, inline completions, LSP models
      text/      # GapBuffer, LineIndex, DocumentChange: the document's storage, updated edit by edit
      edit/      # UI-free editing: SelectionSet, UndoHistory, TypingRules, TextNavigator, LineCommands, MinimalEdits
    ui/          # Composables: CodeEditorLayout, EditorOptions, EditorKeyBindings, themes, find panel, popups,
                 #   dialogs, the Markdown renderer and the completion detail pane (internal)
      view/      # The renderer (internal): EditorView (VisualLineMap, LineLayoutCache, LineLayout, OffsetMap),
                 #   InlineContent (hints, lenses, ghost text), ViewZones + EditorZoneLayer (a host's composables), EditorDrawing, EditorController + the fixed
                 #   key table, pointer input, gutter, sticky scroll, minimap
      input/     # Text input (internal): EditorImeAdapter, ImeWindowBuffer
    platform/    # expect declarations -- the ONLY package where expect/actual may live
  src/androidMain/ src/jvmMain/ src/wasmJsMain/      # actuals, under platform/ only
  src/skikoMain/ # actuals shared by desktop and web (text input request, scrollbars): under platform/ too
  src/commonTest/kotlin/                             # kotlin.test, runs on every target
  src/skikoTest/kotlin/                              # View tests on Skia's real text layout, JVM and wasmJs
  src/jvmTest/kotlin/                                # Compose UI tests, pixel tests, and end-to-end tests with :languages and :languages-lsp (test only)
  api/           # Committed public ABI dumps (klib + android + jvm)

languages/       # Built-in language support -- published as com.aardarch:aardink-languages
  src/commonMain/kotlin/com/aardarch/aardink/languages/
    LanguageDefinition.kt / LanguageRegistry.kt / BuiltInLanguages.kt
    DeclarativeGrammar.kt / DeclarativeTokenizer.kt   # Monarch grammars as data, embedding by id (also behind the web's registerLanguage)
    LanguageConfiguration.kt   # VS Code's language-configuration.json: closing pairs, surround, Enter rules
    builtin/     # The tokenizers, folding providers and services a host can name (Kotlin, XML, JSON, TOML, etc.)
    internal/    # What they are built from: the abstract bases (@InternalAardinkApi), scanners, grammars

languages-lsp/   # External Language Server Protocol bridge -- published as com.aardarch:aardink-languages-lsp
  src/commonMain/kotlin/com/aardarch/aardink/languages/lsp/
    LspClient.kt / LspClientHost.kt / LspClientCapabilities.kt / LspTransport.kt / LspMessage.kt
    LspLanguageService.kt / LspDocumentSync.kt (attach, the ordered sync queue) / LspFoldingProvider.kt
    LspMarkdown.kt / LspSemanticTokens.kt   # a server's text as Markdown; semantic tokens decoded by legend
  src/jvmAndAndroidMain/   # StreamLspTransport -- java.io has no common equivalent
  src/wasmJsMain/          # WebSocketLspTransport

editor-web/      # Browser bridge -- published as com.aardarch:aardink-editor-web (wasmJs only)
  src/wasmJsMain/kotlin/com/aardarch/aardink/web/   # AardinkWeb (mount/getValue/...), WebEditorOptions, WebLanguages (registerLanguage/registerTheme),
                                                    #   WebLanguageServers (connectLanguageServer), WebKeybindings (Monaco's action ids)
  src/wasmJsMain/composeResources/font/             # Bundled JetBrains Mono (OFL, see JETBRAINS_MONO_OFL.txt)
  src/wasmJsTest/.../ExportsTemplate.kt             # The @JsExport template consumers copy -- compiled and tested here

sample/          # Minimal Android app for local development and manual testing (not KMP)
  src/main/java/com/aardarch/aardink/sample/
  src/test/      # Roborazzi screenshot tests -- the Android zero-regression gate
  src/release/generated/baselineProfiles/   # Baseline profile from :sample-benchmark (profileinstaller: the sample only, never :editor)

sample-benchmark/   # com.android.test: :sample's baseline profile generator and macrobenchmarks (device or emulator only)

sample-desktop/  # JVM desktop harness (not published)
sample-web/      # wasmJs executable: browser harness + builds the @aardarch/aardink-web npm package
  src/wasmJsMain/kotlin/.../Exports.kt   # Running copy of editor-web's ExportsTemplate.kt -- keep in step
  src/npm/       # index.js / index.d.ts / package.json template for the npm package

tools/consumer-smoke/   # Android app depending on the PUBLISHED coordinates, not project(...)
tools/vite-smoke/       # Vite app consuming the built npm package; `pnpm smoke` tests its loader and typings in Node, then drives it in headless Chrome; perf.mjs and bundle-size.mjs are the web gates
tools/abi/              # check-release.mjs: the dumps and the npm typings against the last release's tag, and its tests
tools/android-perf/     # run.sh and compare.mjs for CI's android-perf job (main against the change on one emulator)
screenshots/     # Committed Roborazzi baselines -- verifyRoborazziDebug compares against these (all but desktop-*.png, which :sample-desktop renders)
```

## Tech Stack

- Kotlin Multiplatform + Compose Multiplatform (no XML layouts — ever)
- Targets: Android, JVM (desktop), wasmJs (browser)
- Material 3
- `kotlin.test` in `commonTest`. JUnit 5 survives only as the `jvmTest` runner, via the
  `kotlin-test-junit5` bridge — `commonTest` cannot use `org.junit.jupiter`, and wasm has
  no `runBlocking`, so coroutine tests use `runTest` from `kotlinx-coroutines-test`
- Spotless + ktlint for formatting
- kotlinx-serialization-json — `:languages-lsp` for JSON-RPC, `:editor` for theme parsing
- Kotlin 2.4 built-in ABI validation (`checkKotlinAbi` / `updateKotlinAbi`)
- Dokka 2.2, HTML only (Dokka 2's Gradle plugin does not support GFM output)
- vanniktech Maven Publish plugin

## Build Commands

All commands run from the repo root.

```pwsh
./gradlew :editor:jvmTest :languages:jvmTest :languages-lsp:jvmTest              # JVM unit tests
./gradlew :editor:wasmJsBrowserTest :languages:wasmJsBrowserTest :languages-lsp:wasmJsBrowserTest :editor-web:wasmJsBrowserTest   # Browser tests (needs Chrome)
./gradlew :editor:allTests                      # Every target for one module
./gradlew checkAbiAll                           # Public ABI vs the committed dumps
./gradlew updateAbiAll                          # Rewrite the dumps after an intentional API change
./gradlew checkAbiAgainstRelease                # Fails on a stable symbol gone or changed since the last release (needs node and the tags)
./gradlew :sample:lintDebug                     # Lint (see the note below)
./gradlew :editor:spotlessCheck :languages:spotlessCheck :languages-lsp:spotlessCheck :editor-web:spotlessCheck :sample:spotlessCheck :sample-web:spotlessCheck :sample-benchmark:spotlessCheck   # Formatting check
./gradlew :editor:spotlessApply :languages:spotlessApply :languages-lsp:spotlessApply :editor-web:spotlessApply :sample:spotlessApply :sample-web:spotlessApply :sample-benchmark:spotlessApply   # Auto-format
./gradlew :sample:installDebug                  # Install sample app
./gradlew :sample:verifyRoborazziDebug          # Screenshot regression check
./scripts/capture-screenshots.ps1               # Re-record screenshots/ after an intended visual change (SampleScreenshotTest and the wide desktop-*.png)
./gradlew :sample-desktop:captureScreenshots    # Only the 16:9 desktop/web editor, screenshots/desktop-*.png (not compared in CI)
./gradlew :sample:recordRoborazziDebug --tests '*.EditorSceneScreenshotTest'   # Re-record scene baselines (scene-*.png), one test class at a time
./scripts/verify-consumer.ps1                   # Publish to ~/.m2 and prove a real consumer still resolves -android
./gradlew dokkaAll                              # API docs (HTML)
./gradlew :sample-desktop:run                   # Desktop harness
./gradlew :sample-web:wasmJsBrowserDevelopmentRun   # Browser harness, with reload
./gradlew :sample-web:npmPackage                # Build the npm package into sample-web/build/npm
cd tools/vite-smoke; pnpm install --force; pnpm smoke   # npm package in a real Vite app (after npmPackage)
cd tools/vite-smoke; pnpm test:types   # index.d.ts against index.js and the export template (no Gradle build)
cd tools/vite-smoke; pnpm build; node checklist.mjs     # Measure web checklist items W-1/3/7/8/10
cd tools/vite-smoke; pnpm build; node perf.mjs --gate --keys 20   # The web performance gate (CI runs it)
cd tools/vite-smoke; pnpm build; node perf.mjs --hints --gate     # ... with inlay hints and code lenses; --semantic: a server's semantic tokens; --zones: view zones
cd tools/vite-smoke; node perf.mjs --hints --lines 60000 --profile   # A CPU profile of the keys (names need a development build)
cd tools/vite-smoke; node bundle-size.mjs [--record]   # The wasm size ceiling: recorded gzipped size + 2% (after npmPackage)
./gradlew :editor:jvmPerfTest                   # The JVM performance gate; writes editor/build/perf-jvm.json
./gradlew :sample:generateBaselineProfile       # :sample's baseline profile, on a device or emulator
./gradlew :sample-benchmark:connectedBenchmarkReleaseAndroidTest -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=Macrobenchmark   # Startup and frame benchmarks, on a device or emulator
```

The performance gates: CI runs `perf.mjs --gate` six times (plain, `--hints`, `--semantic`, `--a11y`, `--zones`, `--diff`),
`bundle-size.mjs`, `:editor:jvmPerfTest`, and, on pull requests, the `android-perf` job, which
benchmarks `main` and the change on one emulator and fails the change if `tools/android-perf/compare.mjs`
finds it slower than its tolerance. Timings on a developer machine are informational; CI is the
authority. Pre-push runs only the bundle ceiling of these: the timings need a quiet machine and
the Android job an emulator.

The wasmJs tests run in headless Chrome via Karma. Install Chrome locally and, if it is not
on `PATH`, point `CHROME_BIN` at it. `scripts/pre-push.ps1 -SkipWasm` skips them.

> **Lint:** only `:sample` has a `lint` task. `com.android.kotlin.multiplatform.library`
> registers none for the three libraries — verify with `./gradlew :editor:tasks --all` before
> assuming otherwise. Spotless, the ABI check and the test suites cover them instead.

### Pre-push end-to-end check

Before pushing, run the full local equivalent of CI:

```pwsh
./scripts/pre-push.ps1                        # Full check + Spotless auto-fix
./scripts/pre-push.ps1 -NoFix                 # Check-only (matches CI exactly)
./scripts/pre-push.ps1 -SkipBuild -SkipTests  # Fast iteration (secrets + headers + format + lint + ABI)
./scripts/pre-push.ps1 -SkipWasm              # Skip the browser tests
```

The script runs, with warnings as errors: secret scan, Apache 2.0 header check, Spotless, lint, the ABI check, the API docs,
JVM tests, wasmJs browser tests, the npm package + Vite smoke test and the bundle ceiling (needs
pnpm; skipped with `-SkipWasm`), the sample build, the Roborazzi screenshot check, and the consumer smoke test.

> **Expected noise:** on a configuration-cache miss the npm package step prints
> `Configuration 'wasmJsNpmAggregated' was resolved during configuration time` twice. That is
> the Kotlin Gradle Plugin resolving its npm configurations eagerly
> ([KT-60466](https://youtrack.jetbrains.com/issue/KT-60466), open), reported by AGP's
> resolution check. Nothing in this repo triggers it and AGP has no switch to silence it.

### Code scanning

CodeQL runs from [.github/workflows/codeql.yml](.github/workflows/codeql.yml), not from GitHub's
default setup, which must stay disabled: its autobuild cannot build a Kotlin Multiplatform
project. The workflow scans the GitHub Actions workflows and the JavaScript. Its `java-kotlin`
entry is commented out until CodeQL supports the Kotlin version in `gradle/libs.versions.toml`;
the comment there says when to turn it on.

## Code Conventions

- **Modern Android** - No explicit support for ancient, legacy Android versions, full support for modern Android
- **Kotlin only** - Kotlin and Kotlin-idiomatic code only, no legacy, no Java
- **Compose-only** — zero XML layouts, zero Android resource files in the editor module
- **No cross-module imports** — `editor` must not import from `sample` or any external module
- **Public API discipline** — run `./gradlew updateAbiAll` after any intentional API change
  and commit the updated dumps under `*/api/`. Every public symbol added, changed or removed
  must be in the current version's API ledger, [docs/AARDINK_ROADMAP.md](docs/AARDINK_ROADMAP.md)
  §22 for 0.17 (0.16's is §21, 0.15's is §20, 0.14's is §19, 0.13's is §18, 0.12's is §17, 0.10's is §16, 0.9's is §15, 0.8's is §14, 0.7's is §11; the 0.6 ledger is [docs/AARDINK_0.6_PLAN.md](docs/AARDINK_0.6_PLAN.md) §5), and,
  if it breaks consumers, in that version's `docs/MIGRATION_0.x.md`. Nothing public is added
  without that. Each symbol has a tier: stable (no mark), `@ExperimentalAardinkApi` or
  `@InternalAardinkApi`; [docs/API_STABILITY.md](docs/API_STABILITY.md) says what each promises. Never
  mark a type that a stable function takes or returns: the compiler then asks every caller to opt in.
- **Explicit API mode** in the four libraries: a public declaration says `public` and its type. Each
  public type has KDoc; a data class's says its order is not covered, and an enum's or a sealed
  class's says "Open:" or "Closed:" (`check-release.mjs` reads "Closed:").
- **License:** Apache 2.0 — all new files must include the Apache 2.0 header
- Formatting: Spotless + ktlint (function naming and wildcard imports disabled, see `editor/build.gradle.kts`)
- Tests: `kotlin.test` (`@Test` from `kotlin.test`) in `commonTest`; `runTest` rather than
  `runBlocking`, which wasm does not have. No Mockk needed in the editor module.
- **`expect`/`actual` declarations live only under `platform/`** — nowhere else.
- **No warnings.** The build prints none of its own, and CI and `pre-push.ps1` keep it so with
  `AARDINK_WERROR=true` (or `-Paardink.werror=true`): every Kotlin warning is an error and Dokka
  fails on an unresolved KDoc link. A link to a symbol in another package is qualified; a name that
  is no symbol in scope (a lambda's parameter, a JSON key, a JS name) is written as code. Release
  and canary builds leave the switch off.
- **Never reference `Dispatchers.Default` or `Dispatchers.IO` directly** in `:editor` or
  `:languages-lsp`. Use `EditorDispatchers`: `Dispatchers.IO` does not exist on wasmJs, and
  `Dispatchers.Default` there is the UI event loop, not a background pool.
- **No lookbehind (`(?<=` / `(?<!`) in tokenizer rules or grammars.** Kotlin/wasm runs its own
  regex engine, which evaluates a lookbehind at every candidate position — one such rule made a
  3 KB Kotlin file take a second to highlight in the browser. Type tokens from their context
  in `RegexTokenizer.refine` instead (see `KotlinTokenizer`). `DeclarativeGrammar.parse`
  refuses a grammar with one.

## Rendering Rules

The editor draws only what is on screen, and every keystroke's cost must stay independent of the
document's size. The web's 5,000-line gates in `tools/vite-smoke/perf.mjs` (CI runs `--gate`)
catch a breach, but late; these rules keep it from happening:

- **Never lay out the whole document.** Lines are laid out one at a time, on demand, through
  `EditorView.layoutFor` and its `LineLayoutCache`; only lines on screen (and the few sticky
  ones) are measured, and the minimap draws blocks, not text. An off-screen line's wrapped row
  count is an estimate in `VisualLineMap`, corrected once the line is laid out.
- **No `document.text` in per-frame or per-keystroke paths.** `CodeDocument` is a
  `CharSequence`: read `lineText(line)`, `subSequence`, or index it. `text` builds the whole
  string (once per edit, then shared), so it belongs only where the whole text is really needed:
  handing it to a host callback or a language service's snapshot.
- **Work proportional to the edit.** Tokens, folds, diagnostics and brackets move with a
  `DocumentChange` (the `TokenStore`, `FoldState.onLinesChanged`, `DiagnosticsTracker`,
  `BracketIndex`); a tokenizer rescans from the edit until it is back in step, not from the top.
- **Nothing long on the web's main thread.** wasm has one thread: whole-document passes
  (first tokenization, diagnostics, find) run cooperatively in slices of about 8 ms
  (`CooperativePacer`, `diagnosticsPacer`), and `Dispatchers.Default` there is the UI loop.
- **Selections and carets never relayout text.** They are drawn over the laid-out lines; colour
  changes key the layout cache by colour, not by position.
- **Only `LineLayout` reads a `TextLayoutResult` by position.** A laid-out line can hold text that
  is not in the document (inlay hints, `before` and `after`, ghost text, lens rows), so a layout's
  own offsets and rows are not the document's. `LineLayout` maps them through the line's `OffsetMap`
  and speaks document columns and text rows only; calling `getLineForOffset`, `getCursorRect`,
  `getBoundingBox`, `getOffsetForPosition` or `getPathForRange` anywhere else is a bug even where no
  line has injected text yet.
- **Inline content is asked for per line and moved with edits.** Hints are asked for about the lines
  around the view after a pause, lenses and ghost text are kept in trackers moved by each
  `DocumentChange` before the view splices its rows, and `injectionsChanged` is given the lines that
  changed, never left to walk them all.
- **Do not add runtime dependencies without necessity** — `:editor` depends on Compose plus
  `kotlinx-serialization-json` (an agreed exception: `EditorThemeParser` needs it in place of
  the Android-only `org.json` so the module compiles as common Kotlin); `:languages-lsp` additionally depends on `kotlinx-serialization-json` for JSON-RPC payloads and `kotlinx-coroutines-core` for the client and transport. Both are `api` dependencies, because `JsonElement` and `CoroutineScope` appear in `LspClient`'s public signatures. `:languages-lsp` pulls in no Compose of its own. `:editor-web` depends on `:languages-lsp` (for `connectLanguageServer`), so its dependencies reach every web consumer, and has `kotlinx-coroutines-core` as `api`, because `DisposableHandle` is in `AardinkWeb`'s signatures. `:editor`'s `jvmTest` alone depends on `:languages` and `:languages-lsp`, to test against the real tokenizers and the real adapter; nothing in `:editor`'s main code may.

## Separation of Concerns

The `editor` module is intentionally language-agnostic:

- Generic highlighting, gutter, undo, find/replace, folding → belongs in `editor`
- Language-specific logic (Kotlin, TS, JSON, TOML, XML, HTML, CSS, Markdown, plain text) → belongs in
  `languages` (or in a consumer override) via `IncrementalTokenizer` + `FoldingProvider`,
  packaged as `LanguageDefinition` and resolved through `LanguageRegistry`
- External LSP integration bridge → belongs in `languages-lsp` via `LspClient` + `LspLanguageService`

## Public API Surface (key entry points)

| Symbol | Description |
| --- | --- |
| `CodeEditorLayout` | Top-level composable — the main entry point for consumers |
| `EditorOptions` | The editor's switches: read-only, soft wrap, gutter, minimap, sticky scroll, brackets, tabs; `inlayHints`, `codeLens`, `semanticHighlighting` (off by default); `accessibilitySupport` (the screen-reader mode) and `tabFocusMode` |
| `CodeEditorState` / `rememberCodeEditorState()` | State holder: text, `selections`, `applyTextEdits()`, undo (`canUndo`, `pushUndoStop`, `alternativeVersionId`) |
| `EditorViewState` / `CodeEditorState.saveViewState` | Where the reader is (selections, scroll, folds), to switch documents in one layout and come back; `CodeEditorState(uri)` names a document |
| `ContentChange` / `CodeEditorState.addContentListener` | Edits as they happen, with ranges and inserted text; `addSelectionListener` for selections |
| `EditorCommand` / `CodeEditorState.execute` | What a key or menu does, for a host's buttons; `availableCommands` to enable them |
| `DeclarativeGrammar` / `DeclarativeTokenizer` | Highlighting from a Monarch grammar as JSON, one grammar embedding another through a resolver by id (`:languages`) |
| `LanguageConfiguration` / `LanguageDefinition.withConfiguration` | VS Code's `language-configuration.json`: closing pairs, surround, Enter rules, comments, folding markers (`:languages`) |
| `AardinkWeb` | The browser bridge (`:editor-web`); the npm package wraps it in a Monaco-shaped API, with models (`createModel`, `setModel`, `registerEditorOpener`), `connectLanguageServer` and `registerInlineCompletionsProvider` |
| `LanguageService` | Interface — completions (with `resolveCompletion`), diagnostics, hover, formatting, code actions, definition, signature help, rename, inlay hints, code lenses (`CodeLens`), semantic tokens |
| `InlayHint` / `CodeLens` | A label inside a line; a clickable title in a row above one (a blank title: not known yet, asked again on screen) |
| `InlineCompletionProvider` / `InlineCompletion` | Ghost text at the caret, for an assistant: `CodeEditorLayout(inlineCompletionProvider)`, Tab to accept |
| `CompositeLanguageService` | A dialect's service over a base language's (`LanguageDefinition.extending` in `:languages`) |
| `XmlSchema` / `XmlSchemaLanguageService` | An XML dialect's completions, hover and checks from its vocabulary as JSON (`:languages`) |
| `LspLanguageService` | LanguageService adapter for external Language Servers (`:languages-lsp`); `attach(state)` keeps the server in step, `supports` says what it declared |
| `LspClient` / `LspClientHost` | Coroutine JSON-RPC 2.0 client for LSP servers, and what it asks of its host: workspace edits, messages, progress (`:languages-lsp`) |
| `LspFoldingProvider` | A server's folds as a `FoldingProvider` (`:languages-lsp`) |
| `IncrementalTokenizer` | Interface — implement for syntax highlighting |
| `FoldingProvider` | Interface — implement for code folding; `requestFoldableRanges` for an answer that must be awaited |
| `EditorStrings` / `LocalEditorStrings` | Every string the editor shows or says, in US English; a host subclasses it and overrides what it changes. `forLanguageTag(tag)` gives the editor's own languages (British English, Brazilian Portuguese, Swedish; internal objects in `ui/EditorStrings*.kt`), `fromJson(json, languageTag, base)` a table from the JSON form (`docs/i18n/en-US.json`). No UI literal outside it (a test reads the sources). Guide: `docs/I18N.md` |
| `EditorTheme` / `LocalEditorTheme` | Theme data class and CompositionLocal; `EditorTheme.fromColorScheme` for Material 3 |
| `DocumentSymbol` / `CodeEditorState.symbolPathAt` | The document's structure from the language service; the symbols around an offset |
| `Decoration` / `CodeEditorState.setDecorations` | A host's highlights on the text, per owner, kept on their text through edits; `DecorationStyle.before`, `after` and `inlineColor` for text inside the line |
| `KeyChord` / `EditorKeyBinding` / `EditorKeyBindings.Default` | Keys as data; `EditorOptions.keyBindings` overrides the editor's own |
| `CodeBlock` / `LocalCodeFenceTokenizers` | Read-only highlighted code, for short snippets; the tokenizer for a fence's language in Markdown documentation |
| `EditorThemes` | Pre-built themes (VsCodeDark, VsCodeLight, MaterialDark, MaterialLight, MidnightOcean, SolarizedDark) |

## Versioning

SemVer, and versions stay 0.x (there is no 1.0): each release raises the minor (0.x → 0.x+1)
and may break the API, but a stable symbol only after one minor of `@Deprecated`
([docs/API_STABILITY.md](docs/API_STABILITY.md)); a patch, kept for a fix that cannot wait, never does. Don't
introduce breaking changes lightly. After any intentional public API change, run
`./gradlew updateAbiAll` and commit the updated dumps under `*/api/`.

**0.6.0 is a deliberate clean break** (the virtualised renderer and own text input, see
[docs/AARDINK_0.6_PLAN.md](docs/AARDINK_0.6_PLAN.md)). Removals and signature changes are
allowed on the 0.6 line only when they are in the plan's §5 API ledger, and each one gets a
before/after entry in `docs/MIGRATION_0.6.md` in the same PR. Mark breaking commits with `!`
(`feat(editor)!:`). What comes after 0.6 (0.6.3 to 0.11, then 0.12 onward) is planned in
[docs/AARDINK_ROADMAP.md](docs/AARDINK_ROADMAP.md), with the same ledger rule per version.

The single source of truth for the published version is `VERSION_NAME` in
`gradle.properties`. `editor`, `languages`, `languages-lsp` and `editor-web` read it through the
vanniktech Maven Publish plugin, and `:sample-web` stamps it into the npm package — never
hardcode a version in `build.gradle.kts`. Between releases `VERSION_NAME` is the next version
with a `-SNAPSHOT` suffix (now `0.17.0-SNAPSHOT`); `create-release.ps1` suggests the version
without the suffix, and the first commit after a release moves `VERSION_NAME` to the next
`-SNAPSHOT`.

## Releasing

Two scripts handle the release flow; nothing should be done by hand:

```pwsh
./scripts/update-changelog.ps1   # (optional) auto-fill [Unreleased] from commits since last tag
./scripts/create-release.ps1     # bump VERSION_NAME, cut CHANGELOG, record the bundle sizes, commit + tag (no push)
git show vX.Y.Z                  # review the staged release
./scripts/release.ps1            # push main + tag → Maven Central, npm and the GitHub Release
```

`scripts/create-release.ps1` runs `scripts/pre-push.ps1 -NoFix` as a gate, prompts for the next version
(default = SemVer suggestion derived from conventional-commit signals), and refuses to
proceed if the tag exists or if `[Unreleased]` is empty (override with
`-AllowEmptyChangelog`). `scripts/release.ps1` only pushes if HEAD is a `chore(release): vX.Y.Z`
commit whose tag matches `VERSION_NAME`. After the bump it builds the npm package again and records its sizes in
`tools/vite-smoke/bundle-size.json`, which the release commit carries: the version is compiled into the
wasm, and the record is the next version's 2% ceiling.

The release workflow ([.github/workflows/release.yml](.github/workflows/release.yml)) has two
jobs:

- **`publish`** verifies the tag matches `VERSION_NAME` and publishes the four libraries to Maven
  Central. It then creates a GitHub Release whose body is the matching `## [X.Y.Z]` CHANGELOG
  section, with three assets: the API docs tarball, `aardink-sample-vX.Y.Z.apk` and the web
  sample zip. A tag with a suffix (`v0.6.0-rc1`) becomes a GitHub pre-release.
- **`publish-npm`** runs after it, in the GitHub environment `npm` (tags `v*` only). It publishes
  `@aardarch/aardink-web` through npm trusted publishing (OIDC): no token exists anywhere, and
  npmjs.com only accepts a publish from this workflow file in that environment. A suffixed
  version goes to the `next` dist-tag, so `latest` only ever moves on a final release, and a
  version npm already has is skipped. The repository variable `NPM_PUBLISH_MODE=stage` stages
  the version instead, for approval with `npm stage approve`.

The one-time npm set-up (org, first publish, trusted publisher) is in
[docs/NPM_BOOTSTRAP.md](docs/NPM_BOOTSTRAP.md). Never rename `release.yml` or the `npm`
environment without updating the trusted publisher on npmjs.com first.

The sample APK is signed with the default debug key (no private keystore is needed) and
reads its `versionName`/`versionCode` from `VERSION_NAME`. CI also uploads debug and release
sample APKs as a `sample-apks` workflow artifact on every push/PR for sideloading.
