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

package io.github.aaron_gh.sandfly.screenreader.favorites

import android.content.Context
import io.github.aaron_gh.sandfly.utils.Favorites
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Checks what Favorites keeps, and in which order. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FavoritesTest {

  private val context: Context = RuntimeEnvironment.getApplication()

  @Before
  fun clear() {
    SharedPreferencesUtils.getSharedPreferences(context).edit().remove(Favorites.KEY).commit()
  }

  @Test
  fun favoritesAreKeptNewestFirstAndOnce() {
    assertTrue(Favorites.add(context, "one"))
    assertTrue(Favorites.add(context, "two"))
    assertEquals(listOf("two", "one"), Favorites.entries(context))
    // The same text again changes nothing.
    assertFalse(Favorites.add(context, "two"))
    assertEquals(listOf("two", "one"), Favorites.entries(context))
  }

  @Test
  fun aBlankTextIsNotAFavorite() {
    assertFalse(Favorites.add(context, ""))
    assertFalse(Favorites.add(context, "   "))
    assertFalse(Favorites.add(context, null))
    assertTrue(Favorites.entries(context).isEmpty())
  }

  @Test
  fun editingKeepsThePlaceAndDropsADuplicate() {
    Favorites.add(context, "one")
    Favorites.add(context, "two")
    Favorites.add(context, "three")
    assertTrue(Favorites.replace(context, "two", "second"))
    assertEquals(listOf("three", "second", "one"), Favorites.entries(context))
    // An edit that matches another favorite leaves it once.
    assertTrue(Favorites.replace(context, "second", "one"))
    assertEquals(listOf("three", "one"), Favorites.entries(context))
    // A blank edit changes nothing.
    assertFalse(Favorites.replace(context, "one", " "))
    assertEquals(listOf("three", "one"), Favorites.entries(context))
  }

  @Test
  fun removingATextLeavesTheRest() {
    Favorites.add(context, "one")
    Favorites.add(context, "two")
    Favorites.remove(context, "two")
    assertEquals(listOf("one"), Favorites.entries(context))
    assertTrue(Favorites.contains(context, "one"))
    assertFalse(Favorites.contains(context, "two"))
  }
}
