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

import android.content.Context
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps the last problems SandFly had, newest first, in memory for this process: at most
 * [MAX_ENTRIES] entries and at most [MAX_CHARS] characters, cut down as each entry is added.
 *
 * Nothing is written to a file. The record that goes into a report is the one [ProblemLogFile] keeps,
 * which covers what happened before a problem was reported and is written when it is asked for; this
 * one is the short list of problems, kept so that anything that wants to name them can, and a problem
 * on a focus, key, gesture or speech path must not cost a file write. A problem that repeats the one
 * before it is counted instead of added again, so a fault that happens on every utterance cannot
 * fill the list.
 *
 * An entry is one line: when it happened, what kind of problem it was, and a short detail. No entry
 * holds text from the screen, from a notification, or a password. The kinds of problem that would
 * say what SandFly was reading record a length instead of the text, and [record] keeps one line and
 * cuts it to [MAX_DETAIL], so that one long error cannot fill the list.
 *
 * Nothing is recorded while the Record problems switch is off, and nothing is recorded before
 * [install], which the application does as it starts.
 */
object ProblemLog {
  /** The most entries kept. */
  const val MAX_ENTRIES = 20

  /** The most characters the entries hold, however long they are. */
  const val MAX_CHARS = 64 * 1024

  /** The most characters of one entry's detail. */
  private const val MAX_DETAIL = 300

  private val SPACES = Regex("\\s+")

  private val entries = ArrayDeque<String>()

  @Volatile private var context: Context? = null

  /** The problem kept last, and how many times it has happened since. */
  private var last: String? = null
  private var repeats = 0

  /** Starts recording in this process. */
  @JvmStatic
  fun install(context: Context) {
    synchronized(this) {
      this.context = context.applicationContext
      entries.clear()
      last = null
      repeats = 0
    }
  }

  /** Whether problems are recorded: the Record problems switch, which is on until it is turned off. */
  private fun isEnabled(context: Context): Boolean =
    SharedPreferencesUtils.getBooleanPref(
      SharedPreferencesUtils.getSharedPreferences(context),
      context.resources,
      R.string.pref_record_problems_key,
      R.bool.pref_record_problems_default,
    )

  /**
   * Records the problem [kind], with [detail] as one line, unless the switch is off. Does nothing
   * before [install], so that a problem in a process that does not record them is not kept.
   */
  @JvmStatic
  @JvmOverloads
  fun record(kind: String, detail: CharSequence? = null) {
    val application = context ?: return
    if (!isEnabled(application)) {
      return
    }
    val text = detail?.toString()?.replace(SPACES, " ")?.trim().orEmpty()
    val same = if (text.isEmpty()) kind else "$kind: $text"
    synchronized(this) {
      if (same == last) {
        repeats++
        return
      }
      if (repeats > 0) {
        val time = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.ROOT).format(Date())
        entries.addFirst("$time   and $repeats more like it")
        repeats = 0
      }
      last = same
      val time = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.ROOT).format(Date())
      entries.addFirst(line(time, kind, detail))
      trim()
    }
  }

  /** The problems kept, newest first, as they are written. */
  @JvmStatic
  fun read(): List<String> = synchronized(this) { entries.toList() }

  /** The problems kept, newest first, one per line, or an empty string without any. */
  @JvmStatic
  fun text(): String = read().joinToString("\n")

  /** Forgets every problem kept. */
  @JvmStatic
  fun clear() {
    synchronized(this) {
      entries.clear()
      last = null
      repeats = 0
    }
  }

  private fun line(time: String, kind: String, detail: CharSequence?): String {
    val text = detail?.toString()?.replace(SPACES, " ")?.trim().orEmpty()
    return if (text.isEmpty()) "$time $kind" else "$time $kind: ${text.take(MAX_DETAIL)}"
  }

  private fun trim() {
    while (entries.size > MAX_ENTRIES) {
      entries.removeLast()
    }
    while (entries.isNotEmpty() && length() > MAX_CHARS) {
      entries.removeLast()
    }
  }

  private fun length(): Int = entries.sumOf { it.length + 1 }
}
