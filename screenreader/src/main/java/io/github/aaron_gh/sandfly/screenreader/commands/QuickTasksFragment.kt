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

import android.os.Bundle
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreferenceCategory
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.gesture.GestureProfiles
import io.github.aaron_gh.sandfly.screenreader.gesture.QuickTasks
import io.github.aaron_gh.sandfly.screenreader.notifications.NotificationCodeFragment
import io.github.aaron_gh.sandfly.screenreader.preference.base.GestureListPreference
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment
import io.github.aaron_gh.sandfly.screenreader.preference.search.SettingsSearch

/**
 * Gestures > Quick Tasks: the command each gesture runs while Quick Tasks are on, in the categories
 * of the Gestures screen, each a folder that opens onto its gestures, with the two-finger swipes and
 * 2 finger angle gestures also while two-finger swipes scroll in the app. A gesture that isn't one
 * of them ends Quick Tasks and runs its own command.
 */
class QuickTasksFragment : NotificationCodeFragment(R.string.shortcut_quick_tasks) {

  // The gestures that can be assigned, named, grouped and in order as on the Gestures screen.
  private var categories: List<CommandBindings.GestureCategory> = emptyList()

  /** The key of the folder of gestures this screen shows, or null for the screen of folders. */
  private var folderKey: String? = null

  /** The screen of folders, which a folder screen keeps in place of the folder it shows. */
  private var rootScreen: PreferenceScreen? = null

  // The key of the folder that was opened, focused again on return from it.
  private var openedFolder: String? = null

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    preferenceManager.setStorageDeviceProtected()
    // Read from the Gestures screen, which the screen built in code then replaces.
    categories = readQuickTaskCategories(this)
    folderKey = rootKey
    super.onCreatePreferences(savedInstanceState, rootKey)
    rootScreen = preferenceScreen
  }

  /** A folder says the name of its category in the app bar, not the name of the screen. */
  override fun getTitle(): CharSequence =
    arguments?.getCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE) ?: super.getTitle()

  override fun onResume() {
    // The screen is built again on the screen of folders, not on the folder it shows.
    rootScreen?.let { preferenceScreen = it }
    super.onResume()
    showFolder()
    showOpenedFolder()
  }

  /**
   * Opens the gestures of [pref], a folder of one category, and remembers the folder, so that Back
   * from it leaves focus on the folder.
   */
  override fun onPreferenceStartScreen(
    caller: PreferenceFragmentCompat,
    pref: PreferenceScreen,
  ): Boolean {
    openedFolder = pref.key
    val args =
      Bundle(arguments ?: Bundle()).apply {
        putString(SandFlyBaseFragment.ARG_ROOT_KEY, pref.key)
        putCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE, pref.title)
      }
    return SandFlyBaseFragment.showFolder(this, args)
  }

  /** After Back from a folder, focuses the folder it was opened from. */
  private fun showOpenedFolder() {
    val key = openedFolder ?: return
    openedFolder = null
    val folder = rootScreen?.findPreference<Preference>(key) ?: return
    SettingsSearch.showRow(this, folder)
  }

  /** Shows the folder [folderKey] as the whole screen, or the screen of folders. */
  private fun showFolder() {
    val key = folderKey ?: return
    val folder = rootScreen?.findPreference<Preference>(key)
    if (folder is PreferenceScreen) {
      preferenceScreen = folder
    }
  }

  override fun build(screen: PreferenceGroup) {
    val key = folderKey
    if (key != null) {
      // A folder shows the gestures of one category as the whole screen, each group inside it under
      // its own heading.
      val category = categories.firstOrNull { it.key == key } ?: return
      addGestures(screen, category)
      return
    }
    // Opens the row of the gesture performed.
    screen.action(getString(R.string.command_perform_gesture)) {
      PerformGesture.chooseRow(this) { QuickTasks.rowGestureKey(it.key) }
    }.isEnabled = PerformGesture.isAvailable()
    screen.action(getString(R.string.title_pref_reset_quick_tasks)) {
      confirm(getString(R.string.quick_tasks_reset_confirm), R.string.reset_button_in_reset_gesture_settings_confirm_dialog) {
        QuickTasks.reset(prefs)
        rebuild()
      }
    }
    for (category in categories) {
      // Each category of the Gestures screen is a folder that opens onto its gestures.
      val folder =
        preferenceManager.createPreferenceScreen(requireContext()).apply {
          this.key = category.key
          setTitle(category.title)
          isIconSpaceReserved = false
        }
      addGestures(folder, category)
      screen.addPreference(folder)
    }
  }

  /**
   * Adds the gestures of [category] to [group], and those of each group inside it under a heading of
   * its own.
   */
  private fun addGestures(group: PreferenceGroup, category: CommandBindings.GestureCategory) {
    val context = requireContext()
    for (slot in category.gestures) {
      GestureListPreference(context, QuickTasks.rowKey(slot.baseKey), slot.name, GestureProfiles.DEFAULT_VALUE).also {
        it.isPersistent = false
        it.isIconSpaceReserved = false
        group.addPreference(it)
      }
    }
    for (subcategory in category.subcategories) {
      val heading =
        AccessibilitySuitePreferenceCategory(context).also {
          it.key = subcategory.key
          it.title = subcategory.title
          it.isIconSpaceReserved = false
          group.addPreference(it)
        }
      addGestures(heading, subcategory)
    }
  }

  override fun onDisplayPreferenceDialog(preference: Preference) {
    if (preference is GestureListPreference) {
      GestureListPreference.showCommandList(this, preference)
    } else {
      super.onDisplayPreferenceDialog(preference)
    }
  }
}
