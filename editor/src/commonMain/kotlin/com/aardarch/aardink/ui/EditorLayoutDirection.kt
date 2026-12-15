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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * The layout direction the host gave, kept while the code below it is laid out left to right: null
 * outside [CodeDirection], where [LocalLayoutDirection] is still the host's.
 */
private val LocalHostLayoutDirection = staticCompositionLocalOf<LayoutDirection?> { null }

/** The direction the host gave the editor: what its chrome follows. */
internal val hostLayoutDirection: LayoutDirection
    @Composable get() = LocalHostLayoutDirection.current ?: LocalLayoutDirection.current

/**
 * Lays out [content] left to right whatever direction the host gave: code is left to right in
 * every locale, its lines, its gutter, its minimap, and the two sides of a diff. Chrome inside it
 * goes back to the host's direction through [ChromeDirection].
 */
@Composable
internal fun CodeDirection(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalHostLayoutDirection provides hostLayoutDirection,
        LocalLayoutDirection provides LayoutDirection.Ltr,
        content = content,
    )
}

/**
 * Lays out [content], chrome (a menu, a popup, a panel), in the direction the host gave the editor:
 * mirrored when it is right to left, even inside [CodeDirection].
 */
@Composable
internal fun ChromeDirection(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides hostLayoutDirection, content = content)
}
