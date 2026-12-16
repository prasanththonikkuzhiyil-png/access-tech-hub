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

package io.github.aaron_gh.sandfly.utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONException

/**
 * The texts saved as favorites, newest first, which the Favorites window lists to paste or copy, and
 * which Clipboard history can add a text to. A favorite is kept as it was saved, up to [MAX_LENGTH]
 * characters, and only once.
 *
 * Kept in the settings, so that a settings backup saves them with everything else. The clipboard
 * history, which holds what other apps copied, is kept in a file of its own instead.
 */
object Favorites {

  /** Longer texts are cut to this length when they are saved. */
  const val MAX_LENGTH = 200_000

  /** The key the favorites are kept under, a String holding a JSON array of the texts. */
  const val KEY = "pref_favorites"

  private val listeners = mutableListOf<() -> Unit>()

  /** The favorites, newest first. */
  @JvmStatic
  fun entries(context: Context): List<String> = synchronized(this) { read(context) }

  /** Whether [text] is a favorite. */
  @JvmStatic
  fun contains(context: Context, text: CharSequence?): Boolean =
    text != null && synchronized(this) { read(context).contains(text.toString()) }

  /**
   * Saves [text] at the top of the favorites. Returns false, changing nothing, when it is blank or
   * already a favorite.
   */
  @JvmStatic
  fun add(context: Context, text: CharSequence?): Boolean {
    if (text.isNullOrBlank()) return false
    val entry = text.toString().take(MAX_LENGTH)
    synchronized(this) {
      val entries = read(context)
      if (entries.contains(entry)) return false
      write(context, listOf(entry) + entries)
    }
    return true
  }

  @JvmStatic
  fun remove(context: Context, text: String) {
    synchronized(this) {
      val entries = read(context)
      if (entries.contains(text)) write(context, entries.filter { it != text })
    }
  }

  /**
   * Puts [edited] in the place of the favorite [original], and drops another favorite that has the
   * same text. Returns false, changing nothing, when [edited] is blank.
   */
  @JvmStatic
  fun replace(context: Context, original: String, edited: CharSequence): Boolean {
    if (edited.isBlank()) return false
    val entry = edited.toString().take(MAX_LENGTH)
    synchronized(this) {
      val entries = read(context)
      val replaced = entries.map { if (it == original) entry else it }.distinct()
      if (replaced != entries) write(context, replaced)
    }
    return true
  }

  /** Calls [listener] on the main thread each time the favorites change. */
  fun addListener(listener: () -> Unit) {
    synchronized(listeners) { listeners += listener }
  }

  fun removeListener(listener: () -> Unit) {
    synchronized(listeners) { listeners -= listener }
  }

  private fun read(context: Context): List<String> {
    val json =
      SharedPreferencesUtils.getSharedPreferences(context).getString(KEY, null) ?: return emptyList()
    return try {
      val array = JSONArray(json)
      (0 until array.length()).mapNotNull { index ->
        array.optString(index).takeIf(String::isNotEmpty)
      }
    } catch (e: JSONException) {
      emptyList()
    }
  }

  private fun write(context: Context, entries: List<String>) {
    SharedPreferencesUtils.getSharedPreferences(context)
      .edit()
      .putString(KEY, JSONArray(entries).toString())
      .apply()
    val copy = synchronized(listeners) { listeners.toList() }
    Handler(Looper.getMainLooper()).post { copy.forEach { it() } }
  }
}
