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
package io.github.aaron_gh.sandfly.screenreader.keyboard

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.local.ModelDownloader
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.local.ModelFiles
import io.github.aaron_gh.sandfly.screenreader.keyboard.words.WordLanguage
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * The Hunspell dictionaries of the SandFly keyboard's spell checker, one for each language that has
 * one. A dictionary is downloaded only when the user chooses **Download dictionary**, into the
 * app's files, `spelling/<language>`, from a fixed revision of its source, checked against its size
 * and SHA-256. Not bundled, as they take 0.5 to 9 MB each and are under their own licenses.
 *
 * The files are this app's own release, tag `dictionary-1`, with a flat name for each: `<code>.aff`
 * and `<code>.dic` are copies of the files of wooorm/dictionaries
 * (https://github.com/wooorm/dictionaries) at 8cfea406b505e4d7df52d5a19bce525df98c54ab and, for
 * Arabic (Ayaspell), of LibreOffice's dictionaries
 * (https://github.com/LibreOffice/dictionaries) at 79195b017e6d70151337856c59e7d13d311d6630.
 *
 * With each dictionary comes the language's context model (a [ContextModel], gzipped), made by
 * tools/context_model.py from the Leipzig Corpora Collection, as `<code>.sfcm.gz` in the same
 * release.
 */
object SpellDictionaries {
  private const val TAG = "SandFlyKeyboardSpelling"
  private const val DIRECTORY = "spelling"

  /**
   * The release the dictionaries and the context models come from: this app's own GitHub release,
   * tag dictionary-1, with a flat name for each file, `<code>.aff`, `<code>.dic` and
   * `<code>.sfcm.gz`. A new version of a file goes under a new tag, so that files once published
   * never change.
   */
  private const val RELEASE =
    "https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/download/dictionary-1"

  private class Part(val url: String, val size: Long, val sha256: String)

  private class Dictionary(val aff: Part, val dic: Part)

  /** The context model of each language: its size and SHA-256, gzipped. */
  private val contextModels: Map<WordLanguage, Part> =
    CONTEXT_MODELS.associate { (code, size, sha256) ->
      WordLanguage.fromCode(code)!! to Part("$RELEASE/$code.sfcm.gz", size, sha256)
    }

  private fun dictionary(
    code: String,
    affSize: Long,
    affSha256: String,
    dicSize: Long,
    dicSha256: String,
  ) =
    Dictionary(
      Part("$RELEASE/$code.aff", affSize, affSha256),
      Part("$RELEASE/$code.dic", dicSize, dicSha256),
    )

  private val dictionaries: Map<WordLanguage, Dictionary> =
    mapOf(
      WordLanguage.EN_US to
        dictionary(
          "en_us",
          3086,
          "8ae1f19d4840d957728ad90555d5a8dff6cc5c046279c95ff0c00fc0a0136c7b",
          551762,
          "f0b1a234bd178bdd01875b2a392a9647f888b8fe879f79c52aae62c2759b3647",
        ),
      WordLanguage.EN_GB to
        dictionary(
          "en_gb",
          3086,
          "8ae1f19d4840d957728ad90555d5a8dff6cc5c046279c95ff0c00fc0a0136c7b",
          552106,
          "869fe17ba4ee4b5401c60a666ee2d6a3dcc237f460b7294435df1cc6a799aa57",
        ),
      WordLanguage.AR to
        dictionary(
          "ar",
          86949,
          "cec30b8621001e49618feb05aec1984c5fcfbf7d2ec309901d5cbf66585217a3",
          7217161,
          "2a3e5367f61c1583734db9d66734f5603e6be5c2d227cf5c5cd7e4ca586e34fe",
        ),
    )

  private val downloader = ModelDownloader()

  private val main = Handler(Looper.getMainLooper())

  private val downloads =
    ThreadPoolExecutor(1, 1, 30, TimeUnit.SECONDS, LinkedBlockingQueue()) {
        Thread(it, "SandFlyKeyboardDictionary").apply { isDaemon = true }
      }
      .apply { allowCoreThreadTimeOut(true) }

  /** The languages whose dictionaries are downloading. Main thread. */
  private val downloading = HashSet<WordLanguage>()

  /** Called on the main thread when a download ends, with whether it succeeded. Main thread. */
  private val listeners = ArrayList<(WordLanguage, Boolean) -> Unit>()

  private fun directory(context: Context, language: WordLanguage) =
    File(context.filesDir, "$DIRECTORY/${language.code}")

  /** The affix file of the dictionary of [language]. */
  @JvmStatic
  fun affFile(context: Context, language: WordLanguage) =
    File(directory(context, language), "index.aff")

  /** The word file of the dictionary of [language]. */
  @JvmStatic
  fun dicFile(context: Context, language: WordLanguage) =
    File(directory(context, language), "index.dic")

  /** The context model ([ContextModel]) of [language]. */
  @JvmStatic
  fun contextFile(context: Context, language: WordLanguage) =
    File(directory(context, language), "context.sfcm.gz")

  /**
   * Whether all the language data of [language] is in the app's files: the dictionary and, where
   * there is one, the context model, which older downloads lack.
   */
  @JvmStatic
  fun isComplete(context: Context, language: WordLanguage): Boolean =
    isDownloaded(context, language) &&
      (language !in contextModels || contextFile(context, language).isFile)

  /** Whether [language] has a dictionary to download. */
  @JvmStatic fun hasDictionary(language: WordLanguage): Boolean = language in dictionaries

  /** Whether the dictionary of [language] is in the app's files. */
  @JvmStatic
  fun isDownloaded(context: Context, language: WordLanguage): Boolean =
    affFile(context, language).isFile && dicFile(context, language).isFile

  /** Whether the dictionary of [language] is downloading. Main thread. */
  @JvmStatic fun isDownloading(language: WordLanguage): Boolean = language in downloading

  /** The download size of the dictionary of [language] in bytes, or 0 without one. */
  @JvmStatic
  fun sizeBytes(language: WordLanguage): Long =
    (dictionaries[language]?.let { it.aff.size + it.dic.size } ?: 0L) +
      (contextModels[language]?.size ?: 0L)

  @JvmStatic
  fun addListener(listener: (WordLanguage, Boolean) -> Unit) {
    listeners += listener
  }

  @JvmStatic
  fun removeListener(listener: (WordLanguage, Boolean) -> Unit) {
    listeners -= listener
  }

  /** Starts downloading the dictionary of [language], unless it is downloading. Main thread. */
  @JvmStatic
  fun startDownload(context: Context, language: WordLanguage) {
    val dictionary = dictionaries[language] ?: return
    if (!downloading.add(language)) return
    val app = context.applicationContext
    downloads.execute {
      val succeeded =
        try {
          download(app, language, dictionary)
        } catch (e: Throwable) {
          LogUtils.e(TAG, "Can't download the %s dictionary: %s", language.code, e)
          false
        }
      main.post {
        downloading -= language
        val message =
          if (succeeded) R.string.sandfly_keyboard_dictionary_downloaded
          else R.string.sandfly_keyboard_dictionary_download_failed
        Toast.makeText(app, message, Toast.LENGTH_SHORT).show()
        listeners.toList().forEach { it(language, succeeded) }
      }
    }
  }

  private fun download(context: Context, language: WordLanguage, dictionary: Dictionary): Boolean {
    val start = SystemClock.elapsedRealtime()
    val parts =
      listOfNotNull(
        dictionary.aff to affFile(context, language),
        dictionary.dic to dicFile(context, language),
        contextModels[language]?.let { it to contextFile(context, language) },
      )
    for ((part, target) in parts) {
      if (target.isFile) continue
      val result =
        downloader.download(
          part.url,
          target,
          part.size,
          part.sha256,
          onProgress = {},
          isCancelled = { false },
        )
      if (result != ModelDownloader.Result.Done) {
        LogUtils.w(TAG, "Can't download the %s dictionary: %s", language.code, result)
        // A partial download isn't resumed: the next one starts again.
        ModelFiles.partFile(target).delete()
        return false
      }
    }
    LogUtils.i(
      TAG,
      "Dictionary %s downloaded in %d ms",
      language.code,
      SystemClock.elapsedRealtime() - start,
    )
    return true
  }

  /** Deletes the dictionary of [language]. */
  @JvmStatic
  fun delete(context: Context, language: WordLanguage) {
    directory(context, language).listFiles()?.forEach { it.delete() }
  }
}

/** The context models of the dictionaries: language code, gzipped size and SHA-256. */
private val CONTEXT_MODELS: List<Triple<String, Long, String>> =
  listOf(
    Triple("en_us", 1998952L, "e8fbc071eb92ce3a9ee186a2d833ed0b30d2f66f3730fed1ba2250936e134515"),
    Triple("en_gb", 2000818L, "041c4976646229cd3e8cf15e4b010d3fbfa5be1baa738a3c6239a6b7425ea440"),
    Triple("ar", 2004441L, "31dd469e4f4a521d0f4e461f005c7cde3fb4c5d3fe6e3cd3d112373166d79297"),
  )
