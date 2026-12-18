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
import androidx.preference.PreferenceScreen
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
 * Opens every folder the Edit navigation options screen shows, the way the screen does, so that a
 * folder the screen cannot show as a whole screen fails here rather than on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NavigationMenuFolderScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private lateinit var folders: NavigationMenuFragment

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
    val intent =
      Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
        .putExtra(BasePreferencesActivity.FRAGMENT_NAME, NavigationMenuFragment::class.java.name)
    controller =
      Robolectric.buildActivity(SandFlyPreferencesActivity.SandFlySubSettings::class.java, intent)
        .setup()
    idle()
    folders = top()
  }

  @After
  fun tearDown() {
    controller.pause().stop().destroy()
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
  }

  private fun idle() = shadowOf(Looper.getMainLooper()).idle()

  private fun top(): NavigationMenuFragment =
    controller.get().supportFragmentManager.findFragmentById(
      io.github.aaron_gh.sandfly.utils.R.id.preference_root
    ) as NavigationMenuFragment

  /**
   * The folders the screen shows, in its order. They are read from the screen rather than from the
   * XML, so a folder the screen makes but cannot show fails the test.
   */
  private fun foldersShown(): List<PreferenceScreen> {
    val screen = folders.preferenceScreen ?: return emptyList()
    return (0 until screen.preferenceCount).mapNotNull { index ->
      (screen.getPreference(index) as? PreferenceScreen)?.takeIf { it.isVisible }
    }
  }

  @Test
  fun everyRowOfTheScreenIsAFolder() {
    val screen = folders.preferenceScreen!!
    val rows = (0 until screen.preferenceCount).map { screen.getPreference(it) }
    assertTrue(rows.toString(), rows.isNotEmpty())
    // No row acts on its own: each one opens the screen of a category of navigation options.
    assertTrue(rows.toString(), rows.all { it is PreferenceScreen })
  }

  @Test
  fun everyFolderTheScreenShowsOpensAsItsOwnScreen() {
    val shown = foldersShown()
    assertTrue(shown.toString(), shown.isNotEmpty())
    for (folder in shown) {
      val key = folder.key
      assertNotNull(key, key)
      assertTrue(key!!, folders.onPreferenceStartScreen(folders, folder))
      idle()
      val opened = top()
      // The folder is the whole screen, and it has the rows it lists.
      assertEquals(key, opened.preferenceScreen?.key)
      val screen = opened.preferenceScreen!!
      assertTrue(key, screen.preferenceCount > 0)
      // Nothing inside it is collapsed: every option is shown as soon as the folder opens.
      assertTrue(key, (0 until screen.preferenceCount).all { screen.getPreference(it).isVisible })
      // The app bar says the category's name, not the name of the screen it was opened from.
      assertEquals(folder.title, controller.get().title)
      // Back to the screen of folders, as Back does.
      controller.get().supportFragmentManager.popBackStackImmediate()
      idle()
      folders = top()
    }
  }
}
