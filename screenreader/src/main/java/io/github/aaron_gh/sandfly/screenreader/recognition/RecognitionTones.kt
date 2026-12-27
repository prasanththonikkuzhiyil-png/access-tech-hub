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
package io.github.aaron_gh.sandfly.screenreader.recognition

import io.github.aaron_gh.sandfly.screenreader.actor.gemini.progress.ProgressTonePlayer

/**
 * Plays the progress tones for Live recognition's requests to the AI service in use, as Describe
 * image does. Frames are described one after another, so after the first answer the tones stop.
 * Main thread only.
 *
 * @param tones plays and stops the tones
 */
internal class RecognitionTones(private val tones: Tones) {
  /** Plays the progress tones. */
  interface Tones {
    fun play()

    fun stop()
  }

  private var playing = false
  private var answered = false
  private var closed = false

  /** A frame is sent to be described. */
  fun onRequest() {
    if (closed) return
    if (!answered) start() else stopTones()
  }

  /** The request for a frame ended, with an answer or without. */
  fun onRequestEnd(gotAnswer: Boolean) {
    stopTones()
    if (gotAnswer) answered = true
  }

  /** Stops the tones for good. */
  fun close() {
    closed = true
    stopTones()
  }

  private fun start() {
    if (playing) return
    playing = true
    tones.play()
  }

  private fun stopTones() {
    if (!playing) return
    playing = false
    tones.stop()
  }

  /** Plays [Tones] with a [ProgressTonePlayer]. */
  class PlayerTones(private val player: ProgressTonePlayer) : Tones {
    override fun play() = player.play(/* playTone= */ true, /* delayPlayTone= */ false)

    override fun stop() = player.stop()
  }
}
