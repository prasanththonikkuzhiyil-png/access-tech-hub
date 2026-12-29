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
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import java.io.ByteArrayOutputStream

/**
 * Pictures from across a video, so that what it shows can be described by a service that takes
 * pictures, in order, with the time each was taken. The frames are a sample, not every moment: the
 * service is told the time of each, and the answer says what happens through the video.
 */
object VideoFrames {
  /** How many pictures are taken from a video, at most. */
  const val COUNT = 12

  /** The widest a picture is sent, which keeps a dozen of them inside a request. */
  const val WIDEST = 1024

  /** How much the pictures are compressed, from 0 to 100. */
  private const val QUALITY = 80

  /** One picture of a video, and when it was taken. */
  class Frame(val timeMs: Long, val jpeg: ByteArray)

  /**
   * [COUNT] pictures from across [durationMs] of the video at [uri], each at most [WIDEST] across,
   * as JPEG. Empty when the video cannot be read; a video with no picture, such as a recording,
   * gives none.
   */
  @JvmStatic
  fun frames(context: Context, uri: Uri, durationMs: Long): List<Frame> {
    if (durationMs <= 0) return emptyList()
    val retriever = MediaMetadataRetriever()
    val frames = ArrayList<Frame>(COUNT)
    try {
      retriever.setDataSource(context, uri)
      for (i in 0 until COUNT) {
        // Spread across the video, starting a little in, so the first picture is not a black frame.
        val at = durationMs * (i + 1) / (COUNT + 1)
        val bitmap = retriever.getFrameAtTime(at * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
        val scaled = scale(bitmap)
        try {
          val jpeg = jpeg(scaled)
          if (jpeg != null) frames.add(Frame(at, jpeg))
        } finally {
          if (scaled !== bitmap) scaled.recycle()
          bitmap.recycle()
        }
      }
    } catch (e: Exception) {
      Log.w(TAG, "Can't take pictures of the video", e)
    } finally {
      try {
        retriever.release()
      } catch (ignored: Exception) {}
    }
    return frames
  }

  /** [bitmap] no wider than [WIDEST], keeping its shape. */
  private fun scale(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    if (width <= WIDEST) return bitmap
    val height = (bitmap.height.toLong() * WIDEST / width).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, WIDEST, height, true)
  }

  private fun jpeg(bitmap: Bitmap): ByteArray? {
    val out = ByteArrayOutputStream()
    return if (bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)) out.toByteArray() else null
  }

  private const val TAG = "MediaVisionFrames"
}
