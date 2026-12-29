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

import java.io.ByteArrayOutputStream

/**
 * A recording cut into pieces small enough to send, so that no recording is too long to transcribe.
 * The pieces are WAV, which every service that transcribes takes, made from the sound the phone
 * decodes: 16 kHz mono 16-bit, which speech needs and which keeps a piece small.
 *
 * <p>Nothing here touches the file: [Header] writes a WAV header, and [plan] says how long each
 * piece is and how many there are.
 */
object AudioChunks {
  /** The sound the pieces hold: mono, which halves them, at the rate the file decodes to. */
  const val CHANNELS = 1
  const val BITS = 16

  /** The longest a piece lasts, whatever its rate: about 11.5 MB at 16 kHz. */
  const val SECONDS_PER_CHUNK = 6 * 60

  /** The most a piece may hold, a little under the 15 MB a service is sent inline. */
  const val MAX_CHUNK_BYTES = 12 * 1024 * 1024

  /** The bytes of sound in a second at [sampleRate]. */
  @JvmStatic fun bytesPerSecond(sampleRate: Int): Int = sampleRate * CHANNELS * (BITS / 8)

  /**
   * The bytes of sound in one piece at [sampleRate]: six minutes, or less when the rate is high
   * enough that six minutes would pass [MAX_CHUNK_BYTES], so that a piece is never too big to send.
   */
  @JvmStatic
  fun chunkBytes(sampleRate: Int): Int {
    val perSecond = bytesPerSecond(sampleRate)
    if (perSecond <= 0) return MAX_CHUNK_BYTES
    val sixMinutes = SECONDS_PER_CHUNK.toLong() * perSecond
    val bytes = minOf(sixMinutes, MAX_CHUNK_BYTES.toLong())
    // A whole number of frames, so that a piece never cuts a sample in half.
    val frame = CHANNELS * (BITS / 8)
    return ((bytes / frame) * frame).toInt()
  }

  /** How many pieces [totalBytes] of sound make at [sampleRate], at least one. */
  @JvmStatic
  fun count(totalBytes: Long, sampleRate: Int): Int {
    if (totalBytes <= 0) return 1
    val chunk = chunkBytes(sampleRate).toLong()
    return ((totalBytes + chunk - 1) / chunk).toInt()
  }

  /** How long [chunk] of [count] lasts, in milliseconds, from sound of [totalBytes]. */
  @JvmStatic
  fun millisIn(chunk: Int, count: Int, totalBytes: Long, sampleRate: Int): Long {
    val size = chunkBytes(sampleRate).toLong()
    val start = (chunk.toLong() * size).coerceAtMost(totalBytes)
    val end = ((chunk + 1).toLong() * size).coerceAtMost(totalBytes)
    val perSecond = bytesPerSecond(sampleRate)
    return if (perSecond <= 0) 0 else ((end - start) * 1000 / perSecond).coerceAtLeast(0)
  }

  /** A WAV header for [dataBytes] of [sampleRate], [CHANNELS], [BITS] sound. */
  @JvmStatic
  fun header(dataBytes: Int, sampleRate: Int): ByteArray {
    val out = ByteArrayOutputStream(44)
    out.write("RIFF".toByteArray(Charsets.US_ASCII))
    out.write(int(36 + dataBytes))
    out.write("WAVE".toByteArray(Charsets.US_ASCII))
    out.write("fmt ".toByteArray(Charsets.US_ASCII))
    out.write(int(16))
    out.write(short(1)) // PCM
    out.write(short(CHANNELS))
    out.write(int(sampleRate))
    out.write(int(bytesPerSecond(sampleRate)))
    out.write(short(CHANNELS * (BITS / 8)))
    out.write(short(BITS))
    out.write("data".toByteArray(Charsets.US_ASCII))
    out.write(int(dataBytes))
    return out.toByteArray()
  }

  /** A WAV file of [pcm], which is [sampleRate], [CHANNELS], [BITS] sound. */
  @JvmStatic
  fun wav(pcm: ByteArray, sampleRate: Int): ByteArray {
    val out = ByteArrayOutputStream(pcm.size + 44)
    out.write(header(pcm.size, sampleRate))
    out.write(pcm)
    return out.toByteArray()
  }

  private fun int(value: Int): ByteArray =
    byteArrayOf(
      (value and 0xff).toByte(),
      ((value shr 8) and 0xff).toByte(),
      ((value shr 16) and 0xff).toByte(),
      ((value shr 24) and 0xff).toByte(),
    )

  private fun short(value: Int): ByteArray =
    byteArrayOf((value and 0xff).toByte(), ((value shr 8) and 0xff).toByte())
}
