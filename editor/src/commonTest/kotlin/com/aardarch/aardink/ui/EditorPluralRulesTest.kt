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

import com.aardarch.aardink.ui.PluralCategory.Few
import com.aardarch.aardink.ui.PluralCategory.Many
import com.aardarch.aardink.ui.PluralCategory.One
import com.aardarch.aardink.ui.PluralCategory.Other
import com.aardarch.aardink.ui.PluralCategory.Two
import com.aardarch.aardink.ui.PluralCategory.Zero
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** CLDR's examples for whole numbers, language by language. */
class EditorPluralRulesTest {
    private fun assertCategories(tag: String, expected: Map<PluralCategory, List<Int>>) {
        val rule = assertNotNull(pluralRuleFor(tag), "$tag has rules")
        for ((category, counts) in expected) {
            for (count in counts) assertEquals(category, rule(count), "$tag: $count")
        }
    }

    @Test
    fun english() = assertCategories("en", mapOf(One to listOf(1), Other to listOf(0, 2, 11, 21, 100, 1_000_000)))

    @Test
    fun swedish() = assertCategories("sv-SE", mapOf(One to listOf(1), Other to listOf(0, 2, 21)))

    @Test
    fun brazilianPortuguese() = assertCategories(
        "pt-BR",
        mapOf(One to listOf(0, 1), Many to listOf(1_000_000, 2_000_000), Other to listOf(2, 3, 21, 100, 1_000_001)),
    )

    @Test
    fun europeanPortuguese() = assertCategories(
        "pt_PT",
        mapOf(One to listOf(1), Many to listOf(1_000_000), Other to listOf(0, 2, 21)),
    )

    @Test
    fun french() = assertCategories("fr-CA", mapOf(One to listOf(0, 1), Many to listOf(1_000_000), Other to listOf(2, 17, 100)))

    @Test
    fun russian() = assertCategories(
        "ru-RU",
        mapOf(
            One to listOf(1, 21, 31, 101, 1001),
            Few to listOf(2, 3, 4, 22, 23, 24, 102),
            Many to listOf(0, 5, 11, 12, 13, 14, 19, 20, 100, 111, 112),
        ),
    )

    @Test
    fun ukrainian() = assertCategories("uk", mapOf(One to listOf(1, 21), Few to listOf(2, 24), Many to listOf(0, 11, 25)))

    @Test
    fun polish() = assertCategories(
        "pl",
        mapOf(One to listOf(1), Few to listOf(2, 3, 4, 22, 23, 24, 102), Many to listOf(0, 5, 11, 12, 13, 14, 21, 25, 112)),
    )

    @Test
    fun czech() = assertCategories("cs", mapOf(One to listOf(1), Few to listOf(2, 3, 4), Other to listOf(0, 5, 21, 22)))

    @Test
    fun arabic() = assertCategories(
        "ar-EG",
        mapOf(
            Zero to listOf(0),
            One to listOf(1),
            Two to listOf(2),
            Few to listOf(3, 10, 103, 110),
            Many to listOf(11, 26, 99, 111, 1011),
            Other to listOf(100, 101, 102, 200, 1000),
        ),
    )

    @Test
    fun japaneseHasOneForm() = assertCategories("ja", mapOf(Other to listOf(0, 1, 2, 100)))

    @Test
    fun aNegativeCountIsItsAbsoluteValue() = assertCategories("ru", mapOf(One to listOf(-1, -21), Few to listOf(-2)))

    @Test
    fun aLanguageWithoutRulesHasNone() {
        assertNull(pluralRuleFor("xx"))
        assertNull(pluralRuleFor(""))
    }

    @Test
    fun theCategoriesKeysAreCldrs() {
        assertEquals(listOf("zero", "one", "two", "few", "many", "other"), PluralCategory.entries.map { it.key })
    }
}
