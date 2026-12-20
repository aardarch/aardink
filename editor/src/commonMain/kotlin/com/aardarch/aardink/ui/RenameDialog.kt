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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Material 3 AlertDialog prompting the user for a new symbol name during rename refactoring.
 */
@Composable
public fun RenameDialog(currentName: String, onConfirm: (newName: String) -> Unit, onDismiss: () -> Unit) {
    val strings = LocalEditorStrings.current
    var newName by remember(currentName) { mutableStateOf(currentName) }

    EditorChromeTheme {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(text = strings.renameTitle) },
            text = {
                Column {
                    Text(
                        text = strings.renamePrompt(currentName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        // The sentence above is a sibling, not this field's name; the label is what a
                        // screen reader announces for the edit box.
                        label = { Text(strings.renameNewNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onConfirm(newName.trim())
                        }
                    },
                    enabled = newName.isNotBlank() && newName != currentName,
                ) {
                    Text(strings.renameConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(strings.cancel)
                }
            },
        )
    }
}
