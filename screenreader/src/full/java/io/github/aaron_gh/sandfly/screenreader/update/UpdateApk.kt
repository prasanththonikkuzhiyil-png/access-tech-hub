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

/**
 * What to do with an APK that a download left on the device, for the build being offered now. An
 * update that was downloaded and not installed, because the install prompt was cancelled, is
 * installed without downloading it again.
 */
object UpdateApk {
  /** The version code of build 0, which every build's version code is added to. */
  const val VERSION_CODE_BASE = 100_000_000L

  enum class Action {
    /** No APK on the device, or not one of ours: download the update. */
    DOWNLOAD,
    /** The APK on the device is this build and ours: install it. */
    INSTALL,
    /** The APK on the device is not this build, or not ours: delete it and download. */
    DELETE,
  }

  /**
   * The action for an APK on the device, from what Android read out of it: its package name and
   * version code, or null and 0 when it could not be read, and whether its signing certificate is
   * this app's. A file is installed only when it is this app, signed with this app's key, and
   * exactly the build offered. Anything else is deleted and downloaded again, so that an older
   * build is never installed in place of a newer one.
   */
  fun decide(
    hasFile: Boolean,
    packageName: String?,
    versionCode: Long,
    sameSigner: Boolean,
    ourPackage: String,
    offeredVersionCode: Long,
  ): Action =
    when {
      !hasFile -> Action.DOWNLOAD
      packageName != ourPackage -> Action.DELETE
      !sameSigner -> Action.DELETE
      versionCode == offeredVersionCode -> Action.INSTALL
      else -> Action.DELETE
    }

  /** The version code of the build with [build] as its number. */
  fun versionCodeOf(build: Int): Long = VERSION_CODE_BASE + build

  /** Whether a downloaded APK is still worth keeping: the installed app is older than it. */
  fun keep(installedVersionCode: Long, fileVersionCode: Long): Boolean =
    fileVersionCode > installedVersionCode

  /**
   * How long a downloaded APK is kept when its install never happens. Three days: someone who
   * cancels the install and comes back soon installs it without downloading it again, and after
   * that the space is worth more than the download.
   */
  const val KEEP_MS = UpdateFiles.KEEP_MS

  /**
   * Whether a downloaded APK is too old to keep, measured from when its download finished. Nothing
   * reads the file in a way that changes that time, so a check cannot keep it alive.
   */
  fun expired(finishedAt: Long, now: Long): Boolean = UpdateFiles.expired(finishedAt, now)
}
