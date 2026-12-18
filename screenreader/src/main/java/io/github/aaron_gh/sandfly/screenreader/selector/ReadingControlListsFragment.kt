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

package io.github.aaron_gh.sandfly.screenreader.selector

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import androidx.preference.PreferenceViewHolder
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreferenceCategory
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.notifications.NotificationCodeFragment
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment
import io.github.aaron_gh.sandfly.screenreader.preference.base.focusAfterLayout
import io.github.aaron_gh.sandfly.screenreader.preference.base.moveOptions
import io.github.aaron_gh.sandfly.screenreader.preference.base.positionText
import io.github.aaron_gh.sandfly.screenreader.preference.base.setMoveActions
import io.github.aaron_gh.sandfly.screenreader.preference.search.SettingsSearch

/** Reading controls > Reading control lists: the lists to add or open. */
class ReadingControlListsFragment :
  NotificationCodeFragment(R.string.title_pref_reading_control_lists) {

  override fun build(screen: PreferenceGroup) {
    screen.action(getString(R.string.title_pref_add_reading_control_list)) { add() }
    for (list in ReadingControlLists.read(prefs)) {
      screen.link(list.name, null, ReadingControlListFragment::class.java) {
        putString(ReadingControlListFragment.ARG_ID, list.id)
      }
    }
  }

  private fun add() {
    val lists = ReadingControlLists.read(prefs)
    var number = lists.size + 1
    while (lists.any { it.name == getString(R.string.reading_control_list_new_name, number) }) {
      number++
    }
    val suggested = getString(R.string.reading_control_list_new_name, number)
    askText(getString(R.string.title_pref_add_reading_control_list), hint = suggested) { entered, _, _ ->
      val name = entered.ifEmpty { suggested }
      val all = ReadingControlLists.read(prefs)
      when {
        all.any { it.name.equals(name, ignoreCase = true) } ->
          getString(R.string.reading_control_list_name_taken, name)
        else -> {
          ReadingControlLists.write(
            prefs,
            all + ReadingControlLists.ControlList(ReadingControlLists.newId(), name, emptyList()),
          )
          rebuild()
          null
        }
      }
    }
  }
}

/**
 * One reading control list: its name, the reading controls in it under Current, in order, each
 * with Move up, Move down and Remove, as accessibility actions and on a double tap, and below them
 * the groups of reading controls not in it, each a folder that opens onto the controls of its group,
 * which a double tap adds at the end.
 */
