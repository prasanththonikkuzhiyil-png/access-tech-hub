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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which APK already on the device is installed, and which is thrown away. */
class UpdateApkTest {
  private val ours = "io.github.aaron_gh.sandfly.screenreader"
  private val offered = UpdateApk.versionCodeOf(4525)

  private fun decide(
    hasFile: Boolean = true,
    packageName: String? = ours,
    versionCode: Long = offered,
    sameSigner: Boolean = true,
  ) = UpdateApk.decide(hasFile, packageName, versionCode, sameSigner, ours, offered)

  @Test
  fun noFileDownloads() {
    assertEquals(UpdateApk.Action.DOWNLOAD, decide(hasFile = false))
  }

  @Test
  fun theFileForTheOfferedBuildIsInstalledWithoutDownloading() {
    assertEquals(UpdateApk.Action.INSTALL, decide())
  }

  @Test
  fun aFileOfAnOlderBuildIsDeletedAndDownloaded() {
    assertEquals(UpdateApk.Action.DELETE, decide(versionCode = UpdateApk.versionCodeOf(4511)))
  }

  @Test
  fun aFileOfANewerBuildIsDeletedAndDownloaded() {
    assertEquals(UpdateApk.Action.DELETE, decide(versionCode = UpdateApk.versionCodeOf(4600)))
  }

  @Test
  fun aFileOfAnotherAppIsDeletedAndDownloaded() {
    assertEquals(UpdateApk.Action.DELETE, decide(packageName = "com.example.other"))
  }

  @Test
  fun aFileSignedWithAnotherKeyIsDeletedAndDownloaded() {
    assertEquals(UpdateApk.Action.DELETE, decide(sameSigner = false))
  }

  @Test
  fun aFileThatCannotBeReadIsDeletedAndDownloaded() {
    assertEquals(UpdateApk.Action.DELETE, decide(packageName = null, versionCode = 0))
  }

  @Test
  fun aDownloadedFileIsDeletedOnceItIsThreeDaysOld() {
    val finished = 1_000_000_000_000L
    assertFalse(UpdateApk.expired(finished, finished))
    assertFalse(UpdateApk.expired(finished, finished + UpdateApk.KEEP_MS))
    assertTrue(UpdateApk.expired(finished, finished + UpdateApk.KEEP_MS + 1))
  }

  @Test
  fun aDownloadedFileIsKeptUntilItIsInstalled() {
    assertTrue(UpdateApk.keep(UpdateApk.versionCodeOf(4511), offered))
    assertFalse(UpdateApk.keep(offered, offered))
    assertFalse(UpdateApk.keep(UpdateApk.versionCodeOf(4600), offered))
  }
}
