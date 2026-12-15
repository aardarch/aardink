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

import com.aardarch.aardink.core.DiagnosticSeverity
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
    fun brazilianPortugueseForPtAndItsRegions() {
        for (tag in listOf("pt", "pt-BR", "pt_br", "PT-br-x-test", "pt-PT", "pt-AO")) {
            assertSame(EditorStringsPtBr, EditorStrings.forLanguageTag(tag), tag)
        }
    }

    @Test
    fun brazilianPortugueseCountsZeroAndOneAsOne() {
        val pt = EditorStrings.forLanguageTag("pt-BR")
        assertEquals("1 referência", pt.referencesCount(1))
        assertEquals("0 referência", pt.referencesCount(0))
        assertEquals("2 referências", pt.referencesCount(2))
        assertEquals("Nenhum problema", pt.problemCount(0, 0))
        assertEquals("1 erro, 2 avisos", pt.problemCount(1, 2))
        assertEquals("erro: x", pt.problemOnLine(DiagnosticSeverity.Error, "x"))
        assertEquals("mais 1 linha excluída", pt.diffMoreDeletedLines(1))
        assertEquals("Linha 4 de 10", pt.lineOfLines(4, 10))
    }

    @Test
    fun swedishForSvAndItsRegions() {
        for (tag in listOf("sv", "sv-SE", "sv_FI", "SV")) assertSame(EditorStringsSv, EditorStrings.forLanguageTag(tag), tag)
        val sv = EditorStrings.forLanguageTag("sv-SE")
        assertEquals("1 referens", sv.referencesCount(1))
        assertEquals("0 referenser", sv.referencesCount(0))
        assertEquals("2 fel, 1 varning", sv.problemCount(2, 1))
        assertEquals("fel: x", sv.problemOnLine(DiagnosticSeverity.Error, "x"))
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
