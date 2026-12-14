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
package com.aardarch.aardink.web

import com.aardarch.aardink.ui.EditorStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** 0.15's `locale` option and `registerStrings`: which strings a page's tag gives, and `ariaLabel` over them. */
class WebLocaleTest {
    @Test
    fun `locale is read from the options, and is null without one`() {
        assertNull(AardinkWeb.parseOptions("{}").locale)
        assertEquals("pt-BR", AardinkWeb.parseOptions("""{ "locale": "pt-BR" }""").locale)
        assertNull(AardinkWeb.parseOptions("""{ "locale": null }""").locale)
    }

    @Test
    fun `a locale gives the editor's own language for it`() {
        assertSame(EditorStrings.forLanguageTag("pt-BR"), webStrings("pt-BR", null))
        assertSame(EditorStrings.forLanguageTag("sv"), webStrings("sv-FI", null))
        assertEquals("Colour", webStrings("en_GB", null).color)
    }

    @Test
    fun `no locale, a blank one or one the editor does not have is US English`() {
        assertSame(EditorStrings.Default, webStrings(null, null))
        assertSame(EditorStrings.Default, webStrings("", null))
        assertSame(EditorStrings.Default, webStrings("xx-YY", null))
    }

    @Test
    fun `ariaLabel names the editor in any language, and the rest is the language's`() {
        val portuguese = EditorStrings.forLanguageTag("pt-BR")
        val strings = webStrings("pt-BR", "Consulta")
        assertEquals("Consulta", strings.editorName)
        assertEquals(portuguese.cut, strings.cut)
        assertEquals(portuguese.lineOfLines(3, 12), strings.lineOfLines(3, 12))
        assertEquals(portuguese.problemCount(1, 2), strings.problemCount(1, 2))
        assertEquals(portuguese.referencesCount(0), strings.referencesCount(0))
    }

    @Test
    fun `an ariaLabel with quotes in it is the name as it is`() {
        assertEquals("""The "main" file \ query""", webStrings("sv", """The "main" file \ query""").editorName)
    }

    @Test
    fun `registered strings are shown for their tag and the tags below it, over the editor's language`() {
        val registration = AardinkWeb.registerStrings(
            "pt",
            """{"cut": "Cortar já", "referencesCount": {"one": "{count} uso", "other": "{count} usos"}}""",
        )
        try {
            val portuguese = EditorStrings.forLanguageTag("pt-BR")
            val strings = webStrings("pt-BR", null)
            assertEquals("Cortar já", strings.cut)
            assertEquals(portuguese.copy, strings.copy)
            // The registered tag's rules: 0 is `one` in Portuguese.
            assertEquals("0 uso", strings.referencesCount(0))
            assertEquals("2 usos", strings.referencesCount(2))
            assertEquals("Cortar já", webStrings("PT_br", "Consulta").cut)
            assertEquals("Consulta", webStrings("pt-BR", "Consulta").editorName)
            assertSame(EditorStrings.Default, webStrings(null, null))
            assertSame(EditorStrings.forLanguageTag("sv"), webStrings("sv", null))
        } finally {
            registration.dispose()
        }
        assertSame(EditorStrings.forLanguageTag("pt-BR"), webStrings("pt-BR", null))
    }

    @Test
    fun `a tag the editor has no language for gets the registered strings over US English`() {
        val registration = AardinkWeb.registerStrings(
            "ru",
            """{"referencesCount": {"one": "{count} ссылка", "few": "{count} ссылки", "many": "{count} ссылок"}}""",
        )
        try {
            val strings = webStrings("ru-RU", null)
            assertEquals("21 ссылка", strings.referencesCount(21))
            assertEquals("22 ссылки", strings.referencesCount(22))
            assertEquals("Cut", strings.cut)
        } finally {
            registration.dispose()
        }
    }

    @Test
    fun `the newest registration for a tag wins until it is disposed, and disposing twice does nothing`() {
        val registrations = AardinkWeb.registrations.intValue
        val first = AardinkWeb.registerStrings("sv", """{"cut": "Klipp ut 1"}""")
        val second = AardinkWeb.registerStrings("SV", """{"cut": "Klipp ut 2"}""")
        try {
            assertTrue(AardinkWeb.registrations.intValue > registrations, "open editors are told")
            assertEquals("Klipp ut 2", webStrings("sv", null).cut)
            second.dispose()
            second.dispose()
            assertEquals("Klipp ut 1", webStrings("sv", null).cut)
        } finally {
            first.dispose()
            second.dispose()
        }
        assertSame(EditorStrings.forLanguageTag("sv"), webStrings("sv", null))
    }

    @Test
    fun `strings that are not a JSON object are refused, and nothing is registered`() {
        assertFailsWith<IllegalArgumentException> { AardinkWeb.registerStrings("sv", "[1, 2]") }
        assertFailsWith<IllegalArgumentException> { AardinkWeb.registerStrings("sv", "{\"cut\": ") }
        assertNull(AardinkWeb.registeredStringsFor("sv"))
    }
}
