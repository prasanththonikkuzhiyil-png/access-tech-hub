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
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import java.io.File
import java.io.IOException

/**
 * A copy of a downloaded update in the public Downloads folder, so that a file manager shows it and
 * the user can pass it to someone else.
 *
 * Android 10 and later let an app write there with no permission. The copy is a convenience only:
 * the update is installed from the file in the app's own storage, so a copy that cannot be made, or
 * that is deleted, never affects installing. A copy stays after the update is installed, so that it
 * can be passed on, and is replaced by the next update's copy: only the newest one sits in the
 * folder. Only files named the way this app names them are ever deleted; anything else the user
 * keeps in that folder is left alone.
 */
object UpdateDownloads {
  private const val TAG = "UpdateDownloads"

  /** The folder in Downloads that holds the copies this app wrote. */
  private const val FOLDER = "Access Tech Screen Reader"

  private const val MIME_TYPE = "application/vnd.android.package-archive"

  /** Only the files this app publishes are matched: AccessTechScreenReader-<version>.apk. */
  private const val PUBLISHED_NAME_PATTERN = UpdateFiles.PUBLISHED_PREFIX + "%.apk"

  private fun relativePath(): String = Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER

  /**
   * Copies [apk] into Downloads as [name], replacing a copy of the same name, and returns the URI of
   * the copy. Returns null when this version of Android has no Downloads collection, or when the
   * copy could not be made, which leaves the update itself untouched.
   */
  fun publish(context: Context, apk: File, name: String): Uri? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    return publishToDownloads(context, apk, name)
  }

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun collection(): Uri =
    MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun resolver(context: Context): ContentResolver = context.contentResolver

  @RequiresApi(Build.VERSION_CODES.Q)
  private fun publishToDownloads(context: Context, apk: File, name: String): Uri? {
    val resolver = resolver(context)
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
    val written =
      try {
        resolver.openOutputStream(uri)?.use { output ->
          apk.inputStream().use { input -> input.copyTo(output) }
        } ?: throw IOException("No way to write $uri")
        val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
        resolver.update(uri, done, null, null)
        true
      } catch (e: Exception) {
        LogUtils.e(TAG, "Cannot copy the update to Downloads: %s", e)
        runCatching { resolver.delete(uri, null, null) }
        false
      }
    if (!written) return null
    // Only the newest update is kept: the copy of an older one goes now, whatever its version, so
    // that one file sits in the folder.
    deleteOtherCopies(context, uri)
    return uri
  }

  /**
   * Deletes the older copies this app published, so that one file sits in the folder. Only files
   * named the way this app names them are matched, so anything else the user keeps in the folder
   * stays.
   */
  @RequiresApi(Build.VERSION_CODES.Q)
  private fun deleteOtherCopies(context: Context, keep: Uri) {
    val id =
      try {
        ContentUris.parseId(keep)
      } catch (e: Exception) {
        return
      }
    try {
      resolver(context)
        .delete(
          collection(),
          "${MediaStore.Downloads.RELATIVE_PATH} LIKE ? AND ${MediaStore.Downloads.DISPLAY_NAME} LIKE ? AND ${MediaStore.Downloads._ID} != $id",
          arrayOf(relativePath() + "%", PUBLISHED_NAME_PATTERN),
        )
    } catch (e: Exception) {
      LogUtils.w(TAG, "Cannot delete the older copy of the update: %s", e)
    }
  }
}
