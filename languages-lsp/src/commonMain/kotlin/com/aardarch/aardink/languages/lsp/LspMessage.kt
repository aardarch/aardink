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
package com.aardarch.aardink.languages.lsp

import com.aardarch.aardink.InternalAardinkApi
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Shared JSON configuration for every LSP payload.
 *
 * Unknown keys are ignored (servers send many optional fields), defaults are encoded (so
 * `"jsonrpc":"2.0"` and required booleans always appear) and `null` properties are omitted
 * rather than written as explicit `null`.
 */
@OptIn(ExperimentalSerializationApi::class)
internal val LspJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}

// ── Positions & ranges ───────────────────────────────────────────────────────

/**
 * Protocol positions and ranges according to the Language Server Protocol specification.
 * Positions are 0-based line and UTF-16 character offsets.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspPosition(val line: Int, val character: Int)

/**
 * Half-open range: [start] inclusive, [end] exclusive. `start == end` denotes an insertion point.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspRange(val start: LspPosition, val end: LspPosition)

/**
 * LSP `TextDocumentIdentifier`: a document by its URI.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspTextDocumentIdentifier(val uri: String)

/**
 * LSP `VersionedTextDocumentIdentifier`: one version of a document.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspVersionedTextDocumentIdentifier(val uri: String, val version: Int)

/**
 * LSP `TextDocumentItem`: a document handed to the server whole.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspTextDocumentItem(val uri: String, val languageId: String, val version: Int, val text: String)

/**
 * LSP `TextDocumentContentChangeEvent`: [text] in place of [range], or of the whole document when that is null.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspTextDocumentContentChangeEvent(val range: LspRange? = null, val text: String)

// ── Request / notification params ────────────────────────────────────────────

/**
 * Parameters of `textDocument/didOpen`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspDidOpenTextDocumentParams(val textDocument: LspTextDocumentItem)

/**
 * Parameters of `textDocument/didChange`: the version after the changes, and the changes in order.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspDidChangeTextDocumentParams(
    val textDocument: LspVersionedTextDocumentIdentifier,
    val contentChanges: List<LspTextDocumentContentChangeEvent>,
)

/**
 * Parameters of `textDocument/didClose`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspDidCloseTextDocumentParams(val textDocument: LspTextDocumentIdentifier)

/**
 * LSP `TextDocumentPositionParams`: a place in a document, as hover, definition and others take it.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspTextDocumentPositionParams(val textDocument: LspTextDocumentIdentifier, val position: LspPosition)

/**
 * LSP `ReferenceContext`: whether the declaration counts as a reference.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspReferenceContext(val includeDeclaration: Boolean)

/**
 * Parameters of `textDocument/references`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspReferenceParams(
    val textDocument: LspTextDocumentIdentifier,
    val position: LspPosition,
    val context: LspReferenceContext,
)

/**
 * Parameters of `textDocument/rename`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspRenameParams(val textDocument: LspTextDocumentIdentifier, val position: LspPosition, val newName: String)

/**
 * LSP `FormattingOptions`: the width of an indent, and whether it is spaces.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspFormattingOptions(val tabSize: Int, val insertSpaces: Boolean)

/**
 * Parameters of `textDocument/formatting`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspDocumentFormattingParams(val textDocument: LspTextDocumentIdentifier, val options: LspFormattingOptions)

/**
 * Parameters of `textDocument/rangeFormatting`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspDocumentRangeFormattingParams(
    val textDocument: LspTextDocumentIdentifier,
    val range: LspRange,
    val options: LspFormattingOptions,
)

@Serializable
internal data class LspDocumentOnTypeFormattingParams(
    val textDocument: LspTextDocumentIdentifier,
    val position: LspPosition,
    val ch: String,
    val options: LspFormattingOptions,
)

/**
 * LSP `CodeActionContext`: the diagnostics the actions are asked about.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspCodeActionContext(val diagnostics: List<LspDiagnostic>)

/**
 * Parameters of `textDocument/codeAction`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspCodeActionParams(val textDocument: LspTextDocumentIdentifier, val range: LspRange, val context: LspCodeActionContext)

// ── Server results ───────────────────────────────────────────────────────────

/**
 * A server-reported diagnostic. [severity] follows the LSP `DiagnosticSeverity` enum:
 * 1 = Error, 2 = Warning, 3 = Information, 4 = Hint.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @param data Opaque value the server attached, which it is entitled to expect back in the
 *   `CodeActionContext` of a later `textDocument/codeAction`. Dropping it on the way through
 *   re-encodes a different diagnostic than the one the server sent, and servers that key their
 *   quick fixes on it then offer none.
 */
@Serializable
public data class LspDiagnostic(
    val range: LspRange,
    val message: String,
    val severity: Int? = null,
    val source: String? = null,
    val code: JsonElement? = null,
    val data: JsonElement? = null,
    val codeDescription: LspCodeDescription? = null,
    /** `1` unnecessary, `2` deprecated. */
    val tags: List<Int>? = null,
    val relatedInformation: List<LspDiagnosticRelatedInformation>? = null,
)

