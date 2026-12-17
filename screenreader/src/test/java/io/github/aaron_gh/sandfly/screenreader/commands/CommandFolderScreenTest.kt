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

package io.github.aaron_gh.sandfly.screenreader.commands

import android.content.Intent
import android.os.Looper
import androidx.fragment.app.Fragment
import androidx.preference.Preference
import io.github.aaron_gh.sandfly.screenreader.preference.SandFlyPreferencesActivity
import io.github.aaron_gh.sandfly.utils.FormFactorUtils
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import io.github.aaron_gh.sandfly.utils.preference.BasePreferencesActivity
import org.junit.After
import org.junit.Assert.assertEquals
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
 * Opens every category the Commands screen shows, the way the screen does, so that a category the
 * screen cannot show as a whole screen fails here rather than on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CommandFolderScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private lateinit var commands: CommandsFragment

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
    val intent =
      Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
        .putExtra(BasePreferencesActivity.FRAGMENT_NAME, CommandsFragment::class.java.name)
    controller =
      Robolectric.buildActivity(SandFlyPreferencesActivity.SandFlySubSettings::class.java, intent)
        .setup()
    idle()
    commands = top() as CommandsFragment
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
   * The categories the screen shows, in its order. The list holds only the categories with commands
   * on this device, so a category whose commands are all hidden is not here and is not expected to
   * open.
   */
  private fun categories(): List<Preference> {
    val screen = commands.preferenceScreen ?: return emptyList()
    return (0 until screen.preferenceCount).map { screen.getPreference(it) }
  }

  @Test
  fun everyCategoryTheScreenShowsOpensAsItsOwnScreen() {
    val rows = categories()
    assertTrue(rows.toString(), rows.size > 5)
    for (row in rows) {
      val title = row.title
      row.performClick()
      idle()
      val opened = top()
      assertTrue(opened.toString(), opened is CommandCategoryFragment)
      val category = opened as CommandCategoryFragment
      // The category is the whole screen, and it has the commands it lists.
      assertTrue(title.toString(), (category.preferenceScreen?.preferenceCount ?: 0) > 0)
      // The app bar says the category's name, not the name of the screen of categories.
      assertEquals(title, controller.get().title)
      // Back to the screen of categories, as Back does.
      controller.get().supportFragmentManager.popBackStackImmediate()
      idle()
      assertTrue(top().toString(), top() is CommandsFragment)
    }
  }
}