class ReadingControlListFragment :
  NotificationCodeFragment(R.string.title_pref_reading_control_lists) {
  private val id: String by lazy { requireArguments().getString(ARG_ID).orEmpty() }

  // The groups of reading controls on the Reading controls screen: the title of each, and the
  // preference key and title of each of its controls.
  private var groups: List<Pair<CharSequence, List<Pair<String, CharSequence>>>> = emptyList()

  /** The key of the folder of reading controls this screen shows, or null for the list's screen. */
  private var folderKey: String? = null

  /** The list's screen, which a folder screen keeps in place of the folder it shows. */
  private var rootScreen: PreferenceScreen? = null

  // The key of the folder that was opened, and its place in the screen, focused again on return.
  private var openedFolder: String? = null
  private var openedFolderIndex = -1

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    preferenceManager.setStorageDeviceProtected()
    // Read from the Reading controls screen, which the screen built in code then replaces.
    setPreferencesFromResource(R.xml.selector_menu_preferences, null)
    groups = readGroups(preferenceScreen)
    folderKey = rootKey
    super.onCreatePreferences(savedInstanceState, rootKey)
    rootScreen = preferenceScreen
  }

  /** A folder says the name of its group in the app bar, not the name of the list. */
  override fun getTitle(): CharSequence =
    arguments?.getCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE)
      ?: list?.name
      ?: getText(R.string.title_pref_reading_control_lists)

  override fun onResume() {
    // The screen is built again on the list, not on the folder it shows.
    rootScreen?.let { preferenceScreen = it }
    super.onResume()
    showFolder()
    showOpenedFolder()
  }

  /**
   * Opens the reading controls of [pref], a folder of one group, and remembers the folder and its
   * place in the screen, so that Back from it leaves focus on the folder.
   */
  override fun onPreferenceStartScreen(
    caller: PreferenceFragmentCompat,
    pref: PreferenceScreen,
  ): Boolean {
    openedFolder = pref.key
    openedFolderIndex =
      rootScreen?.let { screen ->
        (0 until screen.preferenceCount).indexOfFirst { screen.getPreference(it) === pref }
      } ?: -1
    val args =
      Bundle(arguments ?: Bundle()).apply {
        putString(SandFlyBaseFragment.ARG_ROOT_KEY, pref.key)
        putCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE, pref.title)
      }
    return SandFlyBaseFragment.showFolder(this, args)
  }

  /**
   * After Back from a folder, focuses the folder it was opened from. A folder that is no longer in
   * the screen, because its last control was added and the screen came back by itself, is not there
   * to focus: the row that took its place is, and what the folder would have said is said here.
   */
  private fun showOpenedFolder() {
    val key = openedFolder ?: return
    val index = openedFolderIndex
    val announcement = returningAnnouncement
    openedFolder = null
    openedFolderIndex = -1
    returningAnnouncement = null
    val screen = rootScreen ?: return
    val folder = screen.findPreference<Preference>(key)
    if (folder != null) {
      SettingsSearch.showRow(this, folder)
      return
    }
    listView?.let { focusAfterLayout(it, shownRowAt(screen, index), announcement) }
  }

  /**
   * The row [index] of [screen] that is shown, or the one nearest before it that is shown: the
   * heading above the folders goes when the last of them does.
   */
  private fun shownRowAt(screen: PreferenceGroup, index: Int): Preference? {
    if (index < 0) return null
    for (position in minOf(index, screen.preferenceCount - 1) downTo 0) {
      val preference = screen.getPreference(position)
      if (preference.isVisible) return preference
    }
    return null
  }

  /** Shows the folder [folderKey] as the whole screen, or the list's screen. */
  private fun showFolder() {
    val key = folderKey ?: return
    val folder = rootScreen?.findPreference<Preference>(key)
    if (folder is PreferenceScreen) {
      preferenceScreen = folder
    }
  }

  private fun readGroups(screen: PreferenceGroup): List<Pair<CharSequence, List<Pair<String, CharSequence>>>> {
    val known = SelectorController.defaultOrderKeys(requireContext()).toSet()
    return (0 until screen.preferenceCount)
      .map { screen.getPreference(it) }
      .filterIsInstance<PreferenceCategory>()
      .map { group ->
        val controls =
          (0 until group.preferenceCount)
            .map { group.getPreference(it) }
            .filter { it.key in known && it.title != null }
            .map { it.key to it.title!! }
        (group.title ?: "") to controls
      }
  }

  private val list: ReadingControlLists.ControlList?
    get() = ReadingControlLists.read(prefs).firstOrNull { it.id == id }

  override fun build(screen: PreferenceGroup) {
    val saved = list
    if (saved == null) {
      // Deleted, or restored settings without it: Back, once the click that got here has finished.
      afterTheClick { activity?.onBackPressedDispatcher?.onBackPressed() }
      return
    }
    val list =
      if (saved.ordered) {
        saved
      } else {
        // A list saved before lists had their own order keeps the order it was used in.
        ReadingControlLists.inMainOrder(requireContext(), prefs, saved).also {
          saveControls(it.controls)
        }
      }
    if (folderKey != null) {
      // A folder shows the controls of its group that are not in the list, as the whole screen.
      addAvailable(screen, list, groupOfFolder(folderKey))
      return
    }
    screen.action(getString(R.string.voice_profile_rename)) { rename(list) }
    screen.action(getString(R.string.title_pref_delete_reading_control_list)) {
      confirm(getString(R.string.voice_profile_delete_confirm, list.name), R.string.voice_profile_delete) {
        ReadingControlLists.write(prefs, ReadingControlLists.read(prefs).filterNot { it.id == id })
        activity?.onBackPressedDispatcher?.onBackPressed()
      }
    }
    val titles = groups.flatMap { it.second }.toMap()
    val controls = list.controls.filter { it in titles }
    val current =
      AccessibilitySuitePreferenceCategory(requireContext()).also {
        it.key = "pref_reading_control_list_current"
        it.setTitle(R.string.item_list_current)
        it.isIconSpaceReserved = false
        screen.addPreference(it)
      }
    val names = controls.map { titles.getValue(it) }
    controls.indices.forEach { index -> current.addPreference(ControlRow(requireContext(), controls, names, index)) }
    val notInList =
      AccessibilitySuitePreferenceCategory(requireContext()).also {
        it.title = getString(R.string.item_list_not_in_reading_control_list, list.name)
        it.isIconSpaceReserved = false
        screen.addPreference(it)
      }
    var anyNotInList = false
    groups.forEachIndexed { index, (title, groupControls) ->
      // Each group of the controls not in the list is a folder that opens onto its controls.
      if (groupControls.all { it.first in list.controls }) return@forEachIndexed
      anyNotInList = true
      val folder =
        preferenceManager.createPreferenceScreen(requireContext()).apply {
          key = folderKeyOf(index)
          setTitle(title)
          isIconSpaceReserved = false
        }
      addAvailable(folder, list, index)
      screen.addPreference(folder)
    }
    notInList.isVisible = anyNotInList
  }

  /** The key of the folder of the group at [index] of the screen. */
  private fun folderKeyOf(index: Int): String = "$FOLDER_KEY_PREFIX$index"

  /** The index of the group whose folder is [key], or -1. */
  private fun groupOfFolder(key: String?): Int =
    key?.removePrefix(FOLDER_KEY_PREFIX)?.toIntOrNull() ?: -1

  /**
   * Adds the controls of the group at [index] that are not in [list] to [group], each of which a
   * double tap adds at the end of the list.
   */
  private fun addAvailable(
    group: PreferenceGroup,
    list: ReadingControlLists.ControlList,
    index: Int,
  ) {
    val available = groups.getOrNull(index)?.second.orEmpty().filter { it.first !in list.controls }
    available.forEachIndexed { position, (key, name) ->
      // Focus stays in the group, on the control that takes the added one's place.
      val next = (available.getOrNull(position + 1) ?: available.getOrNull(position - 1))?.first
      group.action(name) { add(key, name, next) }.also { it.key = availableKey(key) }
    }
  }

  private fun rowKey(key: String) = "pref_reading_control_list_row_$key"

  private fun availableKey(key: String) = "pref_reading_control_list_available_$key"

  /** Saves [controls] as the reading controls of this list, in order. */
  private fun saveControls(controls: List<String>) {
    ReadingControlLists.write(
      prefs,
      ReadingControlLists.read(prefs).map {
        if (it.id != id) it else it.copy(controls = controls, ordered = true)
      },
    )
  }

  /** Moves focus to the row with [key] once the screen is built again, and says [announcement]. */
  private fun focusAfterChange(key: String?, announcement: String?) {
    val view = listView ?: return
    focusAfterLayout(view, key?.let { findPreference<Preference>(it) }, announcement)
  }

  /**
   * Adds [key] at the end of the list, and moves focus to [next] in its group. When the folder this
   * screen shows has no control left to add, the list comes back by itself, as Back shows it.
   */
  private fun add(key: String, name: CharSequence, next: String?) {
    val controls = list?.controls ?: return
    if (key in controls) return
    val announcement = getString(R.string.quick_settings_added, name)
    saveControls(controls + key)
    rebuild()
    if (folderIsEmpty()) {
      // Nothing is left in this folder, so the list of the reading control's own controls is shown
      // again, and says what the folder would have said.
      afterTheClick {
        returningAnnouncement = announcement
        activity?.onBackPressedDispatcher?.onBackPressed()
      }
      return
    }
    focusAfterChange(next?.let { availableKey(it) }, announcement)
  }

  /**
   * Runs [action] once the click that asks for it has finished, on the next loop of the main thread.
   * A Back run inside the click re-enters the fragment manager while it is still running the click's
   * transaction, so the screens this one leaves go on the next loop, and not at all when this screen
   * has gone by then.
   */
  private fun afterTheClick(action: () -> Unit) {
    Handler(Looper.getMainLooper()).post { if (isAdded) action() }
  }

  /**
   * Whether the folder this screen shows has no control left to add, so that the list is shown again
   * in its place. A folder screen always has the list behind it.
   */
  private fun folderIsEmpty(): Boolean {
    if (folderKey == null) return false
    val folder = preferenceScreen ?: return false
    return rowCount(folder) == 0 && parentFragmentManager.backStackEntryCount > 0
  }

  /** The rows [group] shows, which are its controls and not its headings. */
  private fun rowCount(group: PreferenceGroup): Int {
    var rows = 0
    for (index in 0 until group.preferenceCount) {
      val preference = group.getPreference(index)
      rows += if (preference is PreferenceGroup) rowCount(preference) else 1
    }
    return rows
  }

  private fun remove(controls: List<String>, index: Int, name: CharSequence): Boolean {
    if (index !in controls.indices) return false
    val left = controls.filterIndexed { i, _ -> i != index }
    saveControls(left)
    rebuild()
    focusAfterChange(
      left.getOrNull(minOf(index, left.size - 1))?.let { rowKey(it) },
      getString(R.string.quick_settings_removed, name),
    )
    return true
  }

  private fun move(controls: List<String>, index: Int, offset: Int): Boolean {
    val moved = ReadingControlLists.moved(controls, index, index + offset) ?: return false
    saveControls(moved)
    rebuild()
    val view = listView ?: return true
    focusAfterChange(rowKey(controls[index]), positionText(view, index + offset, moved.size))
    return true
  }

  private fun showActions(controls: List<String>, names: List<CharSequence>, index: Int, name: CharSequence) {
    val actions = ArrayList<Pair<Int, () -> Unit>>()
    actions += moveOptions(requireContext(), index, controls.size, { names }) { move(controls, index, it) }
    actions += R.string.quick_settings_remove to { remove(controls, index, name) }
    choose(name, actions.map { getString(it.first) }) { actions[it].second() }
  }

  private fun rename(list: ReadingControlLists.ControlList) {
    askText(
      getString(R.string.voice_profile_rename),
      list.name,
      hint = getString(R.string.title_pref_voice_profile_name),
    ) { name, _, _ ->
      val all = ReadingControlLists.read(prefs)
      when {
        name.isEmpty() -> ""
        all.any { it.id != id && it.name.equals(name, ignoreCase = true) } ->
          getString(R.string.reading_control_list_name_taken, name)
        else -> {
          ReadingControlLists.write(prefs, all.map { if (it.id == id) it.copy(name = name) else it })
          rebuild()
          null
        }
      }
    }
  }

  /** A reading control in the list, at [index] of [controls], whose names are [names]. */
  private inner class ControlRow(
    context: Context,
    private val controls: List<String>,
    private val names: List<CharSequence>,
    private val index: Int,
  ) : Preference(context) {
    private val name: CharSequence = names[index]

    init {
      key = rowKey(controls[index])
      isPersistent = false
      isIconSpaceReserved = false
      title = name
      setOnPreferenceClickListener {
        showActions(controls, names, index, name)
        true
      }
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
      super.onBindViewHolder(holder)
      // Rows are reused for other preferences, so every bind replaces all the actions.
      val row = holder.itemView
      setMoveActions(row, index, controls.size, { names }) { move(controls, index, it) }
      val removeText = getString(R.string.quick_settings_remove)
      ViewCompat.replaceAccessibilityAction(
        row,
        AccessibilityActionCompat(R.id.accessibility_custom_action_2, removeText),
        removeText,
      ) { _, _ ->
        remove(controls, index, name)
      }
    }
  }

  companion object {
    const val ARG_ID = "id"

    /** The start of the key of the folder of each group of reading controls. */
    private const val FOLDER_KEY_PREFIX = "pref_reading_control_list_folder_"

    /**
     * What a folder has to say when it returns to the list by itself, because its last control was
     * added, for the list to say instead: the folder it would have said it on is gone by then.
     */
    private var returningAnnouncement: String? = null
  }
}
