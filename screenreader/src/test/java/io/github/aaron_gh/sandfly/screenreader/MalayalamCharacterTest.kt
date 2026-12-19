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

package io.github.aaron_gh.sandfly.screenreader

import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import io.github.aaron_gh.sandfly.utils.input.GranularityIterator
import java.text.BreakIterator
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The characters Malayalam is read by, by the reading control and by the commands that move by
 * character: a joined letter, such as ക്ഷ or ന്ത, is one character and is never cut in two.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MalayalamCharacterTest {

  // ക ് ഷ േ ത ് ര ം
  private val kshethram = "\u0D15\u0D4D\u0D37\u0D47\u0D24\u0D4D\u0D30\u0D02"

  // ക്ഷേ and ത്രം
  private val kshe = "\u0D15\u0D4D\u0D37\u0D47"
  private val thram = "\u0D24\u0D4D\u0D30\u0D02"

  private fun moved(text: String): List<String> {
    val pieces = mutableListOf<String>()
    var cursor = 0
    while (cursor < text.length) {
      val range =
        FrameworkTextSegments.move(
          text,
          AccessibilityNodeInfoCompat.MOVEMENT_GRANULARITY_CHARACTER,
          /* forward= */ true,
          cursor,
          Locale.getDefault(),
        ) ?: break
      pieces += text.substring(range[0], range[1])
      cursor = range[1]
    }
    return pieces
  }

  private fun iterated(text: String): List<String> {
    val iterator =
      GranularityIterator.getIteratorForGranularity(
        text,
        AccessibilityNodeInfoCompat.MOVEMENT_GRANULARITY_CHARACTER,
      )!!
    val pieces = mutableListOf<String>()
    var cursor = 0
    while (cursor < text.length) {
      val range = iterator.following(cursor) ?: break
      pieces += text.substring(range[0], range[1])
      cursor = range[1]
    }
    return pieces
  }

  /** The characters the system's break iterator cuts [text] into. */
  private fun platform(text: String): List<String> {
    val characters = BreakIterator.getCharacterInstance(Locale.getDefault())
    characters.setText(text)
    val pieces = mutableListOf<String>()
    var start = characters.first()
    var end = characters.next()
    while (end != BreakIterator.DONE) {
      pieces += text.substring(start, end)
      start = end
      end = characters.next()
    }
    return pieces
  }

  @Test
  fun aJoinedLetterIsOneCharacter() {
    // The system cuts this in two before Android 11: ക് and ഷേ.
    assertEquals(listOf(kshe, thram), moved(kshethram))
    assertEquals(listOf(kshe, thram), iterated(kshethram))
  }

  @Test
  fun aJoinerKeepsAJoinedLetterAndAChilluWhole() {
    // ക്ഷ, and then ത.
    assertEquals(listOf("\u0D15\u0D4D\u200D\u0D37", "\u0D24"), moved("\u0D15\u0D4D\u200D\u0D37\u0D24"))
    // ന്‍: ന, ്, a zero width joiner.
    assertEquals(listOf("\u0D28\u0D4D\u200D"), moved("\u0D28\u0D4D\u200D"))
  }

  @Test
  fun aNonJoinerEndsTheCharacter() {
    // ക്‌: ക, ്, a zero width non-joiner, and then ത on its own.
    assertEquals(
      listOf("\u0D15\u0D4D\u200C", "\u0D24"),
      moved("\u0D15\u0D4D\u200C\u0D24"),
    )
  }

  @Test
  fun theLettersOfAWordComeOneByOne() {
    // വാഴച്ചെടി: വാ, ഴ, ച്ചെ, ടി, with ച, the virama, the second ച and the vowel sign in one piece.
    val word = "\u0D35\u0D3E\u0D34\u0D1A\u0D4D\u0D1A\u0D46\u0D1F\u0D3F"
    assertEquals(
      listOf("\u0D35\u0D3E", "\u0D34", "\u0D1A\u0D4D\u0D1A\u0D46", "\u0D1F\u0D3F"),
      moved(word),
    )
    assertEquals(moved(word), iterated(word))
    // ഒടിഞ്ഞു: ഒ, ടി, ഞ്ഞു.
    assertEquals(
      listOf("\u0D12", "\u0D1F\u0D3F", "\u0D1E\u0D4D\u0D1E\u0D41"),
      moved("\u0D12\u0D1F\u0D3F\u0D1E\u0D4D\u0D1E\u0D41"),
    )
    // പോകാൻ: പോ, കാ, ൻ, the chillu a character of its own.
    assertEquals(
      listOf("\u0D2A\u0D4B", "\u0D15\u0D3E", "\u0D7B"),
      moved("\u0D2A\u0D4B\u0D15\u0D3E\u0D7B"),
    )
  }

  @Test
  fun tamilAndDevanagariKeepTheSystemsCharacters() {
    for (text in listOf("\u0915\u094D\u0937\u0947\u0924\u094D\u0930", "\u0B9A\u0BC6\u0BA9\u0BCD\u0BA9\u0BC8")) {
      assertEquals(text, platform(text), moved(text))
      assertEquals(text, platform(text), iterated(text))
    }
  }

  @Test
  fun aWordIsStillCutByTheSystemsWordRules() {
    val text = "$kshethram \u0D28\u0D32\u0D4D\u0D32"
    val iterator =
      GranularityIterator.getIteratorForGranularity(
        text,
        AccessibilityNodeInfoCompat.MOVEMENT_GRANULARITY_WORD,
      )!!
    val range = iterator.following(0)!!
    val words = BreakIterator.getWordInstance(Locale.getDefault())
    words.setText(text)
    val start = words.first()
    val end = words.next()
    assertEquals(listOf(start, end), range.toList())
  }
}
