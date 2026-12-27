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

package io.github.aaron_gh.sandfly.screenreader.blacklist

import android.os.Bundle
import android.text.InputType
import android.widget.Toast
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreference
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.notifications.NotificationCodeFragment
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils

/**
 * Speech > Content blacklist: a new entry, then the apps with entries, each app opening a screen of
 * its own with its entries. An entry is removed by activating it twice, so that a removal is
 * confirmed without a dialog, and each app has a row that removes all of its entries the same way.
 * An app is listed only while it has an entry, so the list can never hold an app with nothing in it,
 * and removing an app's last entry takes the app off the list.
 */
class ContentBlacklistFragment : NotificationCodeFragment(R.string.title_pref_content_blacklist) {

  /** What has been activated once and is waiting for the second activation to happen. */
  private val waiting = mutableSetOf<String>()

  /** The app whose entries this screen shows, or null for the list of apps. */
  private var shownApp: String? = null

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    preferenceManager.setStorageDeviceProtected()
    prefs = SharedPreferencesUtils.getSharedPreferences(requireContext())
    preferenceScreen = preferenceManager.createPreferenceScreen(requireContext())
    // The screen an app's row opened shows that app's entries: the row's key names the app, and the
    // screen that lists the apps is the one with no key.
    shownApp =
      rootKey?.takeIf { it.startsWith(APP_KEY_PREFIX) }?.removePrefix(APP_KEY_PREFIX)
  }

  /** An app's screen says the app's name in the app bar, not the name of the list. */
  override fun getTitle(): CharSequence =
    arguments?.getCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE)
      ?: getText(R.string.title_pref_content_blacklist)

  override fun build(screen: PreferenceGroup) {
    // An entry the app cannot use is dropped and saved away here, so that an app left with nothing
    // in it by an older version goes away as soon as the screen is opened.
    ContentBlacklist.prune(prefs)
    val app = shownApp
    if (app == null) {
      buildList(screen)
    } else {
      buildApp(screen, app)
    }
  }

  /** The apps with entries, each opening onto its entries, under the row that starts a new entry. */
  private fun buildList(screen: PreferenceGroup) {
    val context = requireContext()
    screen.addPreference(
      AccessibilitySuitePreference(context).apply {
        key = KEY_NEW
        title = getString(R.string.content_blacklist_new)
        summary = getString(R.string.content_blacklist_new_summary)
        isIconSpaceReserved = false
        setOnPreferenceClickListener {
          newEntry()
          true
        }
      }
    )
    val apps = ContentBlacklist.apps(prefs)
    if (apps.isEmpty()) {
      screen.addPreference(emptyRow())
      return
    }
    for ((app, name) in apps) {
      val appScreen = preferenceManager.createPreferenceScreen(context)
      appScreen.title = name
      appScreen.key = APP_KEY_PREFIX + app
      appScreen.isIconSpaceReserved = false
      // The entries are in the row's own screen as well, so that the row opens onto them whether
      // the screen under it is this one or the screen of its own that the row opens.
      fillApp(appScreen, app)
      screen.addPreference(appScreen)
    }
  }

  /** One app's entries, under the row that removes them all. */
  private fun buildApp(screen: PreferenceGroup, app: String) {
    if (!fillApp(screen, app)) {
      // Nothing is left for the app: the list is the screen to be on, and it no longer shows it.
      backToList()
    }
  }

  /**
   * Adds one app's entries and the row that removes them all, and returns false when it has none.
   */
  private fun fillApp(screen: PreferenceGroup, app: String): Boolean {
    val entries = ContentBlacklist.forApp(prefs, app)
    if (entries.isEmpty()) {
      return false
    }
    for (entry in entries) {
      screen.addPreference(entryRow(app, entry))
    }
    screen.addPreference(removeAllRow(app))
    return true
  }

  /** Shown in place of the apps when nothing is in the list. */
  private fun emptyRow(): Preference =
    AccessibilitySuitePreference(requireContext()).apply {
      key = KEY_EMPTY
      title = getString(R.string.content_blacklist_empty)
      isIconSpaceReserved = false
    }

  /** Asks which app the new entry is for, then what it says and how it matches. */
  private fun newEntry() {
    chooseApp { packageName, name ->
      // Nothing is saved until the text is: a cancelled dialog leaves no app behind.
      if (packageName.isEmpty()) {
        return@chooseApp
      }
      editEntry(packageName, name.ifBlank { packageName }, null)
    }
  }

  /** Asks for the text and the way it matches, and saves the entry. */
  private fun editEntry(app: String, appName: String, existing: ContentBlacklist.Entry?) {
    val modes = ContentBlacklist.MODES
    val choice =
      DialogChoice(
        getString(R.string.content_blacklist_match),
        modes.map { getString(modeLabel(it)) },
        modes.indexOf(existing?.mode ?: ContentBlacklist.MODE_EXACT).coerceAtLeast(0),
      )
    askText(
      title = getString(R.string.content_blacklist_edit_content),
      text = existing?.match.orEmpty(),
      hint = getString(R.string.content_blacklist_edit_hint),
      choice = choice,
      inputType = InputType.TYPE_CLASS_TEXT,
    ) { text, _, _ ->
      if (text.isBlank()) {
        return@askText getString(R.string.content_blacklist_need_text)
      }
      ContentBlacklist.addTyped(prefs, app, appName, text, modes[choice.selected])
      rebuild()
      null
    }
  }

  private fun entryRow(app: String, entry: ContentBlacklist.Entry): Preference {
    val row = AccessibilitySuitePreference(requireContext())
    row.title = entry.announcement
    row.summary =
      if (entry.isWords) {
        // A word entry names the words it drops and where: on the item it was added from, or, for
        // an entry from an earlier version, anywhere in the app.
        getString(
          if (entry.isForItem) R.string.content_blacklist_kind_words
          else R.string.content_blacklist_kind_words_app,
          entry.match,
        )
      } else {
        getString(
          when {
            entry.isActions -> R.string.content_blacklist_kind_actions
            entry.isHint -> R.string.content_blacklist_kind_hint
            else -> R.string.content_blacklist_kind_item
          }
        ) + " " + getString(modeLabel(entry.mode))
      }
    row.key = "entry_${app}_${entry.kind}_${entry.match.hashCode()}_${entry.mode}"
    row.isIconSpaceReserved = false
    row.setOnPreferenceClickListener {
      val mark = "entry:$app:${entry.kind}:${entry.mode}:${entry.match}"
      if (waiting.remove(mark)) {
        ContentBlacklist.remove(prefs, entry)
        say(getString(R.string.content_blacklist_removed))
        if (ContentBlacklist.forApp(prefs, app).isEmpty()) {
          // The app has no entry left, so it is no longer in the list: go back to the list.
          backToList()
        } else {
          rebuild()
        }
      } else {
        waiting.add(mark)
        row.summary = getString(R.string.content_blacklist_remove_confirm)
        say(row.summary.toString())
      }
      true
    }
    return row
  }

  private fun removeAllRow(app: String): Preference {
    val row = AccessibilitySuitePreference(requireContext())
    row.title = getString(R.string.content_blacklist_remove_all)
    row.key = "remove_all_$app"
    row.isIconSpaceReserved = false
    row.setOnPreferenceClickListener {
      val mark = "all:$app"
      if (waiting.remove(mark)) {
        ContentBlacklist.removeAll(prefs, app)
        say(getString(R.string.content_blacklist_removed))
        backToList()
      } else {
        waiting.add(mark)
        row.summary = getString(R.string.content_blacklist_remove_all_confirm)
        say(row.summary.toString())
      }
      true
    }
    return row
  }

  /** Leaves an app's screen for the list of apps, which no longer shows an app with no entries. */
  private fun backToList() {
    parentFragmentManager.popBackStack()
  }

  private fun modeLabel(mode: String): Int =
    when (mode) {
      ContentBlacklist.MODE_START -> R.string.content_blacklist_mode_start
      ContentBlacklist.MODE_END -> R.string.content_blacklist_mode_end
      ContentBlacklist.MODE_CONTAINS -> R.string.content_blacklist_mode_contains
      else -> R.string.content_blacklist_mode_exact
    }

  /** Says what happened, and shows it, so that it is heard as well as read. */
  private fun say(text: String) {
    Toast.makeText(requireContext(), text, Toast.LENGTH_SHORT).show()
  }

  private companion object {
    /** The key of the row that starts a new entry. */
    const val KEY_NEW = "content_blacklist_new"

    /** The key of the row shown when nothing is in the list. */
    const val KEY_EMPTY = "content_blacklist_empty"

    /** The key of an app's screen is this and the app's package, which names the app it shows. */
    const val APP_KEY_PREFIX = "content_blacklist_app_"
  }
}
