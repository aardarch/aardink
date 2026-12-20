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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.aardarch.aardink.core.SignatureHelp

/**
 * Parameter hint popover shown while the cursor sits inside a call's argument list.
 *
 * Placed by the default [Popup] rules, at the top-start of the composable that hosts it. The editor
 * itself shows the same card above the caret. A link in the documentation, clicked or tapped, goes
 * to [onOpenLink] with its target; without one, the default, links show as their text.
 */
@Composable
@Deprecated(
    "The editor shows parameter hints of its own and does not call this one, which no longer matches it. It is removed in 0.17: copy it if you show one yourself.",
)
public fun SignatureHelpPopup(
    help: SignatureHelp,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLink: ((target: String) -> Unit)? = null,
) {
    if (help.signatures.isEmpty()) return
    Popup(
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false),
    ) {
        SignatureHelpCard(help, modifier, onOpenLink)
    }
}

/** The popover's card: the active signature with its parameter highlighted, and its documentation as Markdown. */
@Composable
internal fun SignatureHelpCard(help: SignatureHelp, modifier: Modifier = Modifier, onOpenLink: ((String) -> Unit)? = null) {
    if (help.signatures.isEmpty()) return
    val activeSigIndex = help.activeSignature.coerceIn(0, help.signatures.size - 1)
    val sig = help.signatures[activeSigIndex]
    val activeParamIndex = help.activeParameter.coerceIn(0, (sig.parameters.size - 1).coerceAtLeast(0))
    EditorChromeTheme {
        Surface(
            modifier = modifier
                .widthIn(max = 380.dp)
                .shadow(6.dp, RoundedCornerShape(8.dp))
                .popupSemantics(LocalEditorStrings.current.parameterHintsName),
            shape = RoundedCornerShape(8.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = editorWidgetBorder(),
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                // Annotated signature label highlighting the active parameter
                val primaryColor = MaterialTheme.colorScheme.primary
                val annotatedLabel = buildAnnotatedString {
                    val activeParam = sig.parameters.getOrNull(activeParamIndex)
                    // Prefer the range the provider named: `foo(Int, Int)` repeats its parameter
                    // text, and matching on text would highlight the first Int for both.
                    val highlight = activeParam?.labelRange
                        ?.takeIf { it.first >= 0 && it.last < sig.label.length && !it.isEmpty() }
                        ?: activeParam?.label
                            ?.takeIf { it.isNotEmpty() && sig.label.contains(it) }
                            ?.let { sig.label.indexOf(it).let { start -> start..(start + it.length - 1) } }

                    if (highlight != null) {
                        append(sig.label.take(highlight.first))
                        withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Bold)) {
                            append(sig.label.substring(highlight.first, highlight.last + 1))
                        }
                        append(sig.label.substring(highlight.last + 1))
                    } else {
                        append(sig.label)
                    }
                }

                Text(
                    text = annotatedLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = LocalEditorTypography.current.fontFamily,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                // Parameter documentation if present
                val activeParamDoc = sig.parameters.getOrNull(activeParamIndex)?.documentation ?: sig.documentation
                if (activeParamDoc != null) {
                    MarkdownDoc(
                        text = activeParamDoc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        onOpenLink = onOpenLink,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}
