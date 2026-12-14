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
 * The languages the editor has, by the tags [EditorStrings.forLanguageTag] answers for, in the
 * case BCP 47 writes them. A tag that is not here is looked up by its parents ([findByLanguageTag]),
 * so `pt` covers `pt-BR` only because both are listed, and `en-AU` is British only because it is
 * listed: by fallback alone it would be `en`, US English.
 */
internal val editorLanguages: Map<String, EditorStrings> by lazy {
    linkedMapOf(
        "en" to EditorStrings.Default,
        "en-US" to EditorStrings.Default,
        "en-GB" to EditorStringsEnGb,
        "en-AU" to EditorStringsEnGb,
        "en-IE" to EditorStringsEnGb,
        "en-NZ" to EditorStringsEnGb,
        "en-ZA" to EditorStringsEnGb,
        "pt" to EditorStringsPtBr,
        "pt-BR" to EditorStringsPtBr,
        "sv" to EditorStringsSv,
    )
}

/** [editorLanguages] by lower-case tag, for [findByLanguageTag]. */
private val editorLanguagesByKey: Map<String, EditorStrings> by lazy { editorLanguages.mapKeys { it.key.lowercase() } }

/** The table for [tag], by [findByLanguageTag]'s fallback, or null when no language of the editor's is near it. */
internal fun editorLanguageFor(tag: String): EditorStrings? = findByLanguageTag(tag) { editorLanguagesByKey[it] }

/**
 * BCP 47's lookup: [find] is asked for [tag], then for the tag without its last subtag, and so on
 * (`en-gb-oxendict`, `en-gb`, `en`), until it answers. The tag is trimmed and lower-cased and `_` is
 * read as `-`, so `en_GB` is `en-gb`; [find] is always asked in lower case. Null when nothing answers.
 */
internal fun <T : Any> findByLanguageTag(tag: String, find: (String) -> T?): T? {
    var candidate = tag.trim().replace('_', '-').lowercase()
    while (candidate.isNotEmpty()) {
        find(candidate)?.let { return it }
        val dash = candidate.lastIndexOf('-')
        if (dash < 0) return null
        candidate = candidate.substring(0, dash)
    }
    return null
}
