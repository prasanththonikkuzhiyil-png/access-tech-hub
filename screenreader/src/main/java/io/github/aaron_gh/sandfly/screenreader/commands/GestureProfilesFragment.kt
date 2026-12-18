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
import android.os.Handler
import android.os.Looper
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreferenceCategory
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuiteSwitchPreference
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.backup.ItemFileLauncher
import io.github.aaron_gh.sandfly.screenreader.backup.ItemFiles
import io.github.aaron_gh.sandfly.screenreader.gesture.GestureProfiles
import io.github.aaron_gh.sandfly.screenreader.gesture.SwipesBeforeLift
import io.github.aaron_gh.sandfly.screenreader.notifications.NotificationCodeFragment
import io.github.aaron_gh.sandfly.screenreader.preference.base.GestureListPreference
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment
import io.github.aaron_gh.sandfly.screenreader.preference.search.SettingsSearch

/** Gestures > Gesture profiles: the profile in use, and the profiles to add, change or delete. */
class GestureProfilesFragment : NotificationCodeFragment(R.string.title_pref_gesture_profiles) {

  private val files = ItemFileLauncher(this) { rebuild() }

  override fun build(screen: PreferenceGroup) {
    val context = requireContext()
    val profiles = GestureProfiles.read(prefs)
    val choices = GestureProfiles.choices(context, prefs)
    val activeId = GestureProfiles.activeId(prefs)
    val active = choices.indexOfFirst { it.first == activeId }
    screen.action(getString(R.string.title_pref_gesture_profile_in_use), choices[active].second) {
      choose(getString(R.string.title_pref_gesture_profile_in_use), choices.map { it.second }, active) {
        GestureProfiles.select(context, prefs, choices[it].first)
        rebuild()
      }
    }
    screen.action(getString(R.string.title_pref_add_gesture_profile)) { add() }
    if (ItemFileLauncher.isAvailable) {
      screen.action(getString(R.string.item_file_import)) { files.importFile() }
      if (profiles.isNotEmpty()) {
        screen.action(getString(R.string.item_file_export)) {
          files.export(getString(R.string.title_pref_gesture_profiles)) { ItemFiles.exportGestureProfiles(it) }
        }
      }
    }
    for (profile in profiles) {
      screen.link(profile.name, null, GestureProfileFragment::class.java) {
        putString(GestureProfileFragment.ARG_ID, profile.id)
      }
    }
  }

  private fun add() {
    val profiles = GestureProfiles.read(prefs)
    var number = profiles.size + 1
    while (nameTaken(profiles, getString(R.string.gesture_profile_new_name, number), null)) {
      number++
    }
    val suggested = getString(R.string.gesture_profile_new_name, number)
    askText(getString(R.string.title_pref_add_gesture_profile), hint = suggested) { entered, _, _ ->
      val name = entered.ifEmpty { suggested }
      val all = GestureProfiles.read(prefs)
      when {
        nameTaken(all, name, null) -> getString(R.string.gesture_profile_name_taken, name)
        else -> {
          GestureProfiles.write(prefs, all + GestureProfiles.Profile(GestureProfiles.newId(), name, emptyMap()))
          rebuild()
          null
        }
      }
    }
  }
}

/**
 * One gesture profile: its name, its place in the list, and what each gesture runs in it, in the
 * categories of the Gestures screen, each a folder that opens onto its gestures.
 */
class GestureProfileFragment : NotificationCodeFragment(R.string.title_pref_gesture_profiles) {

  private val files = ItemFileLauncher(this) { rebuild() }

