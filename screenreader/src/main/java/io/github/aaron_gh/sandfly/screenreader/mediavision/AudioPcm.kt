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

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Turns a recording, or the sound of a video, into pieces of WAV that a service can transcribe: the
 * sound is decoded with the phone's own decoder, mixed to one channel, and cut every
 * [AudioChunks.chunkBytes] bytes, so that nothing is ever too long to send and a long file is never
 * held whole in memory.
 *
 * <p>The work runs on its own thread. [Listener.onChunk] is called on that thread as each piece is
 * ready, so a caller that sends a piece while the next is decoded can start speaking sooner.
 */
class AudioPcm(private val context: Context, private val pieceSeconds: Int = AudioChunks.SECONDS_PER_CHUNK) {
  /** What a caller hears as the sound is decoded. */
  interface Listener {
    /** The sound's rate, once the decoder has said it, before the first piece. */
    fun onRate(rate: Int)

    /** One piece, ready to send, numbered from 0. */
    fun onChunk(wav: ByteArray, index: Int)

    /** Every piece has been given, [count] of them. */
    fun onDone(count: Int)

    /** The file cannot be read, has no sound, or the decoder failed. */
    fun onFailed(reason: Reason)
  }

  enum class Reason {
    UNREADABLE,
    NO_AUDIO,
    DECODER,
  }

  @Volatile private var running = true
  private var thread: Thread? = null

  /** Decodes [uri] and gives its sound to [listener], on the thread this starts. */
  fun start(uri: Uri, listener: Listener) {
    running = true
    thread =
      Thread({ decode(uri, listener) }, "media-vision-audio").apply {
        isDaemon = true
        start()
      }
  }

  /** Stops decoding, at the end of the buffer that is being read. */
  fun stop() {
    running = false
  }

  private fun decode(uri: Uri, listener: Listener) {
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    try {
      extractor.setDataSource(context, uri, null)
      val track = (0 until extractor.trackCount).firstOrNull {
        extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
      }
      if (track == null) return listener.onFailed(Reason.NO_AUDIO)
      val format = extractor.getTrackFormat(track)
      extractor.selectTrack(track)
      val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
      codec = MediaCodec.createDecoderByType(mime)
      codec.configure(format, null, null, 0)
      codec.start()
      read(extractor, codec, listener)
    } catch (e: Exception) {
      Log.w(TAG, "Can't decode the sound", e)
      listener.onFailed(Reason.UNREADABLE)
    } finally {
      try {
        codec?.stop()
      } catch (ignored: Exception) {}
      try {
        codec?.release()
      } catch (ignored: Exception) {}
      try {
        extractor.release()
      } catch (ignored: Exception) {}
    }
  }

  private fun read(extractor: MediaExtractor, codec: MediaCodec, listener: Listener) {
    val info = MediaCodec.BufferInfo()
    var rate = 0
    var channels = 1
    var sixteenBit = true
    val piece = ByteArrayOutputStream(256 * 1024)
    var index = 0
    var inputDone = false
    var outputDone = false

    fun flush(force: Boolean) {
      val bytes = piece.size()
      if (bytes == 0) return
      val wanted = if (rate > 0) pieceBytes(rate) else AudioChunks.MAX_CHUNK_BYTES
      if (!force && bytes < wanted) return
      listener.onChunk(AudioChunks.wav(piece.toByteArray(), if (rate > 0) rate else 16_000), index)
      index++
      piece.reset()
    }

    while (running && !outputDone) {
      if (!inputDone) {
        val inIndex = codec.dequeueInputBuffer(TIMEOUT_US)
        if (inIndex >= 0) {
          val buffer = codec.getInputBuffer(inIndex) ?: ByteBuffer.allocate(0)
          val size = extractor.readSampleData(buffer, 0)
          if (size < 0) {
            codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            inputDone = true
          } else {
            codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
            extractor.advance()
          }
        }
      }
      val outIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
      when {
        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
          val output = codec.outputFormat
          rate = output.getInteger(MediaFormat.KEY_SAMPLE_RATE)
          channels = output.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
          if (output.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            sixteenBit = output.getInteger(MediaFormat.KEY_PCM_ENCODING) != ENCODING_PCM_FLOAT
          }
          listener.onRate(rate)
        }
        outIndex >= 0 -> {
          val buffer = codec.getOutputBuffer(outIndex)
          if (buffer != null && info.size > 0) {
            val mono = toMono(buffer, info, channels, sixteenBit)
            piece.write(mono)
            flush(force = false)
          }
          codec.releaseOutputBuffer(outIndex, false)
          if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
        }
      }
    }
    flush(force = true)
    if (running) listener.onDone(index)
  }

  /** The bytes of sound in one piece at [rate]: [pieceSeconds] of it, under the inline limit. */
  private fun pieceBytes(rate: Int): Int {
    val wanted = pieceSeconds.toLong() * AudioChunks.bytesPerSecond(rate)
    val frames = (minOf(wanted, AudioChunks.MAX_CHUNK_BYTES.toLong()) / 2) * 2
    return frames.toInt().coerceAtLeast(2)
  }

  /** [buffer] as 16-bit samples of one channel: the channels mixed, so the piece is half the size. */
  private fun toMono(buffer: ByteBuffer, info: MediaCodec.BufferInfo, channels: Int, sixteenBit: Boolean): ByteArray {
    buffer.position(info.offset)
    buffer.limit(info.offset + info.size)
    val bytes = ByteArray(info.size)
    buffer.get(bytes)
    if (channels <= 1) {
      return if (sixteenBit) bytes else floatsToShorts(bytes)
    }
    val samples = bytes.size / 2 / channels
    val out = ByteArray(samples * 2)
    val source = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    for (sample in 0 until samples) {
      var sum = 0
      for (channel in 0 until channels) sum += source.get(sample * channels + channel).toInt()
      val mixed = (sum / channels).toShort()
      out[sample * 2] = (mixed.toInt() and 0xff).toByte()
      out[sample * 2 + 1] = ((mixed.toInt() shr 8) and 0xff).toByte()
    }
    return out
  }

  /** Decoders that give 32-bit floats, such as some AAC ones, as 16-bit samples. */
  private fun floatsToShorts(bytes: ByteArray): ByteArray {
    val count = bytes.size / 4
    val out = ByteArray(count * 2)
    val source = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
    for (i in 0 until count) {
      val value = (source.get(i) * 32767f).coerceIn(-32768f, 32767f).toInt().toShort()
      out[i * 2] = (value.toInt() and 0xff).toByte()
      out[i * 2 + 1] = ((value.toInt() shr 8) and 0xff).toByte()
    }
    return out
  }

  private companion object {
    const val TAG = "MediaVisionAudio"
    const val TIMEOUT_US = 10_000L
    const val ENCODING_PCM_FLOAT = 4
  }
}
