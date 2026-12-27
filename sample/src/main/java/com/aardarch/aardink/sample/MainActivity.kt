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
package com.aardarch.aardink.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.ExperimentalAardinkApi
import com.aardarch.aardink.core.Diagnostic
import com.aardarch.aardink.core.FindReplaceState
import com.aardarch.aardink.core.FoldState
import com.aardarch.aardink.core.rememberCodeEditorState
import com.aardarch.aardink.languages.LanguageDefinition
import com.aardarch.aardink.languages.LanguageRegistry
import com.aardarch.aardink.languages.lsp.DiagnosticsListener
import com.aardarch.aardink.languages.lsp.LspLanguageService
import com.aardarch.aardink.sample.lsp.DEMO_CSS_DOCUMENT_URI
import com.aardarch.aardink.sample.lsp.createDemoCssLspConnection
import com.aardarch.aardink.sample.samples.SampleAssets
import com.aardarch.aardink.sample.theme.AardinkSampleTheme
import com.aardarch.aardink.sample.ui.DIFF_SAMPLE_ID
import com.aardarch.aardink.sample.ui.DiffSampleCard
import com.aardarch.aardink.sample.ui.DiffSampleScreen
import com.aardarch.aardink.sample.ui.LanguageCard
import com.aardarch.aardink.sample.ui.SampleThemeChoice
import com.aardarch.aardink.sample.ui.ThemePicker
import com.aardarch.aardink.sample.ui.WelcomeCard
import com.aardarch.aardink.ui.CodeEditorLayout
import com.aardarch.aardink.ui.EditorOptions
import com.aardarch.aardink.ui.EditorThemes
import com.aardarch.aardink.ui.EditorWidget
import com.aardarch.aardink.ui.KeyboardToolbarPlacement
import com.aardarch.aardink.ui.rememberEditorWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal val themeChoices: List<SampleThemeChoice> = listOf(
    SampleThemeChoice("midnight-ocean", "Midnight Ocean", EditorThemes.MidnightOcean),
    SampleThemeChoice("vscode-dark", "VS Code Dark", EditorThemes.VsCodeDark),
    SampleThemeChoice("vscode-light", "VS Code Light", EditorThemes.VsCodeLight),
    SampleThemeChoice("material-dark", "Material Dark", EditorThemes.MaterialDark),
    SampleThemeChoice("material-light", "Material Light", EditorThemes.MaterialLight),
    SampleThemeChoice("solarized-dark", "Solarized Dark", EditorThemes.SolarizedDark),
)

private val defaultThemeId = themeChoices.first().id

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SampleApp() }
    }
}

/**
 * Builds the [LanguageRegistry] the sample uses, including the in-process CSS language server.
 *
 * Hoisted out of [SampleApp] so the screenshot capture test (`SampleScreenshotTest`, driven by
 * `scripts/capture-screenshots.ps1`) can build the same registry without going through
 * [MainActivity].
 */
@Composable
internal fun rememberSampleRegistry(): LanguageRegistry {
    // CSS ships with no built-in service; the demo server behind this connection shows the sample
    // app talking to a real (if in-process) language server via `:languages-lsp` instead.
    val lspScope = rememberCoroutineScope()
    val cssLspClient = remember { createDemoCssLspConnection(lspScope) }
    var cssLanguageService by remember { mutableStateOf<LspLanguageService?>(null) }
    LaunchedEffect(cssLspClient) {
        val capabilities = cssLspClient.initialize(rootUri = null)
        cssLanguageService = LspLanguageService(
            client = cssLspClient,
            documentUri = DEMO_CSS_DOCUMENT_URI,
            languageId = "css",
            serverTriggerCharacters = LspLanguageService.triggerCharactersFrom(capabilities),
            serverRenameSupport = LspLanguageService.renameSupportFrom(capabilities),
        )
    }
    return remember(cssLanguageService) {
        LanguageRegistry.withBuiltIns().apply {
            cssLanguageService?.let { service -> override("css") { it.copy(languageService = service) } }
        }
    }
}

@Composable
private fun SampleApp() {
    val registry = rememberSampleRegistry()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var themeId by rememberSaveable { mutableStateOf(defaultThemeId) }

    SampleAppContent(
        registry = registry,
        themeChoice = themeChoices.firstOrNull { it.id == themeId } ?: themeChoices.first(),
        selectedId = selectedId,
        onThemeChange = { themeId = it.id },
        onSelect = { selectedId = it.id },
        onOpenDiff = { selectedId = DIFF_SAMPLE_ID },
        onBack = { selectedId = null },
    )
}

