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

import android.content.Context
import android.net.Network
import androidx.annotation.VisibleForTesting
import androidx.annotation.WorkerThread
import io.github.aaron_gh.sandfly.screenreader.BuildConfig
import io.github.aaron_gh.sandfly.screenreader.migration.AppIdMove
import io.github.aaron_gh.sandfly.screenreader.network.NetworkForeground
import io.github.aaron_gh.sandfly.utils.FormFactorUtils
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONException
import org.json.JSONObject

/** A stable release or beta build that is newer than the running one. */
data class UpdateInfo(
  /** The build number, which counts the commits since the commit our build numbers count from. */
  val build: Int,
  /** Where to download the APK. */
  val downloadUrl: String,
  /**
   * What is new: a stable release's notes, line by line, or for a beta build the subjects of the
   * commits that are newer than the running build, newest first.
   */
  val changes: List<String>,
  /** True if this is the move to our app from Backtalk Aaron, which installs as a new app. */
  val move: Boolean = false,
  /** The GitHub API address of the APK, tried when [downloadUrl] fails. */
  val apiDownloadUrl: String? = null,
  /** The APK's size in bytes, or -1 when the release doesn't give it. */
  val size: Long = -1L,
)

/**
 * Checks GitHub for a newer release of Access Tech Screen Reader.
 *
 * Our latest stable release is always looked at. With [Updater.isDevBuildsEnabled] on, the beta
 * repository is looked at as well, and whichever release has the higher build number is offered.
 * A beta build that is published as a pre-release is never returned as the latest release, so a
 * phone with the switch off is never offered one. Backtalk Aaron first checks our latest stable
 * release, and offers it as a move whenever there is one.
 *
 * CI writes the release notes as a line "build: <build number>". A release's notes go on with its
 * written notes: "## " headings and "* " items, and a beta build with one line per commit as
 * "- <7-character hash> <subject>", newest first. A release is newer only when its build number is
 * higher, so a local build of a newer commit is never offered an older build, and a phone on a
 * beta build is offered the next stable release when it is published.
 */
object UpdateChecker {
  private const val TAG = "UpdateChecker"
  /** The repository of stable releases. */
  private const val STABLE_RELEASES_URL =
    "https://api.github.com/repos/prasanththonikkuzhiyil-png/access-tech-hub-stable/releases/"

  /** The repository of beta builds, which the Beta builds switch reads as well. */
  private const val BETA_RELEASES_URL =
    "https://api.github.com/repos/prasanththonikkuzhiyil-png/access-tech-hub-beta/releases/"

  /** Our latest stable release. */
  private const val STABLE_RELEASE_URL = STABLE_RELEASES_URL + "latest"

  /** The beta repository's latest release, if it publishes beta builds as releases. */
  private const val BETA_RELEASE_URL = BETA_RELEASES_URL + "latest"

  /**
   * The rolling beta build, which CI replaces on every push to the main branch. It is a
   * pre-release, so GitHub's latest release never returns it.
   */
  private const val BETA_DEV_URL = BETA_RELEASES_URL + "tags/dev"

  /** Our latest stable release, which Backtalk Aaron moves to. */
  private const val MOVE_RELEASE_URL = STABLE_RELEASE_URL

  /** The phone build. */
  @VisibleForTesting const val PHONE_APK_NAME = "AccessTechScreenReader.apk"
  /** The phone build as the beta channel publishes it. */
  @VisibleForTesting const val BETA_PHONE_APK_NAME = "AccessTechScreenReader-beta.apk"
  /** The watch build, so that a watch never installs the phone app. */
  @VisibleForTesting const val WATCH_APK_NAME = "AccessTechScreenReader-wear.apk"
  /** The watch build as the beta channel publishes it. */
  @VisibleForTesting const val BETA_WATCH_APK_NAME = "AccessTechScreenReader-wear-beta.apk"
  /**
   * The name the watch build had before. A release that does not carry the new name still carries
   * this one, and a watch takes it rather than be left on an old build.
   */
  @VisibleForTesting const val LEGACY_WATCH_APK_NAME = "sandfly-wear.apk"
  /** Our phone and watch builds, for the move from Backtalk Aaron. */
  @VisibleForTesting const val MOVE_PHONE_APK_NAME = PHONE_APK_NAME
  @VisibleForTesting const val MOVE_WATCH_APK_NAME = WATCH_APK_NAME
  private const val SHORT_HASH_LENGTH = 7
  private const val MAX_CHANGES = 50
  private const val TIMEOUT_MS = 30_000

