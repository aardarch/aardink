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

# Migrating from Aardink 0.12 to 0.13

[AARDINK_ROADMAP.md](AARDINK_ROADMAP.md) §9.2 has the plan for 0.13, §18 the API ledger and §18.1 what
was built where it differs.

0.13 is about several documents: view states, URIs on documents, and on the web models apart from
editors. An app with one editor showing one document sees no change. What can break an upgrade is in
the table, and the sections after it give the details.

## At a glance

| Change | Who it reaches | What to do |
| --- | --- | --- |
| `CodeEditorState` gains a last constructor parameter, `uri` | Code compiled against 0.12 | Recompile |
| `CodeEditorLayout` starts afresh when given another state | Hosts that switch documents by passing another state | Nothing, unless you relied on a popup or folds carrying over: [Switching documents in one layout](#switching-documents-in-one-layout) |
| A `Location` with the state's `uri` is in this document | Hosts that give states URIs and get locations from a service | Nothing: [Locations and URIs](#locations-and-uris) |
| `connectLanguageServer` opens every model of its language | Pages with a language server | Nothing, unless the server should not see some documents: [Language servers on the web](#language-servers-on-the-web) |
| Markers, decorations and the language belong to the model | Pages that call `setModel` | Nothing for one model per editor: [Models on the web](#models-on-the-web) |
| A language's providers get the model as their last argument | Providers that read `arguments` or take rest parameters | Ignore the extra argument: [Providers and their model](#providers-and-their-model) |
| The export template gains the model exports | A wasm module built from `ExportsTemplate.kt` | Copy them: [A wasm module built from the export template](#a-wasm-module-built-from-the-export-template) |

## Switching documents in one layout

`CodeEditorState` is the model in Kotlin. To show another document in the same place, pass the layout
another state, and keep a view state per document to come back where the reader was:

```kotlin
var shown by remember { mutableStateOf(first) }
val views = remember { mutableMapOf<CodeEditorState, EditorViewState>() }

fun open(next: CodeEditorState) {
    views[shown] = shown.saveViewState()
    views[next]?.let(next::restoreViewState)
    shown = next
}

CodeEditorLayout(state = shown, foldState = foldState)
```

In 0.12 the completion list, hover, references peek, rename box and code actions carried over to the
new state, and the host's `FoldState` kept the old document's folds. Now a new state closes them and
unfolds; `restoreViewState` folds the lines it saved, once the new document's folding ranges are known.
Focus stays in the editor if it was there. A view state holds the selections, the first visible line
and how far into it the view is scrolled, the horizontal scroll and the folded lines; undo and find
stay with the state and the layout.

`restoreViewState` can come before or after the switch: on a state no layout shows it waits until one
does.

## Locations and URIs

`CodeEditorState(uri = "file:///src/Main.kt")` names the document. A definition or reference whose
`Location.uri` is the state's own is shown in this editor; one in another file still goes to
`onNavigateToLocation`. A location with a URI and a line but an empty range, as a server or a JS
provider gives one, is read at its line and column. A state with no URI (the default) behaves as in 0.12.

## Models on the web

Monaco's model API is here: `createModel(value, language, uri)`, `getModel(uri)`, `getModels()`,
`editor.setModel(model)`, `editor.saveViewState()` and `restoreViewState(state)`, and the diff editor's
`setModel({ original, modified })`. An editor created with `value` makes a model of its own, as before,
and nothing changes for it.

```js
import { createEditor, createModel } from '@aardarch/aardink-web';

const a = await createModel(textA, undefined, 'file:///src/a.ts');
const b = await createModel(textB, undefined, 'file:///src/b.ts');
const editor = await createEditor(container, undefined, { model: a });

const views = new Map();
function open(model) {
  views.set(editor.getModel(), editor.saveViewState());
  editor.setModel(model);
  editor.restoreViewState(views.get(model) ?? null);
}
```

The text, its undo history, the language, markers and decorations belong to the model; options, find,
the baseline and the listeners belong to the editor. So after `setModel` the editor shows the new
model's markers and decorations, and those set before stay with the old model. A
model shows in one editor at a time: `setModel` and `createEditor({ model })` throw for a model another
editor shows, or one disposed. The editor's own model is disposed when `setModel` replaces it.

Go to Definition and references into another file go to the page's openers:

```js
registerEditorOpener({
  openCodeEditor(source, uri, place) {
    const model = models.get(uri);
    if (!model) return false;
    open(model);
    const lineNumber = place?.lineNumber ?? place?.startLineNumber ?? 1;
    const column = place?.column ?? place?.startColumn ?? 1;
    source.setPosition({ lineNumber, column });
    source.revealPosition(lineNumber, column);
    return true;
  },
});
```

`registerLanguage` takes `filenames`, as Monaco's, and `createModel` finds a language by its URI's
file name or extension when none is given.

## Providers and their model

Each provider of `registerLanguage` gets the `AardinkModel` asked about as one more argument, after the
ones it had: `provideHover(text, line, column, model)`. A provider that declares its parameters is not
affected. A rename or code action may now return edits to other models (with a `resource`): they apply
when every file is a live model, each as one undo step, and nothing applies otherwise. In 0.12 such an
answer renamed nothing.

## Language servers on the web

A server follows every model of its language, not only those an editor shows: a model is opened when it
is made or takes the language, and closed when it is disposed or leaves it. It is named by its URI; a
model without one (`inmemory://model/N`) is `file:///aardink/model-N.ext`, as editors' documents were.
A server's rename across files and its `workspace/applyEdit` apply when each file is a live model.

## A wasm module built from the export template

Copy the models section of `ExportsTemplate.kt` into your copy: `aardinkCreateModel`, `aardinkModels`,
`aardinkModelDispose`, `aardinkModelGetValue`, `aardinkModelSetValue`, `aardinkModelGetLineContent`,
`aardinkModelInfo`, `aardinkModelSetLanguage`, `aardinkModelSetMarkers`,
`aardinkOnDidChangeModelContent`, `aardinkOnWillDisposeModel`, `aardinkOnDidCreateModel`,
`aardinkCreateWithModel`, `aardinkGetModel`, `aardinkSetModel`, `aardinkOnDidChangeModel`,
`aardinkSaveViewState`, `aardinkRestoreViewState`, `aardinkDiffSetModel` and `aardinkOnOpenEditor`,
with the helpers before them. The npm package calls them only when a model function is used.
