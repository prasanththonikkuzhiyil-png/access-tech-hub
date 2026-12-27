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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecognitionTonesTest {
  private val calls = mutableListOf<String>()

  private val tones =
    RecognitionTones(
      object : RecognitionTones.Tones {
        override fun play() {
          calls.add("play")
        }

        override fun stop() {
          calls.add("stop")
        }
      }
    )

  @Test
  fun theFirstFramePlaysTheTones() {
    tones.onRequest()
    tones.onRequestEnd(gotAnswer = true)
    assertEquals(listOf("play", "stop"), calls)
  }

  @Test
  fun framesAfterTheFirstAnswerAreQuiet() {
    tones.onRequest()
    tones.onRequestEnd(gotAnswer = true)
    calls.clear()
    tones.onRequest()
    tones.onRequestEnd(gotAnswer = true)
    assertTrue(calls.isEmpty())
  }

  @Test
  fun aFailedRequestKeepsTheTonesForTheNext() {
    tones.onRequest()
    tones.onRequestEnd(gotAnswer = false)
    tones.onRequest()
    assertEquals(listOf("play", "stop", "play"), calls)
  }

  @Test
  fun closeStopsTheTonesForGood() {
    tones.onRequest()
    tones.close()
    tones.onRequest()
    tones.onRequestEnd(gotAnswer = false)
    assertEquals(listOf("play", "stop"), calls)
  }
}
