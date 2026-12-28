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
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Base64
import androidx.annotation.VisibleForTesting
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import io.github.aaron_gh.sandfly.screenreader.BuildConfig
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads the text in an image with an AI service, and with the phone when no service can: Sarvam
 * first, then Gemini, then any other AI service with a key that reads images, then the fallback it
 * is handed. A phone with no keys behaves as it always has, since the fallback is the last step.
 *
 * <p>Nothing here runs on the main thread except the callbacks: the image is compressed and every
 * request is sent on one worker thread, and [done] is called on the main thread, at most once. The
 * image stays the caller's to recycle.
 */
object OcrRouter {
  private const val TAG = "OcrRouter"
  private const val GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/"
  private const val CONNECT_TIMEOUT_MS = 15_000
  private const val READ_TIMEOUT_MS = 20_000
  private const val JPEG_QUALITY = 85

  /** How long a read may take in all, for the commands where the user waits for it on purpose. */
  const val DEFAULT_TIMEOUT_MS = 30_000L

  private const val PROMPT =
    "Transcribe all text in the image exactly, in reading order, in its original language. " +
      "Output only the text. If the image has no text, output nothing."

  private val worker = Executors.newSingleThreadExecutor { Thread(it, TAG) }
  private val main = Handler(Looper.getMainLooper())

  /** The BCP-47 language to send for [locale]: Malayalam for Malayalam, English for the rest. */
  fun language(locale: Locale?): String =
    if (locale != null && locale.language == "ml") SarvamOcr.MALAYALAM else SarvamOcr.DEFAULT_LANGUAGE

  /** A service that could not read an image, and what it answered. */
  class Refusal(val provider: AiProvider, val failure: GeminiFailure)

  /** Thrown when a service could not read the image, so that the next one is asked. */
  class Refused(val failure: GeminiFailure) : Exception(failure.logMessage)

  /**
   * What to say when nothing was read because of [refusal], or when no service could be asked. The
   * service is named, so that a run-out of credits or a rejected key points at the right settings.
   */
  fun message(context: Context, refusal: Refusal?): String {
    if (refusal == null) return context.getString(R.string.ocr_no_service)
    val service = context.getString(refusal.provider.label)
    return when (refusal.failure.kind) {
      GeminiFailure.Kind.NO_CONNECTION -> context.getString(R.string.ocr_no_connection)
      GeminiFailure.Kind.QUOTA -> context.getString(R.string.ocr_service_quota, service)
      GeminiFailure.Kind.API_KEY -> context.getString(R.string.ocr_service_key, service)
      else -> context.getString(R.string.ocr_failed, service, refusal.failure.userMessage(context))
    }
  }

  /**
   * Reads the text in [image] with the AI services that can, or with [fallback] when none can or
   * all fail. [timeoutMs] caps the whole read, so a caller that can't wait, such as subtitle
   * reading, gives the services a few seconds and then has the phone read it. [fallback] reads the
   * image as the caller always has, and reports the text it read, or null. [done] gets the text, or
   * null and the refusal to speak when none read anything. Both run on the main thread, at most
   * once each; the image is not recycled here.
   */
  fun read(
    context: Context,
    image: Bitmap,
    language: String,
    timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    fallback: ((String?) -> Unit) -> Unit,
    done: (String?, Refusal?) -> Unit,
  ) {
    val prefs = SharedPreferencesUtils.getSharedPreferences(context.applicationContext)
    val asked = services(prefs)
    if (asked.isEmpty()) {
      // No service can read text: the phone reads it, as it always has.
      fallback { text -> main.post { done(text, null) } }
      return
    }
    val deadline = System.currentTimeMillis() + timeoutMs
    worker.execute {
      val jpeg = jpeg(image)
      val (text, refusal) =
        if (jpeg == null) {
          // The image itself could not be read, so no service is asked and the phone tries it.
          null to
            Refusal(
              asked.first(),
              GeminiFailure(GeminiFailure.Kind.OTHER, message = "Image could not be read"),
            )
        } else {
          firstText(asked) { provider ->
            val left = deadline - System.currentTimeMillis()
            if (left <= 0) {
              throw Refused(
                GeminiFailure(GeminiFailure.Kind.TIMEOUT, message = "Reading took too long")
              )
            }
            ask(prefs, provider, jpeg, language, left)
          }
        }
      if (text != null) {
        main.post { done(text, null) }
        return@execute
      }
      main.post { fallback { phone -> main.post { done(phone, if (phone == null) refusal else null) } } }
    }
  }

