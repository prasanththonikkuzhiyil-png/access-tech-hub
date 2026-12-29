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

/**
 * What a shared file is, from its type and name: a picture to describe, a video to describe and
 * transcribe, or a recording to transcribe. Documents are [DocumentText]'s business, not this.
 */
object MediaKind {
  enum class Kind {
    /** A picture, described as a whole rather than read for its text. */
    IMAGE,
    /** A video: what it shows and what it says. */
    VIDEO,
    /** A recording, transcribed word for word. */
    AUDIO,
  }

  /** The kinds of file Media Vision takes, or null for anything else. */
  @JvmStatic
  fun kindOf(mimeType: String?, name: String?): Kind? {
    val type = mimeType?.lowercase().orEmpty().substringBefore(';').trim()
    val extension = name?.substringAfterLast('.', "")?.lowercase().orEmpty()
    return when {
      type.startsWith("image/") || extension in IMAGE_EXTENSIONS -> Kind.IMAGE
      type.startsWith("video/") || extension in VIDEO_EXTENSIONS -> Kind.VIDEO
      type.startsWith("audio/") || extension in AUDIO_EXTENSIONS -> Kind.AUDIO
      // Some apps share these with no type at all.
      else -> null
    }
  }

  /** The type to send for [kind] when the file's own type is missing or unusable. */
  @JvmStatic
  fun typeFor(kind: Kind, mimeType: String?, name: String?): String {
    val type = mimeType?.lowercase().orEmpty().substringBefore(';').trim()
    if (type.isNotEmpty() && type != "application/octet-stream") return type
    val extension = name?.substringAfterLast('.', "")?.lowercase().orEmpty()
    return when (kind) {
      Kind.IMAGE -> IMAGE_TYPES[extension] ?: "image/jpeg"
      Kind.VIDEO -> VIDEO_TYPES[extension] ?: "video/mp4"
      Kind.AUDIO -> AUDIO_TYPES[extension] ?: "audio/mp4"
    }
  }

  private val IMAGE_EXTENSIONS =
    setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "avif")

  private val VIDEO_EXTENSIONS = setOf("mp4", "m4v", "mkv", "webm", "3gp", "mov", "avi", "ts")

  private val AUDIO_EXTENSIONS =
    setOf("mp3", "m4a", "aac", "wav", "ogg", "oga", "opus", "flac", "amr", "3ga", "wma", "mka")

  private val IMAGE_TYPES =
    mapOf(
      "jpg" to "image/jpeg",
      "jpeg" to "image/jpeg",
      "png" to "image/png",
      "webp" to "image/webp",
      "heic" to "image/heic",
      "heif" to "image/heif",
      "gif" to "image/gif",
      "bmp" to "image/bmp",
      "avif" to "image/avif",
    )

  private val VIDEO_TYPES =
    mapOf(
      "mp4" to "video/mp4",
      "m4v" to "video/mp4",
      "mkv" to "video/x-matroska",
      "webm" to "video/webm",
      "3gp" to "video/3gpp",
      "mov" to "video/quicktime",
      "avi" to "video/x-msvideo",
      "ts" to "video/mp2t",
    )

  private val AUDIO_TYPES =
    mapOf(
      "mp3" to "audio/mpeg",
      "m4a" to "audio/mp4",
      "aac" to "audio/aac",
      "wav" to "audio/wav",
      "ogg" to "audio/ogg",
      "oga" to "audio/ogg",
      "opus" to "audio/opus",
      "flac" to "audio/flac",
      "amr" to "audio/amr",
      "3ga" to "audio/3gpp",
      "wma" to "audio/x-ms-wma",
      "mka" to "audio/x-matroska",
    )
}
