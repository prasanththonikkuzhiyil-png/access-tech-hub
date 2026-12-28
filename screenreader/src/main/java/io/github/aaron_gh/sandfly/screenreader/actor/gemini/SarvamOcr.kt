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

import android.os.Handler
import android.os.Looper
import androidx.annotation.VisibleForTesting
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import org.json.JSONObject

/**
 * Reads text from one image with Sarvam's Document AI Parse, a job API rather than a chat call: the
 * image is submitted, the job is polled until it finishes, and its result is read as JSON.
 *
 * <p>One image per request: the service takes up to 20 pages and about 100 MiB a file, far more
 * than a screen reader needs, and a small request answers sooner. The job is given
 * [TIMEOUT_MS] in all; when it expires the caller falls through to the next service.
 *
 * <p>Nothing here runs on the main thread: [parse] submits and returns at once, and [done] is
 * called on the main thread, at most once.
 */
object SarvamOcr {
  private const val TAG = "SarvamOcr"
  private const val BASE = "https://api.sarvam.ai/doc-ai/v1/job"
  private const val KEY_HEADER = "api-subscription-key"

  /** How long to wait between polls when the service sends no Retry-After. */
  private const val POLL_MS = 5_000L

  /** How long a job may take in all before the caller is told it failed. */
  private const val TIMEOUT_MS = 30_000L

  /** The most a status response's Retry-After is allowed to hold us for. */
  private const val MAX_RETRY_AFTER_MS = 10_000L

  /** Malayalam, and the language sent for everything else. */
  const val MALAYALAM = "ml-IN"
  const val DEFAULT_LANGUAGE = "en-IN"

  /** What the image holds, as the service names it. */
  const val PRINTED = "printed"
  const val HANDWRITTEN = "handwritten"
  const val MIXED = "mixed"

  private val worker = Executors.newSingleThreadExecutor { Thread(it, "SarvamOcr") }
  private val main = Handler(Looper.getMainLooper())

  /**
   * Reads the text in [jpeg], a JPEG image, with [apiKey]. [language] is a BCP-47 code, [ml-IN] for
   * Malayalam and [DEFAULT_LANGUAGE] when it can't be told. [contentType] is [PRINTED],
   * [HANDWRITTEN] or [MIXED]. [done] gets the text, or null and the failure.
   */
  fun parse(
    apiKey: String,
    jpeg: ByteArray,
    language: String,
    contentType: String,
    done: (String?, GeminiFailure?) -> Unit,
  ) {
    if (apiKey.isEmpty()) {
      deliver(done, null, serviceFailure(GeminiFailure.Kind.API_KEY, message = "No Sarvam key"))
      return
    }
    worker.execute {
      var text: String? = null
      var failure: GeminiFailure? = null
      try {
        text = read(apiKey, jpeg, language, contentType)
        if (text == null) failure = serviceFailure(GeminiFailure.Kind.OTHER, message = "No text")
      } catch (e: GeminiFailureException) {
        failure = e.failure
      } catch (e: IOException) {
        LogUtils.w(TAG, "Reading failed: %s", e)
        failure = serviceFailure(GeminiFailure.Kind.NO_CONNECTION, message = e.message.orEmpty())
      } catch (e: Exception) {
        LogUtils.w(TAG, "Reading failed: %s", e)
        failure = serviceFailure(GeminiFailure.Kind.OTHER, message = e.message.orEmpty())
      }
      deliver(done, text, failure)
    }
  }

  private fun deliver(done: (String?, GeminiFailure?) -> Unit, text: String?, failure: GeminiFailure?) {
    main.post { done(text, failure) }
  }

  /** Submits, polls and reads the result, or returns null when the job finished with no text. */
  private fun read(apiKey: String, jpeg: ByteArray, language: String, contentType: String): String? {
    val started = System.currentTimeMillis()
    val jobId = submit(apiKey, jpeg, language, contentType)
    while (true) {
      val status = status(apiKey, jobId)
      when (status.state) {
        "completed", "partially_completed" -> return results(apiKey, jobId)
        "failed", "rejected" ->
          throw GeminiFailureException(
            serviceFailure(GeminiFailure.Kind.OTHER, message = "Sarvam job $status.state")
          )
        else -> {}
      }
      val left = TIMEOUT_MS - (System.currentTimeMillis() - started)
      if (left <= 0) {
        throw GeminiFailureException(
          serviceFailure(GeminiFailure.Kind.TIMEOUT, message = "Sarvam job took too long")
        )
      }
      Thread.sleep(minOf(status.retryAfterMs ?: POLL_MS, left))
    }
  }

