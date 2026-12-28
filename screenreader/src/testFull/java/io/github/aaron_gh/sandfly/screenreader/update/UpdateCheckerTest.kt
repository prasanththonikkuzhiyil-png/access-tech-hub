// Modified for Access Tech Screen Reader: see NOTICE.
/*
 * Copyright 2026 Backtalk contributors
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

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
  private fun release(
    build: Int,
    vararg commits: String,
    apk: String = UpdateChecker.PHONE_APK_NAME,
  ): String =
    JSONObject()
      .put("body", (listOf("build: $build", "") + commits.map { "- $it" }).joinToString("\n"))
      .put(
        "assets",
        JSONArray()
          .put(
            JSONObject().put("name", apk).put("browser_download_url", "https://example.com/$apk")
          ),
      )
      .toString()

  @Test
  fun apiDownloadAddressIsReadFromTheAsset() {
    val json = JSONObject(release(11))
    json
      .getJSONArray("assets")
      .getJSONObject(0)
      .put("url", "https://api.github.com/repos/a/b/releases/assets/1")
    val update = UpdateChecker.parseRelease(json.toString(), 10, "")
    assertEquals("https://api.github.com/repos/a/b/releases/assets/1", update!!.apiDownloadUrl)
    assertEquals("https://example.com/${UpdateChecker.PHONE_APK_NAME}", update.downloadUrl)
  }

  @Test
  fun assetSizeIsRead() {
    val json = JSONObject(release(11))
    json.getJSONArray("assets").getJSONObject(0).put("size", 12345)
    assertEquals(12345L, UpdateChecker.parseRelease(json.toString(), 10, "")!!.size)
    assertEquals(-1L, UpdateChecker.parseRelease(release(11), 10, "")!!.size)
  }

  @Test
  fun apiDownloadAddressIsOptional() {
    assertNull(UpdateChecker.parseRelease(release(11), 10, "")!!.apiDownloadUrl)
  }

  @Test
  fun aBetaReleaseIsReadFromItsBetaAsset() {
    val json = release(11, apk = UpdateChecker.BETA_PHONE_APK_NAME)
    val update =
      UpdateChecker.parseRelease(
        json,
        10,
        "",
        UpdateChecker.BETA_PHONE_APK_NAME,
        UpdateChecker.PHONE_APK_NAME,
      )
    assertEquals(
      "https://example.com/${UpdateChecker.BETA_PHONE_APK_NAME}",
      update!!.downloadUrl,
    )
  }

  @Test
  fun aBetaBuildStillTakesAReleaseWithThePlainAsset() {
    // A release published before the beta names existed carries the plain name only.
    val update =
      UpdateChecker.parseRelease(
        release(11),
        10,
        "",
        UpdateChecker.BETA_PHONE_APK_NAME,
        UpdateChecker.PHONE_APK_NAME,
      )
    assertEquals("https://example.com/${UpdateChecker.PHONE_APK_NAME}", update!!.downloadUrl)
  }

  @Test
  fun aWatchBetaTakesItsOwnNameThenTheOthers() {
    val beta = UpdateChecker.BETA_WATCH_APK_NAME
    val watch = UpdateChecker.WATCH_APK_NAME
    val legacy = UpdateChecker.LEGACY_WATCH_APK_NAME
    val update =
      UpdateChecker.parseRelease(release(11, apk = legacy), 10, "", beta, watch, listOf(legacy))
    assertEquals("https://example.com/$legacy", update!!.downloadUrl)
  }

  @Test
  fun olderOrSameBuildIsNotAnUpdate() {
    assertNull(UpdateChecker.parseRelease(release(10), 10, ""))
    assertNull(UpdateChecker.parseRelease(release(9), 10, ""))
  }

  @Test
  fun newerBuildIsAnUpdate() {
    val update = UpdateChecker.parseRelease(release(11, "bbbbbbb Two", "aaaaaaa One"), 10, "aaaaaaa0")
    assertEquals(11, update!!.build)
    assertEquals(listOf("Two"), update.changes)
    assertFalse(update.move)
  }

  @Test
  fun aStableReleaseOffersItsNotesRatherThanItsCommits() {
    val json =
      JSONObject(release(12, "bbbbbbb Two", "aaaaaaa One"))
        .put(
          "body",
          listOf("build: 12", "", "## New", "", "* Dictation.", "", "## Fixes", "* A crash.")
            .joinToString("\n"),
        )
        .toString()
    val update = UpdateChecker.parseRelease(json, 10, "aaaaaaa0")
    assertEquals(listOf("New", "Dictation.", "Fixes", "A crash."), update!!.changes)
  }

  @Test
  fun aDevelopmentBuildOffersItsCommits() {
    val json =
      JSONObject(release(12, "bbbbbbb Two", "aaaaaaa One")).put("prerelease", true).toString()
    val update = UpdateChecker.parseRelease(json, 10, "aaaaaaa0")
    assertEquals(listOf("Two"), update!!.changes)
  }

  @Test
  fun moveIsOfferedWhateverTheBuild() {
    val json = release(5, "bbbbbbb Two", "aaaaaaa Old", apk = UpdateChecker.MOVE_PHONE_APK_NAME)
    val move = UpdateChecker.parseMove(json, "aaaaaaa0")
    assertTrue(move!!.move)
    assertEquals(5, move.build)
    assertEquals("https://example.com/${UpdateChecker.MOVE_PHONE_APK_NAME}", move.downloadUrl)
    assertEquals(listOf("Two"), move.changes)
  }

  @Test(expected = JSONException::class)
  fun moveNeverTakesABacktalkBuild() {
    UpdateChecker.parseMove(release(5, apk = "backtalk.apk"), "aaaaaaa0")
  }

  @Test
  fun theNewestReleaseIsOffered() {
    val stable = release(12, "ccccccc Stable")
    val dev = release(15, "ddddddd Dev", "ccccccc Stable")
    assertEquals(15, UpdateChecker.newest(listOf(stable, dev), 10, "")!!.build)
    assertEquals(12, UpdateChecker.newest(listOf(stable, release(11)), 10, "")!!.build)
  }

  @Test
  fun aDevelopmentBuildIsOfferedTheNextStableRelease() {
    assertEquals(12, UpdateChecker.newest(listOf(release(12)), 11, "")!!.build)
    assertNull(UpdateChecker.newest(listOf(release(12), release(11)), 12, ""))
  }

  private fun releaseWithBothBuilds(build: Int): String {
    val release = JSONObject(release(build))
    release
      .getJSONArray("assets")
      .put(
        JSONObject()
          .put("name", "AccessTechScreenReader-wear.apk")
          .put("browser_download_url", "https://example.com/AccessTechScreenReader-wear.apk")
      )
    return release.toString()
  }

  @Test
  fun eachDeviceGetsItsOwnBuild() {
    val json = releaseWithBothBuilds(11)
    assertEquals(
      "https://example.com/${UpdateChecker.PHONE_APK_NAME}",
      UpdateChecker.parseRelease(json, 10, "", UpdateChecker.PHONE_APK_NAME)!!.downloadUrl,
    )
    assertEquals(
      "https://example.com/AccessTechScreenReader-wear.apk",
      UpdateChecker.parseRelease(json, 10, "", UpdateChecker.WATCH_APK_NAME)!!.downloadUrl,
    )
  }

  @Test
  fun aWatchTakesTheOldNameWhenTheReleaseCarriesOnlyThat() {
    val json = release(11, apk = UpdateChecker.LEGACY_WATCH_APK_NAME)
    assertEquals(
      "https://example.com/${UpdateChecker.LEGACY_WATCH_APK_NAME}",
      UpdateChecker.newest(listOf(json), 10, "", UpdateChecker.WATCH_APK_NAME)!!.downloadUrl,
    )
  }

  @Test
  fun aWatchPrefersTheNewNameWhenTheReleaseCarriesBoth() {
    val release = JSONObject(release(11, apk = UpdateChecker.LEGACY_WATCH_APK_NAME))
    release
      .getJSONArray("assets")
      .put(
        JSONObject()
          .put("name", UpdateChecker.WATCH_APK_NAME)
          .put("browser_download_url", "https://example.com/${UpdateChecker.WATCH_APK_NAME}")
      )
    assertEquals(
      "https://example.com/${UpdateChecker.WATCH_APK_NAME}",
      UpdateChecker.newest(listOf(release.toString()), 10, "", UpdateChecker.WATCH_APK_NAME)!!
        .downloadUrl,
    )
  }

  @Test(expected = JSONException::class)
  fun aWatchNeverTakesThePhoneBuild() {
    UpdateChecker.parseRelease(release(11), 10, "", UpdateChecker.WATCH_APK_NAME)
  }

  @Test
  fun newerBuildWithoutItsApk_isBeingPublished() {
    // CI deletes the old APK before uploading the new one.
    val release = JSONObject().put("body", "build: 900").put("assets", JSONArray()).toString()
    val thrown =
      try {
        UpdateChecker.parseRelease(release, currentBuild = 800, currentHash = "abc")
        null
      } catch (e: UpdateChecker.ApkMissingException) {
        e
      }
    assertTrue(thrown != null)
  }
}
