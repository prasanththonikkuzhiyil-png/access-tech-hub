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

package io.github.aaron_gh.sandfly.screenreader.mediavision

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import android.util.Log
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiProvider
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiService
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject

/**
 * The requests Media Vision makes, in the shapes the services document: a Gemini request with the
 * sound, the pictures or the video inline; a Sarvam speech-to-text request; and the
 * OpenAI-compatible transcriptions request that OpenAI and Groq take. Nothing here decides which
 * service is used: [MediaProviders] does, and each request is made to the service it names.
 *
 * <p>Every call is blocking and runs on the caller's thread. [done] gets the text, or null and a
 * reason fit to speak.
 */
object MediaRequests {
  /** How long a piece of sound may be for [provider], in seconds. */
  @JvmStatic
  fun pieceSeconds(provider: AiProvider): Int =
    when (provider) {
      // Sarvam transcribes at most 30 seconds in one request.
      AiProvider.SARVAM -> 30
      else -> AudioChunks.SECONDS_PER_CHUNK
    }

  /** Transcribes [wav] with [provider], word for word. */
  @JvmStatic
  fun transcribe(
    context: Context,
    prefs: SharedPreferences,
    provider: AiProvider,
    wav: ByteArray,
    done: (String?, String?) -> Unit,
  ) {
    when (provider) {
      AiProvider.SARVAM -> sarvam(context, prefs, wav, done)
      AiProvider.OPENAI,
      AiProvider.GROQ -> openAiCompatible(context, prefs, provider, wav, done)
      AiProvider.GEMINI ->
        gemini(
          context,
          prefs,
          listOf(JSONObject().put("inlineData", inline("audio/wav", wav)) to null),
          TRANSCRIBE_PROMPT,
          done,
        )
      else -> done(null, context.getString(R.string.media_vision_no_service))
    }
  }

  /** Describes what [frames] of a video show, in order, with the time of each. */
  @JvmStatic
  fun describeFrames(
    context: Context,
    prefs: SharedPreferences,
    provider: AiProvider,
    frames: List<VideoFrames.Frame>,
    done: (String?, String?) -> Unit,
  ) {
    val parts = ArrayList<Pair<JSONObject, String?>>()
    for (frame in frames) {
      parts.add(inline("image/jpeg", frame.jpeg) to context.getString(R.string.media_vision_frame_at, seconds(frame.timeMs)))
    }
    gemini(context, prefs, parts, FRAMES_PROMPT, done)
  }

  /** Describes what [video] shows and what it says, from the video itself. */
  @JvmStatic
  fun describeVideo(
    context: Context,
    prefs: SharedPreferences,
    mimeType: String,
    video: ByteArray,
    done: (String?, String?) -> Unit,
  ) {
    gemini(
      context,
      prefs,
      listOf(JSONObject().put("inlineData", inline(mimeType, video)) to null),
      VIDEO_PROMPT,
      done,
    )
  }

  /** Describes what a picture shows. */
  @JvmStatic
  fun describePicture(
    context: Context,
    prefs: SharedPreferences,
    mimeType: String,
    picture: ByteArray,
    done: (String?, String?) -> Unit,
  ) {
    gemini(
      context,
      prefs,
      listOf(JSONObject().put("inlineData", inline(mimeType, picture)) to null),
      PICTURE_PROMPT,
      done,
    )
  }

  private fun gemini(
    context: Context,
    prefs: SharedPreferences,
    parts: List<Pair<JSONObject, String?>>,
    prompt: String,
    done: (String?, String?) -> Unit,
  ) {
    val key = AiService.apiKey(prefs, AiProvider.GEMINI)
    if (key.isEmpty()) return done(null, context.getString(R.string.media_vision_no_key, context.getString(AiProvider.GEMINI.label)))
    val json = JSONArray()
    // The prompt first, then each picture or piece with the line that names it.
    json.put(JSONObject().put("text", prompt))
    for ((part, label) in parts) {
      if (label != null) json.put(JSONObject().put("text", label))
      json.put(part)
    }
    val body =
      JSONObject()
        .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", json)))
        .toString()
    val url = "$GEMINI_URL${AiService.model(prefs, AiProvider.GEMINI)}:generateContent"
    post(context, url, body.toByteArray(), "application/json; charset=utf-8", mapOf("x-goog-api-key" to key)) { answer, failure ->
      if (answer == null) return@post done(null, failure)
      try {
        val text = JSONObject(answer).getJSONArray("candidates").getJSONObject(0)
          .getJSONObject("content").getJSONArray("parts").getJSONObject(0).optString("text").trim()
        if (text.isEmpty()) done(null, context.getString(R.string.media_vision_empty)) else done(text, null)
      } catch (e: Exception) {
        Log.w(TAG, "Gemini answer not read", e)
        done(null, context.getString(R.string.media_vision_empty))
      }
    }
  }

  private fun sarvam(
    context: Context,
    prefs: SharedPreferences,
    wav: ByteArray,
    done: (String?, String?) -> Unit,
  ) {
    val key = AiService.apiKey(prefs, AiProvider.SARVAM)
    if (key.isEmpty()) return done(null, context.getString(R.string.media_vision_no_key, context.getString(AiProvider.SARVAM.label)))
    val fields = listOf(Field("model", "saaras:v4"))
    multipart(context, SARVAM_URL, wav, "audio.wav", "audio/wav", fields, mapOf(SARVAM_KEY_HEADER to key)) { answer, failure ->
      if (answer == null) return@multipart done(null, failure)
      val text = try {
        JSONObject(answer).optString("transcript").trim()
      } catch (e: Exception) {
        ""
      }
      if (text.isEmpty()) done(null, context.getString(R.string.media_vision_empty)) else done(text, null)
    }
  }