  private val id: String by lazy { requireArguments().getString(ARG_ID).orEmpty() }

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
    // Read from the Gestures screen, which the screen built in code then replaces. All of them,
    // since the profile's own Recognize swipes before lifting decides which are shown.
    categories = readGestureCategories(this, swipesBeforeLift = false)
    folderKey = rootKey
    super.onCreatePreferences(savedInstanceState, rootKey)
    rootScreen = preferenceScreen
  }

  private val profile: GestureProfiles.Profile?
    get() = GestureProfiles.read(prefs).firstOrNull { it.id == id }

  /** A folder says the name of its category in the app bar, not the name of the profile. */
  override fun getTitle(): CharSequence =
    arguments?.getCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE)
      ?: profile?.name
      ?: getText(R.string.title_pref_gesture_profiles)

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

  /**
   * Runs [action] once the screen has finished building, on the next loop of the main thread. A Back
   * run inside the build re-enters the fragment manager while it is still running, so the screen
   * this one leaves goes on the next loop, and not at all when this screen has gone by then.
   */
  private fun afterTheClick(action: () -> Unit) {
    Handler(Looper.getMainLooper()).post { if (isAdded) action() }
  }

  override fun build(screen: PreferenceGroup) {
    val profile = profile
    if (profile == null) {
      // Deleted, or restored settings without it: Back, once the screen that got here has finished.
      afterTheClick { activity?.onBackPressedDispatcher?.onBackPressed() }
      return
    }
    val key = folderKey
    if (key != null) {
      // A folder shows the gestures of one category as the whole screen, each group inside it under
      // its own heading.
      val category = categories.firstOrNull { it.key == key } ?: return
      addGestures(screen, category)
      return
    }
    val all = GestureProfiles.read(prefs)
    val index = all.indexOfFirst { it.id == id }
    // Opens the row of the gesture performed.
    screen.action(getString(R.string.command_perform_gesture)) {
      PerformGesture.chooseRow(this) { GestureProfiles.rowGestureKey(it.key) }
    }.isEnabled = PerformGesture.isAvailable()
    screen.action(getString(R.string.voice_profile_rename)) { rename() }
    if (index > 0) {
      screen.action(getString(R.string.voice_profile_move_up)) { move(-1) }
    }
    if (index < all.size - 1) {
      screen.action(getString(R.string.voice_profile_move_down)) { move(1) }
    }
    if (ItemFileLauncher.isAvailable) {
      screen.action(getString(R.string.item_file_export)) {
        files.export(profile.name) { ItemFiles.exportGestureProfiles(it, setOf(id)) }
      }
    }
    screen.action(getString(R.string.title_pref_delete_gesture_profile)) {
      confirm(getString(R.string.voice_profile_delete_confirm, profile.name), R.string.voice_profile_delete) {
        GestureProfiles.write(prefs, GestureProfiles.read(prefs).filterNot { it.id == id })
        if (prefs.getString(GestureProfiles.ACTIVE_KEY, "") == id) {
          GestureProfiles.select(requireContext(), prefs, "")
        }
        activity?.onBackPressedDispatcher?.onBackPressed()
      }
    }

    val context = requireContext()
    val swipesBeforeLift = SwipesBeforeLift.isOnInProfile(context, profile)
    if (SwipesBeforeLift.isSupported()) {
      screen.addPreference(
        AccessibilitySuiteSwitchPreference(context).apply {
          isPersistent = false
          isIconSpaceReserved = false
          setTitle(R.string.title_pref_swipes_before_lift)
          setSummary(R.string.summary_pref_swipes_before_lift)
          isChecked = swipesBeforeLift
          setOnPreferenceChangeListener { _, newValue ->
            val value = SwipesBeforeLift.profileValue(context, newValue == true)
            update { it.copy(swipesBeforeLift = value) }
            true
          }
        }
      )
    }

    // The categories of the Gestures screen, each a folder that opens onto its gestures.
    for (category in categories) {
      // Back-and-forth and angle gestures are off while swipes run before the finger lifts.
      if (SwipesBeforeLift.hidesCategory(context, category.key, swipesBeforeLift)) continue
      val folder =
        preferenceManager.createPreferenceScreen(context).apply {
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
      val key = GestureProfiles.rowKey(id, slot.baseKey)
      GestureListPreference(context, key, slot.name, GestureProfiles.DEFAULT_VALUE).also {
        it.isPersistent = false
        it.isIconSpaceReserved = false
        it.setCommandWithoutProfile(slot.value(context, prefs))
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

  private fun rename() {
    val profile = profile ?: return
    askText(getString(R.string.voice_profile_rename), profile.name, hint = getString(R.string.title_pref_voice_profile_name)) {
      name, _, _ ->
      when {
        name.isEmpty() -> ""
        nameTaken(GestureProfiles.read(prefs), name, id) -> getString(R.string.gesture_profile_name_taken, name)
        else -> {
          update { it.copy(name = name) }
          requireActivity().title = name
          null
        }
      }
    }
  }

  private fun move(by: Int) {
    val all = GestureProfiles.read(prefs).toMutableList()
    val index = all.indexOfFirst { it.id == id }
    val target = index + by
    if (index < 0 || target !in all.indices) return
    all.add(target, all.removeAt(index))
    GestureProfiles.write(prefs, all)
    rebuild()
    val neighbour = all[target - by].name
    announce(
      getString(if (by < 0) R.string.voice_profile_moved_above else R.string.voice_profile_moved_below, neighbour)
    )
  }

  private fun announce(text: CharSequence) {
    listView?.announceForAccessibility(text)
  }

  private fun update(change: (GestureProfiles.Profile) -> GestureProfiles.Profile) {
    GestureProfiles.write(prefs, GestureProfiles.read(prefs).map { if (it.id == id) change(it) else it })
    rebuild()
  }

  companion object {
    const val ARG_ID = "id"
  }
}

/** Whether a profile other than [exceptId], or Default, is called [name]. */
private fun NotificationCodeFragment.nameTaken(
  profiles: List<GestureProfiles.Profile>,
  name: String,
  exceptId: String?,
): Boolean =
  name.equals(getString(R.string.gesture_profile_default), ignoreCase = true) ||
    profiles.any { it.id != exceptId && it.name.equals(name, ignoreCase = true) }
