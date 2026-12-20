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

package io.github.aaron_gh.sandfly.screenreader.update

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import io.github.aaron_gh.sandfly.utils.LogUtils
import java.io.File
import java.io.IOException

/**
 * A copy of a downloaded update in the public Downloads folder, so that a file manager shows it and
 * the user can pass it to someone else.
 *
 * Android 10 and later let an app write there with no permission. The copy is a convenience only:
 * the update is installed from the file in the app's own storage, so a copy that cannot be made, or
 * that is deleted, never affects installing. The copies live in their own folder, so only the ones
 * this app wrote are ever deleted.
 */
object UpdateDownloads {
  private const val TAG = "UpdateDownloads"

  /** The folder in Downloads that holds the copies this app wrote. */
  private const val FOLDER = "Access Tech Screen Reader"

  private const val MIME_TYPE = "application/vnd.android.package-archive"

  /** Whether a copy can be put in Downloads on this version of Android. */
  val supported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

  private fun relativePath(): String = Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER

  /**
   * Copies [apk] into Downloads as [name], replacing a copy of the same name, and returns the URI of
   * the copy. Returns null when this version of Android has no Downloads collection, or when the
   * copy could not be made, which leaves the update itself untouched.
   */
  fun publish(context: Context, apk: File, name: String): Uri? =
    if (supported) publishToDownloads(context, apk, name) else null

  /** Deletes the copy called [name], if this app wrote one. */
  fun delete(context: Context, name: String) {
    if (supported) deleteFromDownloads(context, name)
  }

  /** Deletes every copy this app wrote, as when the update file itself is no longer kept. */
  fun deleteAll(context: Context) {
    if (supported) deleteAllFromDownloads(context)
  }

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun collection(): Uri =
    MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun resolver(context: Context): ContentResolver = context.contentResolver

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun publishToDownloads(context: Context, apk: File, name: String): Uri? {
    val resolver = resolver(context)
    // A copy of the same build from an earlier attempt is replaced, not added to.
    deleteFromDownloads(context, name)
    val values =
      ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, name)
        put(MediaStore.Downloads.MIME_TYPE, MIME_TYPE)
        put(MediaStore.Downloads.RELATIVE_PATH, relativePath())
        // Hidden from file managers until the whole file is there.
        put(MediaStore.Downloads.IS_PENDING, 1)
      }
    val uri =
      try {
        resolver.insert(collection(), values)
      } catch (e: Exception) {
        LogUtils.e(TAG, "Cannot make room for the update in Downloads: %s", e)
        null
      } ?: return null
    return try {
      resolver.openOutputStream(uri)?.use { output ->
        apk.inputStream().use { input -> input.copyTo(output) }
      } ?: throw IOException("No way to write $uri")
      val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
      resolver.update(uri, done, null, null)
      uri
    } catch (e: Exception) {
      LogUtils.e(TAG, "Cannot copy the update to Downloads: %s", e)
      runCatching { resolver.delete(uri, null, null) }
      null
    }
  }

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun deleteFromDownloads(context: Context, name: String) {
    try {
      resolver(context)
        .delete(
          collection(),
          "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?",
          arrayOf(name, relativePath() + "%"),
        )
    } catch (e: Exception) {
      LogUtils.w(TAG, "Cannot delete the copy of the update: %s", e)
    }
  }

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun deleteAllFromDownloads(context: Context) {
    try {
      resolver(context)
        .delete(
          collection(),
          "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?",
          arrayOf(relativePath() + "%"),
        )
    } catch (e: Exception) {
      LogUtils.w(TAG, "Cannot delete the copies of the update: %s", e)
    }
  }
}
