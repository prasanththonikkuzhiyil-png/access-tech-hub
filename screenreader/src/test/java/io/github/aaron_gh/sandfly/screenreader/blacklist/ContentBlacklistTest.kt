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

package io.github.aaron_gh.sandfly.screenreader.blacklist

import android.content.Context
import androidx.preference.PreferenceManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * An entry is added from what the item said when the Functions menu opened, not from what is focused
 * when the menu closes, since the menu takes the app's focus with it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContentBlacklistTest {

  private val context: Context = RuntimeEnvironment.getApplication()
  private val prefs = PreferenceManager.getDefaultSharedPreferences(context)

  @Test
  fun anItemKeptWhenTheMenuOpenedIsAddedAfterItCloses() {
    val focused =
      ContentBlacklist.Focused("com.example.chat", "Double tap and hold to record", "Record")

    val entry = ContentBlacklist.add(prefs, focused, context)

    assertNotNull(entry)
    val kept = ContentBlacklist.read(prefs)
    assertEquals(1, kept.size)
    assertEquals("com.example.chat", kept[0].app)
    assertEquals("Double tap and hold to record", kept[0].match)
    assertTrue(kept[0].isHint)
  }

  @Test
  fun anItemWithNoHintIsRememberedAsItsOwnText() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Record")

    val entry = ContentBlacklist.add(prefs, focused, context)

    assertNotNull(entry)
    val kept = ContentBlacklist.read(prefs)
    assertEquals("Record", kept[0].match)
    assertFalse(kept[0].isHint)
  }

  @Test
  fun anItemThatSaidNothingAddsNothing() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, null)

    assertNull(ContentBlacklist.add(prefs, focused, context))
    assertEquals(0, ContentBlacklist.read(prefs).size)
  }

  @Test
  fun nothingFocusedAddsNothing() {
    assertNull(ContentBlacklist.add(prefs, ContentBlacklist.focusedItem(null), context))
    assertEquals(0, ContentBlacklist.read(prefs).size)
  }
}