/**
 * LSP `CodeDescription`: where a diagnostic's code is explained.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspCodeDescription(val href: String)

/**
 * LSP `DiagnosticRelatedInformation`: another place that bears on a diagnostic.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspDiagnosticRelatedInformation(val location: LspLocation, val message: String)

/**
 * Parameters of `textDocument/publishDiagnostics`: all of a document's diagnostics, replacing the last ones.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspPublishDiagnosticsParams(val uri: String, val version: Int? = null, val diagnostics: List<LspDiagnostic> = emptyList())

/**
 * LSP `TextEdit`: [newText] in place of [range].
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspTextEdit(val range: LspRange, val newText: String)

/**
 * LSP `Location`: a range in a document.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspLocation(val uri: String, val range: LspRange)

/**
 * LSP `LocationLink`: [targetRange] is all of the target and [targetSelectionRange] the part to select, such as its name.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspLocationLink(
    val targetUri: String,
    val targetRange: LspRange,
    val targetSelectionRange: LspRange,
    val originSelectionRange: LspRange? = null,
)

/**
 * LSP `MarkupContent`: [value] as `plaintext` or `markdown`, by [kind].
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspMarkupContent(val kind: String, val value: String)

/**
 * LSP `CompletionItem`. [documentation] is `string | MarkupContent` and [textEdit] is
 * `TextEdit | InsertReplaceEdit`, so both are kept as raw JSON and interpreted by the adapter.
 * [insertTextFormat] 2 means [insertText] is a snippet with `$1` / `${1:placeholder}` tab stops.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspCompletionItem(
    val label: String,
    val kind: Int? = null,
    val detail: String? = null,
    val documentation: JsonElement? = null,
    val insertText: String? = null,
    val insertTextFormat: Int? = null,
    val textEdit: JsonElement? = null,
    val additionalTextEdits: List<LspTextEdit>? = null,
    val filterText: String? = null,
    val sortText: String? = null,
    val commitCharacters: List<String>? = null,
)

/**
 * LSP `CompletionList`: [isIncomplete] asks for the list again as more is typed.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspCompletionList(val isIncomplete: Boolean = false, val items: List<LspCompletionItem> = emptyList())

/**
 * `CompletionItem.textEdit`, which is `TextEdit | InsertReplaceEdit`: [range] carries a plain
 * `TextEdit`, [insert] and [replace] an `InsertReplaceEdit`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspCompletionEdit(
    val newText: String,
    val range: LspRange? = null,
    val insert: LspRange? = null,
    val replace: LspRange? = null,
) {
    /**
     * The range the edit applies to. For an `InsertReplaceEdit` the shorter [insert] range wins, so
     * accepting a completion never overwrites text the cursor has already moved past.
     */
    val effectiveRange: LspRange? get() = range ?: insert ?: replace
}

/**
 * LSP `Hover`. [contents] is `MarkedString | MarkedString[] | MarkupContent`.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspHover(val contents: JsonElement, val range: LspRange? = null)

/**
 * LSP `ParameterInformation`. [label] is `string | [start, end]` offsets into the signature label.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspParameterInformation(val label: JsonElement, val documentation: JsonElement? = null)

/**
 * LSP `SignatureInformation`: one signature of a function.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspSignatureInformation(
    val label: String,
    val documentation: JsonElement? = null,
    val parameters: List<LspParameterInformation>? = null,
    val activeParameter: Int? = null,
)

/**
 * LSP `SignatureHelp`: a call's signatures, and which signature and parameter the caret is at.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspSignatureHelp(
    val signatures: List<LspSignatureInformation> = emptyList(),
    val activeSignature: Int? = null,
    val activeParameter: Int? = null,
)

/**
 * LSP `WorkspaceEdit`. [documentChanges] is `(TextDocumentEdit | CreateFile | RenameFile | DeleteFile)[]`
 * and is kept raw; the adapter extracts `TextDocumentEdit` entries for its own document.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Serializable
public data class LspWorkspaceEdit(val changes: Map<String, List<LspTextEdit>>? = null, val documentChanges: JsonElement? = null)

/**
 * LSP `CodeAction`. Also decodes a bare `Command` (`title` + `command` + `arguments`), in which
 * case [edit] is null and the entry carries no applicable text edits.
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 *
 * @param disabled Present when the server offers the action only to explain why it cannot be run
 *   (`{ reason }`). Unknown members decode to nothing, so without this field a disabled action
 *   carrying an edit would look ordinary and be applied.
 */
@Serializable
public data class LspCodeAction(
    val title: String,
    val kind: String? = null,
    val isPreferred: Boolean? = null,
    val edit: LspWorkspaceEdit? = null,
    val command: JsonElement? = null,
    val disabled: JsonElement? = null,
    val diagnostics: List<LspDiagnostic>? = null,
)

// ── JSON-RPC envelope ────────────────────────────────────────────────────────

/**
 * Basic JSON-RPC 2.0 message envelope for LSP communication. Internal: [LspClient] writes and reads
 * it, and none of its functions takes or returns one.
 *
 * Closed: no member is added without a deprecation cycle.
 */
@InternalAardinkApi
@Serializable
public sealed class LspMessage {
    @Serializable
    public data class Request(val jsonrpc: String = "2.0", val id: Long, val method: String, val params: JsonElement? = null) : LspMessage()

    @Serializable
    public data class Notification(val jsonrpc: String = "2.0", val method: String, val params: JsonElement? = null) : LspMessage()

    /**
     * A response. [id] is kept as raw JSON because JSON-RPC allows numeric or string ids, and
     * server→client requests (which we answer) may use either.
     */
    @Serializable
    public data class Response(
        val jsonrpc: String = "2.0",
        val id: JsonElement,
        val result: JsonElement? = null,
        val error: LspError? = null,
    ) : LspMessage()
}

/**
 * The `error` of a JSON-RPC response: its code, message and whatever else the server attached.
 * Internal, as [LspMessage]: a failed request reaches a host as an [LspRequestException].
 */
@InternalAardinkApi
@Serializable
public data class LspError(val code: Int, val message: String, val data: JsonElement? = null)
