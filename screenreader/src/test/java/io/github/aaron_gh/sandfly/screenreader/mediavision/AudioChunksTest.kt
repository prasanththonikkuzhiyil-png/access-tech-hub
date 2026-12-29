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

package io.github.aaron_gh.sandfly.screenreader.mediavision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The pieces a recording is cut into, and the WAV they are sent in. */
class AudioChunksTest {
  @Test
  fun aChunkStaysUnderTheInlineLimitAtAnyRate() {
    for (rate in listOf(8_000, 16_000, 22_050, 44_100, 48_000)) {
      assertTrue(rate.toString(), AudioChunks.chunkBytes(rate) <= AudioChunks.MAX_CHUNK_BYTES)
      assertEquals(rate.toString(), 0, AudioChunks.chunkBytes(rate) % (AudioChunks.CHANNELS * 2))
    }
    // 16 kHz mono 16-bit is 32,000 bytes a second, so six minutes is about 11.5 MB.
    assertEquals(32_000, AudioChunks.bytesPerSecond(16_000))
    assertEquals(11_520_000, AudioChunks.chunkBytes(16_000))
    // A higher rate makes a shorter piece rather than a bigger one: six minutes at 48 kHz would be
    // 34.5 MB, so the piece stops at the cap, about two minutes of sound.
    assertEquals(AudioChunks.MAX_CHUNK_BYTES, AudioChunks.chunkBytes(48_000))
  }

  @Test
  fun aRecordingShorterThanAChunkIsOne() {
    assertEquals(1, AudioChunks.count(0, 16_000))
    assertEquals(1, AudioChunks.count(1, 16_000))
    assertEquals(1, AudioChunks.count(AudioChunks.chunkBytes(16_000).toLong(), 16_000))
  }

  @Test
  fun aLongRecordingIsCutIntoPiecesThatCoverIt() {
    val rate = 16_000
    val twoHours = 2L * 60 * 60 * AudioChunks.bytesPerSecond(rate)
    val count = AudioChunks.count(twoHours, rate)
    assertEquals(20, count)
    val total = (0 until count).sumOf { AudioChunks.millisIn(it, count, twoHours, rate) }
    // Every second is in exactly one piece, and the last one is not longer than a piece.
    assertEquals(2L * 60 * 60 * 1000, total)
    assertEquals(6L * 60 * 1000, AudioChunks.millisIn(0, count, twoHours, rate))
    assertEquals(0L, AudioChunks.millisIn(count, count, twoHours, rate))
  }

  @Test
  fun theHeaderDescribesTheSoundItCarries() {
    val pcm = ByteArray(1000)
    val wav = AudioChunks.wav(pcm, 16_000)
    assertEquals(44 + pcm.size, wav.size)
    assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
    assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
    assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
    assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
    // The format is PCM, mono, 16 kHz, 16 bits.
    assertEquals(1, shortAt(wav, 20))
    assertEquals(1, shortAt(wav, 22))
    assertEquals(16_000, intAt(wav, 24))
    assertEquals(16, shortAt(wav, 34))
    assertEquals(1000, intAt(wav, 40))
    // The RIFF size is everything after it: the header's 36 bytes and the sound.
    assertEquals(36 + 1000, intAt(wav, 4))
  }

  private fun shortAt(bytes: ByteArray, at: Int): Int =
    (bytes[at].toInt() and 0xff) or ((bytes[at + 1].toInt() and 0xff) shl 8)

  private fun intAt(bytes: ByteArray, at: Int): Int =
    (bytes[at].toInt() and 0xff) or
      ((bytes[at + 1].toInt() and 0xff) shl 8) or
      ((bytes[at + 2].toInt() and 0xff) shl 16) or
      ((bytes[at + 3].toInt() and 0xff) shl 24)
}