  private val BUILD_LINE = Regex("""build:\s*(\d+)""")

  /**
   * Returns the newer build, or null if this build is current. This blocks on the network.
   *
   * @throws IOException if GitHub cannot be reached or returns an error.
   * @throws JSONException if the release is not in the expected format.
   */
  @WorkerThread
  fun check(context: Context): UpdateInfo? {
    if (context.packageName == AppIdMove.OLD_PACKAGE) {
      checkMove(context)?.let {
        return it
      }
    }
    // Our latest stable release, and with Beta builds on the beta repository as well, so that a
    // phone that wants beta builds is offered whichever of the two is newer. Both of the beta
    // repository's endpoints answer 404 when it has no such build, which is skipped.
    val urls =
      if (Updater.isDevBuildsEnabled(context)) {
        listOf(STABLE_RELEASE_URL, BETA_RELEASE_URL, BETA_DEV_URL)
      } else {
        listOf(STABLE_RELEASE_URL)
      }
    var attempt = 0
    while (true) {
      val releases = urls.mapNotNull { fetchRelease(context, it) }
      if (releases.isEmpty()) {
        throw IOException("GitHub has no release")
      }
      try {
        val names = apkNames(context)
        return newest(
          releases,
          BuildConfig.COMMIT_COUNT,
          BuildConfig.COMMIT_HASH,
          names.first(),
          names.getOrNull(1),
          names.drop(2),
        )
      } catch (e: ApkMissingException) {
        // CI replaces a beta build's APK by deleting it and uploading the new one, which
        // takes a while; a check in between finds the release without it.
        if (attempt++ >= PUBLISHING_RETRIES) throw e
        Thread.sleep(PUBLISHING_WAIT_MS)
      }
    }
  }

  /** A release names a newer build without its APK: the build is being published. */
  class ApkMissingException(message: String) : JSONException(message)

  private const val PUBLISHING_RETRIES = 3
  private const val PUBLISHING_WAIT_MS = 20_000L

  /** Returns the newest of the [releases] that is newer than the running build, or null. */
  @VisibleForTesting
  fun newest(
    releases: List<String>,
    currentBuild: Int,
    currentHash: String,
    apkName: String = PHONE_APK_NAME,
    fallbackApkName: String? = null,
    moreApkNames: List<String> = emptyList(),
  ): UpdateInfo? =
    releases
      .mapNotNull {
        parseRelease(
          it,
          currentBuild,
          currentHash,
          apkName,
          fallbackApkName ?: otherApkName(apkName),
          moreApkNames,
        )
      }
      .maxByOrNull { it.build }

  /**
   * Returns our latest release, whatever its build number, since our app is always the way
   * forward. Returns null if there is none yet or it cannot be read, so Backtalk Aaron still gets
   * updates of its own.
   */
  @WorkerThread
  private fun checkMove(context: Context): UpdateInfo? =
    try {
      fetchRelease(context, MOVE_RELEASE_URL)?.let {
        parseMove(it, BuildConfig.COMMIT_HASH, moveApkName())
      }
    } catch (e: Exception) {
      LogUtils.w(TAG, "Cannot check for the move: %s", e)
      null
    }

  /** Returns the release at [url] as JSON, or null if GitHub has no such release. */
  @WorkerThread
  private fun fetchRelease(context: Context, url: String): String? =
    NetworkForeground.run { fetchReleaseNow(context, url) }

  @WorkerThread
  private fun fetchReleaseNow(context: Context, url: String): String? {
    val connection = openConnection(context, url)
    try {
      connection.setRequestProperty("Accept", "application/vnd.github+json")
      val code = connection.responseCode
      if (code == HttpURLConnection.HTTP_NOT_FOUND) {
        return null
      }
      if (code != HttpURLConnection.HTTP_OK) {
        throw IOException("GitHub returned HTTP $code")
      }
      return connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
      connection.disconnect()
    }
  }

  /** Parses a release as a move, which is offered whatever its build. */
  @VisibleForTesting
  fun parseMove(
    json: String,
    currentHash: String,
    apkName: String = MOVE_PHONE_APK_NAME,
  ): UpdateInfo? = parseRelease(json, currentBuild = 0, currentHash, apkName)?.copy(move = true)

