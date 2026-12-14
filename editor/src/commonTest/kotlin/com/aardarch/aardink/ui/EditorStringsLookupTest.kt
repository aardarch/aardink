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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class EditorStringsLookupTest {
    @Test
    fun britishEnglishByTagCaseAndUnderscore() {
        for (tag in listOf("en-GB", "en_gb", "EN-gb", " en-GB ", "en-GB-oxendict", "en-GB-u-ca-gregory")) {
            assertSame(EditorStringsEnGb, EditorStrings.forLanguageTag(tag), tag)
        }
    }

    @Test
    fun theVariantsThatSpellAsBritainDoAreListedNotFallenBackTo() {
        for (tag in listOf("en-AU", "en-NZ", "en-IE", "en-ZA", "EN_au")) {
            assertSame(EditorStringsEnGb, EditorStrings.forLanguageTag(tag), tag)
        }
    }

    @Test
    fun everythingElseIsUsEnglish() {
        for (tag in listOf("en", "en-US", "en-CA", "en-Latn-US", "xx", "", "  ", "-", "zz-ZZ")) {
            assertSame(EditorStrings.Default, EditorStrings.forLanguageTag(tag), "'$tag'")
        }
    }

    @Test
    fun theFallbackDropsOneSubtagAtATime() {
        val asked = mutableListOf<String>()
        assertNull(
            findByLanguageTag<String>("pt_BR-x-Test") {
                asked += it
                null
            },
        )
        assertEquals(listOf("pt-br-x-test", "pt-br-x", "pt-br", "pt"), asked)
        assertEquals("pt", findByLanguageTag("pt-BR-x-test") { it.takeIf { tag -> tag == "pt" } })
    }

    @Test
    fun everyAvailableTagFindsItself() {
        val tags = EditorStrings.availableLanguageTags
        assertTrue("en-US" in tags && "en-GB" in tags, "$tags")
        for (tag in tags) assertSame(editorLanguages.getValue(tag), EditorStrings.forLanguageTag(tag), tag)
    }

    @Test
    fun britishEnglishChangesOnlyTheSpelling() {
        val british = EditorStrings.forLanguageTag("en-GB")
        assertEquals("Colour", british.color)
        assertEquals("Pick colour…", british.pickColor)
        assertEquals("Colour picker", british.colorPickerName)
        assertEquals(EditorStrings.Default.cut, british.cut)
        assertEquals(EditorStrings.Default.referencesCount(2), british.referencesCount(2))
    }
}
