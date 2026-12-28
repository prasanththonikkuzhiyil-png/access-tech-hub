/*
 * Copyright 2026 SandFly contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package io.github.aaron_gh.sandfly.screenreader.keyboard.words

import java.util.Locale

/**
 * The languages of the SandFly keyboard's word lists, from TapType and FrequencyWords: the
 * word list file in `assets/word_lists`, letters typed for others that the keyboard may lack,
 * and words always written with a capital.
 *
 * Five of them, Kannada, Marathi, Assamese, Nepali and Sinhala, have a spell-check dictionary
 * (SpellDictionaries) and no word list yet: their dictionaries check spelling, and suggestions and
 * auto-correct still need a word list.
 */
enum class WordLanguage(
  /** Stable identifier, stored in settings and the name of the word list file. */
  val code: String,
  private val localeTag: String,
  /** The name of the language in that language. */
  val displayName: String,
  /** The key layout used where the keyboard's own can't be read. */
  val defaultLayout: KeyLayout,
  /**
   * Letters that a search tries in place of a typed one at a small cost, so that words with letters
   * the keyboard lacks are found: typed 'a' also matches 'á'.
   */
  val variants: Map<Char, List<Char>> = emptyMap(),
  /** Lowercase words always written with a capital, with or without a suffix after '. */
  private val capitalizedWords: Set<String> = emptySet(),
) {
  EN_US("en_us", "en-US", "English (US)", KeyLayout.QWERTY, capitalizedWords = setOf("i")),
  EN_GB("en_gb", "en-GB", "English (UK)", KeyLayout.QWERTY, capitalizedWords = setOf("i")),
  BN("bn", "bn-IN", "বাংলা", KeyLayout.QWERTY),
  HI("hi", "hi-IN", "हिन्दी", KeyLayout.QWERTY),
  ML("ml", "ml-IN", "മലയാളം", KeyLayout.QWERTY),
  TA("ta", "ta-IN", "தமிழ்", KeyLayout.QWERTY),
  TE("te", "te-IN", "తెలుగు", KeyLayout.QWERTY),
  // With a dictionary and no word list yet.
  KN("kn", "kn-IN", "ಕನ್ನಡ", KeyLayout.QWERTY),
  MR("mr", "mr-IN", "मराठी", KeyLayout.QWERTY),
  AS("as", "as-IN", "অসমীয়া", KeyLayout.QWERTY),
  NE("ne", "ne-NP", "नेपाली", KeyLayout.QWERTY),
  SI("si", "si-LK", "සිංහල", KeyLayout.QWERTY);

  val locale: Locale
    get() = Locale.forLanguageTag(localeTag)

  /** The name of the word list file in the word list assets. */
  val fileName: String
    get() = "$code.txt"

  fun lowercase(text: String): String = text.lowercase(locale)

  fun uppercase(text: String): String = text.uppercase(locale)

  /** [word] with its first letter a capital, by this language's rules. */
  fun capitalize(word: String): String = word.replaceFirstChar { it.titlecase(locale) }

  /** [word], in lowercase, with the capital it is always written with, or null if it has none. */
  fun fixedCapitalization(word: String): String? {
    if (word.substringBefore('\'') !in capitalizedWords) return null
    return capitalize(word)
  }

  companion object {
    /**
     * The language for [locale]: the same language and country, else the first of the language, or
     * null where there is no word list for it.
     */
    fun forLocale(locale: Locale): WordLanguage? {
      if (locale.language.isEmpty()) return null
      return entries.firstOrNull {
        it.locale.language == locale.language && it.locale.country == locale.country
      } ?: entries.firstOrNull { it.locale.language == locale.language }
    }

    fun fromCode(code: String?): WordLanguage? = entries.firstOrNull { it.code == code }
  }
}
