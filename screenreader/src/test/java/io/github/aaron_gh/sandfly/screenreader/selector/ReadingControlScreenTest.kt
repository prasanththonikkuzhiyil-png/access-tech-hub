/* Copyright 2026 SandFly contributors. Licensed under the Apache License, Version 2.0. */
package io.github.aaron_gh.sandfly.screenreader.selector

import android.content.Intent
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.preference.ItemOrder
import io.github.aaron_gh.sandfly.screenreader.preference.SandFlyPreferencesActivity
import io.github.aaron_gh.sandfly.utils.FormFactorUtils
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import io.github.aaron_gh.sandfly.utils.preference.BasePreferencesActivity
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

/** The two reading control screens: one flat list of switches each, for its own list. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingControlScreenTest {
  private val context = RuntimeEnvironment.getApplication()
  private lateinit var controller: ActivityController<SandFlyPreferencesActivity.SandFlySubSettings>
  private val prefs by lazy { SharedPreferencesUtils.getSharedPreferences(context) }

  @Before
  fun setUp() {
    FormFactorUtils.initialize(context)
    prefs.edit().clear().commit()
  }

  @After
  fun tearDown() {
    controller.pause().stop().destroy()
    prefs.edit().clear().commit()
  }

  private fun open(fragmentClass: Class<out PreferenceFragmentCompat>): PreferenceFragmentCompat {
    val intent =
      Intent(context, SandFlyPreferencesActivity.SandFlySubSettings::class.java)
        .putExtra(BasePreferencesActivity.FRAGMENT_NAME, fragmentClass.name)
    controller =
      Robolectric.buildActivity(SandFlyPreferencesActivity.SandFlySubSettings::class.java, intent).setup()
    return controller.get().supportFragmentManager.findFragmentById(
      io.github.aaron_gh.sandfly.utils.R.id.preference_root
    ) as PreferenceFragmentCompat
  }

  private fun key(resId: Int) = context.getString(resId)

  @Test
  fun standardScreenSavesTheStandardOrderOnly() {
    open(StandardReadingControlScreen::class.java)
    assertTrue(prefs.contains(ItemOrder.READING_CONTROLS_KEY))
    assertFalse(prefs.contains(ItemOrder.READING_CONTROLS_WEB_KEY))
  }

  @Test
  fun webScreenSavesTheWebOrderOnly() {
    open(WebReadingControlScreen::class.java)
    assertTrue(prefs.contains(ItemOrder.READING_CONTROLS_WEB_KEY))
    assertFalse(prefs.contains(ItemOrder.READING_CONTROLS_KEY))
  }

  @Test
  fun standardScreenHasTheStandardControlsAndNoWebOnes() {
    val fragment = open(StandardReadingControlScreen::class.java)
    assertNotNull(fragment.findPreference<Preference>(key(R.string.pref_selector_granularity_links_key)))
    assertNotNull(fragment.findPreference<Preference>(key(R.string.pref_selector_granularity_characters_key)))
    assertNull(fragment.findPreference<Preference>(key(R.string.pref_selector_granularity_headings_key)))
    assertNotNull(
      fragment.findPreference<Preference>(ItemOrder.READING_CONTROLS_KEY + "_restore_default_order")
    )
  }

  @Test
  fun webScreenHasTheWebControlsAndTheSharedOnesUnderTheirOwnKey() {
    val fragment = open(WebReadingControlScreen::class.java)
    val links = key(R.string.pref_selector_granularity_links_key)
    val characters = key(R.string.pref_selector_granularity_characters_key)
    assertNotNull(fragment.findPreference<Preference>(key(R.string.pref_selector_granularity_headings_key)))
    assertNotNull(fragment.findPreference<Preference>(SelectorController.webSwitchKey(links)))
    // The text controls are in both lists now, each with its own switch here.
    assertNotNull(fragment.findPreference<Preference>(SelectorController.webSwitchKey(characters)))
    // A control that is standard only stays off this screen.
    assertNull(fragment.findPreference<Preference>(key(R.string.pref_selector_speech_rate_key)))
  }
}
