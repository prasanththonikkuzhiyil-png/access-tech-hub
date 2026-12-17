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
import io.github.aaron_gh.sandfly.screenreader.commands.CommandBindings
import io.github.aaron_gh.sandfly.screenreader.commands.Commands
import io.github.aaron_gh.sandfly.screenreader.keyboard.KeyComboManager
import io.github.aaron_gh.sandfly.screenreader.keyboard.Keymap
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
 * Opens every folder the Keyboard shortcuts screen shows, the way the screen does, so that a folder
 * the screen cannot show as a whole screen fails here rather than on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KeyboardShortcutFolderScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private lateinit var shortcuts: SandFlyKeyboardShortcutPreferenceFragment

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
    launch()
  }

  @After
  fun tearDown() {
    controller.pause().stop().destroy()
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
  }

  private fun launch() {
    val intent =
      Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
        .putExtra(
          BasePreferencesActivity.FRAGMENT_NAME,
          SandFlyKeyboardShortcutPreferenceFragment::class.java.name,
        )
    controller =
      Robolectric.buildActivity(SandFlyPreferencesActivity.SandFlySubSettings::class.java, intent)
        .setup()
    idle()
    shortcuts = top() as SandFlyKeyboardShortcutPreferenceFragment
  }

  /** Shows the screen again with [keymap] in use. */
  private fun showWithKeymap(keymap: Keymap) {
    SharedPreferencesUtils.getSharedPreferences(context)
      .edit()
      .putString(
        context.getString(R.string.pref_select_keymap_key),
        context.getString(keymap.valueRes),
      )
      .commit()
    controller.pause().stop().destroy()
    launch()
  }

  private fun idle() = shadowOf(Looper.getMainLooper()).idle()

  private fun top(): Fragment =
    controller.get().supportFragmentManager.findFragmentById(
      io.github.aaron_gh.sandfly.utils.R.id.preference_root
    )!!

  /**
   * The folders of commands the screen shows, in its order: the ones the screen makes for the
   * categories, not every keyed screen of the XML, such as the one that only resets the keymap. The
   * screen leaves out a category whose shortcuts this keymap has none of, so the folders are read
   * from the screen rather than from a list here.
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
    shortcuts.preferenceScreen?.let { collect(it) }
    return found
  }

  /** Every shortcut row the screen shows, inside its folders too. */
  private fun shortcutRows(): List<Preference> {
    val found = mutableListOf<Preference>()
    fun collect(group: PreferenceGroup) {
      for (index in 0 until group.preferenceCount) {
        val preference = group.getPreference(index)
        if (preference is KeyboardShortcutDialogPreference) {
          found += preference
        } else if (preference is PreferenceGroup) {
          collect(preference)
        }
      }
    }
    shortcuts.preferenceScreen?.let { collect(it) }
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
      assertTrue(key!!, shortcuts.onPreferenceStartScreen(shortcuts, folder))
      idle()
      val opened = top()
      assertTrue(opened.toString(), opened is SandFlyKeyboardShortcutPreferenceFragment)
      val screen = opened as SandFlyKeyboardShortcutPreferenceFragment
      // The folder is the whole screen, and it has the shortcuts it lists.
      assertEquals(key, screen.preferenceScreen?.key)
      assertTrue(title.toString(), (screen.preferenceScreen?.preferenceCount ?: 0) > 0)
      // The app bar says the folder's name, not the name of the screen of folders.
      assertEquals(title, controller.get().title)
      // Back to the screen of folders, as Back does.
      controller.get().supportFragmentManager.popBackStackImmediate()
      idle()
      assertTrue(top().toString(), top() is SandFlyKeyboardShortcutPreferenceFragment)
      shortcuts = top() as SandFlyKeyboardShortcutPreferenceFragment
    }
  }

  /**
   * Every keymap shows exactly the shortcuts it has: every row on the screen is a key of the
   * keymap's key combo map, and every command whose key the keymap lacks has no row anywhere.
   */
  @Test
  fun everyKeymapShowsExactlyTheShortcutsItHas() {
    for (keymap in Keymap.values()) {
      showWithKeymap(keymap)
      val model = KeyComboManager.create(context).keyComboModel!!
      val keyComboMap = model.keyComboMap
      val rows = shortcutRows()
      assertTrue(keymap.name, rows.isNotEmpty())
      // Nothing on the screen is a shortcut this keymap doesn't have.
      for (row in rows) {
        val key = row.key
        assertTrue("${keymap.name}: $key", key != null && keyComboMap.containsKey(key))
      }
      // And a command whose key this keymap lacks has no row anywhere on the screen.
      val rowsByKey = rows.mapNotNull { row -> row.key }.toSet()
      for (command in Commands.categories(context).flatMap { it.commands }) {
        val key = CommandBindings.keyboardKey(context, model, command)
        assertEquals(
          "${keymap.name}: ${command.label}",
          keyComboMap.containsKey(key),
          rowsByKey.contains(key),
        )
      }
    }
  }

  private companion object {
    /** The start of the key of each folder of commands, as the screen makes them. */
    const val FOLDER_KEY_PREFIX = "pref_keyboard_commands_"
  }
}
