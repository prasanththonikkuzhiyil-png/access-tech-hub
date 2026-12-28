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

package io.github.aaron_gh.sandfly.screenreader.documentvision

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Base64
import androidx.annotation.VisibleForTesting
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import io.github.aaron_gh.sandfly.screenreader.BuildConfig
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiProvider
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.GeminiApiKey
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.GeminiModel
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.OcrRouter
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads a document whose text is pictures rather than characters: a PDF, a scan, a photograph of a
 * page, or a document whose own text is only its images. The text is recognized online, where the
 * accuracy is: Sarvam's Document AI Parse first, which is documented for Malayalam and handwriting
 * and gives a page at a time, then Gemini, which takes a PDF or a picture in the request.
 *
 * <p>Nothing here runs on the main thread: the file is sent on one worker thread and [done] is
 * called on the main thread, at most once.
 */
object DocumentRecognition {
  private const val TAG = "DocumentRecognition"
  private const val SARVAM_JOB = "https://api.sarvam.ai/doc-ai/v1/job"
  private const val SARVAM_KEY_HEADER = "api-subscription-key"
  private const val GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/"
  private const val CONNECT_TIMEOUT_MS = 20_000
  private const val READ_TIMEOUT_MS = 60_000

  /** How long a document may take to be read in all. A long PDF is a job on the service's side. */
  const val TIMEOUT_MS = 300_000L

  /** How long to wait between checks when the service doesn't say. */
  private const val POLL_MS = 3_000L

  /** The longest the service's own wait is honoured for. */
  private const val MAX_RETRY_AFTER_MS = 15_000L

  /** The largest document sent in one request. Sarvam takes 100 MiB a file. */
  const val MAX_BYTES = 100L * 1024 * 1024

  /** The largest document sent to Gemini in the request itself. */
  const val MAX_INLINE_BYTES = 15L * 1024 * 1024

  /** The most pages Sarvam reads in one request. */
  const val MAX_PAGES = 20

  private const val PROMPT =
    "Transcribe every page of this document, in reading order, in its original language. " +
      "Begin each page with a line that says only --- Page N --- where N is the number of the page. " +
      "Keep the words exactly as they are; add no notes or explanations."

  private val worker = Executors.newSingleThreadExecutor { Thread(it, TAG) }
  private val main = Handler(Looper.getMainLooper())

  /** Why a document could not be read. */
  enum class Failure {
    /** No AI service has a key, so nothing can read it. */
    NO_SERVICE,
    /** The phone is not connected. */
    NO_CONNECTION,
    /** The service's account has run out of credits. */
    QUOTA,
    /** The service did not accept the key. */
    API_KEY,
    /** The document is too large for the service to take. */
    TOO_LARGE,
    /** Anything else: the service failed, or the document could not be read. */
    FAILED,
  }

  /** What reading a document gave: its pages, or why it could not be read. */
  class Result(
    val pages: List<String>? = null,
    val failure: Failure? = null,
    /** The service that read it, or was asked to, for the message. */
    val provider: AiProvider? = null,
    val detail: String = "",
  )

  /**
   * Reads [bytes], a document of [mimeType] named [name], with the services set up on this phone,
   * in the order [DocumentProviders] gives, passing over a service that fails, refuses or times out.
   * [pdf] is the document as a PDF when the phone had to lay it out itself, which is what the
   * services that take a page as a picture are given. [done] runs on the main thread, at most once.
   */
  fun recognize(
    context: Context,
    bytes: ByteArray,
    mimeType: String,
    name: String,
    pdf: ByteArray?,
    done: (Result) -> Unit,
  ) {
    val prefs = SharedPreferencesUtils.getSharedPreferences(context.applicationContext)
    val candidates = DocumentProviders.candidates(prefs)
    if (candidates.isEmpty()) {
      deliver(done, Result(failure = Failure.NO_SERVICE))
      return
    }
    if (bytes.size > MAX_BYTES) {
      deliver(done, Result(failure = Failure.TOO_LARGE, provider = candidates.first()))
      return
    }
    worker.execute {
      var last: Result? = null
      for (provider in candidates) {
        val result =
          try {
            when {
              provider == AiProvider.SARVAM && sarvamTakes(mimeType) ->
                sarvam(prefs, bytes, mimeType, name)
              provider == AiProvider.GEMINI && geminiTakes(mimeType) ->
                gemini(prefs, bytes, mimeType)
              // Every other service is given the pages as pictures, one at a time.
              pdf != null -> byPicture(context, prefs, provider, pdf)
              else -> null
            }
          } catch (e: Refused) {
            Result(failure = e.failure, provider = provider, detail = e.detail)
          } catch (e: IOException) {
            Result(
              failure = Failure.NO_CONNECTION,
              provider = provider,
              detail = e.message.orEmpty(),
            )
          } catch (e: Exception) {
            Result(failure = Failure.FAILED, provider = provider, detail = e.message.orEmpty())
          }
        if (result == null) continue
        if (result.pages != null) {
          deliver(done, result)
          return@execute
        }
        last = result
        LogUtils.w(TAG, "%s could not read the document: %s", provider.id, result.detail)
      }
      deliver(done, last ?: Result(failure = Failure.NO_SERVICE))
    }
  }

