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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A field and the list it filters: Go to Symbol and the command palette. [filter] gives the rows for
 * what was typed, asked again when [source] changes. Up and Down move the selected row, Enter or a
 * click picks it ([onPick]), Escape closes ([onDismiss]). It takes the focus while it is up. A row
 * shows its [text] and, fainter, its [detail]: after the text, or at the end with [detailAtEnd].
 */
@Composable
internal fun <T> PickerCard(
    source: Any,
    filter: (query: String) -> List<T>,
    placeholder: String,
    emptyText: String,
    onPick: (T) -> Unit,
    onDismiss: () -> Unit,
    fieldTag: String,
    text: (T) -> String,
    detail: (T) -> String?,
    modifier: Modifier = Modifier,
    indent: (T) -> Dp = { 0.dp },
    detailAtEnd: Boolean = false,
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableIntStateOf(0) }
    val rows = remember(source, query) { filter(query) }
    val listState = rememberLazyListState()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(selected, rows) {
        if (selected in rows.indices && listState.layoutInfo.visibleItemsInfo.none { it.index == selected && it.offset >= 0 }) {
            listState.scrollToItem(selected)
        }
    }
    EditorChromeTheme {
        Surface(
            modifier = modifier
                .widthIn(min = 260.dp, max = 520.dp)
                .heightIn(max = 320.dp)
                .shadow(8.dp, RoundedCornerShape(8.dp))
                .popupSemantics(placeholder, dialog = true),
            shape = RoundedCornerShape(8.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = editorWidgetBorder(),
        ) {
            Column {
                // Deprecated in favour of the TextFieldState overload, but every other field in the editor (find,
                // rename, go to line) uses this implementation: a second one costs the web bundle about 63 KB
                // gzipped. The fields move together (docs/AARDINK_ROADMAP.md §9.6).
                @Suppress("DEPRECATION")
                BasicTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        selected = 0
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .focusRequester(focus)
                        .testTag(fieldTag)
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionDown -> true.also { if (rows.isNotEmpty()) selected = (selected + 1) % rows.size }
                                Key.DirectionUp -> true.also { if (rows.isNotEmpty()) selected = (selected - 1 + rows.size) % rows.size }
                                Key.Enter, Key.NumPadEnter -> true.also { rows.getOrNull(selected)?.let(onPick) }
                                Key.Escape -> true.also { onDismiss() }
                                else -> false
                            }
                        },
                    decorationBox = { field ->
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        field()
                    },
                )
                HorizontalDivider()
                if (rows.isEmpty()) {
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                LazyColumn(state = listState, modifier = Modifier.listSemantics(rows.size)) {
                    itemsIndexed(rows) { index, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (index == selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                .listRowSemantics(index, index == selected)
                                .clickable { onPick(row) }
                                .padding(start = 8.dp + indent(row), end = 8.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = text(row),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (detailAtEnd) Modifier.weight(1f) else Modifier,
                            )
                            detail(row)?.let { shown ->
                                Text(
                                    text = shown,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