  /**
   * Opens a connection with the timeouts and user agent that GitHub requests should use, over
   * [network], or the default network if it is null.
   */
  fun openConnection(context: Context, url: String, network: Network? = null): HttpURLConnection {
    val connection =
      (network?.openConnection(URL(url)) ?: URL(url).openConnection()) as HttpURLConnection
    connection.connectTimeout = TIMEOUT_MS
    connection.readTimeout = TIMEOUT_MS
    connection.setRequestProperty("User-Agent", "SandFly/${versionName(context)}")
    return connection
  }

  /**
   * The names to look for in a release, best first. With Beta builds on, the beta channel's own
   * name comes first, and the plain name after it so that a release published before the beta
   * names existed still updates an older install. The watch keeps its oldest name last.
   */
  @VisibleForTesting
  fun apkNames(context: Context): List<String> =
    if (FormFactorUtils.isAndroidWear()) {
      if (Updater.isDevBuildsEnabled(context)) {
        listOf(BETA_WATCH_APK_NAME, WATCH_APK_NAME, LEGACY_WATCH_APK_NAME)
      } else {
        listOf(WATCH_APK_NAME, LEGACY_WATCH_APK_NAME)
      }
    } else {
      if (Updater.isDevBuildsEnabled(context)) {
        listOf(BETA_PHONE_APK_NAME, PHONE_APK_NAME)
      } else {
        listOf(PHONE_APK_NAME)
      }
    }

  /** The other name a release may carry the same build under, or null when there is none. */
  private fun otherApkName(apkName: String): String? =
    if (apkName == WATCH_APK_NAME) LEGACY_WATCH_APK_NAME else null

  private fun moveApkName(): String =
    if (FormFactorUtils.isAndroidWear()) MOVE_WATCH_APK_NAME else MOVE_PHONE_APK_NAME

  @VisibleForTesting
  fun parseRelease(
    json: String,
    currentBuild: Int,
    currentHash: String,
    apkName: String = PHONE_APK_NAME,
    fallbackApkName: String? = null,
    moreApkNames: List<String> = emptyList(),
  ): UpdateInfo? {
    val release = JSONObject(json)
    val lines = release.optString("body").lines().map { it.trim() }
    val build =
      lines.firstNotNullOfOrNull { BUILD_LINE.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }
        ?: throw JSONException("The release has no build number")
    if (build <= currentBuild) {
      return null
    }

    val assets = release.getJSONArray("assets")
    val assetsByName = (0 until assets.length()).map { assets.getJSONObject(it) }
    val asset =
      (listOfNotNull(apkName, fallbackApkName) + moreApkNames).firstNotNullOfOrNull { name ->
        assetsByName.firstOrNull { it.optString("name") == name }
      } ?: throw ApkMissingException("The release has no $apkName")
    val downloadUrl = asset.getString("browser_download_url")
    val apiDownloadUrl = asset.optString("url").takeIf { it.isNotEmpty() }
    val size = asset.optLong("size", -1L).takeIf { it > 0 } ?: -1L

    val commits = lines.filter { it.startsWith("- ") }.map { it.removePrefix("- ") }
    val shortHash = currentHash.take(SHORT_HASH_LENGTH)
    val currentIndex =
      if (shortHash.length == SHORT_HASH_LENGTH) {
        commits.indexOfFirst { it.substringBefore(' ') == shortHash }
      } else {
        -1
      }
    val newCommits =
      if (currentIndex >= 0) {
        commits.subList(0, currentIndex)
      } else {
        commits.take((build - currentBuild).coerceAtMost(MAX_CHANGES))
      }
    val notes = if (release.optBoolean("prerelease")) emptyList() else writtenNotes(lines)
    return UpdateInfo(
      build,
      downloadUrl,
      notes.ifEmpty { newCommits.map { it.substringAfter(' ') } },
      apiDownloadUrl = apiDownloadUrl,
      size = size,
    )
  }

  /**
   * A stable release's written notes, without the build line, Markdown marks or any list of
   * commits, or nothing when it has none.
   */
  private fun writtenNotes(lines: List<String>): List<String> =
    lines
      .filterNot { it.isEmpty() || BUILD_LINE.matches(it) || it.startsWith("- ") }
      .takeWhile { !it.startsWith("Changes since") }
      .map { it.removePrefix("## ").removePrefix("* ") }

  private fun versionName(context: Context): String =
    try {
      context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
      ""
    }
}