  private fun openAiCompatible(
    context: Context,
    prefs: SharedPreferences,
    provider: AiProvider,
    wav: ByteArray,
    done: (String?, String?) -> Unit,
  ) {
    val key = AiService.apiKey(prefs, provider)
    if (key.isEmpty()) return done(null, context.getString(R.string.media_vision_no_key, context.getString(provider.label)))
    val base = when (provider) {
      AiProvider.OPENAI -> OPENAI_URL
      else -> GROQ_URL
    }
    val model = if (provider == AiProvider.OPENAI) OPENAI_MODEL else GROQ_MODEL
    val fields = listOf(Field("model", model), Field("response_format", "json"))
    multipart(context, base, wav, "audio.wav", "audio/wav", fields, mapOf("Authorization" to "Bearer $key")) { answer, failure ->
      if (answer == null) return@multipart done(null, failure)
      val text = try {
        JSONObject(answer).optString("text").trim()
      } catch (e: Exception) {
        ""
      }
      if (text.isEmpty()) done(null, context.getString(R.string.media_vision_empty)) else done(text, null)
    }
  }

  /** One text field of a multipart form. */
  private class Field(val name: String, val value: String)

  private fun inline(mimeType: String, bytes: ByteArray): JSONObject =
    JSONObject().put("mimeType", mimeType).put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))

  private fun seconds(timeMs: Long): Long = timeMs / 1000

  private fun multipart(
    context: Context,
    url: String,
    file: ByteArray,
    fileName: String,
    mimeType: String,
    fields: List<Field>,
    headers: Map<String, String>,
    done: (String?, String?) -> Unit,
  ) {
    val boundary = "sandfly-" + System.currentTimeMillis()
    val body = ByteArrayOutputStream(file.size + 1024)
    fun write(text: String) = body.write(text.toByteArray(Charsets.UTF_8))
    for (field in fields) {
      write("--$boundary\r\nContent-Disposition: form-data; name=\"${field.name}\"\r\n\r\n${field.value}\r\n")
    }
    write("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"$fileName\"\r\n")
    write("Content-Type: $mimeType\r\n\r\n")
    body.write(file)
    write("\r\n--$boundary--\r\n")
    post(context, url, body.toByteArray(), "multipart/form-data; boundary=$boundary", headers, done)
  }

  private fun post(
    context: Context,
    url: String,
    body: ByteArray,
    contentType: String,
    headers: Map<String, String>,
    done: (String?, String?) -> Unit,
  ) {
    var connection: HttpURLConnection? = null
    try {
      connection = URL(url).openConnection() as HttpURLConnection
      connection.requestMethod = "POST"
      connection.connectTimeout = CONNECT_TIMEOUT_MS
      connection.readTimeout = READ_TIMEOUT_MS
      connection.doOutput = true
      connection.setRequestProperty("Content-Type", contentType)
      connection.setRequestProperty("Accept", "application/json")
      for ((name, value) in headers) connection.setRequestProperty(name, value)
      connection.outputStream.use { it.write(body) }
      val status = connection.responseCode
      val stream = if (status in 200..299) connection.inputStream else connection.errorStream
      val answer = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
      if (status !in 200..299) {
        Log.w(TAG, "HTTP $status from $url")
        return done(null, context.getString(R.string.media_vision_service_failed))
      }
      done(answer, null)
    } catch (e: Exception) {
      Log.w(TAG, "Request to $url failed", e)
      done(null, context.getString(R.string.media_vision_connection))
    } finally {
      connection?.disconnect()
    }
  }

  private const val TAG = "MediaVisionRequests"
  private const val GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/"
  private const val SARVAM_URL = "https://api.sarvam.ai/speech-to-text"
  private const val SARVAM_KEY_HEADER = "api-subscription-key"
  private const val OPENAI_URL = "https://api.openai.com/v1/audio/transcriptions"
  private const val GROQ_URL = "https://api.groq.com/openai/v1/audio/transcriptions"
  private const val OPENAI_MODEL = "whisper-1"
  private const val GROQ_MODEL = "whisper-large-v3"
  private const val CONNECT_TIMEOUT_MS = 20_000
  private const val READ_TIMEOUT_MS = 120_000

  private const val TRANSCRIBE_PROMPT =
    "Transcribe the speech in this audio word for word, in the language it is spoken, with no commentary. If there is no speech, say so in one short sentence."
  private const val PICTURE_PROMPT =
    "Describe this picture for someone who cannot see it: what it shows, who or what is in it, and any text that matters. Be specific and brief."
  private const val FRAMES_PROMPT =
    "These are pictures taken in order from one video, each after the line that says when it was taken. Describe what the video shows, in order, from the pictures: the place, the people or things, and what happens. Say that it is from pictures taken through the video."
  private const val VIDEO_PROMPT =
    "Describe this video for someone who cannot see or hear it: first what it shows, in order, then what is said, as a transcript of the speech, word for word, and any sound that matters. Keep the two parts separate and name them."
}
