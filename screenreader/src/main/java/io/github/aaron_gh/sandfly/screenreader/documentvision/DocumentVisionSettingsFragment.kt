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

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.preference.ListPreference
import androidx.preference.SeekBarPreference
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils

/**
 * Document Vision's settings: the voice, speed and volume it speaks with, which are its own rather
 * than the reader's.
 *
 * <p>The voices are the phone's text-to-speech engine's, listed when the screen opens. A service's
 * own voices would need its speech to be played, which is not built; the screen says which voice is
 * used while they can't be listed.
 */
class DocumentVisionSettingsFragment : SandFlyBaseFragment(R.xml.document_vision_preferences) {
  private var engine: TextToSpeech? = null

  override fun getTitle(): CharSequence = getText(R.string.title_document_vision)

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    super.onCreatePreferences(savedInstanceState, rootKey)
    findPreference<SeekBarPreference>(DocumentVisionSettings.SPEED)?.apply {
      min = DocumentVisionSettings.MIN_SPEED
      max = DocumentVisionSettings.MAX_SPEED
    }
    findPreference<SeekBarPreference>(DocumentVisionSettings.VOLUME)?.apply {
      min = DocumentVisionSettings.MIN_VOLUME
      max = DocumentVisionSettings.MAX_VOLUME
    }
    fillProviders()
    val voice = findPreference<ListPreference>(DocumentVisionSettings.VOICE) ?: return
    // The reader's voice until the engine's voices are listed.
    voice.entries = arrayOf<CharSequence>(getString(R.string.document_vision_voice_reader))
    voice.entryValues = arrayOf<CharSequence>("")
    listVoices(voice)
  }

  /**
   * Lists the services set up on the phone under **Automatic**, which asks them in turn. A service
   * whose key was removed is not listed; the setting then reads **Automatic** again.
   */
  private fun fillProviders() {
    val provider = findPreference<ListPreference>(DocumentProviders.PREF) ?: return
    val prefs = SharedPreferencesUtils.getSharedPreferences(requireContext().applicationContext)
    val entries = mutableListOf<CharSequence>(getString(R.string.document_vision_provider_automatic))
    val values = mutableListOf<CharSequence>(DocumentProviders.AUTOMATIC)
    for (service in DocumentProviders.configured(prefs)) {
      entries.add(DocumentProviders.name(requireContext(), service))
      values.add(service.id)
    }
    provider.entries = entries.toTypedArray()
    provider.entryValues = values.toTypedArray()
    val chosen = DocumentProviders.chosen(prefs)
    if (chosen != null && chosen !in DocumentProviders.configured(prefs)) {
      // The key of the service chosen was removed, so the automatic order is used again.
      DocumentProviders.setChosen(prefs, null)
      provider.value = DocumentProviders.AUTOMATIC
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    val tts = engine
    engine = null
    try {
      tts?.shutdown()
    } catch (e: Exception) {
      // The engine is already gone.
    }
  }

  /** Starts the engine, so that its voices can be listed. */
  private fun listVoices(voice: ListPreference) {
    engine =
      TextToSpeech(requireContext().applicationContext) { status ->
        val activity = activity
        if (activity == null) {
          voice.isEnabled = false
          return@TextToSpeech
        }
        activity.runOnUiThread { fill(voice, status) }
      }
  }

  /** Lists the engine's voices under the reader's voice, or says why it can't. */
  private fun fill(voice: ListPreference, status: Int) {
    val tts = engine
    val voices =
      if (status == TextToSpeech.SUCCESS && tts != null) {
        tts.voices.orEmpty().sortedWith(compareBy({ it.locale.toLanguageTag() }, { it.name }))
      } else {
        emptyList()
      }
    if (voices.isEmpty()) {
      // Without a list, the reader's voice is used, and the screen says so.
      voice.isEnabled = false
      voice.summary = getString(R.string.document_vision_voice_unavailable)
      return
    }
    val entries = mutableListOf<CharSequence>(getString(R.string.document_vision_voice_reader))
    val values = mutableListOf<CharSequence>("")
    for (item in voices) {
      entries.add(label(item))
      values.add(item.name)
    }
    voice.entries = entries.toTypedArray()
    voice.entryValues = values.toTypedArray()
    voice.isEnabled = true
  }

  /** How a voice is named in the list: its language, then the engine's own name for it. */
  private fun label(voice: Voice): String {
    val language = voice.locale.displayName
    return if (language.isBlank() || language == voice.name) voice.name else "$language, ${voice.name}"
  }
}