/**
 * The start screen / editor screen branch, hoisted out of [SampleApp] so `SampleScreenshotTest`
 * can drive it directly: swap [selectedId] and [themeChoice] and recompose, the same way
 * `MainActivity` does, without needing an [android.app.Activity] or a real CSS language server.
 */
@Composable
internal fun SampleAppContent(
    registry: LanguageRegistry,
    themeChoice: SampleThemeChoice,
    selectedId: String?,
    onThemeChange: (SampleThemeChoice) -> Unit,
    onSelect: (LanguageDefinition) -> Unit,
    onBack: () -> Unit,
    onOpenDiff: () -> Unit = {},
    tokenizeDebounceMs: Long = 150L,
) {
    val selected = selectedId?.let(registry::byId)

    AardinkSampleTheme(editorTheme = themeChoice.theme) {
        if (selectedId == DIFF_SAMPLE_ID) {
            DiffSampleScreen(
                kotlin = registry.byId("kotlin") ?: registry.all.first(),
                onBack = onBack,
                tokenizeDebounceMs = tokenizeDebounceMs,
            )
        } else if (selected == null) {
            StartScreen(
                languages = registry.all,
                currentTheme = themeChoice,
                onThemeChange = onThemeChange,
                onSelect = onSelect,
                onOpenDiff = onOpenDiff,
            )
        } else {
            EditorScreen(
                language = selected,
                onBack = onBack,
                tokenizeDebounceMs = tokenizeDebounceMs,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartScreen(
    languages: List<LanguageDefinition>,
    currentTheme: SampleThemeChoice,
    onThemeChange: (SampleThemeChoice) -> Unit,
    onSelect: (LanguageDefinition) -> Unit,
    onOpenDiff: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Aardink samples") })
        },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item("welcome") {
                WelcomeCard()
            }
            item("theme-picker") {
                ThemePicker(
                    choices = themeChoices,
                    current = currentTheme,
                    onChange = onThemeChange,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            val (lspBacked, notLspBacked) = languages.partition { it.languageService is LspLanguageService }
            val (advanced, notAdvanced) = notLspBacked.partition { it.languageService != null }
            val (textEditor, basic) = notAdvanced.partition { it.id == "plaintext" }

            if (advanced.isNotEmpty()) {
                item("section-advanced") {
                    SectionHeader(
                        title = "Built-in languages",
                        subtitle = "Highlighting, folding and typing; diagnostics, completions and more for some",
                    )
                }
                items(items = advanced, key = { it.id }) { def ->
                    LanguageCard(language = def, onClick = { onSelect(def) })
                }
            }

            if (lspBacked.isNotEmpty()) {
                item("section-lsp") {
                    SectionHeader(
                        title = "Language Server (LSP)",
                        subtitle = "Backed by an external language server over JSON-RPC",
                    )
                }
                items(items = lspBacked, key = { it.id }) { def ->
                    LanguageCard(language = def, onClick = { onSelect(def) })
                }
            }

            if (basic.isNotEmpty()) {
                item("section-basic") {
                    SectionHeader(
                        title = "Syntax highlighting",
                        subtitle = "Tokenization and folding",
                    )
                }
                items(items = basic, key = { it.id }) { def ->
                    LanguageCard(language = def, onClick = { onSelect(def) })
                }
            }

            if (textEditor.isNotEmpty()) {
                item("section-text-editor") {
                    SectionHeader(
                        title = "Text editor",
                        subtitle = "No language service — just an editable buffer",
                    )
                }
                items(items = textEditor, key = { it.id }) { def ->
                    LanguageCard(language = def, onClick = { onSelect(def) })
                }
            }
            item("section-compare") {
                SectionHeader(
                    title = "Compare",
                    subtitle = "Two versions of a file, side by side or inline",
                )
            }
            item("diff-editor") {
                DiffSampleCard(onClick = onOpenDiff)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAardinkApi::class)
@Composable
private fun EditorScreen(
    language: LanguageDefinition,
    onBack: () -> Unit,
    // Screenshot capture (SampleScreenshotTest) passes 0 so tokenization runs synchronously —
    // Robolectric's paused main looper never fires the real, debounced coroutine delay used in
    // production, which would otherwise render every sample with syntax highlighting missing.
    tokenizeDebounceMs: Long = 150L,
) {
    BackHandler(onBack = onBack)
    val initialText = remember(language.id) { SampleAssets.forId(language.id) }
    val state = rememberCodeEditorState(
        initialText = initialText,
        tokenizer = language.tokenizer,
        tokenizeDebounceMs = tokenizeDebounceMs,
    )
    if (tokenizeDebounceMs == 0L) {
        // Also skip the real background thread hop: CodeEditorState.computeDispatcher is
        // documented as "visible for testing" for exactly this reason — Dispatchers.Default
        // work isn't tracked by Compose's test idling, so waitForIdle() can race it.
        state.computeDispatcher = Dispatchers.Unconfined
    }
    val foldState = remember(language.id) { FoldState() }
    val findReplaceState = remember(language.id) { FindReplaceState() }
    val widgets = rememberEditorWidgets()

    var toolbarPlacementName by rememberSaveable {
        mutableStateOf(KeyboardToolbarPlacement.BottomHover.name)
    }
    val toolbarPlacement = KeyboardToolbarPlacement.valueOf(toolbarPlacementName)

    var showGutter by rememberSaveable { mutableStateOf(true) }
    var showLineNumbers by rememberSaveable { mutableStateOf(true) }
    var showFoldMarkers by rememberSaveable { mutableStateOf(true) }
    var showDiagnosticDots by rememberSaveable { mutableStateOf(true) }
    var showDiffMarkers by rememberSaveable { mutableStateOf(true) }
    var softWrap by rememberSaveable { mutableStateOf(false) }
    var split by rememberSaveable { mutableStateOf(false) }

    var diagnostics by remember(language.id) { mutableStateOf<List<Diagnostic>>(emptyList()) }
    val service = language.languageService
    if (service != null) {
        LaunchedEffect(state, service) {
            if (service is LspLanguageService) {
                // A language server computes diagnostics itself. attach() opens the document and
                // tells it about each edit, so all that is left here is showing what it pushes back.
                val published = Channel<Unit>(Channel.CONFLATED)
                val onPublished: DiagnosticsListener = { uri, _, _ ->
                    if (uri == service.documentUri) published.trySend(Unit)
                }
                service.attach(state)
                service.client.addDiagnosticsListener(onPublished)
                try {
                    for (ignored in published) diagnostics = service.diagnostics(state.document.snapshot())
                } finally {
                    service.client.removeDiagnosticsListener(onPublished)
                    service.didClose()
                }
            } else {
                snapshotFlow { state.textVersion }.collect {
                    delay(400)
                    diagnostics = withContext(Dispatchers.Default) { service.diagnostics(state.document) }
                }
            }
        }
    }

    val subtitleText = language.fileExtensions.joinToString("  ·  ") { ".$it" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = language.displayName,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (subtitleText.isNotEmpty()) {
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (findReplaceState.visible) findReplaceState.hide() else findReplaceState.show()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Find and replace",
                        )
                    }
                    SampleOptionsMenu(
                        placement = toolbarPlacement,
                        onPlacementChange = { toolbarPlacementName = it.name },
                        showGutter = showGutter,
                        onShowGutterChange = { showGutter = it },
                        showLineNumbers = showLineNumbers,
                        onShowLineNumbersChange = { showLineNumbers = it },
                        showFoldMarkers = showFoldMarkers,
                        onShowFoldMarkersChange = { showFoldMarkers = it },
                        showDiagnosticDots = showDiagnosticDots,
                        onShowDiagnosticDotsChange = { showDiagnosticDots = it },
                        showDiffMarkers = showDiffMarkers,
                        onShowDiffMarkersChange = { showDiffMarkers = it },
                        softWrap = softWrap,
                        onSoftWrapChange = { softWrap = it },
                        canRenameSymbol = language.languageService?.supportsRename == true,
                        onRenameSymbol = { state.requestRename() },
                        split = split,
                        onSplitChange = { split = it },
                        onComment = {
                            var zone: EditorWidget? = null
                            zone = widgets.addViewZone(state.selection.end) { CommentCard(onClose = { zone?.remove() }) }
                        },
                    )
                },
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        val options = EditorOptions(
            softWrap = softWrap,
            showGutter = showGutter,
            showLineNumbers = showLineNumbers,
            showFoldMarkers = showFoldMarkers,
            showDiagnosticAnnotations = showDiagnosticDots,
            showDiffMarkers = showDiffMarkers,
        )
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            CodeEditorLayout(
                state = state,
                foldState = foldState,
                findReplaceState = findReplaceState,
                foldingProvider = language.foldingProvider,
                languageService = language.languageService,
                diagnostics = diagnostics,
                keyboardToolbarPlacement = toolbarPlacement,
                options = options,
                widgets = widgets,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            if (split) {
                // The same document again, with a selection, scroll position and folds of its own.
                val view = remember(state) { state.createView() }
                DisposableEffect(view) { onDispose { view.closeView() } }
                HorizontalDivider()
                CodeEditorLayout(
                    state = view,
                    foldState = remember(view) { FoldState() },
                    foldingProvider = language.foldingProvider,
                    languageService = language.languageService,
                    diagnostics = diagnostics,
                    keyboardToolbarPlacement = KeyboardToolbarPlacement.Hidden,
                    options = options,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
    }
}

/** What a view zone holds here: a comment thread, with a field to type in and a button that removes it. */
@Composable
private fun CommentCard(onClose: () -> Unit) {
    var comment by remember { mutableStateOf("") }
    Surface(tonalElevation = 2.dp, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Column(modifier = Modifier.padding(8.dp)) {
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment on the line above") },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = onClose) { Text("Close") }
        }
    }
}

@Composable
private fun SampleOptionsMenu(
    placement: KeyboardToolbarPlacement,
    onPlacementChange: (KeyboardToolbarPlacement) -> Unit,
    showGutter: Boolean,
    onShowGutterChange: (Boolean) -> Unit,
    showLineNumbers: Boolean,
    onShowLineNumbersChange: (Boolean) -> Unit,
    showFoldMarkers: Boolean,
    onShowFoldMarkersChange: (Boolean) -> Unit,
    showDiagnosticDots: Boolean,
    onShowDiagnosticDotsChange: (Boolean) -> Unit,
    showDiffMarkers: Boolean,
    onShowDiffMarkersChange: (Boolean) -> Unit,
    softWrap: Boolean,
    onSoftWrapChange: (Boolean) -> Unit,
    canRenameSymbol: Boolean,
    onRenameSymbol: () -> Unit,
    split: Boolean,
    onSplitChange: (Boolean) -> Unit,
    onComment: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        Icon(imageVector = Icons.Filled.Menu, contentDescription = "Sample options")
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        // Shown only when the active service can actually rename. Every built-in language
        // declines rename, so offering it for them presented a command that did nothing.
        if (canRenameSymbol) {
            SectionLabel("Refactor")
            DropdownMenuItem(
                text = { Text("Rename symbol at cursor") },
                onClick = {
                    expanded = false
                    onRenameSymbol()
                },
            )
        }
        SectionLabel("Keyboard toolbar")
        ToolbarPlacementItem(
            label = "Hover above keyboard",
            target = KeyboardToolbarPlacement.BottomHover,
            current = placement,
            onSelect = {
                onPlacementChange(it)
                expanded = false
            },
        )
        ToolbarPlacementItem(
            label = "Top of editor",
            target = KeyboardToolbarPlacement.Top,
            current = placement,
            onSelect = {
                onPlacementChange(it)
                expanded = false
            },
        )
        ToolbarPlacementItem(
            label = "Bottom of editor",
            target = KeyboardToolbarPlacement.BottomFixed,
            current = placement,
            onSelect = {
                onPlacementChange(it)
                expanded = false
            },
        )
        HorizontalDivider()
        ToolbarPlacementItem(
            label = "Hidden",
            target = KeyboardToolbarPlacement.Hidden,
            current = placement,
            onSelect = {
                onPlacementChange(it)
                expanded = false
            },
        )

        HorizontalDivider()
        SectionLabel("Editor")
        ToggleItem(
            label = "Soft wrap",
            checked = softWrap,
            onChange = onSoftWrapChange,
        )
        ToggleItem(
            label = "Split view",
            checked = split,
            onChange = onSplitChange,
        )
        DropdownMenuItem(
            text = { Text("Comment below the caret's line") },
            onClick = {
                expanded = false
                onComment()
            },
        )

        HorizontalDivider()
        SectionLabel("Gutter")
        ToggleItem(
            label = "Show gutter",
            checked = showGutter,
            onChange = onShowGutterChange,
        )
        ToggleItem(
            label = "Line numbers",
            checked = showLineNumbers,
            enabled = showGutter,
            onChange = onShowLineNumbersChange,
        )
        ToggleItem(
            label = "Fold markers",
            checked = showFoldMarkers,
            enabled = showGutter,
            onChange = onShowFoldMarkersChange,
        )
        ToggleItem(
            label = "Diagnostic dots",
            checked = showDiagnosticDots,
            enabled = showGutter,
            onChange = onShowDiagnosticDotsChange,
        )
        ToggleItem(
            label = "Diff markers",
            checked = showDiffMarkers,
            enabled = showGutter,
            onChange = onShowDiffMarkersChange,
        )
    }
}

@Composable
private fun ToggleItem(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        trailingIcon = {
            if (checked) {
                Icon(imageVector = Icons.Filled.Check, contentDescription = null)
            }
        },
        enabled = enabled,
        onClick = { onChange(!checked) },
    )
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun ToolbarPlacementItem(
    label: String,
    target: KeyboardToolbarPlacement,
    current: KeyboardToolbarPlacement,
    onSelect: (KeyboardToolbarPlacement) -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label) },
        trailingIcon = {
            if (current == target) {
                Icon(imageVector = Icons.Filled.Check, contentDescription = null)
            }
        },
        onClick = { onSelect(target) },
    )
}
