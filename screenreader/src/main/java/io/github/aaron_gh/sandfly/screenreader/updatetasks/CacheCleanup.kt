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

package io.github.aaron_gh.sandfly.screenreader.updatetasks

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiAnswerCache
import java.io.File

/**
 * Deletes, once, the cache files that earlier versions left behind: the LiteRT-LM caches of the
 * on-device AI model, which this version no longer has, and the files that primed the speech
 * engine.
 */
object CacheCleanup {
  private const val TAG = "CacheCleanup"
  private const val PREF_VERSION = "cache_cleanup_version"
  private const val VERSION = 2
  /** The prefix of the files that FailoverTextToSpeech primes the speech engine with. */
  private const val TTS_PRIME_PREFIX = "tmpsynthesize"
  /** The end of the weights LiteRT prepared for the CPU, one file per model. */
  private const val XNNPACK_CACHE_SUFFIX = ".xnnpack_cache"
  /** Part of the name of the weights LiteRT prepared for the GPU, and of its compiled programs. */
  private const val MLDRIFT_MARKER = "_mldrift_"

  fun run(context: Context, prefs: SharedPreferences) {
    if (prefs.getInt(PREF_VERSION, 0) >= VERSION) return
    prefs.edit().putInt(PREF_VERSION, VERSION).apply()
    val app = context.applicationContext
    Thread(
        {
          try {
            val freed = clean(app.cacheDir)
            Log.i(TAG, "Freed $freed bytes")
          } catch (e: Throwable) {
            Log.w(TAG, "Cache cleanup failed", e)
          }
        },
        "cache-cleanup",
      )
      .start()
  }

  /** Deletes the leftover files in [cacheDir]. Returns the bytes freed. */
  fun clean(cacheDir: File): Long {
    var freed = 0L
    // Remembered AI answers belong to the service and language they were given with, and are made
    // again when they are needed.
    File(cacheDir, AiAnswerCache.DIR).let { dir ->
      if (dir.isDirectory) {
        freed += dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
        dir.deleteRecursively()
      }
    }
    cacheDir.listFiles()?.forEach { file ->
      if (file.isFile && (file.name.startsWith(TTS_PRIME_PREFIX) || isOldModelCache(file.name))) {
        val bytes = file.length()
        if (file.delete()) freed += bytes
      }
    }
    return freed
  }

  /**
   * Whether [name] is a cache file of the on-device AI model that an older version left in the cache
   * folder: the model's weights prepared for the CPU or the GPU, each nearly as large as the model
   * itself, which LiteRT never deletes. On-device AI is gone, so these are only ever left over from
   * an older version. Nothing else writes a file whose name ends in [XNNPACK_CACHE_SUFFIX] or
   * contains [MLDRIFT_MARKER], and only files are matched, so nothing else in the folder is touched.
   */
  private fun isOldModelCache(name: String): Boolean =
    name.endsWith(XNNPACK_CACHE_SUFFIX) || name.contains(MLDRIFT_MARKER)
}
