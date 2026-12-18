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
import android.os.Bundle
import android.os.Looper
import androidx.fragment.app.Fragment
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.gesture.GestureProfiles
import io.github.aaron_gh.sandfly.screenreader.notifications.NotificationCodeFragment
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
 * Opens every folder Quick Tasks and a gesture profile show, the way each screen does, so that a
 * folder either screen cannot show as a whole screen fails here rather than on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GestureFolderScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private val controllers = mutableListOf<ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>>()

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
  }

  @After
  fun tearDown() {
    for (controller in controllers) {
      controller.pause().stop().destroy()
    }
    controllers.clear()
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
  }

  private fun idle() = shadowOf(Looper.getMainLooper()).idle()

  private fun open(
    screen: Class<out Fragment>,
    args: Bundle = Bundle(),
  ): ActivityController<SandFlyPreferencesActivity.SandFlySubSettings> {
    val controller =
      Robolectric.buildActivity(
          SandFlyPreferencesActivity.SandFlySubSettings::class.java,
          Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
            .putExtra(BasePreferencesActivity.FRAGMENT_NAME, screen.name)
            .putExtra(BasePreferencesActivity.FRAGMENT_ARGS, args),
        )
        .setup()
    controllers += controller
    idle()
    return controller
  }

  private fun top(controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>): Fragment =
    controller.get().supportFragmentManager.findFragmentById(
      io.github.aaron_gh.sandfly.utils.R.id.preference_root
    )!!

  /**
   * The folders [fragment] shows, in its order: one for each category of the Gestures screen that
   * has gestures. They are read from the screen rather than from a list here, so a folder the
   * screen makes but cannot show fails the test.
   */
  private fun folders(fragment: NotificationCodeFragment): List<PreferenceScreen> {
    val screen = fragment.preferenceScreen ?: return emptyList()
    return (0 until screen.preferenceCount)
      .map { screen.getPreference(it) }
      .filterIsInstance<PreferenceScreen>()
      .filter { it.isVisible }
  }

  /** The rows [group] lists, which are its gestures and not its headings. */
  private fun rows(group: PreferenceGroup): List<Preference> {
    val found = mutableListOf<Preference>()
    for (index in 0 until group.preferenceCount) {
      val preference = group.getPreference(index)
      if (preference is PreferenceGroup) found += rows(preference) else found += preference
    }
    return found
  }

  /** Opens each folder [fragment] shows and checks it comes up as a screen of its own. */
  private fun opensEveryFolder(
    controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>,
    fragment: NotificationCodeFragment,
  ) {
    val folders = folders(fragment)
    assertTrue(folders.toString(), folders.isNotEmpty())
    for (folder in folders) {
      val key = folder.key
      assertNotNull(key, key)
      val title = folder.title
      assertTrue(key!!, fragment.onPreferenceStartScreen(fragment, folder))
      idle()
      val opened = top(controller)
      assertEquals(opened.toString(), fragment.javaClass, opened.javaClass)
      val screen = opened as NotificationCodeFragment
      // The folder is the whole screen, and it has the gestures it lists.
      assertEquals(key, screen.arguments?.getString(SandFlyBaseFragment.ARG_ROOT_KEY))
      assertTrue(title.toString(), rows(screen.preferenceScreen!!).isNotEmpty())
      // Nothing inside it is collapsed: every gesture is shown as soon as the folder opens.
      assertTrue(title.toString(), rows(screen.preferenceScreen!!).all { it.isVisible })
      // The app bar says the category's name, not the name of the screen it was opened from.
      assertEquals(title, controller.get().title)
      // Back to the screen of folders, as Back does.
      controller.get().supportFragmentManager.popBackStackImmediate()
      idle()
      assertEquals(top(controller).toString(), fragment.javaClass, top(controller).javaClass)
    }
  }

  @Test
  fun quickTasksOpensEachCategoryAsItsOwnScreen() {
    val controller = open(QuickTasksFragment::class.java)
    val fragment = top(controller) as QuickTasksFragment
    opensEveryFolder(controller, fragment)
  }

  @Test
  fun aGestureProfileOpensEachCategoryAsItsOwnScreen() {
    val prefs = SharedPreferencesUtils.getSharedPreferences(context)
    GestureProfiles.write(
      prefs,
      listOf(GestureProfiles.Profile(GestureProfiles.newId(), "Test profile", emptyMap())),
    )
    val id = GestureProfiles.read(prefs).first().id
    val controller =
      open(GestureProfileFragment::class.java, Bundle().apply { putString(GestureProfileFragment.ARG_ID, id) })
    val fragment = top(controller) as GestureProfileFragment
    opensEveryFolder(controller, fragment)
  }

  @Test
  fun theActionRowsStayOnTheScreenAndAreNotFolders() {
    val controller = open(QuickTasksFragment::class.java)
    val fragment = top(controller) as QuickTasksFragment
    val screen = fragment.preferenceScreen!!
    val first = (0 until screen.preferenceCount).map { screen.getPreference(it) }
    // The two rows at the top act; they do not open a screen.
    assertFalse(first[0].toString(), first[0] is PreferenceScreen)
    assertFalse(first[1].toString(), first[1] is PreferenceScreen)
    assertEquals(context.getString(R.string.command_perform_gesture), first[0].title)
    assertEquals(context.getString(R.string.title_pref_reset_quick_tasks), first[1].title)
    // Everything after them is a folder.
    assertTrue(first.drop(2).all { it is PreferenceScreen })
  }
}
