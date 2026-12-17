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

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Looper
import android.view.ContextThemeWrapper
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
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
 * Opens every folder of the Gestures screen the way the screen does, so that a folder the screen
 * cannot show as a whole screen fails here rather than on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GestureFolderScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private lateinit var folders: SandFlyGestureShortcutPreferenceFragment

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
    val intent =
      Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
        .putExtra(
          BasePreferencesActivity.FRAGMENT_NAME,
          SandFlyGestureShortcutPreferenceFragment::class.java.name,
        )
    controller =
      Robolectric.buildActivity(SandFlyPreferencesActivity.SandFlySubSettings::class.java, intent)
        .setup()
    idle()
    folders = top()
  }

  @After
  fun tearDown() {
    controller.pause().stop().destroy()
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
  }

  private fun idle() = shadowOf(Looper.getMainLooper()).idle()

  private fun top(): SandFlyGestureShortcutPreferenceFragment =
    controller.get().supportFragmentManager.findFragmentById(
      io.github.aaron_gh.sandfly.utils.R.id.preference_root
    ) as SandFlyGestureShortcutPreferenceFragment

  /** The folders of the Gestures screen, in the order the screen lists them. */
  @SuppressLint("RestrictedApi")
  private fun folderKeys(): List<String> {
    val themed = ContextThemeWrapper(context, R.style.SandFlySettings)
    val gestures = PreferenceManager(themed).inflateFromResource(themed, R.xml.gesture_preferences, null)
    return (0 until gestures.preferenceCount).mapNotNull { index ->
      (gestures.getPreference(index) as? PreferenceScreen)?.key
    }
  }

  @Test
  fun everyFolderOpensAsItsOwnScreen() {
    val keys = folderKeys()
    assertEquals(11, keys.size)
    for (key in keys) {
      val folder = folders.preferenceScreen?.findPreference<PreferenceScreen>(key)
      assertNotNull(key, folder)
      assertTrue(key, folders.onPreferenceStartScreen(folders, folder!!))
      idle()
      val opened = top()
      // The folder is the whole screen, and it has the rows it lists.
      assertEquals(key, opened.preferenceScreen?.key)
      assertTrue(key, (opened.preferenceScreen?.preferenceCount ?: 0) > 0)
      // The app bar says the folder's name, not the name of the screen of folders.
      assertEquals(folder.title, controller.get().title)
      // Back to the screen of folders, as Back does.
      controller.get().supportFragmentManager.popBackStackImmediate()
      idle()
      folders = top()
    }
  }
}
