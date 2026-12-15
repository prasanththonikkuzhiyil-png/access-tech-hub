/*
 * Copyright 2026 Backtalk contributors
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

package io.github.aaron_gh.sandfly.screenreader.trainingcommon.content

import android.accessibilityservice.AccessibilityService.GESTURE_3_FINGER_SINGLE_TAP
import android.accessibilityservice.AccessibilityService.GESTURE_SWIPE_LEFT
import android.accessibilityservice.AccessibilityService.GESTURE_SWIPE_RIGHT
import android.content.Context
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.gesture.GestureHints
import io.github.aaron_gh.sandfly.screenreader.gesture.GestureShortcutMapping
import io.github.aaron_gh.sandfly.screenreader.trainingcommon.TrainingIpcClient.ServiceData
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Which tutorial texts show as written, for the user's gestures and keyboard shortcuts. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TutorialGestureUsesTest {
  private val context: Context
    get() = RuntimeEnvironment.getApplication()

  /** Receives the gestures that a fresh mapping has, as the service sends them. */
  private fun receiveDefaultGestures(data: ServiceData) {
    data.shortcuts.clear()
    val mapping = GestureShortcutMapping(context)
    mapping.gestureActions.forEach { (gestureId, action) ->
      data.shortcuts.putGestureAction(gestureId, action)
    }
    mapping.onUnbind()
  }

  private fun dataWithDefaultGestures() = ServiceData(context).also { receiveDefaultGestures(it) }

  @Test
  fun leftAndRightSwipesSwapOnlyInRtl() {
    assertEquals(GESTURE_SWIPE_RIGHT, GestureHints.asLaidOut(GESTURE_SWIPE_RIGHT, false))
    assertEquals(GESTURE_SWIPE_LEFT, GestureHints.asLaidOut(GESTURE_SWIPE_RIGHT, true))
    assertEquals(GESTURE_SWIPE_RIGHT, GestureHints.asLaidOut(GESTURE_SWIPE_LEFT, true))
  }

  @Test
  fun defaultGesturesKeepTheText() {
    val data = dataWithDefaultGestures()
    assertNull(
        TutorialGestureUses.gestureLinesIfChanged(context, R.string.welcome_to_sandfly_text, data))
  }

  @Test
  @Config(qualifiers = "ar-ldrtl")
  fun defaultGesturesKeepTheTextInRtl() {
    // In right-to-left layouts, swiping left moves to the next item, and the texts say so.
    val data = dataWithDefaultGestures()
    assertEquals(
        context.getString(R.string.shortcut_value_previous),
        GestureShortcutMapping(context).getActionKeyFromGestureId(GESTURE_SWIPE_RIGHT))
    assertNull(
        TutorialGestureUses.gestureLinesIfChanged(context, R.string.welcome_to_sandfly_text, data))
    assertNull(
        TutorialGestureUses.gestureLinesIfChanged(
            context, R.string.wear_training_welcome_paragraph, data))
  }

  @Test
  fun defaultGesturesKeepTheMenuAndEditingTexts() {
    // These texts send the user to the menu or to a gesture, and the default gestures do what they
    // say: the menu is a 3-finger tap, cut is a 3-finger double-tap and hold, paste is a 3-finger
    // triple-tap and hold, and notifications are a 4-finger double-tap and hold.
    val data = dataWithDefaultGestures()
    for (res in
        listOf(
            R.string.copy_text,
            R.string.selecting_text_text,
            R.string.cut_paste_text,
            R.string.copy_text_pre_r,
            R.string.cut_paste_text_pre_r,
            R.string.checking_notifications_step_one,
            R.string.welcome_to_sandfly_text_tts)) {
      assertNull(
          context.resources.getResourceEntryName(res),
          TutorialGestureUses.gestureLinesIfChanged(context, res, data))
    }
  }

  @Test
  fun withoutTheMenuGestureTheCopyTextNamesTheActionsReadingControl() {
    // With the VoiceOver layout, a 3-finger tap speaks the position, and no gesture opens the menu.
    // The Actions reading control still copies, so the line says so instead of only naming settings.
    val data = dataWithDefaultGestures()
    data.shortcuts.putGestureAction(
        GESTURE_3_FINGER_SINGLE_TAP, context.getString(R.string.shortcut_value_unassigned))
    val lines = TutorialGestureUses.gestureLinesIfChanged(context, R.string.copy_text, data)
    assertNotNull(lines)
    val copy =
        GestureShortcutMapping.getActionString(
            context, context.getString(R.string.shortcut_value_copy))
    assertTrue(lines!!.contains(context.getString(R.string.route_actions_reading_control, copy)))
  }

  @Test
  fun theGestureSettingsPathNamesTheScreensAboveTheGesturesScreen() {
    assertEquals(
        "Access Tech Screen Reader settings > Navigation and gestures > Gestures",
        GestureHints.gestureSettingsPath(context))
  }

  @Test
  fun changedGestureReplacesTheText() {
    val data = dataWithDefaultGestures()
    data.shortcuts.putGestureAction(
        GESTURE_SWIPE_RIGHT, context.getString(R.string.shortcut_value_unassigned))
    val lines =
        TutorialGestureUses.gestureLinesIfChanged(context, R.string.welcome_to_sandfly_text, data)
    assertNotNull(lines)
    assertTrue(lines!!.contains(GestureHints.gestureSettingsPath(context)))
  }

  @Test
  fun textShownBeforeTheGesturesArriveIsRedrawnOnceIfChanged() {
    val data = ServiceData(context)
    // Before the service sends its gestures, the text shows as written.
    assertNull(
        TutorialGestureUses.gestureLinesIfChanged(context, R.string.welcome_to_sandfly_text, data))
    data.shortcuts.clear()
    data.shortcuts.putGestureAction(
        GESTURE_SWIPE_RIGHT, context.getString(R.string.shortcut_value_unassigned))
    assertTrue(TutorialGestureUses.anyEarlyTextReplaced(context, data))
    assertFalse(TutorialGestureUses.anyEarlyTextReplaced(context, data))
  }

  @Test
  fun textShownBeforeTheGesturesArriveIsNotRedrawnIfUnchanged() {
    val data = ServiceData(context)
    TutorialGestureUses.gestureLinesIfChanged(context, R.string.welcome_to_sandfly_text, data)
    receiveDefaultGestures(data)
    assertFalse(TutorialGestureUses.anyEarlyTextReplaced(context, data))
  }

  @Test
  fun everyMappedTextIsOnAPage() {
    // The maps are keyed on string IDs, so a page that changes to a reworded string would show it
    // as written whatever the user's settings.
    val mappingFiles = setOf("TutorialGestureUses.java", "KeyboardTutorialKeys.java")
    val source =
        File("src")
            .walk()
            .filter { it.isFile && it.extension == "java" && it.name !in mappingFiles }
            .filterNot { it.path.startsWith("src/test") }
            .joinToString("\n") { it.readText() }
    val unused =
        TutorialGestureUses.textsNamingShortcuts()
            .map { context.resources.getResourceEntryName(it) }
            .filterNot { Regex("""R\.string\.$it\b""").containsMatchIn(source) }
    assertEquals(emptyList<String>(), unused)
  }
}
