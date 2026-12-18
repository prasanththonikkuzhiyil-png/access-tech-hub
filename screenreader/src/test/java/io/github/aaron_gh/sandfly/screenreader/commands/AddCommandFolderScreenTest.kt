/*
 * Copyright 2026 SandFly contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use
 * this file except in compliance with the License. You may obtain a copy of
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
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import io.github.aaron_gh.sandfly.screenreader.notifications.NotificationCodeFragment
import io.github.aaron_gh.sandfly.screenreader.preference.SandFlyPreferencesActivity
import io.github.aaron_gh.sandfly.utils.FormFactorUtils
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import io.github.aaron_gh.sandfly.utils.preference.BasePreferencesActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * Opens every folder the Add command list shows, the way the list does, so that a folder the list
 * cannot show as a whole screen fails here rather than on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AddCommandFolderScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private lateinit var picker: MenuAddCommandFragment

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
    val intent =
      Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
        .putExtra(BasePreferencesActivity.FRAGMENT_NAME, MenuAddCommandFragment::class.java.name)
    controller =
      Robolectric.buildActivity(SandFlyPreferencesActivity.SandFlySubSettings::class.java, intent)
        .setup()
    idle()
    picker = top() as MenuAddCommandFragment
  }

  @After
  fun tearDown() {
    NotificationCodeFragment.pendingAnnouncement = null
    controller.pause().stop().destroy()
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
  }

  private fun idle() = shadowOf(Looper.getMainLooper()).idle()

  /** Lets what a click sets off finish, and what that sets off in turn. */
  private fun settle() {
    idle()
    idle()
  }

  private fun top(): Fragment =
    controller.get().supportFragmentManager.findFragmentById(
      io.github.aaron_gh.sandfly.utils.R.id.preference_root
    )!!

  /**
   * The folders of commands the list shows, in its order: the ones the list makes for the
   * categories. The list leaves out a category whose commands are all in the menu already, so the
   * folders are read from the screen rather than from a list here.
   */
  private fun folders(): List<PreferenceScreen> {
    val found = mutableListOf<PreferenceScreen>()
    fun collect(group: PreferenceGroup) {
      for (index in 0 until group.preferenceCount) {
        val preference = group.getPreference(index)
        if (preference is PreferenceScreen) {
          if (preference.isVisible && preference.key?.startsWith(FOLDER_KEY_PREFIX) == true) {
            found += preference
          }
        } else if (preference is PreferenceGroup) {
          collect(preference)
        }
      }
    }
    picker.preferenceScreen?.let { collect(it) }
    return found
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
      assertTrue(key!!, picker.onPreferenceStartScreen(picker, folder))
      idle()
      val opened = top()
      assertTrue(opened.toString(), opened is MenuAddCommandFragment)
      val screen = opened as MenuAddCommandFragment
      // The folder is the whole screen, and it has the commands it lists.
      assertEquals(key, screen.preferenceScreen?.key)
      assertTrue(title.toString(), (screen.preferenceScreen?.preferenceCount ?: 0) > 0)
      // The app bar says the folder's name, not the name of the list.
      assertEquals(title, controller.get().title)
      // Back to the list of folders, as Back does.
      controller.get().supportFragmentManager.popBackStackImmediate()
      idle()
      assertTrue(top().toString(), top() is MenuAddCommandFragment)
      picker = top() as MenuAddCommandFragment
    }
  }

  @Test
  fun addingTheLastCommandOfAFolderShowsTheListAgain() {
    // The folder with the fewest commands, so that the test adds the fewest of them.
    val folder = folders().minByOrNull { rows(it).size }!!
    val key = folder.key!!
    assertTrue(picker.onPreferenceStartScreen(picker, folder))
    idle()
    val opened = top() as MenuAddCommandFragment
    assertEquals(key, opened.preferenceScreen?.key)
    val commands = rows(opened.preferenceScreen!!)
    assertTrue(commands.toString(), commands.isNotEmpty())
    for (command in commands) {
      // A command a rebuild took out of the folder is not added twice.
      if (command.parent == null) continue
      command.performClick()
      idle()
    }
    // The folder has no command left, so the list of folders is shown again, as Back shows it.
    assertTrue(top().toString(), top() is MenuAddCommandFragment)
    assertFalse(controller.get().isFinishing)
    assertTrue(folders().toString(), folders().none { it.key == key })
    assertTrue(folders().toString(), folders().isNotEmpty())
  }

  @Test
  fun addingACommandThatLeavesCommandsInTheFolderKeepsTheFolderOpen() {
    val folder = folders().first { rows(it).size > 1 }
    val key = folder.key!!
    assertTrue(picker.onPreferenceStartScreen(picker, folder))
    idle()
    val opened = top() as MenuAddCommandFragment
    val commands = rows(opened.preferenceScreen!!)
    val first = commands.first()
    first.performClick()
    idle()
    // The folder still has commands, so it stays open, without the command just added.
    val still = top()
    assertTrue(still.toString(), still is MenuAddCommandFragment)
    assertEquals(key, (still as MenuAddCommandFragment).preferenceScreen?.key)
    assertTrue(rows(still.preferenceScreen!!).none { it === first })
  }

  @Test
  fun addingTheLastCommandOfTheLastFolderClosesThePicker() {
    val folder = folders().minByOrNull { rows(it).size }!!
    val inFolder = rows(folder).mapNotNull { it.key?.removePrefix(ROW_KEY_PREFIX) }.toSet()
    // Every other command is in the menu already, so that this folder is the last one the list shows
    // and adding its commands leaves nothing to add at all.
    val others =
      Commands.categories(context)
        .flatMap { it.commands }
        .map { it.value }
        .filterNot { it in inFolder }
        .map { CommandMenus.Command(it) }
    CommandMenus.setChildren(
      context,
      SharedPreferencesUtils.getSharedPreferences(context),
      CommandMenus.Place(CommandMenus.SANDFLY_MENU, null),
      others,
    )
    // The list is built again on resume, and now shows the one folder.
    controller.pause().resume()
    idle()
    picker = top() as MenuAddCommandFragment
    val last = folders()
    assertEquals(listOf(folder.key), last.map { it.key })
    assertTrue(picker.onPreferenceStartScreen(picker, last[0]))
    idle()
    val opened = top() as MenuAddCommandFragment
    val commands = rows(opened.preferenceScreen!!)
    for ((index, command) in commands.withIndex()) {
      if (command.parent == null) continue
      command.performClick()
      if (index != commands.lastIndex) idle()
    }
    // Nothing is left to add, so the picker closes, and the words it would have said go with it.
    // The Back waits for the click it is asked from to finish.
    assertFalse(controller.get().isFinishing)
    settle()
    assertTrue(controller.get().isFinishing)
    assertNotNull(NotificationCodeFragment.pendingAnnouncement)
  }

  @Test
  fun nothingHappensWhenTheFolderGoesBeforeTheBackItAskedFor() {
    // A folder with neighbours, so that going back from it leaves the list of folders showing.
    val folder = folders().first { rows(it).size > 1 }
    val key = folder.key!!
    assertTrue(picker.onPreferenceStartScreen(picker, folder))
    idle()
    val opened = top() as MenuAddCommandFragment
    for (command in rows(opened.preferenceScreen!!)) {
      if (command.parent == null) continue
      command.performClick()
    }
    // Back before the click's own Back runs: the screen that asked for it is gone, so it does
    // nothing, and the list stays.
    controller.get().supportFragmentManager.popBackStackImmediate()
    settle()
    assertFalse(controller.get().isFinishing)
    val list = top()
    assertTrue(list.toString(), list is MenuAddCommandFragment)
    assertEquals(null, (list as MenuAddCommandFragment).preferenceScreen?.key)
    assertTrue(folders().toString(), folders().none { it.key == key })
    assertTrue(folders().toString(), folders().isNotEmpty())
  }

  private companion object {
    /** The start of the key of each folder of commands, as the list makes them. */
    const val FOLDER_KEY_PREFIX = "pref_menu_add_"

    /** The start of the key of each command's row, as the folders make them. */
    const val ROW_KEY_PREFIX = "pref_menu_add_row_"
  }
}
