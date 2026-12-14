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
 * CLDR's plural categories. A language uses some of them, always [Other] among them: English has
 * [One] and [Other], Russian [One], [Few], [Many] and [Other], Arabic all six.
 */
internal enum class PluralCategory {
    Zero,
    One,
    Two,
    Few,
    Many,
    Other,
    ;

    /** The category's name as CLDR and the JSON form of the table write it: `one`, `few`. */
    val key: String get() = name.lowercase()
}

/** Which [PluralCategory] a count takes in one language. */
internal typealias PluralRule = (count: Int) -> PluralCategory

/** One for 1: English, Swedish, German and most of northern Europe. */
private val oneForOne: PluralRule = { n -> if (n == 1) PluralCategory.One else PluralCategory.Other }

/** One for 1, and many for a whole number of millions: Spanish, Italian, European Portuguese, Catalan. */
private val oneForOneManyForMillions: PluralRule = { n ->
    when {
        n == 1 -> PluralCategory.One
        n != 0 && n % 1_000_000 == 0 -> PluralCategory.Many
        else -> PluralCategory.Other
    }
}

/** One for 0 and 1, and many for a whole number of millions: French, Brazilian Portuguese. */
private val oneForZeroAndOne: PluralRule = { n ->
    when {
        n == 0 || n == 1 -> PluralCategory.One
        n % 1_000_000 == 0 -> PluralCategory.Many
        else -> PluralCategory.Other
    }
}

/** Russian and Ukrainian: 1, 21, 31 one; 2 to 4, 22 to 24 few; the rest of the whole numbers many. */
private val eastSlavic: PluralRule = { n ->
    val tens = n % 100
    when {
        n % 10 == 1 && tens != 11 -> PluralCategory.One
        n % 10 in 2..4 && tens !in 12..14 -> PluralCategory.Few
        else -> PluralCategory.Many
    }
}

/** Polish: 1 one; 2 to 4, 22 to 24 few, but not 12 to 14; the rest many. */
private val polish: PluralRule = { n ->
    val tens = n % 100
    when {
        n == 1 -> PluralCategory.One
        n % 10 in 2..4 && tens !in 12..14 -> PluralCategory.Few
        else -> PluralCategory.Many
    }
}

/** Czech and Slovak: 1 one, 2 to 4 few, the rest of the whole numbers other (their many is for fractions). */
private val westSlavic: PluralRule = { n ->
    when (n) {
        1 -> PluralCategory.One
        in 2..4 -> PluralCategory.Few
        else -> PluralCategory.Other
    }
}

/** Arabic: 0 zero, 1 one, 2 two, 3 to 10 few, 11 to 99 many, by the last two digits; the rest other. */
private val arabic: PluralRule = { n ->
    val tens = n % 100
    when {
        n == 0 -> PluralCategory.Zero
        n == 1 -> PluralCategory.One
        n == 2 -> PluralCategory.Two
        tens in 3..10 -> PluralCategory.Few
        tens in 11..99 -> PluralCategory.Many
        else -> PluralCategory.Other
    }
}

/** Japanese, Chinese, Korean and others with one form: always other. */
private val onlyOther: PluralRule = { PluralCategory.Other }

/**
 * The rules the editor has, by lower-case language tag: those of the languages it ships and those
 * the guide (`docs/I18N.md`) names, from CLDR's plural rules for whole numbers. `pt` is Brazil's;
 * Portugal's is `pt-pt`.
 */
private val pluralRules: Map<String, PluralRule> by lazy {
    buildMap {
        for (tag in listOf("en", "sv", "de", "nl", "da", "nb", "nn", "no", "fi", "et", "el", "hu", "tr", "bg")) put(tag, oneForOne)
        for (tag in listOf("es", "it", "ca", "pt-pt")) put(tag, oneForOneManyForMillions)
        for (tag in listOf("pt", "fr")) put(tag, oneForZeroAndOne)
        for (tag in listOf("ru", "uk")) put(tag, eastSlavic)
        put("pl", polish)
        for (tag in listOf("cs", "sk")) put(tag, westSlavic)
        put("ar", arabic)
        for (tag in listOf("ja", "zh", "ko", "id", "th", "vi")) put(tag, onlyOther)
    }
}

/**
 * The plural rule for a language [tag], by [findByLanguageTag]'s fallback (`ru-RU`, then `ru`), or
 * null when the editor has none for it. Counts are whole and not negative; a negative one is read
 * as its absolute value.
 */
internal fun pluralRuleFor(tag: String): PluralRule? = findByLanguageTag(tag) { pluralRules[it] }?.let { rule ->
    { count -> rule(if (count < 0) -count else count) }
}
