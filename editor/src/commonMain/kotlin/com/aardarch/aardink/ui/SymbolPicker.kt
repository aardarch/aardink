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
package com.aardarch.aardink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.aardarch.aardink.core.CompletionFilter
import com.aardarch.aardink.core.DocumentSymbol
import com.aardarch.aardink.core.flattenSymbols

/** One row of the symbol picker: a symbol and how deep it is in the tree. */
internal class SymbolRow(val symbol: DocumentSymbol, val depth: Int)

/**
 * The rows the picker shows for [query]: every symbol, depth first, while the query is empty;
 * otherwise those whose name has the query's characters in order from a word start, as the
 * completion list matches, flat.
 */
internal fun symbolRows(symbols: List<DocumentSymbol>, query: String): List<SymbolRow> {
    val all = flattenSymbols(symbols)
    if (query.isBlank()) return all.map { (symbol, depth) -> SymbolRow(symbol, depth) }
    val typed = query.trim()
    return all.filter { (symbol, _) -> CompletionFilter.matches(typed, symbol.name) }.map { (symbol, _) -> SymbolRow(symbol, 0) }
}

/**
 * Go to Symbol (Ctrl/Cmd+Shift+O), as VS Code's: a [PickerCard] of the document's [symbols],
 * filtered by name.
 */
@Composable
internal fun SymbolPickerCard(
    symbols: List<DocumentSymbol>,
    onPick: (DocumentSymbol) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalEditorStrings.current
    PickerCard(
        source = symbols,
        filter = { query -> symbolRows(symbols, query) },
        placeholder = strings.goToSymbolPlaceholder,
        emptyText = if (symbols.isEmpty()) strings.noSymbols else strings.noMatchingSymbols,
        onPick = { onPick(it.symbol) },
        onDismiss = onDismiss,
        fieldTag = EditorTestTags.SYMBOL_PICKER_FIELD,
        modifier = modifier.testTag(EditorTestTags.SYMBOL_PICKER),
        indent = { (12 * it.depth).dp },
        text = { it.symbol.name },
        detail = { it.symbol.detail ?: strings.symbolKindLabel(it.symbol.kind) },
    )
}

/**
 * The breadcrumbs row ([EditorOptions.breadcrumbs]): the symbols the caret is in, outermost first,
 * separated by `›`. A tap on one picks it ([onPick]). It scrolls sideways when the path is long.
 */
@Composable
internal fun EditorBreadcrumbs(path: List<DocumentSymbol>, onPick: (DocumentSymbol) -> Unit, modifier: Modifier = Modifier) {
    EditorChromeTheme {
        Row(
            modifier = modifier
                .background(MaterialTheme.colorScheme.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .testTag(EditorTestTags.BREADCRUMBS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (path.isEmpty()) {
                Text(text = " ", style = MaterialTheme.typography.labelMedium)
            }
            path.forEachIndexed { index, symbol ->
                if (index > 0) {
                    Text(text = "›", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = symbol.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (index ==
                        path.lastIndex
                    ) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    modifier = Modifier.clickable { onPick(symbol) }.padding(horizontal = 2.dp, vertical = 2.dp),
                )
            }
        }
    }
}
