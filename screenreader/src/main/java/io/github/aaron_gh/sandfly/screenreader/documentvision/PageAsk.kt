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
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Base64
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import io.github.aaron_gh.sandfly.screenreader.BuildConfig
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiProvider
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiService
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.GeminiApiKey
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.GeminiModel
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject

/**
 * Asks one AI service about one picture: to transcribe the text on a page, or to say what the page
 * shows. Gemini is asked through its own API and every other service through its OpenAI-compatible
 * chat API, which is what the app already sends images with. Blocking: call it on a worker thread.
 */
internal object PageAsk {
  private const val TAG = "PageAsk"
  private const val GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/"
  private const val CONNECT_TIMEOUT_MS = 15_000
  private const val READ_TIMEOUT_MS = 40_000
  private const val WIDTH = 1_000
  private const val JPEG_QUALITY = 80

  /** The prompt that asks for the words on a page, exactly. */
  const val TRANSCRIBE =
    "Transcribe all the text on this page exactly, in reading order, in its original language. " +
      "Keep headings, lists and table rows as lines. Output only the text."

  /** The prompt that asks what a page shows, or nothing when it shows no chart or picture. */
  const val DESCRIBE =
    "This is one page of a document, read aloud to someone who cannot see it. If the page has a " +
      "chart, graph, diagram, table or picture, describe what it shows: the kind of visual it is, " +
      "its title or axis labels when they can be read, and what the reader should take from it. " +
      "Two to four sentences, plain words, no markdown. If the page has no chart, graph, diagram, " +
      "table or picture, answer with exactly NONE."

  /** The text [provider] gives for [jpeg], or null when it fails or gives nothing. */
  fun ask(
    context: Context,
    prefs: SharedPreferences,
    provider: AiProvider,
    jpeg: ByteArray,
    prompt: String,
  ): String? =
    try {
      if (provider == AiProvider.GEMINI) gemini(prefs, jpeg, prompt) else chat(prefs, provider, jpeg, prompt)
    } catch (e: Exception) {
      LogUtils.w(TAG, "%s could not read the picture: %s", provider.id, e)
      null
    }

  /** Asks Gemini, trying its models in turn. */
  private fun gemini(prefs: SharedPreferences, jpeg: ByteArray, prompt: String): String? {
    val key = GeminiApiKey.effectiveKey(prefs, BuildConfig.GEMINI_API_KEY)
    if (key.isEmpty()) return null
    val payload = imageRequest(jpeg, prompt).toString()
    for (model in GeminiModel.chain(prefs)) {
      try {
        return answerOf(JSONObject(post("$GEMINI_URL$model:generateContent", mapOf("x-goog-api-key" to key), payload)))
          ?.takeIf { it.isNotBlank() }
      } catch (e: Exception) {
        LogUtils.w(TAG, "Gemini %s could not read the picture: %s", model, e)
      }
    }
    return null
  }

  /** Asks an OpenAI-compatible chat service. */
  private fun chat(
    prefs: SharedPreferences,
    provider: AiProvider,
    jpeg: ByteArray,
    prompt: String,
  ): String? {
    val key = provider.apiKey(prefs)
    val address = provider.addressOf(prefs)
    val model = provider.model(prefs)
    if (key.isEmpty() || model.isEmpty() || !AiService.isValidAddress(address)) return null
    val request =
      AiService.toChatRequest(imageRequest(jpeg, prompt), model)
    val body =
      post(
        AiService.chatUrl(address),
        mapOf("Authorization" to "Bearer $key"),
        request.toString(),
      )
    return chatText(body)
  }

  /**
   * The words in an OpenAI-compatible chat answer. Read here rather than through the app's own
   * parser, whose answer type is visible only inside its own package.
   */
  private fun chatText(body: String): String? {
    val choices = JSONObject(body).optJSONArray("choices") ?: return null
    val message = choices.optJSONObject(0)?.optJSONObject("message") ?: return null
    val content =
      when (val value = message.opt("content")) {
        is String -> value
        is JSONArray ->
          (0 until value.length())
            .mapNotNull { value.optJSONObject(it)?.optString("text")?.ifEmpty { null } }
            .joinToString("")
        else -> return null
      }
    return content.trim().ifEmpty { null }
  }

  private fun imageRequest(jpeg: ByteArray, prompt: String): JSONObject {
    val image =
      JSONObject()
        .put("mimeType", "image/jpeg")
        .put("data", Base64.encodeToString(jpeg, Base64.NO_WRAP))
    val parts =
      JSONArray().put(JSONObject().put("text", prompt)).put(JSONObject().put("inlineData", image))
    return JSONObject()
      .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
      .put("generationConfig", JSONObject().put("temperature", 0.0))
  }

  private fun answerOf(response: JSONObject): String? {
    val candidates = response.optJSONArray("candidates") ?: return null
    val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
      ?: return null
    val text = StringBuilder()
    for (i in 0 until parts.length()) {
      text.append(parts.optJSONObject(i)?.optString("text").orEmpty())
    }
    return text.toString().trim()
  }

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
      val code = connection.responseCode
      val stream = if (code in 200..299) connection.inputStream else connection.errorStream
      val text =
        stream?.use { input ->
          BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
        } ?: ""
      if (code !in 200..299) throw IllegalStateException("HTTP $code: ${text.take(200)}")
      return text
    } finally {
      connection.disconnect()
    }
  }

  /** The pages of [pdf] as pictures, so that a service that takes pictures can read them. */
  class Pages(private val context: Context, pdf: ByteArray) {
    private val file: File =
      File.createTempFile("document-vision", ".pdf", context.cacheDir).apply {
        writeBytes(pdf)
        deleteOnExit()
      }
    private val descriptor = context.contentResolver.openFileDescriptor(Uri.fromFile(file), "r")
    private val renderer = descriptor?.let { PdfRenderer(it) }
    private val pictures = mutableMapOf<Int, ByteArray?>()

    val count: Int
      get() = renderer?.pageCount ?: 0

    /** The page [page] as a JPEG, or null when it can't be drawn. */
    fun jpeg(page: Int): ByteArray? {
      synchronized(pictures) {
        if (pictures.containsKey(page)) return pictures[page]
      }
      val jpeg = draw(page)
      synchronized(pictures) { pictures[page] = jpeg }
      return jpeg
    }

    private fun draw(page: Int): ByteArray? {
      val pdf = renderer ?: return null
      synchronized(pdf) {
        if (page < 0 || page >= pdf.pageCount) return null
        val pdfPage = pdf.openPage(page)
        try {
          val height = maxOf(1, (pdfPage.height.toFloat() * WIDTH / pdfPage.width).toInt())
          val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
          bitmap.eraseColor(Color.WHITE)
          pdfPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
          val out = ByteArrayOutputStream()
          val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
          bitmap.recycle()
          return if (ok) out.toByteArray() else null
        } finally {
          pdfPage.close()
        }
      }
    }

    fun close() {
      try {
        renderer?.close()
      } catch (e: Exception) {
        // Already closed.
      }
      try {
        descriptor?.close()
      } catch (e: Exception) {
        // Already closed.
      }
      try {
        file.delete()
      } catch (e: Exception) {
        // The cache is cleared by the system.
      }
    }
  }
}
