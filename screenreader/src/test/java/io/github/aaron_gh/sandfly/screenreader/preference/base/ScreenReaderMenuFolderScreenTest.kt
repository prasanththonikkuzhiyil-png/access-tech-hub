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

package io.github.aaron_gh.sandfly.screenreader.preference.base

import android.content.Intent
import android.os.Looper
import androidx.fragment.app.Fragment
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.preference.ItemOrder
import io.github.aaron_gh.sandfly.screenreader.preference.SandFlyPreferencesActivity
import io.github.aaron_gh.sandfly.utils.FormFactorUtils
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import io.github.aaron_gh.sandfly.utils.preference.BasePreferencesActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

/**
 * Opens every folder the Screen reader menu screen shows, the way the screen does, so that a folder
 * the screen cannot show as a whole screen fails here rather than on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScreenReaderMenuFolderScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private lateinit var menu: ContextMenuFragment

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
    val intent =
      Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
        .putExtra(BasePreferencesActivity.FRAGMENT_NAME, ContextMenuFragment::class.java.name)
    controller =
      Robolectric.buildActivity(SandFlyPreferencesActivity.SandFlySubSettings::class.java, intent)
        .setup()
    idle()
    menu = top() as ContextMenuFragment
  }

  @After
  fun tearDown() {
    controller.pause().stop().destroy()
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
  }

  private fun idle() = shadowOf(Looper.getMainLooper()).idle()

  private fun top(): Fragment =
    controller.get().supportFragmentManager.findFragmentById(
      io.github.aaron_gh.sandfly.utils.R.id.preference_root
    )!!

  /**
   * The folders of items the screen shows, in its order: one for each group of items that aren't in
   * the menu. They are read from the screen rather than from a list here, so a folder the screen
   * makes but cannot show fails the test.
   */
  private fun folders(): List<PreferenceScreen> {
    val screen = menu.preferenceScreen ?: return emptyList()
    return (0 until screen.preferenceCount).mapNotNull { index ->
      (screen.getPreference(index) as? PreferenceScreen)?.takeIf { it.isVisible }
    }
  }

  /** The items [group] lists, which are its rows and not its headings. */
  private fun rows(group: PreferenceGroup): List<Preference> {
    val found = mutableListOf<Preference>()
    for (index in 0 until group.preferenceCount) {
      val preference = group.getPreference(index)
      if (preference is PreferenceGroup) found += rows(preference) else found += preference
    }
    return found
  }

  @Test
  fun everyFolderTheScreenShowsOpensAsItsOwnScreen() {
    val folders = folders()
    assertTrue(folders.toString(), folders.isNotEmpty())
    for (folder in folders) {
      val key = folder.key
      assertNotNull(key, key)
      val title = folder.title
      assertTrue(key!!, menu.onPreferenceStartScreen(menu, folder))
      idle()
      val opened = top()
      assertTrue(opened.toString(), opened is ContextMenuFragment)
      val screen = opened as ContextMenuFragment
      // The folder is the whole screen, and it has the items it lists.
      assertEquals(key, screen.preferenceScreen?.key)
      assertTrue(title.toString(), (screen.preferenceScreen?.preferenceCount ?: 0) > 0)
      // The app bar says the folder's name, not the name of the screen of the menu.
      assertEquals(title, controller.get().title)
      // Back to the screen of the menu, as Back does.
      controller.get().supportFragmentManager.popBackStackImmediate()
      idle()
      menu = top() as ContextMenuFragment
    }
  }

  @Test
  fun currentStaysOnTheScreenAndIsNotAFolder() {
    val screen = menu.preferenceScreen!!
    val current = screen.findPreference<Preference>("${ItemOrder.SANDFLY_MENU_KEY}_current")
    assertNotNull(current)
    assertTrue(current.toString(), current !is PreferenceScreen)
    // The items of the menu are rows of Current on the screen, not rows of a folder.
    assertTrue(rows(current as PreferenceGroup).all { it !is PreferenceScreen })
  }

  @Test
  fun theItemsOfTheMenuAreNotInAFolder() {
    val screen = menu.preferenceScreen!!
    val current = screen.findPreference<Preference>("${ItemOrder.SANDFLY_MENU_KEY}_current") as PreferenceGroup
    val inMenu = rows(current).mapNotNull { it.key }.toSet()
    // The folder the screen shows first holds items that aren't in the menu.
    val first = folders().first()
    assertTrue(
      rows(first).mapNotNull { it.key }.toString(),
      rows(first).mapNotNull { it.key }.none { it in inMenu },
    )
  }
}
