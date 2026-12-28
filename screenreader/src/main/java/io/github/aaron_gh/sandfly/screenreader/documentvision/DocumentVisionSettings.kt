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

package io.github.aaron_gh.sandfly.screenreader.documentvision

import android.content.SharedPreferences

/**
 * What Document Vision speaks with: a voice, a speed and a volume of its own, so that a document
 * read aloud can sound unlike the reader's own speech, as every feature of the Vision group can.
 *
 * <p>The voice is a voice of the phone's text-to-speech engine, named by the preference. The
 * services' own voices would need their speech to be played, which is not built yet; while the
 * voice list can't be fetched from the service whose key is in use, the reader's voice is used and
 * the settings say so.
 */
object DocumentVisionSettings {
  const val VOICE = "pref_document_vision_voice"
  const val SPEED = "pref_document_vision_speed"
  const val VOLUME = "pref_document_vision_volume"

  const val DEFAULT_SPEED = 100
  const val DEFAULT_VOLUME = 100
  const val MIN_SPEED = 50
  const val MAX_SPEED = 200
  const val MIN_VOLUME = 0
  const val MAX_VOLUME = 100

  /** The voice chosen, as the engine names it, or empty for the reader's voice. */
  fun voice(prefs: SharedPreferences): String =
    prefs.getString(VOICE, null)?.trim().orEmpty()

  /** The speed in percent, 100 being the engine's own speed. */
  fun speed(prefs: SharedPreferences): Int =
    prefs.getInt(SPEED, DEFAULT_SPEED).coerceIn(MIN_SPEED, MAX_SPEED)

  /** The volume in percent. */
  fun volume(prefs: SharedPreferences): Int =
    prefs.getInt(VOLUME, DEFAULT_VOLUME).coerceIn(MIN_VOLUME, MAX_VOLUME)

  /** The speed as the engine takes it, a multiple of its own. */
  fun rate(prefs: SharedPreferences): Float = speed(prefs) / 100f

  /** The volume as the engine takes it, from 0 to 1. */
  fun loudness(prefs: SharedPreferences): Float = volume(prefs) / 100f
}
