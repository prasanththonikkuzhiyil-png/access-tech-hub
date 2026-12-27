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

package io.github.aaron_gh.sandfly.screenreader.actor.gemini

import android.content.Context
import android.util.Log
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import io.github.aaron_gh.sandfly.gemineye.api.AccessibilityTree
import io.github.aaron_gh.sandfly.gemineye.screenoverview.json.ChatHistoryItem
import io.github.aaron_gh.sandfly.gemineye.screenoverview.json.MessageType
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.screenqa.ScreenTree
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Remembers the answer the AI service gave for a piece of content, so that looking at the same
 * screen or image again is answered without a request: the same content, the same answer, spoken
 * exactly as a fresh one. Anything that changes what would be sent, such as another question or
 * another service, is another key and goes to the service as before.
 *
 * An answer is remembered only when the service answered it. Entries live in memory, in a bounded
 * least recently used list that dies with the process, and in a bounded, expiring folder in the
 * cache, so that a second look after a restart is answered too.
 */
object AiAnswerCache {
  private const val TAG = "AiAnswerCache"

  /** The most answers kept in memory. */
  private const val MEMORY_MAX = 100
  /** The folder in the cache, deleted by CacheCleanup and by [clear]. */
  const val DIR = "ai_answers"
  /** The most answers kept on disk. */
  private const val DISK_MAX_FILES = 300
  /** The most bytes kept on disk. */
  private const val DISK_MAX_BYTES = 8L * 1024 * 1024
  /** How long an answer on disk is kept. */
  private const val DISK_TTL_MS = 14L * 24 * 60 * 60 * 1000
  /** The preference that turns remembering on and off. */
  const val PREF_REMEMBER = "pref_remember_ai_answers"
  /** The kinds of request, which keep their answers apart. */
  const val KIND_SCREEN_OVERVIEW = "screen-overview"
  const val KIND_SCREEN_QUESTION = "screen-question"

  private val memory =
    object : LinkedHashMap<String, String>(64, 0.75f, true) {
      override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
        size > MEMORY_MAX
    }

  /** The stamp each answer on disk was made with, by key, so that it can be dropped when it changes. */
  private val stamps = ConcurrentHashMap<String, String>()

  /** The key of the answer to a screen description of [node]. */
  fun overviewKey(context: Context, node: AccessibilityNodeInfoCompat): String =
    screenKey(
      context,
      KIND_SCREEN_OVERVIEW,
      node.packageName,
      ScreenTree.fromNode(node),
      null,
      null,
    )

  /**
   * The key of the answer to [query] about [tree], with [history] before it. The app the tree
   * belongs to is part of it, since two apps can show the same items.
   */
  fun questionKey(
    context: Context,
    tree: AccessibilityTree,
    query: String,
    history: List<ChatHistoryItem>?,
  ): String =
    screenKey(
      context,
      KIND_SCREEN_QUESTION,
      (tree as? ScreenTree)?.packageName,
      tree,
      query,
      history,
    )

  /**
   * The key of a screen request: the app, the items on the screen and their text, the question and
   * the conversation, the kind of request, and the service and language in use.
   */
  fun screenKey(
    context: Context,
    kind: String,
    packageName: CharSequence?,
    tree: AccessibilityTree,
    query: String?,
    history: List<ChatHistoryItem>?,
  ): String =
    hash(
      kind,
      packageName?.toString().orEmpty(),
      (tree as? ScreenTree)?.description.orEmpty(),
      query.orEmpty(),
      conversation(history),
      stamp(context),
    )

  /**
   * The key of an image request: the image itself, the question and the conversation, the kind of
   * request, and the service and language in use.
   */
  fun imageKey(
    context: Context,
    kind: String,
    text: String,
    history: List<ChatHistoryItem>?,
    imageBytes: ByteArray,
  ): String =
    hash(
      kind,
      sha256(imageBytes),
      text,
      conversation(history),
      stamp(context),
    )

