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

import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.fragment.app.Fragment
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.preference.SandFlyPreferencesActivity
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment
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
 * Opens every folder a reading control list shows, the way the list does, and adds controls from
 * inside one, so that a folder the list cannot show as a whole screen fails here rather than on a
 * phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingControlListFolderScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private lateinit var list: ReadingControlListFragment

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
    val prefs = SharedPreferencesUtils.getSharedPreferences(context)
    ReadingControlLists.write(prefs, listOf(ReadingControlLists.ControlList(ID, NAME, emptyList())))
    controller =
      Robolectric.buildActivity(
          SandFlyPreferencesActivity.SandFlySubSettings::class.java,
          Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
            .putExtra(BasePreferencesActivity.FRAGMENT_NAME, ReadingControlListFragment::class.java.name)
            .putExtra(
              BasePreferencesActivity.FRAGMENT_ARGS,
              Bundle().apply { putString(ReadingControlListFragment.ARG_ID, ID) },
            ),
        )
        .setup()
    idle()
    list = top() as ReadingControlListFragment
  }

  @After
  fun tearDown() {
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
   * The folders the list shows, in its order: one for each group of reading controls that still has
   * a control to add. The list leaves out a group whose controls are all in the list, so the folders
   * are read from the screen rather than from a list here.
   */
  private fun folders(): List<PreferenceScreen> {
    val screen = list.preferenceScreen ?: return emptyList()
    return (0 until screen.preferenceCount)
      .map { screen.getPreference(it) }
      .filterIsInstance<PreferenceScreen>()
      .filter { it.isVisible }
  }

  /** The controls [group] lists, which are its rows and not its headings. */
  private fun rows(group: PreferenceGroup): List<Preference> {
    val found = mutableListOf<Preference>()
    for (index in 0 until group.preferenceCount) {
      val preference = group.getPreference(index)
      if (preference is PreferenceGroup) found += rows(preference) else found += preference
    }
    return found
  }

  /** Whether the list still shows its Current section, which it always has. */
  private fun showsCurrent(): Boolean {
    val screen = list.preferenceScreen ?: return false
    val current = context.getString(R.string.item_list_current)
    return (0 until screen.preferenceCount).any { screen.getPreference(it).title == current }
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
      assertTrue(opened.toString(), opened is ReadingControlListFragment)
      val screen = opened as ReadingControlListFragment
      // The folder is the whole screen, and it has the controls it lists.
      assertEquals(key, screen.arguments?.getString(SandFlyBaseFragment.ARG_ROOT_KEY))
      assertTrue(title.toString(), (screen.preferenceScreen?.preferenceCount ?: 0) > 0)
      // The app bar says the group's name, not the name of the list.
      assertEquals(title, controller.get().title)
      // Back to the list, as Back does.
      controller.get().supportFragmentManager.popBackStackImmediate()
      idle()
      assertTrue(top().toString(), top() is ReadingControlListFragment)
      list = top() as ReadingControlListFragment
    }
  }

  @Test
  fun aFolderWithControlsLeftStaysOpenWhenOneIsAdded() {
    val folder = folders().first { rows(it).size > 1 }
    val key = folder.key!!
    assertTrue(list.onPreferenceStartScreen(list, folder))
    idle()
    val opened = top() as ReadingControlListFragment
    val controls = rows(opened.preferenceScreen!!)
    val first = controls.first()
    first.performClick()
    settle()
    // The folder still has controls, so it stays open, without the control just added.
    val still = top()
    assertTrue(still.toString(), still is ReadingControlListFragment)
    assertEquals(key, (still as ReadingControlListFragment).arguments?.getString(SandFlyBaseFragment.ARG_ROOT_KEY))
    assertTrue(rows(still.preferenceScreen!!).none { it === first })
  }

  @Test
  fun addingTheLastControlOfAFolderShowsTheListAgain() {
    // The folder with the fewest controls, so that the test adds the fewest of them.
    val folder = folders().minByOrNull { rows(it).size }!!
    val key = folder.key!!
    assertTrue(list.onPreferenceStartScreen(list, folder))
    idle()
    val opened = top() as ReadingControlListFragment
    assertEquals(key, opened.arguments?.getString(SandFlyBaseFragment.ARG_ROOT_KEY))
    val controls = rows(opened.preferenceScreen!!)
    assertTrue(controls.toString(), controls.isNotEmpty())
    for ((index, control) in controls.withIndex()) {
      // A control a rebuild took out of the folder is not added twice.
      if (control.parent == null) continue
      control.performClick()
      if (index != controls.lastIndex) idle()
    }
    // The folder has no control left, so the list is shown again, as Back shows it.
    assertFalse(controller.get().isFinishing)
    settle()
    assertTrue(top().toString(), top() is ReadingControlListFragment)
    list = top() as ReadingControlListFragment
    assertTrue(folders().toString(), folders().none { it.key == key })
    assertTrue(folders().toString(), folders().isNotEmpty())
  }

  @Test
  fun theListStaysWhenEveryControlIsInIt() {
    // Adds every control of every folder: the list still has its Current section, so it stays.
    var rounds = 0
    while (folders().isNotEmpty() && rounds++ < 40) {
      val folder = folders().first()
      assertTrue(list.onPreferenceStartScreen(list, folder))
      idle()
      val opened = top() as ReadingControlListFragment
      for (control in rows(opened.preferenceScreen!!)) {
        if (control.parent == null) continue
        control.performClick()
      }
      settle()
      assertTrue(top().toString(), top() is ReadingControlListFragment)
      list = top() as ReadingControlListFragment
    }
    assertTrue(folders().toString(), folders().isEmpty())
    assertFalse(controller.get().isFinishing)
    assertTrue(showsCurrent())
  }

  private companion object {
    const val ID = "test-list"
    const val NAME = "Test list"
  }
}