  /** Whether Sarvam's Document AI Parse takes a document of [mimeType]. */
  private fun sarvamTakes(mimeType: String): Boolean =
    mimeType == "application/pdf" ||
      mimeType.startsWith("image/") ||
      mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

  /** Whether Gemini takes a document of [mimeType]: PDF, Office and OpenDocument files, pictures. */
  private fun geminiTakes(mimeType: String): Boolean =
    mimeType == "application/pdf" ||
      mimeType.startsWith("image/") ||
      mimeType.startsWith("application/vnd.openxmlformats-officedocument") ||
      mimeType.startsWith("application/vnd.oasis.opendocument")

  /** Reads [pdf] page by page as pictures, with [provider]. */
  private fun byPicture(
    context: Context,
    prefs: SharedPreferences,
    provider: AiProvider,
    pdf: ByteArray,
  ): Result {
    val pages = PageAsk.Pages(context, pdf)
    try {
      val count = pages.count
      if (count == 0) return Result(failure = Failure.FAILED, provider = provider, detail = "No pages")
      val texts = mutableListOf<String>()
      for (page in 0 until count) {
        val jpeg =
          pages.jpeg(page)
            ?: return Result(
              failure = Failure.FAILED,
              provider = provider,
              detail = "The page could not be drawn",
            )
        val text =
          PageAsk.ask(context, prefs, provider, jpeg, PageAsk.TRANSCRIBE)
            ?: return Result(failure = Failure.FAILED, provider = provider, detail = "No text")
        if (text.isNotBlank()) texts.add(text.trim())
      }
      return Result(pages = texts, provider = provider)
    } finally {
      pages.close()
    }
  }

  private fun deliver(done: (Result) -> Unit, result: Result) {
    main.post { done(result) }
  }

  /** Reads the document with Sarvam's Document AI Parse: submitted, polled, then its pages read. */
  private fun sarvam(
    prefs: SharedPreferences,
    bytes: ByteArray,
    mimeType: String,
    name: String,
  ): Result {
    val key = AiProvider.SARVAM.apiKey(prefs)
    val started = System.currentTimeMillis()
    val jobId = submit(key, bytes, mimeType, name)
    while (true) {
      val status = status(key, jobId)
      when (status.state) {
        "completed", "partially_completed" -> {
          val pages = DocumentAnswer.pagesOfSarvam(results(key, jobId))
          return if (pages.isEmpty()) {
            Result(failure = Failure.FAILED, provider = AiProvider.SARVAM, detail = "No text")
          } else {
            Result(pages = pages, provider = AiProvider.SARVAM)
          }
        }
        "failed", "rejected" ->
          return Result(
            failure = Failure.FAILED,
            provider = AiProvider.SARVAM,
            detail = status.state,
          )
        else -> {}
      }
      val left = TIMEOUT_MS - (System.currentTimeMillis() - started)
      if (left <= 0) {
        return Result(failure = Failure.FAILED, provider = AiProvider.SARVAM, detail = "Timeout")
      }
      Thread.sleep(minOf(status.retryAfterMs ?: POLL_MS, left))
    }
  }

