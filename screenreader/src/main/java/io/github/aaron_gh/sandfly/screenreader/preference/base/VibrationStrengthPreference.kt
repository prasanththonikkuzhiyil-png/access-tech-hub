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

import android.content.Context
import android.util.AttributeSet
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuiteListPreference
import io.github.aaron_gh.sandfly.screenreader.R
import kotlin.math.abs

/**
 * The Vibration strength list. The list keeps a level rather than a percentage, and the level is
 * stored as a whole number so that every reader of the setting keeps reading a number: 50 is full
 * strength, 25 is half, 75 is half again as strong and 100 is twice as strong.
 *
 * A level the list does not offer, which an older percentage can become, plays exactly as stored and
 * is spoken as the nearest level.
 */
class VibrationStrengthPreference
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null) :
  AccessibilitySuiteListPreference(context, attrs) {

  override fun onSetInitialValue(defaultValue: Any?) {
    val fallback =
      (defaultValue as? Number)?.toInt()
        ?: context.resources.getInteger(R.integer.pref_vibration_strength_default)
    setValue(getPersistedInt(fallback).toString())
  }

  override fun persistString(value: String?): Boolean {
    val level = value?.toIntOrNull() ?: return false
    persistInt(level)
    return true
  }

  override fun getSummary(): CharSequence? {
    val level = value?.toIntOrNull() ?: return super.getSummary()
    val levels = entryValues?.mapNotNull { it.toString().toIntOrNull() } ?: return super.getSummary()
    val nearest = levels.minByOrNull { abs(it - level) } ?: return super.getSummary()
    return entries?.getOrNull(levels.indexOf(nearest)) ?: super.getSummary()
  }
}
