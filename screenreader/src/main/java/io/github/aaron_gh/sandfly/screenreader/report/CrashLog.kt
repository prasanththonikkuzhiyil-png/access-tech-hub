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

package io.github.aaron_gh.sandfly.screenreader.report

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import io.github.aaron_gh.sandfly.screenreader.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps the stack trace of SandFly's last crash, so that a problem report sent after it can include
 * it: the report's log is only of the process that sends it, which starts after the crash.
 */
object CrashLog {
  private const val FILE_NAME = "last_crash.txt"

  /** The folder in Downloads that holds the records, the one the update copy goes to. */
  private const val FOLDER = "Access Tech Screen Reader"

  /** The records kept there. Older ones are deleted as a new one is written. */
  private const val KEEP = 5

  private const val PREFIX = "crash-"
  private const val MAX_CHARS = 20_000

  /** The most of the record kept before the crash that the copy holds. */
  private const val MAX_RECORD_CHARS = 12_000
  /** A crash older than this is left out of reports. */
  private const val MAX_AGE_MS = 7L * 24 * 60 * 60 * 1000

  /** Records uncaught exceptions of this process, then lets the earlier handler run. */
  @JvmStatic
  fun install(context: Context) {
    val storage = context.applicationContext.createDeviceProtectedStorageContext()
    val earlier = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      try {
        val time = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.ROOT).format(Date())
        val text = "$time pid ${Process.myPid()} thread ${thread.name}\n" + stackTrace(throwable)
        // The crash itself goes into the record first, so that the copy made below ends with it.
        ProblemLogFile.record("Crash", throwable.javaClass.name)
        file(storage).writeText(text.take(MAX_CHARS))
        saveCopy(context, time, thread, throwable)
        // One line in the problems kept for reports: the exception and where it was thrown. Its
        // message is left out, since a message can carry text from a document that failed to read.
        ProblemLog.record(
          "Crash",
          throwable.javaClass.name + (throwable.stackTrace.firstOrNull()?.let { " at $it" } ?: ""),
        )
      } catch (t: Throwable) {
        // Nothing more can be done while the process is crashing.
      }
      earlier?.uncaughtException(thread, throwable)
    }
  }

  /**
   * Writes a copy of the crash in Downloads, where a person can find it and send it, and keeps the
   * last few. A copy that cannot be written is left out: the record for a problem report is the one
   * that matters, and a crash must not be made worse by trying.
   */
  private fun saveCopy(context: Context, time: String, thread: Thread, throwable: Throwable) {
    val text =
      buildString {
        append("Access Tech Screen Reader stopped\n")
        append("time: ").append(time).append('\n')
        append("version: ").append(BuildConfig.SANDFLY_VERSION).append('\n')
        append("build: ").append(BuildConfig.COMMIT_COUNT).append('\n')
        append("device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
        append(", Android ").append(Build.VERSION.RELEASE).append('\n')
        append("thread: ").append(thread.name).append('\n')
        append('\n')
        append(stackTrace(throwable))
        // What the record kept before the crash, which the process cannot report afterwards.
        ProblemLogFile.allText(context)?.let { record ->
          append("\n\nWhat the screen reader recorded before it stopped\n")
          append(record.take(MAX_RECORD_CHARS))
        }
      }
    val name = PREFIX + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date()) + ".txt"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      saveInDownloads(context, name, text)
    } else {
      saveInAppFiles(context, name, text)
    }
  }

  /** Writes the copy where a file manager shows it, on Android 10 and later. */
  @RequiresApi(Build.VERSION_CODES.Q)
  private fun saveInDownloads(context: Context, name: String, text: String) {
    val resolver: ContentResolver = context.contentResolver
    val collection: Uri = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val values =
      ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, name)
        put(MediaStore.Downloads.MIME_TYPE, "text/plain")
        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER)
        put(MediaStore.Downloads.IS_PENDING, 1)
      }
    val uri = resolver.insert(collection, values) ?: return
    try {
      resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
      resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
    } catch (t: Throwable) {
      // A half-written copy is worse than none.
      resolver.delete(uri, null, null)
      throw t
    }
    deleteOldCopies(resolver, collection)
  }

  /** Writes the copy in the app's own files, where Android before 10 lets it be written. */
  private fun saveInAppFiles(context: Context, name: String, text: String) {
    val folder = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return
    folder.mkdirs()
    File(folder, name).writeText(text)
    folder
      .listFiles()
      .orEmpty()
      .filter { it.name.startsWith(PREFIX) }
      .sortedByDescending { it.name }
      .drop(KEEP)
      .forEach { it.delete() }
  }

  /** Deletes the oldest copies this app wrote, keeping the last [KEEP]. */
  @RequiresApi(Build.VERSION_CODES.Q)
  private fun deleteOldCopies(resolver: ContentResolver, collection: Uri) {
    val copies = mutableListOf<Pair<String, Uri>>()
    val columns = arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME)
    resolver
      .query(collection, columns, null, null, null)
      ?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
        val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
        while (cursor.moveToNext()) {
          val copyName = cursor.getString(nameColumn) ?: continue
          if (!copyName.startsWith(PREFIX)) continue
          copies += copyName to ContentUris.withAppendedId(collection, cursor.getLong(idColumn))
        }
      }
    copies.sortedByDescending { it.first }.drop(KEEP).forEach {
      resolver.delete(it.second, null, null)
    }
  }

  /**
   * The stack trace without any message text, since a message can quote what a document or a screen
   * said: the exception class, the thread and the frames are what a report needs.
   */
  private fun stackTrace(throwable: Throwable): String =
    throwable.stackTraceToString().lines().joinToString("\n") { withoutMessage(it) }

  /** One line of a stack trace with the message after the exception class removed. */
  private fun withoutMessage(line: String): String {
    if (line.startsWith("\t") || line.startsWith("at ")) return line
    val prefix = if (line.startsWith("Caused by: ")) "Caused by: " else ""
    val body = line.removePrefix(prefix)
    val colon = body.indexOf(": ")
    if (colon <= 0) return line
    val head = body.substring(0, colon)
    val exception = head.contains('.') && head.contains("Exception") || head.endsWith("Error")
    return if (exception) prefix + head else line
  }

  /** The last crash, if it was in the last week, or null, with any message text taken out. */
  @JvmStatic
  fun read(context: Context): String? {
    val file = file(context.applicationContext.createDeviceProtectedStorageContext())
    if (!file.isFile || System.currentTimeMillis() - file.lastModified() > MAX_AGE_MS) return null
    return runCatching { file.readText() }
      .getOrNull()
      ?.lines()
      ?.joinToString("\n") { withoutMessage(it) }
      ?.takeIf { it.isNotBlank() }
  }

  /** Forgets the last crash, once a report has carried it. */
  @JvmStatic
  fun clear(context: Context) {
    file(context.applicationContext.createDeviceProtectedStorageContext()).delete()
  }

  private fun file(storage: Context) = File(storage.filesDir, FILE_NAME)
}