  /** Submits the document as multipart/form-data and returns the job's ID. */
  private fun submit(key: String, bytes: ByteArray, mimeType: String, name: String): String {
    val boundary = "SandFlyDocument" + System.nanoTime()
    val connection = open("$SARVAM_JOB/parse", key, "POST")
    connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
    connection.doOutput = true
    try {
      connection.outputStream.use { out ->
        val fields =
          listOf(
            "language" to OcrRouter.language(Locale.getDefault()),
            "content_type" to "mixed",
            "output_format" to "json",
            // A PDF that carries its own text layer is read from that text, which is exact.
            "digital_text" to "true",
          )
        for ((field, value) in fields) {
          out.write("--$boundary\r\n".toByteArray())
          out.write("Content-Disposition: form-data; name=\"$field\"\r\n\r\n".toByteArray())
          out.write(value.toByteArray())
          out.write("\r\n".toByteArray())
        }
        out.write("--$boundary\r\n".toByteArray())
        out.write(
          "Content-Disposition: form-data; name=\"file\"; filename=\"${
            fileName(name, mimeType)
          }\"\r\n".toByteArray()
        )
        out.write("Content-Type: $mimeType\r\n\r\n".toByteArray())
        out.write(bytes)
        out.write("\r\n--$boundary--\r\n".toByteArray())
      }
      val body = body(connection)
      return JSONObject(body).optString("job_id").takeIf { it.isNotEmpty() }
        ?: throw Refused(Failure.FAILED, "No job ID")
    } finally {
      connection.disconnect()
    }
  }

  /** A name the service accepts for the file, which needs an extension it knows. */
  private fun fileName(name: String, mimeType: String): String {
    val clean = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(60)
    if (clean.contains('.')) return clean
    val extension =
      when (mimeType) {
        "application/pdf" -> ".pdf"
        "image/png" -> ".png"
        "image/tiff" -> ".tiff"
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> ".docx"
        else -> ".jpg"
      }
    return clean + extension
  }

  private class Status(val state: String, val retryAfterMs: Long?)

  private fun status(key: String, jobId: String): Status {
    val connection = open("$SARVAM_JOB/$jobId/status", key, "GET")
    try {
      val retry = connection.getHeaderField("Retry-After")?.trim()?.toLongOrNull()?.times(1000)
      val state = JSONObject(body(connection)).optString("status")
      return Status(state, retry?.coerceAtMost(MAX_RETRY_AFTER_MS))
    } finally {
      connection.disconnect()
    }
  }

  private fun results(key: String, jobId: String): String {
    val connection = open("$SARVAM_JOB/$jobId/results", key, "GET")
    try {
      return body(connection)
    } finally {
      connection.disconnect()
    }
  }

  /** Reads the document with Gemini, which takes a PDF or a picture in the request itself. */
  private fun gemini(prefs: SharedPreferences, bytes: ByteArray, mimeType: String): Result {
    val key = GeminiApiKey.effectiveKey(prefs, BuildConfig.GEMINI_API_KEY)
    val payload = request(bytes, mimeType).toString()
    var last: Refused? = null
    for (model in GeminiModel.chain(prefs)) {
      try {
        val answer = post("$GEMINI_URL$model:generateContent", mapOf("x-goog-api-key" to key), payload)
        val pages = DocumentAnswer.pagesOfGemini(answerOf(JSONObject(answer)))
        if (pages.isEmpty()) {
          return Result(failure = Failure.FAILED, provider = AiProvider.GEMINI, detail = "No text")
        }
        return Result(pages = pages, provider = AiProvider.GEMINI)
      } catch (e: Refused) {
        last = e
        val kind = e.failure
        if (kind == Failure.API_KEY || kind == Failure.NO_CONNECTION) throw e
      }
    }
    throw last ?: Refused(Failure.FAILED, "No Gemini model")
  }

  /** A Gemini request for the text of [bytes], at temperature 0 as the other image requests are. */
  private fun request(bytes: ByteArray, mimeType: String): JSONObject {
    val document =
      JSONObject()
        .put("mimeType", mimeType)
        .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
    val parts =
      JSONArray().put(JSONObject().put("text", PROMPT)).put(JSONObject().put("inlineData", document))
    return JSONObject()
      .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
      .put("generationConfig", JSONObject().put("temperature", 0.0))
  }

  /** The text of Gemini's answer, or an empty string when it gave none. */
  private fun answerOf(response: JSONObject): String {
    val candidates = response.optJSONArray("candidates") ?: return ""
    val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: return ""
    val text = StringBuilder()
    for (i in 0 until parts.length()) {
      text.append(parts.optJSONObject(i)?.optString("text").orEmpty())
    }
    return text.toString().trim()
  }

  private fun open(url: String, key: String, method: String): HttpURLConnection {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.requestMethod = method
    connection.connectTimeout = CONNECT_TIMEOUT_MS
    connection.readTimeout = READ_TIMEOUT_MS
    connection.setRequestProperty(SARVAM_KEY_HEADER, key)
    connection.setRequestProperty("Accept", "application/json")
    return connection
  }

  /** Sends [payload] as JSON and returns the answer. */
  private fun post(url: String, headers: Map<String, String>, payload: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
      connection.requestMethod = "POST"
      connection.connectTimeout = CONNECT_TIMEOUT_MS
      connection.readTimeout = READ_TIMEOUT_MS
      connection.doOutput = true
      connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
      connection.setRequestProperty("Accept", "application/json")
      for ((name, value) in headers) connection.setRequestProperty(name, value)
      connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
      return body(connection)
    } finally {
      connection.disconnect()
    }
  }

  /** The response body, or a failure carrying the status and the service's message. */
  private fun body(connection: HttpURLConnection): String {
    val code = connection.responseCode
    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
    val text =
      stream?.use { input ->
        BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
      } ?: ""
    if (code !in 200..299) {
      val failure =
        when (code) {
          401, 403 -> Failure.API_KEY
          // 402 is an account that has run out of credits, as Sarvam answers.
          402, 429 -> Failure.QUOTA
          413 -> Failure.TOO_LARGE
          in 500..599 -> Failure.FAILED
          else -> Failure.FAILED
        }
      throw Refused(failure, text.take(200))
    }
    return text
  }

  /** A service that could not read the document, so that the message says what happened. */
  private class Refused(val failure: Failure, val detail: String) : Exception(detail)

}
