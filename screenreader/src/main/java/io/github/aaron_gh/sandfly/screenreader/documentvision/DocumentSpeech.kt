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

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Document Vision's own voice, apart from the reader's: the voice, speed and volume chosen in its
 * settings, so that a document read aloud can sound unlike everything else.
 *
 * <p>One text is spoken at a time. [onFinished] is called on the main thread when a text ends or
 * fails, so that the next page can be read.
 */
class DocumentSpeech(context: Context, private val onFinished: () -> Unit) {
  private val appContext = context.applicationContext
  private val main = Handler(Looper.getMainLooper())
  private var engine: TextToSpeech? = null
  private var ready = false
  private var rate = 1f
  private var volume = 1f
  private var voice = ""
  /** Text given before the engine was ready, which is said as soon as it is. */
  private var queued: String? = null

  private val listener =
    object : UtteranceProgressListener() {
      override fun onStart(utteranceId: String) {}

      override fun onDone(utteranceId: String) {
        main.post { onFinished() }
      }

      @Deprecated("Deprecated in Java")
      override fun onError(utteranceId: String) {
        main.post { onFinished() }
      }

      override fun onError(utteranceId: String, errorCode: Int) {
        main.post { onFinished() }
      }
    }

  /** Starts the voice from the settings in [prefs], or takes the settings when it is running. */
  fun start(prefs: SharedPreferences) {
    rate = DocumentVisionSettings.rate(prefs)
    volume = DocumentVisionSettings.loudness(prefs)
    voice = DocumentVisionSettings.voice(prefs)
    val running = engine
    if (running != null) {
      apply(running)
      return
    }
    engine = TextToSpeech(appContext) { status -> main.post { onInit(status) } }
  }

  /** Says [text] from the beginning, or holds it until the engine is ready. */
  fun speak(text: String) {
    val tts = engine
    if (tts == null || !ready) {
      queued = text
      return
    }
    val params = Bundle()
    params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
    tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, UTTERANCE)
  }

  /** Stops what is said, without telling the caller that it finished. */
  fun stop() {
    queued = null
    engine?.stop()
  }

  /** Ends the engine. */
  fun shutdown() {
    queued = null
    ready = false
    val tts = engine
    engine = null
    try {
      tts?.stop()
      tts?.shutdown()
    } catch (e: Exception) {
      // The engine is already gone.
    }
  }

  private fun onInit(status: Int) {
    val tts = engine ?: return
    if (status != TextToSpeech.SUCCESS) {
      return
    }
    ready = true
    apply(tts)
    tts.setOnUtteranceProgressListener(listener)
    val text = queued
    queued = null
    if (text != null) speak(text)
  }

  /** Takes the chosen voice, speed and volume, as far as the engine has them. */
  private fun apply(tts: TextToSpeech) {
    val chosen = voice
    val found = if (chosen.isEmpty()) null else tts.voices?.firstOrNull { it.name == chosen }
    try {
      if (found != null) {
        tts.voice = found
      } else {
        // The reader's voice: the engine's own for the phone's language.
        tts.language = Locale.getDefault()
      }
      tts.setSpeechRate(rate.coerceIn(0.1f, 3f))
    } catch (e: Exception) {
      // An engine that won't take them says with its own voice.
    }
  }

  private companion object {
    const val UTTERANCE = "document-vision"
  }
}
