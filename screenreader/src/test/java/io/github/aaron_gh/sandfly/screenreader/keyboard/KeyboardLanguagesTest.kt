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
package io.github.aaron_gh.sandfly.screenreader.keyboard

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.keyboard.words.WordLanguage
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The Keyboard languages setting and switching between its languages. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KeyboardLanguagesTest {
  private lateinit var context: Context
  private lateinit var prefs: SharedPreferences

  @Before
  fun setUp() {
    context = RuntimeEnvironment.getApplication()
    prefs = SharedPreferencesUtils.getSharedPreferences(context)
    prefs.edit { clear() }
  }

  private fun choose(vararg codes: String) {
    prefs.edit {
      putStringSet(context.getString(R.string.pref_sandfly_keyboard_languages_key), codes.toSet())
    }
  }

  private fun setWordList(code: String) {
    prefs.edit {
      putString(context.getString(R.string.pref_sandfly_keyboard_word_language_key), code)
    }
  }

  private fun wordList(): WordLanguage? = SpellingSettings.wordListLanguage(context, prefs)

  @Test
  fun step_goesForwardAndWraps() {
    val chosen = listOf(WordLanguage.EN_US, WordLanguage.HI, WordLanguage.TA)
    assertEquals(WordLanguage.HI, KeyboardLanguages.step(chosen, WordLanguage.EN_US, next = true))
    assertEquals(WordLanguage.TA, KeyboardLanguages.step(chosen, WordLanguage.HI, next = true))
    assertEquals(WordLanguage.EN_US, KeyboardLanguages.step(chosen, WordLanguage.TA, next = true))
  }

  @Test
  fun step_goesBackAndWraps() {
    val chosen = listOf(WordLanguage.EN_US, WordLanguage.HI, WordLanguage.TA)
    assertEquals(WordLanguage.TA, KeyboardLanguages.step(chosen, WordLanguage.EN_US, next = false))
    assertEquals(WordLanguage.EN_US, KeyboardLanguages.step(chosen, WordLanguage.HI, next = false))
  }

  @Test
  fun step_fromALanguageNotChosen_startsAtAnEnd() {
    val chosen = listOf(WordLanguage.EN_US, WordLanguage.HI)
    assertEquals(WordLanguage.EN_US, KeyboardLanguages.step(chosen, WordLanguage.BN, next = true))
    assertEquals(WordLanguage.HI, KeyboardLanguages.step(chosen, WordLanguage.BN, next = false))
    assertEquals(WordLanguage.EN_US, KeyboardLanguages.step(chosen, null, next = true))
  }

  @Test
  fun step_withFewerThanTwo_isNull() {
    assertNull(KeyboardLanguages.step(emptyList(), WordLanguage.EN_US, next = true))
    assertNull(KeyboardLanguages.step(listOf(WordLanguage.HI), WordLanguage.EN_US, next = true))
    assertNull(KeyboardLanguages.step(listOf(WordLanguage.HI), WordLanguage.HI, next = false))
  }

  @Test
  fun chosen_inTheOrderOfTheList_withoutUnknownCodes() {
    assertEquals(
      listOf(WordLanguage.EN_US, WordLanguage.BN, WordLanguage.HI),
      KeyboardLanguages.chosen(setOf("hi", "xx", "bn", "en_us")),
    )
    assertEquals(emptyList<WordLanguage>(), KeyboardLanguages.chosen(null))
  }

  @Test
  fun switches_onlyWithTwoOrMore() {
    assertFalse(KeyboardLanguages.switches(context, prefs))
    choose("hi")
    assertFalse(KeyboardLanguages.switches(context, prefs))
    choose("hi", "en_us")
    assertTrue(KeyboardLanguages.switches(context, prefs))
  }

  @Test
  fun switchLanguage_setsTheWordListLanguage() {
    choose("en_us", "hi")
    setWordList("en_us")
    assertEquals(WordLanguage.HI, KeyboardLanguages.switchLanguage(context, prefs, next = true))
    assertEquals(WordLanguage.HI, wordList())
    assertEquals(WordLanguage.EN_US, KeyboardLanguages.switchLanguage(context, prefs, next = true))
    assertEquals(WordLanguage.EN_US, wordList())
    assertEquals(WordLanguage.HI, KeyboardLanguages.switchLanguage(context, prefs, next = false))
    assertEquals(WordLanguage.HI, wordList())
  }

  @Test
  fun switchLanguage_spellCheckerFollowsUnlessSetApart() {
    choose("en_us", "hi")
    setWordList("en_us")
    KeyboardLanguages.switchLanguage(context, prefs, next = true)
    assertEquals(WordLanguage.HI, SpellingSettings.language(context, prefs))
    prefs.edit {
      putString(context.getString(R.string.pref_sandfly_keyboard_spell_language_key), "en_gb")
    }
    KeyboardLanguages.switchLanguage(context, prefs, next = true)
    assertEquals(WordLanguage.EN_US, wordList())
    assertEquals(WordLanguage.EN_GB, SpellingSettings.language(context, prefs))
  }

  @Test
  fun switchLanguage_withOneLanguage_changesNothing() {
    choose("hi")
    setWordList("en_us")
    assertNull(KeyboardLanguages.switchLanguage(context, prefs, next = true))
    assertEquals(WordLanguage.EN_US, wordList())
  }
}