  /** Submits the image as multipart/form-data and returns the job's id. */
  private fun submit(apiKey: String, jpeg: ByteArray, language: String, contentType: String): String {
    val boundary = "SandFlySarvam" + System.nanoTime()
    val connection = open("$BASE/parse", apiKey, "POST")
    connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
    connection.doOutput = true
    try {
      connection.outputStream.use { out ->
        for ((name, value) in listOf("language" to language, "content_type" to contentType, "output_format" to "json")) {
          out.write("--$boundary\r\n".toByteArray())
          out.write("Content-Disposition: form-data; name=\"$name\"\r\n\r\n".toByteArray())
          out.write(value.toByteArray())
          out.write("\r\n".toByteArray())
        }
        out.write("--$boundary\r\n".toByteArray())
        out.write(
          "Content-Disposition: form-data; name=\"file\"; filename=\"image.jpg\"\r\n".toByteArray()
        )
        out.write("Content-Type: image/jpeg\r\n\r\n".toByteArray())
        out.write(jpeg)
        out.write("\r\n--$boundary--\r\n".toByteArray())
      }
      val body = body(connection)
      return JSONObject(body).optString("job_id").takeIf { it.isNotEmpty() }
        ?: throw GeminiFailureException(
          serviceFailure(GeminiFailure.Kind.OTHER, connection.responseCode, message = "No job id")
        )
    } finally {
      connection.disconnect()
    }
  }

  private class Status(val state: String, val retryAfterMs: Long?)

  private fun status(apiKey: String, jobId: String): Status {
    val connection = open("$BASE/$jobId/status", apiKey, "GET")
    try {
      val retry = connection.getHeaderField("Retry-After")?.trim()?.toLongOrNull()?.times(1000)
      val state = JSONObject(body(connection)).optString("status")
      return Status(state, retry?.coerceAtMost(MAX_RETRY_AFTER_MS))
    } finally {
      connection.disconnect()
    }
  }

  /** Reads the text out of the results JSON, whose documents hold the pages. */
  private fun results(apiKey: String, jobId: String): String? {
    val connection = open("$BASE/$jobId/results", apiKey, "GET")
    try {
      val root = JSONObject(body(connection))
      val documents = root.optJSONArray("documents") ?: return null
      val text = StringBuilder()
      for (i in 0 until documents.length()) {
        val document = documents.optJSONObject(i) ?: continue
        val page = document.optString("content")
        if (page.isNotBlank()) {
          if (text.isNotEmpty()) text.append('\n')
          text.append(page.trim())
        }
      }
      return text.toString().takeIf { it.isNotBlank() }
    } finally {
      connection.disconnect()
    }
  }

  private fun open(url: String, apiKey: String, method: String): HttpURLConnection {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.requestMethod = method
    connection.connectTimeout = 15_000
    connection.readTimeout = 20_000
    connection.setRequestProperty(KEY_HEADER, apiKey)
    connection.setRequestProperty("Accept", "application/json")
    return connection
  }

  /** The response body, or a failure carrying the status and the service's message. */
  /** The failure a status from the service means: 402 is an account that has run out of credits. */
  @VisibleForTesting
  fun kindOf(code: Int): GeminiFailure.Kind =
    when (code) {
      401, 403 -> GeminiFailure.Kind.API_KEY
      402, 429 -> GeminiFailure.Kind.QUOTA
      in 500..599 -> GeminiFailure.Kind.BUSY
      else -> GeminiFailure.Kind.OTHER
    }

  /** A failure from Sarvam, marked as an AI service's, so that what is said of it does not say Gemini. */
  private fun serviceFailure(
    kind: GeminiFailure.Kind,
    code: Int = 0,
    message: String = "",
  ): GeminiFailure = GeminiFailure(kind, code, message = message).fromAiService()

  private fun body(connection: HttpURLConnection): String {
    val code = connection.responseCode
    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
    val text =
      stream?.use { input ->
        BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
      } ?: ""
    if (code !in 200..299) {
      throw GeminiFailureException(serviceFailure(kindOf(code), code, message = text.take(200)))
    }
    return text
  }

  private class GeminiFailureException(val failure: GeminiFailure) : Exception(failure.logMessage)
}
