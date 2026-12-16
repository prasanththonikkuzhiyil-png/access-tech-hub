/* Copyright 2026 SandFly contributors. Licensed under the Apache License, Version 2.0. */
package io.github.aaron_gh.sandfly.screenreader.selector

import android.content.Context
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import io.github.aaron_gh.sandfly.screenreader.Pipeline
import io.github.aaron_gh.sandfly.screenreader.focusmanagement.AccessibilityFocusMonitor
import io.github.aaron_gh.sandfly.screenreader.preference.ItemOrder
import io.github.aaron_gh.sandfly.screenreader.selector.SelectorController.Setting
import io.github.aaron_gh.sandfly.utils.FormFactorUtils
import io.github.aaron_gh.sandfly.utils.monitor.CollectionState
import com.google.common.collect.ImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

/** First reading control selects the first entry of the list next and previous go through. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FirstReadingControlTest {
  private val context = RuntimeEnvironment.getApplication().also { FormFactorUtils.initialize(it) }
  private val prefs =
    context.getSharedPreferences("first-reading-control", Context.MODE_PRIVATE).also {
      it.edit().clear().commit()
    }
  private val controller =
    (SelectorController::class.java.constructors.single { it.parameterCount == 11 }
      .newInstance(
        context,
        Pipeline.FeedbackReturner { true },
        null,
        object : AccessibilityFocusMonitor(null, null, null) {
          override fun getAccessibilityFocus(useInputFocusIfEmpty: Boolean) =
            null as AccessibilityNodeInfoCompat?
        },
        null,
        null,
        null,
        null,
        null,
        null,
        CollectionState(),
      ) as SelectorController)
      .apply {
        ReflectionHelpers.setField(this, "prefs", prefs)
        ReflectionHelpers.setField(this, "contextualSettings", ImmutableList.of<Any>())
        ReflectionHelpers.setField(this, "hiddenSettings", ImmutableList.of<Setting>())
      }

  private fun key(setting: Setting) = context.getString(setting.prefKeyResId)

  /** Leaves only [settings] on in the main list. */
  private fun mainList(vararg settings: Setting) {
    val editor = prefs.edit()
    for (setting in Setting.values()) {
      editor.putBoolean(key(setting), setting in settings)
    }
    editor.commit()
  }

  /**
   * Leaves only [settings] on in the web list. A control in both lists keeps its web switch, which
   * is the switch the web screen writes; a web only control has no second switch and keeps its own.
   */
  private fun webList(vararg settings: Setting) {
    val editor = prefs.edit()
    for (setting in Setting.values()) {
      if (!SelectorController.inWebList(setting)) continue
      val switch =
        if (SelectorController.inBothLists(setting)) SelectorController.webSwitchKey(key(setting))
        else key(setting)
      editor.putBoolean(switch, setting in settings)
    }
    editor.commit()
  }

  @Test
  fun webList_followsTheOrderItsOwnScreenSaved() {
    mainList(Setting.GRANULARITY_CHARACTERS, Setting.GRANULARITY_WORDS)
    webList(Setting.GRANULARITY_CHARACTERS, Setting.GRANULARITY_WEB_LANDMARKS)
    // The web screen keeps its own order; it is the one the web list follows.
    ItemOrder.save(
      prefs,
      ItemOrder.READING_CONTROLS_WEB_KEY,
      listOf(key(Setting.GRANULARITY_WEB_LANDMARKS), key(Setting.GRANULARITY_CHARACTERS)),
    )
    ItemOrder.save(
      prefs,
      ItemOrder.READING_CONTROLS_KEY,
      listOf(key(Setting.GRANULARITY_CHARACTERS), key(Setting.GRANULARITY_WEB_LANDMARKS)),
    )
    assertEquals(Setting.GRANULARITY_CHARACTERS, controller.firstRotorEntry(false))
    assertEquals(Setting.GRANULARITY_WEB_LANDMARKS, controller.firstRotorEntry(true))
  }

  @Test
  fun mainList_firstIsTheFirstReadingControlInTheUsersOrder() {
    mainList(Setting.GRANULARITY_CHARACTERS, Setting.GRANULARITY_WORDS, Setting.GRANULARITY_HEADINGS)
    assertEquals(Setting.GRANULARITY_CHARACTERS, controller.firstRotorEntry())

    ItemOrder.save(
      prefs,
      ItemOrder.READING_CONTROLS_KEY,
      listOf(key(Setting.GRANULARITY_WORDS), key(Setting.GRANULARITY_CHARACTERS)),
    )
    assertEquals(Setting.GRANULARITY_WORDS, controller.firstRotorEntry())
  }

  /**
   * The standard list and the web list are separate: each has its own first reading control, and a
   * control of one is not the first of the other.
   */
  @Test
  fun standardListAndWebList_eachHaveTheirOwnFirst() {
    // Words is only on in the standard list; Landmarks is only on in the web list. Characters is on
    // in both, each list with its own switch, so the two lists still show themselves apart.
    mainList(Setting.GRANULARITY_CHARACTERS, Setting.GRANULARITY_WORDS)
    webList(Setting.GRANULARITY_CHARACTERS, Setting.GRANULARITY_WEB_LANDMARKS)

    // One saved order, read by both lists; each takes its first control from its own entries.
    ItemOrder.save(
      prefs,
      ItemOrder.READING_CONTROLS_KEY,
      listOf(
        key(Setting.GRANULARITY_WORDS),
        key(Setting.GRANULARITY_CHARACTERS),
        key(Setting.GRANULARITY_WEB_LANDMARKS),
      ),
    )
    assertEquals(Setting.GRANULARITY_WORDS, controller.firstRotorEntry(false))
    assertEquals(Setting.GRANULARITY_CHARACTERS, controller.firstRotorEntry(true))

    ItemOrder.save(
      prefs,
      ItemOrder.READING_CONTROLS_KEY,
      listOf(
        key(Setting.GRANULARITY_WEB_LANDMARKS),
        key(Setting.GRANULARITY_WORDS),
        key(Setting.GRANULARITY_CHARACTERS),
      ),
    )
    assertEquals(Setting.GRANULARITY_WORDS, controller.firstRotorEntry(false))
    assertEquals(Setting.GRANULARITY_WEB_LANDMARKS, controller.firstRotorEntry(true))
  }

  @Test
  fun readingControlListInUse_firstIsTheFirstOfThatList() {
    mainList(Setting.GRANULARITY_CHARACTERS, Setting.GRANULARITY_WORDS)
    ReadingControlLists.write(
      prefs,
      listOf(
        ReadingControlLists.ControlList(
          "speech",
          "Speech",
          listOf(key(Setting.GRANULARITY_WORDS), key(Setting.GRANULARITY_HEADINGS)),
        )
      ),
    )
    ReadingControlLists.setInUse(prefs, "speech")
    assertEquals(Setting.GRANULARITY_WORDS, controller.firstRotorEntry())

    ReadingControlLists.setInUse(prefs, "")
    assertEquals(Setting.GRANULARITY_CHARACTERS, controller.firstRotorEntry())
  }

  @Test
  fun noReadingControls_noFirst() {
    mainList()
    assertNull(controller.firstRotorEntry())
  }
}
