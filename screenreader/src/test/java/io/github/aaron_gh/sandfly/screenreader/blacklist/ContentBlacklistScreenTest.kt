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

import android.content.Intent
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
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
 * Opens the Content blacklist screen the way the settings do, and opens an app's row the way the
 * list does, so that a screen a person cannot get past fails here rather than on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ContentBlacklistScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private lateinit var list: ContentBlacklistFragment

  private val prefs
    get() = SharedPreferencesUtils.getSharedPreferences(context)

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    prefs.edit().clear().commit()
    ContentBlacklist.addTyped(prefs, APP, APP_NAME, SAID, ContentBlacklist.MODE_EXACT)
    controller =
      Robolectric.buildActivity(
          SandFlyPreferencesActivity.SandFlySubSettings::class.java,
          Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
            .putExtra(
              BasePreferencesActivity.FRAGMENT_NAME,
              ContentBlacklistFragment::class.java.name,
            ),
        )
        .setup()
    idle()
    list = top() as ContentBlacklistFragment
  }

  @After
  fun tearDown() {
    controller.pause().stop().destroy()
    prefs.edit().clear().commit()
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

  private fun rows(group: PreferenceGroup): List<Preference> =
    (0 until group.preferenceCount).map { group.getPreference(it) }

  /** The rows of the list of apps, which are its rows and not those of an app's screen. */
  private fun listRows(): List<Preference> = rows(list.preferenceScreen!!)

  private fun appRow(): PreferenceScreen =
    listRows().filterIsInstance<PreferenceScreen>().single()

  @Test
  fun theNewEntryRowSaysWhatItDoes() {
    val row = listRows().first()
    assertEquals(context.getString(R.string.content_blacklist_new), row.title)
    assertEquals(context.getString(R.string.content_blacklist_new_summary), row.summary)
    assertNotEquals(
      context.getString(R.string.summary_pref_content_blacklist),
      row.summary,
    )
  }

  @Test
  fun anAppWithAnEntryIsListedUnderTheNewEntryRow() {
    val apps = listRows().filterIsInstance<PreferenceScreen>()
    assertEquals(1, apps.size)
    assertEquals(APP_NAME, apps[0].title)
    assertEquals("content_blacklist_app_$APP", apps[0].key)
  }

  @Test
  fun activatingAnAppRowOpensThatAppsEntries() {
    val folder = appRow()
    val key = folder.key!!
    assertTrue(list.onPreferenceStartScreen(list, folder))
    idle()

    val opened = top()
    assertTrue(opened.toString(), opened is ContentBlacklistFragment)
    opened as ContentBlacklistFragment
    // The screen the row opened shows the app's entries, not the list again.
    assertEquals(key, opened.arguments?.getString(SandFlyBaseFragment.ARG_ROOT_KEY))
    val shown = rows(opened.preferenceScreen!!)
    assertEquals(SAID, shown.first().title)
    assertEquals(context.getString(R.string.content_blacklist_remove_all), shown.last().title)
    // The app bar says the app's name, not the name of the list.
    assertEquals(APP_NAME, controller.get().title)
  }

  @Test
  fun removingAnAppsLastEntryTakesTheAppOffTheList() {
    assertTrue(list.onPreferenceStartScreen(list, appRow()))
    idle()
    val opened = top() as ContentBlacklistFragment
    val entry = rows(opened.preferenceScreen!!).first()
    entry.performClick()
    settle()
    entry.performClick()
    settle()

    assertTrue(ContentBlacklist.read(prefs).isEmpty())
    // The screen is the list again, and the app is no longer in it.
    assertTrue(top().toString(), top() is ContentBlacklistFragment)
    list = top() as ContentBlacklistFragment
    assertTrue(listRows().filterIsInstance<PreferenceScreen>().isEmpty())
    assertEquals(
      context.getString(R.string.content_blacklist_empty),
      listRows().last().title,
    )
  }

  @Test
  fun removeAllForAnAppTakesTheAppOffTheList() {
    assertTrue(list.onPreferenceStartScreen(list, appRow()))
    idle()
    val opened = top() as ContentBlacklistFragment
    val removeAll = rows(opened.preferenceScreen!!).last()
    removeAll.performClick()
    settle()
    removeAll.performClick()
    settle()

    assertTrue(ContentBlacklist.read(prefs).isEmpty())
    list = top() as ContentBlacklistFragment
    assertTrue(listRows().filterIsInstance<PreferenceScreen>().isEmpty())
  }

  @Test
  fun anEntryWithNothingToShowIsDroppedWhenTheScreenOpens() {
    // An entry an older version could have left: it names an app but says nothing, so the app would
    // be listed with no entry a person could hear.
    val broken =
      JSONArray()
        .put(
          JSONObject()
            .put("kind", "item")
            .put("app", APP)
            .put("appName", APP_NAME)
            .put("match", SAID)
            .put("mode", ContentBlacklist.MODE_EXACT)
            .put("announcement", ""),
        )
    prefs.edit().putString(ContentBlacklist.KEY, broken.toString()).commit()

    controller.pause().stop().destroy()
    controller =
      Robolectric.buildActivity(
          SandFlyPreferencesActivity.SandFlySubSettings::class.java,
          Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
            .putExtra(
              BasePreferencesActivity.FRAGMENT_NAME,
              ContentBlacklistFragment::class.java.name,
            ),
        )
        .setup()
    idle()
    list = top() as ContentBlacklistFragment

    assertTrue(ContentBlacklist.read(prefs).isEmpty())
    assertTrue(listRows().filterIsInstance<PreferenceScreen>().isEmpty())
    assertNotNull(listRows().last().title)
  }

  private companion object {
    const val APP = "com.example.chat"
    const val APP_NAME = "Chat"
    const val SAID = "Double tap and hold to record"
  }
}
