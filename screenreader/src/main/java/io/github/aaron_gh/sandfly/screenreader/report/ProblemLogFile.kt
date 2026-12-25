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

package io.github.aaron_gh.sandfly.screenreader.report

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.annotation.VisibleForTesting
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import io.github.aaron_gh.sandfly.screenreader.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A running record of what went wrong, one line at a time, that a person can send: the service
 * starting and stopping, the speech engine starting, failing and being restarted, speech refused or
 * said again, a crash, and the system saying memory is low.
 *
 * Nothing is written to a file while the screen reader is in use. A line is kept in memory, in a
 * ring of [MAX_LINES] lines and [MAX_AGE_MS], so that a warning on a focus, key, gesture or speech
 * path costs a format and a memory write and never touches the storage. A line that repeats the one
 * before it is counted instead of kept again, so a fault that happens on every utterance cannot fill
 * the ring. The record is written out only when it is asked for: by [saveToDownloads], which is the
 * Save the problem log row, by the problem test, and by [writeOnStop] when the screen reader stops,
 * which keeps the last lines for the next start. Nothing here throws.
 */
object ProblemLogFile {
  private const val TAG = "ProblemLogFile"

  /** The most lines kept in memory. */
  const val MAX_LINES = 1000

  /** How long a line is kept, in milliseconds. */
  const val MAX_AGE_MS = 10 * 60 * 1000L

  /** The most characters of a line's detail, so that one line cannot hold a screen of text. */
  private const val MAX_DETAIL = 200

  /** Where the lines kept are left when the screen reader stops, in the app's own files. */
  private const val BEFORE_STOP = "problem-log-before-stop.txt"

  /** The heading above what was kept before the screen reader was last stopped. */
  private const val BEFORE_STOP_HEADING = "Recorded before the screen reader was last stopped"

  /** The folder in Downloads that holds the copy, the one the update and crash copies go to. */
  private const val FOLDER = "Access Tech Screen Reader"

  private val lock = Any()

  @Volatile private var context: Context? = null

  /**
   * Whether the detailed level is on, read here so that a check costs a field read. Only the problem
   * test turns it on, and only for its own window: it is kept in memory, never saved, so nothing can
   * leave it on across a start.
   */
  @Volatile private var detailed = false

  /** One line kept, and when it was recorded, in uptime. */
  private class Line(val at: Long, val text: String)

  /** The lines kept, oldest first. Changed and read with [lock] held. */
  private val lines = ArrayDeque<Line>()

  /** The line kept last, and how many times it has happened since. Guarded by [lock]. */
  private var last: String? = null
  private var repeats = 0

  /** The time on a line, and the run of spaces a detail is cut down to. Used with [lock] held. */
  private val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
  private val spaces = Regex("\\s+")

  /** Starts recording. Called once, as the app starts. */
  @JvmStatic
  fun install(context: Context) {
    val storage = context.applicationContext.createDeviceProtectedStorageContext()
    this.context = storage
    // Every error and warning the app logs, from any part of it, is recorded here.
    LogUtils.setErrorSink(
        LogUtils.ErrorSink { error, tag, message ->
          record(if (error) "Error" else "Warning", tag + ": " + message)
        }
    )
  }

  /** Turns the detailed level on or off, and records which. The problem test calls this. */
  @JvmStatic
  fun setDetailed(on: Boolean) {
    detailed = on
    record(if (on) "Detailed log on" else "Detailed log off")
  }

  /**
   * Records the ordinary stream while the detailed level is on: each gesture and key handled, each
   * focus change, each speech request and each screen change. Costs a field read when it is off.
   */
  @JvmStatic
  @JvmOverloads
  fun detail(kind: String, detail: String = "") {
    if (!detailed) return
    record("Detail: " + kind, detail)
  }

  /**
   * Records one problem: what happened, and a short detail. At the detailed level the detail can
   * hold what was on screen, which is why that level is off unless it is turned on.
   *
   * The line is kept in memory: it is formatted, cut to [MAX_DETAIL] characters and put in the ring,
   * which costs no file access, so a warning on a focus, key or gesture path stays cheap.
   */
  @JvmStatic
  @JvmOverloads
  fun record(kind: String, detail: String = "") {
    if (context == null) return
    val same = if (detail.isEmpty()) kind else kind + ": " + detail
    try {
      synchronized(lock) {
        if (same == last) {
          repeats++
          return
        }
        if (repeats > 0) {
          add("  and $repeats more like it")
          repeats = 0
        }
        last = same
        add(buildLine(kind, detail))
      }
    } catch (t: Throwable) {
      // Logged below the level that comes back here, so that a fault in the record cannot repeat.
      LogUtils.d(TAG, "Could not keep a record of %s: %s", kind, t)
    }
  }

