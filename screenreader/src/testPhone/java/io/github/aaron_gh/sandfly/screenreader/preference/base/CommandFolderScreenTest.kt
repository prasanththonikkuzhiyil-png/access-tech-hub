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
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuiteRadioButtonPreference
import io.github.aaron_gh.sandfly.screenreader.R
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
 * Opens every folder the list of commands for a script's command setting shows, the way the list
 * does, so that a folder the list cannot show as a whole screen fails here rather than on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CommandFolderScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private lateinit var list: GesturePreferenceFragmentCompat

  // The command the list starts with, and the command in use, which is in a category of its own.
  private val scriptChoice = "vibrate"
  private val inUse = "TOGGLE_TOUCH_LOCK"

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
    val args =
      GesturePreferenceFragmentCompat.commandSettingArguments(
        "When unlocked",
        inUse,
        "result",
        "onUnlock",
        arrayOf("Vibrate the time"),
        arrayOf(scriptChoice),
      )
    val intent =
      Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
        .putExtra(BasePreferencesActivity.FRAGMENT_NAME, GesturePreferenceFragmentCompat::class.java.name)
        .putExtra(BasePreferencesActivity.FRAGMENT_ARGS, args)
    controller =
      Robolectric.buildActivity(SandFlyPreferencesActivity.SandFlySubSettings::class.java, intent)
        .setup()
    idle()
    list = top() as GesturePreferenceFragmentCompat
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
   * The folders of commands the list shows, in its order. They are read from the screen rather
   * than from a list here, so a folder the list makes but cannot show fails the test.
   */
  private fun folders(): List<PreferenceScreen> {
    val screen = list.preferenceScreen ?: return emptyList()
    return (0 until screen.preferenceCount).mapNotNull { index ->
      (screen.getPreference(index) as? PreferenceScreen)?.takeIf { it.isVisible }
    }
  }

  /** The commands [group] lists, which are its rows and not its headings. */
  private fun rows(group: PreferenceGroup): List<Preference> {
    val found = mutableListOf<Preference>()
    for (index in 0 until group.preferenceCount) {
      val preference = group.getPreference(index)
      if (preference is PreferenceGroup) found += rows(preference) else found += preference
    }
    return found
  }

  @Test
  fun everyFolderTheListShowsOpensAsItsOwnScreen() {
    val folders = folders()
    assertTrue(folders.toString(), folders.isNotEmpty())
    for (folder in folders) {
      val key = folder.key
      assertNotNull(key, key)
      val title = folder.title
      assertTrue(key!!, list.onPreferenceStartScreen(list, folder))
      idle()
      val opened = top()
      assertTrue(opened.toString(), opened is GesturePreferenceFragmentCompat)
      val screen = opened as GesturePreferenceFragmentCompat
      // The folder is the whole screen, and it has the commands it lists.
      assertEquals(key, screen.preferenceScreen?.key)
      assertTrue(title.toString(), (screen.preferenceScreen?.preferenceCount ?: 0) > 0)
      // The app bar says the folder's name, not the name of the gesture.
      assertEquals(title, controller.get().title)
      // Back to the list of folders, as Back does.
      controller.get().supportFragmentManager.popBackStackImmediate()
      idle()
      list = top() as GesturePreferenceFragmentCompat
    }
  }

  @Test
  fun theCategoryWithTheCommandInUseSaysWhichItIs() {
    val folders = folders()
    val inUseFolder = folders.firstOrNull { it.summary != null }
    assertNotNull(folders.toString(), inUseFolder)
    val checked = rows(inUseFolder!!).filter { it is AccessibilitySuiteRadioButtonPreference && it.isChecked }
    assertEquals(1, checked.size)
    assertEquals(
      context.getString(R.string.voice_profile_in_use, checked[0].title),
      inUseFolder.summary,
    )
  }

  @Test
  fun theChoicesAndUnassignedStayOnTheListAndAreNotFolders() {
    val screen = list.preferenceScreen!!
    val leading = screen.getPreference(0)
    // The script's own choice and Unassigned are rows on the list, above the folders.
    assertTrue(leading.toString(), leading !is PreferenceScreen)
    val titles = rows(leading as PreferenceGroup).map { it.title.toString() }
    assertTrue(titles.toString(), titles.contains("Vibrate the time"))
    assertTrue(titles.toString(), titles.contains(context.getString(R.string.shortcut_unassigned)))
    // Everything below them is a folder of commands.
    val below = (1 until screen.preferenceCount).map { screen.getPreference(it) }
    assertTrue(below.toString(), below.all { it is PreferenceScreen })
  }
}
