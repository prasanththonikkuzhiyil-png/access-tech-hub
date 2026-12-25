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
import android.provider.MediaStore
import androidx.annotation.RequiresApi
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
 * The record is cheap and bounded: a line is appended as the problem happens, the file is rotated at
 * [MAX_BYTES] and [KEEP] older files are kept, so the whole record never passes [MAX_BYTES] times
 * three. A line that repeats the one before it is counted instead of written again, so a fault that
 * happens on every utterance cannot fill the file or cost anything to write. Nothing here throws:
 * a record that cannot be written is logged and dropped.
 */
object ProblemLogFile {
  private const val TAG = "ProblemLogFile"

  /** The file written now. */
  private const val NAME = "problem-log.txt"

  /** The rotated files, the newest first. */
  private val OLDER = listOf("problem-log.1.txt", "problem-log.2.txt")

  /** The most one file holds before it is rotated, about 1,000 lines. */
  const val MAX_BYTES = 64 * 1024

  /** The folder in Downloads that holds the copy, the one the update and crash copies go to. */
  private const val FOLDER = "Access Tech Screen Reader"

  private val lock = Any()

  @Volatile private var context: Context? = null

  /** Whether the detailed level is on, read here so that a check costs a field read. */
  @Volatile private var detailed = false

  private const val PREFS = "problem_log"

  /** The switch that turns the detailed level on. */
  const val PREF_DETAILED = "pref_detailed_problem_log"

  /** The line written last, and how many times it has happened since. */
  private var last: String? = null
  private var repeats = 0

  /** Starts recording. Called once, as the app starts. */
  @JvmStatic
  fun install(context: Context) {
    val storage = context.applicationContext.createDeviceProtectedStorageContext()
    this.context = storage
    detailed = storage.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(PREF_DETAILED, false)
    // Every error and warning the app logs, from any part of it, is recorded here.
    LogUtils.setErrorSink(
        LogUtils.ErrorSink { error, tag, message ->
          record(if (error) "Error" else "Warning", tag + ": " + message)
        }
    )
  }

  /** Whether the detailed level is on: the ordinary stream, for a fault that leaves no error. */
  @JvmStatic
  fun isDetailed(context: Context): Boolean =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(PREF_DETAILED, false)

  /** Turns the detailed level on or off, and records which. */
  @JvmStatic
  fun setDetailed(context: Context, on: Boolean) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(PREF_DETAILED, on).apply()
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
   */
  @JvmStatic
  @JvmOverloads
  fun record(kind: String, detail: String = "") {
    try {
      val context = context ?: return
      val same = kind + ": " + detail
      synchronized(lock) {
        if (same == last) {
          repeats++
          return
        }
        if (repeats > 0) {
          append(context, "  and ${repeats} more like it")
          repeats = 0
        }
        last = same
        append(context, buildLine(kind, detail))
      }
    } catch (t: Throwable) {
      LogUtils.w(TAG, "Could not record %s: %s", kind, t)
    }
  }

  /** Copies the record, and the older files, to Downloads, and returns where it went, or null. */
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

  /** The whole record, newest file first, or null when nothing has been recorded yet. */
  @JvmStatic
  fun allText(context: Context): String? {
    val files = files(context).filter { it.isFile }
    if (files.isEmpty()) return null
    return buildString {
      files.forEachIndexed { index, file ->
        if (index > 0) append("\n\n")
        append(file.readText())
      }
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

  /** The record and its older files, newest first. */
  private fun files(context: Context): List<File> {
    val storage = context.createDeviceProtectedStorageContext()
    return (listOf(NAME) + OLDER).map { File(storage.filesDir, it) }
  }

  private fun buildLine(kind: String, detail: String): String {
    val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date())
    return if (detail.isEmpty()) {
      "$time  build ${BuildConfig.COMMIT_COUNT}  $kind"
    } else {
      "$time  build ${BuildConfig.COMMIT_COUNT}  $kind: ${detail.replace(Regex("\\s+"), " ").take(200)}"
    }
  }

  /** Appends one line, rotating the file when it is full. Called with [lock] held. */
  private fun append(context: Context, line: String) {
    val file = File(context.filesDir, NAME)
    val bytes = (line + "\n").toByteArray()
    if (file.length() + bytes.size > MAX_BYTES) {
      rotate(context)
    }
    file.appendBytes(bytes)
  }

  /** Makes the file written now the newest older file, dropping the oldest. */
  private fun rotate(context: Context) {
    val storage = context.filesDir
    File(storage, OLDER.last()).delete()
    for (index in OLDER.size - 1 downTo 1) {
      File(storage, OLDER[index - 1]).renameTo(File(storage, OLDER[index]))
    }
    File(storage, NAME).renameTo(File(storage, OLDER.first()))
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
