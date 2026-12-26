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

package io.github.aaron_gh.sandfly.screenreader.gesture

import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import io.github.aaron_gh.sandfly.screenreader.SandFlyService
import io.github.aaron_gh.sandfly.screenreader.macros.PassThroughTouch
import io.github.aaron_gh.sandfly.utils.AccessibilityNodeInfoUtils

/**
 * A double tap and hold on an item that records while it is held, such as a chat app's voice message
 * button: the item is pressed for as long as the finger is down, so the app records, and the press is
 * lifted when the finger lifts, so the app sends what it recorded. Known from Android 13, where the
 * gesture is recognised before the finger lifts.
 *
 * Nothing here is guessed at: an item that does not say it records, a press that cannot be made and
 * anything before Android 13 all return false, and the caller then does what it did before.
 */
object VoiceNoteHold {
  /** What the app puts on an item that records while it is held, as WhatsApp does on its mic. */
  private val RECORDS = Regex("\\brecord", RegexOption.IGNORE_CASE)

  /**
   * The longest a press lasts, counted from its touch down to its touch up: a finger up that never
   * arrives would otherwise hold the item down with nothing left to lift it.
   */
  private const val MAX_HOLD_MS = 120_000L

  /**
   * How much earlier than [MAX_HOLD_MS] the press is told to lift, so that the press itself ends
   * inside it. The predicate is read only when the part being sent ends, so a part sent just before
   * the deadline goes on for [PassThroughTouch.HOLD_STEP_MS] more, the lift is a part of its own,
   * and a busy main thread can delay both; 250 ms of part, the lift, and about a second of slack
   * for the main thread are taken off the deadline, which leaves the touch up inside the two
   * minutes however late the parts are sent.
   */
  private const val HOLD_MARGIN_MS = PassThroughTouch.HOLD_STEP_MS + 1_000L

  /** Whether the gesture is known before the finger lifts, which is Android 13 and later. */
  @JvmStatic
  @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
  fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

  /** Whether [node] says it records while it is held. */
  @JvmStatic
  fun recordsWhenHeld(node: AccessibilityNodeInfoCompat?): Boolean {
    if (node == null) return false
    val hint = AccessibilityNodeInfoUtils.getHintText(node)?.toString() ?: return false
    return RECORDS.containsMatchIn(hint)
  }

  /**
   * Presses [node] and holds it until [lifted] turns true, then lifts the press. Returns false, with
   * nothing pressed, when the press cannot be made.
   */
  @JvmStatic
  fun pressAndHold(
    service: SandFlyService,
    node: AccessibilityNodeInfoCompat?,
    lifted: () -> Boolean,
  ): Boolean {
    val item = node ?: return false
    if (!isSupported() || !recordsWhenHeld(item)) return false
    val bounds = Rect()
    item.getBoundsInScreen(bounds)
    val centre = PassThroughTouch.visibleCentre(service, bounds) ?: return false
    val startedAt = SystemClock.uptimeMillis()
    val deadline = MAX_HOLD_MS - HOLD_MARGIN_MS
    return PassThroughTouch.hold(
      service,
      centre,
      stopped = { lifted() || SystemClock.uptimeMillis() - startedAt > deadline },
      done = {},
    )
  }
}
