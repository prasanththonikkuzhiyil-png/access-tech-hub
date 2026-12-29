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
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiProvider
import java.io.ByteArrayOutputStream

/**
 * A picture, a video or a recording, turned into pages: a picture described, a video described and
 * transcribed, a recording transcribed word for word. The service is whichever of the services set
 * up on the phone can read that kind, in the order Media Vision uses, and a file too big to send is
 * cut into pieces rather than refused.
 *
 * <p>Everything runs off the main thread; [Listener] is called on the main thread, one page at a
 * time, so that reading can start before the whole file has been read.
 */
internal class MediaVision(
  private val context: Context,
  private val prefs: SharedPreferences,
  private val uri: Uri,
  private val kind: MediaKind.Kind,
  private val mimeType: String,
  private val listener: Listener,
) {
  /** What the screen hears as the file is read. */
  internal interface Listener {
    /** A line to say now, such as which part is being read. */
    fun onStatus(text: String)

    /** A finished page of text, and whether it continues the page before it. */
    fun onPage(text: String, continues: Boolean)

    /** Every page has been given, and [sourceName] read them. */
    fun onFinished(sourceName: String)

    /** Nothing could be read, and [text] says why. */
    fun onFailed(text: String)
  }

  private val main = Handler(Looper.getMainLooper())
  @Volatile private var stopped = false
  private var pcm: AudioPcm? = null

  /** The service that read the last page, for the line above the page. */
  private var reader: String = ""

  fun stop() {
    stopped = true
    pcm?.stop()
  }

  fun start() {
    Thread(
        {
          when (kind) {
            MediaKind.Kind.IMAGE -> picture()
            MediaKind.Kind.AUDIO -> sound()
            MediaKind.Kind.VIDEO -> video()
          }
        },
        "media-vision",
      )
      .apply { isDaemon = true }
      .start()
  }

  private fun picture() {
    val bytes = read(uri) ?: return fail(R.string.media_vision_unreadable)
    val provider = MediaProviders.candidates(prefs, MediaProviders.Capability.IMAGE).firstOrNull()
      ?: return fail(R.string.media_vision_no_service)
    reader = context.getString(provider.label)
    val jpeg = shrink(bytes) ?: return fail(R.string.media_vision_unreadable)
    MediaRequests.describePicture(context, prefs, "image/jpeg", jpeg) { text, failure ->
      if (stopped) return@describePicture
      if (text == null) return@describePicture failText(failure)
      page(text, continues = false)
      finished()
    }
  }

  private fun sound() {
    val provider = MediaProviders.candidates(prefs, MediaProviders.Capability.AUDIO).firstOrNull()
      ?: return fail(R.string.media_vision_no_service)
    reader = context.getString(provider.label)
    val seconds = MediaRequests.pieceSeconds(provider)
    if (seconds < AudioChunks.SECONDS_PER_CHUNK) {
      // Only a service that takes short pieces is set up, so a long file takes many requests.
      main.post { listener.onStatus(context.getString(R.string.media_vision_long_job)) }
    }
    transcribeSound(provider, seconds)
  }

  private fun transcribeSound(provider: AiProvider, seconds: Int) {
    var index = 0
    val decoder = AudioPcm(context, seconds)
    pcm = decoder
    decoder.start(
      uri,
      object : AudioPcm.Listener {
        override fun onRate(rate: Int) {}

        override fun onChunk(wav: ByteArray, piece: Int) {
          if (stopped) return
          index = piece
          main.post { listener.onStatus(context.getString(R.string.media_vision_part, piece + 1)) }
          MediaRequests.transcribe(context, prefs, provider, wav) { text, failure ->
            if (stopped) return@transcribe
            if (text == null) {
              // The part is named where it would have been, so nothing is joined silently.
              page(context.getString(R.string.media_vision_part_failed, piece + 1), continues = piece > 0)
              if (piece == 0) failText(failure)
            } else {
              page(text, continues = piece > 0)
            }
            if (piece == index) {
              // The last piece given so far: the decode reports its end next.
            }
          }
        }

        override fun onDone(count: Int) {
          if (stopped) return
          main.post { finished() }
        }

        override fun onFailed(reason: AudioPcm.Reason) {
          if (stopped) return
          main.post {
            listener.onFailed(
              context.getString(
                when (reason) {
                  AudioPcm.Reason.NO_AUDIO -> R.string.media_vision_no_sound
                  AudioPcm.Reason.DECODER -> R.string.media_vision_no_decoder
                  AudioPcm.Reason.UNREADABLE -> R.string.media_vision_unreadable
                }
              )
            )
          }
        }
      },
    )
  }

  private fun video() {
    val videoProvider = MediaProviders.candidates(prefs, MediaProviders.Capability.VIDEO).firstOrNull()
    // The video is only read whole when a service takes it, and then no further than the size a
    // service is sent, so a long video is never held in memory to find out that it is too long.
    val bytes = if (videoProvider == null) null else read(uri, MAX_INLINE + 1)
    if (bytes != null && videoProvider != null && bytes.size <= MAX_INLINE) {
      // The service takes the video itself: what it shows and what it says in one answer.
      reader = context.getString(videoProvider.label)
      MediaRequests.describeVideo(context, prefs, mimeType, bytes) { text, failure ->
        if (stopped) return@describeVideo
        if (text == null) return@describeVideo failText(failure)
        page(text, continues = false)
        finished()
      }
      return
    }
    // No service takes the video, or it is too big to send: what it shows from pictures, and what
    // it says from its sound, each by a service that takes it.
    val framesProvider = MediaProviders.candidates(prefs, MediaProviders.Capability.IMAGE).firstOrNull()
    val soundProvider = MediaProviders.candidates(prefs, MediaProviders.Capability.AUDIO).firstOrNull()
    if (framesProvider == null && soundProvider == null) return fail(R.string.media_vision_no_service)
    if (framesProvider != null) {
      reader = context.getString(framesProvider.label)
      val frames = VideoFrames.frames(context, uri, durationMs())
      if (frames.isNotEmpty()) {
        MediaRequests.describeFrames(context, prefs, framesProvider, frames) { text, failure ->
          if (stopped) return@describeFrames
          if (text != null) page(context.getString(R.string.media_vision_shown, text), continues = false)
          else failText(failure)
        }
      }
    }
    if (soundProvider != null) {
      reader = context.getString(soundProvider.label)
      transcribeSound(soundProvider, MediaRequests.pieceSeconds(soundProvider))
    } else {
      main.post { finished() }
    }
  }

  private fun durationMs(): Long {
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(context, uri)
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (e: Exception) {
      0L
    } finally {
      try {
        retriever.release()
      } catch (ignored: Exception) {}
    }
  }

  /** [bytes] as a JPEG no wider than [WIDEST], which a service takes quickly. */
  private fun shrink(bytes: ByteArray): ByteArray? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > WIDEST) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
    val scaled =
      if (bitmap.width > WIDEST) Bitmap.createScaledBitmap(bitmap, WIDEST, (bitmap.height.toLong() * WIDEST / bitmap.width).toInt().coerceAtLeast(1), true)
      else bitmap
    return try {
      val out = ByteArrayOutputStream()
      if (scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)) out.toByteArray() else null
    } finally {
      if (scaled !== bitmap) scaled.recycle()
      bitmap.recycle()
    }
  }

  /** [uri]'s bytes, at most [limit] of them. */
  private fun read(uri: Uri, limit: Int = Int.MAX_VALUE): ByteArray? =
    try {
      context.contentResolver.openInputStream(uri)?.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (out.size() < limit) {
          val read = input.read(buffer, 0, minOf(buffer.size, limit - out.size()))
          if (read <= 0) break
          out.write(buffer, 0, read)
        }
        out.toByteArray()
      }
    } catch (e: Exception) {
      Log.w(TAG, "Can't read the file", e)
      null
    }

  private fun page(text: String, continues: Boolean) {
    if (stopped) return
    val body = text.trim()
    if (body.isEmpty()) return
    main.post { listener.onPage(if (continues) context.getString(R.string.media_vision_continues, body) else body, continues) }
  }

  private fun finished() {
    if (stopped) return
    main.post { listener.onFinished(reader) }
  }

  private fun fail(reason: Int) {
    if (stopped) return
    main.post { listener.onFailed(context.getString(reason)) }
  }

  private fun failText(text: String?) {
    if (stopped) return
    main.post { listener.onFailed(text ?: context.getString(R.string.media_vision_empty)) }
  }

  private companion object {
    const val TAG = "MediaVision"
    const val WIDEST = 1536

    /** The most a service is sent in one request, as Document Vision sends it. */
    const val MAX_INLINE = 15 * 1024 * 1024
  }
}
