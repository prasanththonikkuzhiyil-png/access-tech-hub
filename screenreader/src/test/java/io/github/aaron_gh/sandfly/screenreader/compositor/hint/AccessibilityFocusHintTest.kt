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

package io.github.aaron_gh.sandfly.screenreader.compositor.hint

import android.content.Context
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import io.github.aaron_gh.sandfly.screenreader.SandFlyService
import io.github.aaron_gh.sandfly.screenreader.compositor.Compositor
import io.github.aaron_gh.sandfly.screenreader.compositor.GlobalVariables
import io.github.aaron_gh.sandfly.screenreader.compositor.SandFlyFeedbackProvider
import io.github.aaron_gh.sandfly.utils.monitor.CollectionState
import io.github.aaron_gh.sandfly.utils.monitor.InputModeTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * What the content blacklist offers for an item has to be what the item says, even though the menu
 * that runs the command has taken the focus by the time the dialog opens.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccessibilityFocusHintTest {

  private lateinit var context: Context
  private lateinit var globalVariables: GlobalVariables

  @Before
  fun setUp() {
    context = RuntimeEnvironment.getApplication()
    val service = Robolectric.buildService(SandFlyService::class.java).get()
    globalVariables = GlobalVariables(service, InputModeTracker(), CollectionState(), null)
    globalVariables.setUsageHintEnabled(true)
  }

  /** A button that offers a labelled action, the way a chat app's record button does. */
  private fun recordButton(): AccessibilityNodeInfoCompat {
    val node = AccessibilityNodeInfoCompat.wrap(AccessibilityNodeInfo())
    node.className = "android.widget.Button"
    node.contentDescription = "Voice note record button"
    node.isEnabled = true
    node.isClickable = true
    node.isAccessibilityFocused = false
    node.addAction(
      AccessibilityNodeInfoCompat.AccessibilityActionCompat(
        AccessibilityNodeInfo.ACTION_LONG_CLICK,
        "Double tap and hold to record",
      )
    )
    return node
  }

  @Test
  fun theSpeechPathSaysNothingForAnItemThatDoesNotHoldFocus() {
    val hint = AccessibilityFocusHint(context, globalVariables).getHint(recordButton())

    assertEquals("", hint.toString())
  }

  @Test
  fun theHintTheContentBlacklistOffersIsAssembledWithoutFocus() {
    val spoken =
      SandFlyFeedbackProvider.spokenHint(
        Compositor.FLAVOR_NONE,
        context,
        globalVariables,
        recordButton(),
      )

    assertTrue(spoken.isNotEmpty())
  }
}