  /**
   * Writes the lines kept, and what was kept before the last stop, to Downloads, and returns where
   * it went, or null when there is nothing to write. This is the Save the problem log row.
   */
  @JvmStatic
  fun saveToDownloads(context: Context): Uri? {
    return try {
      val text = allText(context) ?: return null
      val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())
      saveText(context, "problem-log-$stamp.txt", text)
    } catch (t: Throwable) {
      LogUtils.w(TAG, "Could not save the problem log: %s", t)
      null
    }
  }

  /**
   * The lines kept, oldest first, then what was kept before the screen reader was last stopped, or
   * null when there is nothing. [context] is used to read what the last stop left.
   */
  @JvmStatic
  fun allText(context: Context): String? {
    // The lines that have aged out go before the record is read, so that the ten minutes it covers
    // holds whenever it is asked for, not only when something new was recorded last.
    val kept = synchronized(lock) {
      prune()
      lines.map { it.text }
    }
    val before = beforeStopText(context)
    if (kept.isEmpty() && before == null) return null
    return buildString {
      if (kept.isNotEmpty()) append(kept.joinToString("\n"))
      if (before != null) {
        if (isNotEmpty()) append("\n\n")
        append(BEFORE_STOP_HEADING).append('\n').append(before)
      }
    }
  }

  /**
   * Leaves the lines kept in the app's own files, so that a stop of the screen reader, or the
   * process going, does not lose what happened before it. Called as the screen reader stops.
   */
  @JvmStatic
  fun writeOnStop(context: Context) {
    try {
      val text = synchronized(lock) {
        prune()
        lines.joinToString("\n") { it.text }
      }
      val file = File(context.createDeviceProtectedStorageContext().filesDir, BEFORE_STOP)
      if (text.isEmpty()) {
        file.delete()
      } else {
        file.writeText(text)
      }
    } catch (t: Throwable) {
      LogUtils.w(TAG, "Could not keep the record of the last stop: %s", t)
    }
  }

  /** Empties the lines kept and what the last stop left, so that a test starts from nothing. */
  @VisibleForTesting
  internal fun clear() {
    synchronized(lock) {
      lines.clear()
      last = null
      repeats = 0
    }
  }

  /** Saves one text file in the problem folder in Downloads, and returns where it went, or null. */
  @JvmStatic
  fun saveText(context: Context, name: String, text: String): Uri? {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        saveInDownloads(context, name, text)
      } else {
        saveInAppFiles(context, name, text)
      }
    } catch (t: Throwable) {
      LogUtils.w(TAG, "Could not save %s: %s", name, t)
      null
    }
  }

  /** What the last stop left in the app's own files, or null when it left nothing. */
  private fun beforeStopText(context: Context): String? {
    return try {
      val file = File(context.createDeviceProtectedStorageContext().filesDir, BEFORE_STOP)
      if (!file.isFile) return null
      file.readText().ifEmpty { null }
    } catch (t: Throwable) {
      null
    }
  }

  /** Builds the line for [kind] and [detail], with the time and the build. Called with [lock] held. */
  private fun buildLine(kind: String, detail: String): String {
    val stamp = time.format(Date())
    return if (detail.isEmpty()) {
      "$stamp  build ${BuildConfig.COMMIT_COUNT}  $kind"
    } else {
      val cut = detail.replace(spaces, " ").take(MAX_DETAIL)
      "$stamp  build ${BuildConfig.COMMIT_COUNT}  $kind: $cut"
    }
  }

  /**
   * Puts [text] at the end of the lines kept and drops the ones that are too old or too many.
   * Called with [lock] held.
   */
  private fun add(text: String) {
    lines.addLast(Line(SystemClock.uptimeMillis(), text))
    prune()
    while (lines.size > MAX_LINES) {
      lines.removeFirst()
    }
  }

  /** Drops the lines that are older than [MAX_AGE_MS]. Called with [lock] held. */
  private fun prune() {
    val oldest = SystemClock.uptimeMillis() - MAX_AGE_MS
    while (lines.isNotEmpty() && lines.first().at < oldest) {
      lines.removeFirst()
    }
  }

  /** Writes the copy where a file manager shows it, on Android 10 and later. */
  @RequiresApi(Build.VERSION_CODES.Q)
  private fun saveInDownloads(context: Context, name: String, text: String): Uri? {
    val resolver: ContentResolver = context.contentResolver
    val collection: Uri = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val values =
      ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, name)
        put(MediaStore.Downloads.MIME_TYPE, "text/plain")
        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER)
        put(MediaStore.Downloads.IS_PENDING, 1)
      }
    val uri = resolver.insert(collection, values) ?: return null
    try {
      resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
      resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
    } catch (t: Throwable) {
      resolver.delete(uri, null, null)
      throw t
    }
    return uri
  }

  /** Writes the copy in the app's own files, where Android before 10 lets it be written. */
  private fun saveInAppFiles(context: Context, name: String, text: String): Uri? {
    val folder = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return null
    folder.mkdirs()
    val file = File(folder, name)
    file.writeText(text)
    return Uri.fromFile(file)
  }
}
