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

/**
 * Stable `testTag` values for the editor's own UI tests.
 *
 * `internal`, so they are not part of the published API and hosts cannot depend on them. They
 * exist because matching on rendered text is too brittle for a code editor, where the text under
 * test is arbitrary user content.
 */
internal object EditorTestTags {
    const val FIND_PANEL = "aardink.find"

    /** The find panel's search field. */
    const val FIND_FIELD = "aardink.find.query"

    /** The find panel's replace field. */
    const val REPLACE_PREVIEW = "aardink_replace_preview"
    const val REPLACE_FIELD = "aardink.find.replacement"
    const val REPLACE_BUTTON = "aardink.find.replace"
    const val REPLACE_ALL_BUTTON = "aardink.find.replaceAll"
    const val GUTTER = "aardink.gutter"

    /** The text area of the editor's own renderer. */
    const val EDITOR = "aardink.editor"

    /** A touch selection handle of the editor's own renderer; the name of the handle follows. */
    const val HANDLE = "aardink.handle."

    /** The completion list at the caret (desktop and the web). */
    const val COMPLETION_LIST = "aardink.completionList"

    /** The pane beside the completion list, about the selected item. */
    const val COMPLETION_DETAIL = "aardink.completionDetail"

    /** The menu over a touch selection. */
    const val TOUCH_MENU = "aardink.touchMenu"

    /** The references list at the caret (Shift+F12). */
    const val REFERENCES = "aardink.references"

    /** The Go to Symbol picker (Ctrl+Shift+O), and its filter field. */
    const val SYMBOL_PICKER = "aardink.symbolPicker"
    const val SYMBOL_PICKER_FIELD = "aardink.symbolPicker.query"

    /** The command palette (F1), and its filter field. */
    const val COMMAND_PALETTE = "aardink.commandPalette"
    const val COMMAND_PALETTE_FIELD = "aardink.commandPalette.query"

    /** The draggable divider between the two sides of a diff editor. */
    const val DIFF_DIVIDER = "aardink.diffDivider"

    /** The breadcrumbs row. */
    const val BREADCRUMBS = "aardink.breadcrumbs"

    /** The colour picker, and its hex field. */
    const val COLOR_PICKER = "aardink.colorPicker"
    const val COLOR_PICKER_HEX = "aardink.colorPicker.hex"

    /** The screen-reader mode's live region. */
    const val ANNOUNCEMENTS = "aardink.announcements"

    /** What a read-only editor says at the caret when it refuses an edit. */
    const val READ_ONLY_MESSAGE = "aardink.readOnlyMessage"

    /** The accessible diff viewer. */
    const val DIFF_VIEWER = "aardink.diffViewer"
}
