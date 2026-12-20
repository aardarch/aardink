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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.aardarch.aardink.core.HoverDoc

/**
 * Floating popup showing hover documentation for the token under the cursor.
 *
 * Positioned by the Popup system near the current anchor. The caller dismisses it
 * via [onDismiss] (typically when the cursor moves or a key is pressed). A link in the
 * documentation, clicked or tapped, goes to [onOpenLink] with its target; without one, the
 * default, links show as their text.
 */
@Composable
@Deprecated(
    "The editor shows a hover of its own and does not call this one, which no longer matches it. It is removed in 0.17: copy it if you show one yourself.",
)
public fun HoverDocPopup(
    doc: HoverDoc,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLink: ((target: String) -> Unit)? = null,
) {
    Popup(
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false),
    ) {
        HoverDocCard(doc, modifier, onOpenLink)
    }
}

/** The popup's card: title, content and an optional example. */
@Composable
internal fun HoverDocCard(doc: HoverDoc, modifier: Modifier = Modifier, onOpenLink: ((String) -> Unit)? = null) {
    EditorChromeTheme {
        Surface(
            modifier = modifier
                .widthIn(max = 360.dp)
                .shadow(8.dp, RoundedCornerShape(10.dp))
                .popupSemantics(LocalEditorStrings.current.hoverName),
            shape = RoundedCornerShape(10.dp),
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            border = editorWidgetBorder(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HoverDocBody(doc, dividedTitle = true, onOpenLink)
            }
        }
    }
}

/**
 * [doc] inside a card's column: its title, its content as Markdown and its example. With
 * [dividedTitle] a line sets the title off, for a card that holds nothing else.
 */
@Composable
internal fun HoverDocBody(doc: HoverDoc, dividedTitle: Boolean, onOpenLink: ((String) -> Unit)?) {
    Text(
        text = doc.title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    if (dividedTitle) HorizontalDivider(thickness = 0.5.dp)
    MarkdownDoc(
        text = doc.content,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        onOpenLink = onOpenLink,
    )
    if (doc.example != null) DocCodePanel(doc.example)
}
