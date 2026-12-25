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

import android.content.Context
import java.io.File

/**
 * The file a downloaded update is written to, and how long it is kept. It lives here, in the code
 * every build has, so that any process starting can delete an update that is too old to keep,
 * whether or not the screen reader's service is running.
 */
object UpdateFiles {
  /** The name of the downloaded update in the app's own storage. */
  const val APK_FILE_NAME = "AccessTechScreenReader.apk"

  /**
   * What the copy this app publishes into Downloads is called, before the version. Only files named
   * this way are ever deleted there, so nothing the user put in the folder is touched.
   */
  const val PUBLISHED_PREFIX = "AccessTechScreenReader-"

  /** The suffix of the part file a download writes before it is complete. */
  const val PART_SUFFIX = ".part"

  /** The directory in the app's own storage that holds the update. */
  private const val DOWNLOAD_DIRECTORY = "update"

  /**
   * How long a downloaded APK is kept when its install never happens. Three days: someone who
   * cancels the install and comes back soon installs it without downloading it again, and after
   * that the space is worth more than the download.
   */
  const val KEEP_MS = 3L * 24 * 60 * 60 * 1000

  /** Whether a downloaded APK is too old to keep, measured from when its download finished. */
  fun expired(finishedAt: Long, now: Long): Boolean = now - finishedAt > KEEP_MS

  /** The directory the update is downloaded into. Not the cache, which Android empties. */
  fun directory(context: Context): File = File(context.filesDir, DOWNLOAD_DIRECTORY)

  /** The APK of the update, in the app's own storage, kept until it is installed. */
  fun apkFile(context: Context): File = File(directory(context), APK_FILE_NAME)

  /** The part file a download resumes from. */
  fun partFile(context: Context): File = File(directory(context), APK_FILE_NAME + PART_SUFFIX)

  /**
   * Deletes the downloaded update once it is too old to keep. Called when any process starts, and
   * while the screen reader runs. Only the app's own copy goes: the copy in Downloads stays until
   * the user deletes it, so that an update can be passed on at any time.
   */
  @JvmStatic
  fun deleteExpired(context: Context) {
    val file = apkFile(context)
    if (!file.isFile) return
    if (!expired(file.lastModified(), System.currentTimeMillis())) return
    file.delete()
  }
}