  /**
   * Reads with the first service that answers. [read] gives the text a service read, or throws
   * [Refused] when it could not. Returns the text, or the refusal to speak when none read anything:
   * a service that ran out of credits is preferred, so that the run-out is what the user hears.
   */
  @VisibleForTesting
  fun firstText(
    services: List<AiProvider>,
    read: (AiProvider) -> String?,
  ): Pair<String?, Refusal?> {
    var last: Refusal? = null
    var quota: Refusal? = null
    for (provider in services) {
      try {
        val text = read(provider)
        if (!text.isNullOrBlank()) return text to null
        last = Refusal(provider, GeminiFailure(GeminiFailure.Kind.OTHER, message = "No text"))
      } catch (e: Refused) {
        val refusal = Refusal(provider, e.failure)
        last = refusal
        if (e.failure.kind == GeminiFailure.Kind.QUOTA) quota = refusal
        LogUtils.w(TAG, "%s could not read the image: %s", provider.id, e.failure)
      } catch (e: IOException) {
        last =
          Refusal(
            provider,
            GeminiFailure(GeminiFailure.Kind.NO_CONNECTION, message = e.message.orEmpty()),
          )
        LogUtils.w(TAG, "%s could not read the image: %s", provider.id, e)
      } catch (e: Exception) {
        last =
          Refusal(provider, GeminiFailure(GeminiFailure.Kind.OTHER, message = e.message.orEmpty()))
        LogUtils.w(TAG, "%s could not read the image: %s", provider.id, e)
      }
    }
    return null to (quota ?: last)
  }

  /** The services that can read an image, in the order they are asked. */
  private fun services(prefs: SharedPreferences): List<AiProvider> {
    val services = mutableListOf<AiProvider>()
    if (AiProvider.SARVAM.apiKey(prefs).isNotEmpty()) services.add(AiProvider.SARVAM)
    if (GeminiApiKey.effectiveKey(prefs, BuildConfig.GEMINI_API_KEY).isNotEmpty()) {
      services.add(AiProvider.GEMINI)
    }
    for (provider in AiProvider.entries) {
      if (provider == AiProvider.SARVAM || provider == AiProvider.GEMINI) continue
      if (!provider.readsImages || !provider.isReady(prefs)) continue
      services.add(provider)
    }
    return services
  }

  private fun ask(
    prefs: SharedPreferences,
    provider: AiProvider,
    jpeg: ByteArray,
    language: String,
    left: Long,
  ): String? =
    when (provider) {
      AiProvider.SARVAM -> sarvam(prefs, jpeg, language, left)
      AiProvider.GEMINI -> gemini(prefs, jpeg, left)
      else -> chat(prefs, provider, jpeg, left)
    }

  /** Reads [jpeg] with Sarvam's Document AI Parse, which runs the job on its own worker. */
  private fun sarvam(
    prefs: SharedPreferences,
    jpeg: ByteArray,
    language: String,
    left: Long,
  ): String? {
    val latch = CountDownLatch(1)
    var text: String? = null
    var failure: GeminiFailure? = null
    SarvamOcr.parse(
      AiProvider.SARVAM.apiKey(prefs),
      jpeg,
      language,
      SarvamOcr.MIXED,
    ) { result, error ->
      text = result
      failure = error
      latch.countDown()
    }
    if (!latch.await(left, TimeUnit.MILLISECONDS)) {
      throw Refused(GeminiFailure(GeminiFailure.Kind.TIMEOUT, message = "Sarvam did not answer"))
    }
    val error = failure
    if (error != null) throw Refused(error)
    return text
  }