  /** The answer remembered for [key], or null when none is, or when remembering is off. */
  fun get(context: Context, key: String): String? {
    if (!remembers(context)) return null
    synchronized(memory) { memory[key] }?.let {
      return it
    }
    val file = file(context, key)
    if (!file.isFile) return null
    val entry = read(file) ?: return null
    if (entry.stamp != stamp(context) || expired(entry.time)) {
      file.delete()
      return null
    }
    synchronized(memory) { memory[key] = entry.text }
    return entry.text
  }

  /** Remembers [text] for [key], in memory and on disk. */
  fun put(context: Context, key: String, text: String) {
    if (!remembers(context) || text.isBlank()) return
    synchronized(memory) { memory[key] = text }
    try {
      val dir = dir(context)
      if (!dir.isDirectory && !dir.mkdirs()) return
      val file = File(dir, sha256(key.toByteArray()))
      file.writeText(stamp(context) + "\n" + System.currentTimeMillis() + "\n" + text)
      stamps[key] = stamp(context)
      prune(dir)
    } catch (e: Throwable) {
      // A full or unreadable cache only means the next look asks the service.
      Log.w(TAG, "Could not remember an answer: ${e.javaClass.simpleName}")
    }
  }

  /** Forgets the answer for [key], in memory and on disk. */
  fun forget(context: Context, key: String) {
    synchronized(memory) { memory.remove(key) }
    stamps.remove(key)
    file(context, key).delete()
  }

  /** Drops what is in memory, as the end of the process does, to test the store on disk. */
  internal fun clearMemoryForTest() {
    synchronized(memory) { memory.clear() }
  }

  /** Forgets every answer, in memory and on disk. */
  fun clear(context: Context) {
    synchronized(memory) { memory.clear() }
    stamps.clear()
    dir(context).deleteRecursively()
  }

  private fun remembers(context: Context): Boolean =
    SharedPreferencesUtils.getSharedPreferences(context).getBoolean(PREF_REMEMBER, true)

  /**
   * What the remembered answers belong to: the service and model that answered, and the language of
   * answers. An answer is not used again after any of them changes.
   */
  private fun stamp(context: Context): String {
    val prefs = SharedPreferencesUtils.getSharedPreferences(context)
    return listOf(
        AiUse.DESCRIPTIONS.provider(prefs).id,
        AiService.host(prefs, AiUse.DESCRIPTIONS),
        AiService.model(prefs, AiUse.DESCRIPTIONS),
        AiAnswerLanguage.phrase(context, AiAnswerLanguage.Subject.SCREEN),
      )
      .joinToString("|")
  }

  private fun dir(context: Context) = File(context.applicationContext.cacheDir, DIR)

  private fun file(context: Context, key: String) = File(dir(context), sha256(key.toByteArray()))

  private class Entry(val stamp: String, val time: Long, val text: String)

  private fun read(file: File): Entry? =
    try {
      val lines = file.readLines()
      if (lines.size < 3) null
      else Entry(lines[0], lines[1].toLongOrNull() ?: 0L, lines.drop(2).joinToString("\n"))
    } catch (e: Throwable) {
      null
    }

  private fun expired(time: Long) = System.currentTimeMillis() - time > DISK_TTL_MS

  /** Drops expired answers, then the oldest, until the folder is within its limits. */
  private fun prune(dir: File) {
    val files = dir.listFiles()?.filter { it.isFile } ?: return
    var bytes = 0L
    val kept = ArrayList<File>(files.size)
    for (file in files.sortedByDescending { it.lastModified() }) {
      val entry = read(file)
      if (entry == null || expired(entry.time)) {
        file.delete()
        continue
      }
      bytes += file.length()
      kept.add(file)
    }
    for (file in kept.drop(DISK_MAX_FILES)) file.delete()
    var total = kept.take(DISK_MAX_FILES).sumOf { it.length() }
    for (file in kept.take(DISK_MAX_FILES).asReversed()) {
      if (total <= DISK_MAX_BYTES) break
      total -= file.length()
      file.delete()
    }
  }

  private fun conversation(history: List<ChatHistoryItem>?): String =
    history.orEmpty().joinToString("\n") { item ->
      (if (item.messageType == MessageType.USER) "USER: " else "MODEL: ") + item.message
    }

  private fun hash(vararg parts: String): String =
    sha256(parts.joinToString("\u0000").toByteArray())

  private fun sha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
