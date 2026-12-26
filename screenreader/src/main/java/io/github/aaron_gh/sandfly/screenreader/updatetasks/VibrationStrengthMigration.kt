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

package io.github.aaron_gh.sandfly.screenreader.updatetasks

import android.content.SharedPreferences
import android.util.Log

/**
 * Converts, once, the Vibration strength setting from the percentage the slider kept to the level the
 * list keeps. The old 100 percent becomes the new 50, which plays exactly as it did before, and every
 * other percentage is halved, so nobody's vibrations change on the update.
 *
 * A setting the user never touched is left alone: the new default, 50, is the old 100.
 */
object VibrationStrengthMigration {
  private const val TAG = "VibrationStrengthMigration"
  private const val PREF_VERSION = "vibration_strength_level_version"
  private const val VERSION = 1
  /** The percentage one point of the level scale is worth. */
  private const val OLD_PERCENT_PER_LEVEL = 2f

  fun migrate(prefs: SharedPreferences, key: String) {
    if (prefs.getInt(PREF_VERSION, 0) >= VERSION) return
    val old =
      try {
        if (prefs.contains(key)) prefs.getInt(key, 0) else null
      } catch (e: ClassCastException) {
        null
      }
    val editor = prefs.edit().putInt(PREF_VERSION, VERSION)
    if (old != null) {
      val level = Math.max(1, Math.round(old / OLD_PERCENT_PER_LEVEL))
      editor.putInt(key, level)
      Log.i(TAG, "Vibration strength $old percent is now level $level")
    }
    editor.apply()
  }
}