  /** Reads [jpeg] with Gemini, asking the next model while one is busy. */
  private fun gemini(prefs: SharedPreferences, jpeg: ByteArray, left: Long): String {
    val key = GeminiApiKey.effectiveKey(prefs, BuildConfig.GEMINI_API_KEY)
    val payload = imageRequest(jpeg).toString()
    var last: Refused? = null
    for (model in GeminiModel.chain(prefs)) {
      try {
        val answer =
          post("$GEMINI_URL$model:generateContent", mapOf("x-goog-api-key" to key), payload, left)
        return answerOf(JSONObject(answer))
      } catch (e: Refused) {
        last = e
        val kind = e.failure.kind
        if (kind == GeminiFailure.Kind.API_KEY || kind == GeminiFailure.Kind.NO_CONNECTION) throw e
      }
    }
    throw last ?: Refused(GeminiFailure(GeminiFailure.Kind.OTHER, message = "No Gemini model"))
  }

  /** Reads [jpeg] with an OpenAI-compatible chat service. */
  private fun chat(
    prefs: SharedPreferences,
    provider: AiProvider,
    jpeg: ByteArray,
    left: Long,
  ): String {
    val chatRequest = AiService.toChatRequest(imageRequest(jpeg), provider.model(prefs))
    val body =
      post(
        AiService.chatUrl(provider.addressOf(prefs)),
        mapOf("Authorization" to "Bearer " + provider.apiKey(prefs)),
        chatRequest.toString(),
        left,
      )
    return AiService.parseChatResponse(JSONObject(body), /* wantsJson= */ false).text()?.trim().orEmpty()
  }

  /** A Gemini request for the text in [jpeg], at temperature 0 as the other image requests are. */
  private fun imageRequest(jpeg: ByteArray): JSONObject {
    val image =
      JSONObject()
        .put("mimeType", "image/jpeg")
        .put("data", Base64.encodeToString(jpeg, Base64.NO_WRAP))
    val parts =
      JSONArray()
        .put(JSONObject().put("text", PROMPT))
        .put(JSONObject().put("inlineData", image))
    return JSONObject()
      .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
      .put("generationConfig", JSONObject().put("temperature", 0.0))
  }

  /** The text of Gemini's answer, or an empty string when it gave none. */
  private fun answerOf(response: JSONObject): String {
    val candidates = response.optJSONArray("candidates") ?: return ""
    val parts =
      candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: return ""
    val text = StringBuilder()
    for (i in 0 until parts.length()) {
      text.append(parts.optJSONObject(i)?.optString("text").orEmpty())
    }
    return text.toString().trim()
  }

  /** [image] as a JPEG, compressed on the worker thread, or null when it could not be. */
  private fun jpeg(image: Bitmap): ByteArray? =
    try {
      ByteArrayOutputStream().use { out ->
        if (!image.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) return null
        out.toByteArray()
      }
    } catch (e: Exception) {
      LogUtils.w(TAG, "Image not compressed: %s", e)
      null
    }

  /** Sends [payload], waiting no longer than [left] in all for the answer. */
  private fun post(url: String, headers: Map<String, String>, payload: String, left: Long): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
      connection.requestMethod = "POST"
      connection.connectTimeout = minOf(CONNECT_TIMEOUT_MS.toLong(), left).toInt().coerceAtLeast(1)
      connection.readTimeout = minOf(READ_TIMEOUT_MS.toLong(), left).toInt().coerceAtLeast(1)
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
      stream?.use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() } ?: ""
    if (code !in 200..299) {
      val kind =
        when (code) {
          401, 403 -> GeminiFailure.Kind.API_KEY
          // 402 is an account that has run out of credits, as Sarvam answers.
          402, 429 -> GeminiFailure.Kind.QUOTA
          in 500..599 -> GeminiFailure.Kind.BUSY
          else -> GeminiFailure.Kind.OTHER
        }
      throw Refused(GeminiFailure(kind, code, message = text.take(200)))
    }
    return text
  }

}
