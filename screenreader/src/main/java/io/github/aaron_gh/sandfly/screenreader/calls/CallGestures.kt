/*
 * Copyright 2026 SandFly contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.aaron_gh.sandfly.screenreader.calls

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.telephony.TelephonyManager
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.notificationlist.NotificationList
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils

/**
 * Answering and declining a ringing call with one finger: Swipe down answers, Swipe up declines,
 * whether the call is a phone call or an app's, such as WhatsApp's. Only while a call rings: as soon
 * as it is answered or missed, the two swipes go back to moving the reading control, which is what
 * they do otherwise. A switch on the Gestures screen turns it off.
 */
object CallGestures {
  const val PREF = "pref_call_gestures"

  data class GestureAction(val value: String, val needsNotificationAccess: Boolean)

  /** Whether a ringing call takes the two swipes. */
  @JvmStatic
  fun enabled(context: Context): Boolean =
    SharedPreferencesUtils.getSharedPreferences(context)
      .getBoolean(PREF, context.resources.getBoolean(R.bool.pref_call_gestures_default))

  /**
   * The command [gestureId] runs instead of its own while a call rings: Swipe down answers it and
   * Swipe up declines it. Null for any other gesture, and whenever no call rings now.
   */
  @JvmStatic
  fun actionFor(context: Context, gestureId: Int, callState: Int): GestureAction? {
    if (!enabled(context)) return null
    val value =
      when (gestureId) {
        AccessibilityService.GESTURE_SWIPE_DOWN -> context.getString(R.string.shortcut_value_answer_call)
        AccessibilityService.GESTURE_SWIPE_UP -> context.getString(R.string.shortcut_value_end_call)
        else -> return null
      }

    // TelephonyManager gives the current phone-call state directly. App-call notification state is
    // checked separately, against the live notification or against the current ringing state.
    if (callState == TelephonyManager.CALL_STATE_RINGING) return GestureAction(value, false)
    val appCallRinging =
      CallNotifications.isRingingAppCallNow(context, callState, AnswerCall.audioMode(context))
    if (!appCallRinging) return null
    return GestureAction(value, !NotificationList.isAccessGranted(context))
  }
}
