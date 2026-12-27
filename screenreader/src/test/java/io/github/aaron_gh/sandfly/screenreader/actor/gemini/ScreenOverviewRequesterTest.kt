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

import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import io.github.aaron_gh.sandfly.gemineye.api.AccessibilityTree
import io.github.aaron_gh.sandfly.gemineye.api.NodeId
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.DataFieldUtils.GeminiResponse
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.GeminiActor.ErrorReason
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.GeminiActor.FinishReason
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.screenqa.OverviewResponse
import com.google.protobuf.ByteString
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScreenOverviewRequesterTest {
  private val tree =
    object : AccessibilityTree {
      override fun findNodeById(nodeId: NodeId): AccessibilityNodeInfoCompat? = null

      override fun serialize(): ByteString = ByteString.EMPTY
    }

  /** Asks a question, answers it with [answer], and returns the request and result. */
  private fun ask(
    answer: String,
    answerLanguage: (AiAnswerLanguage.Subject) -> String = { AiAnswerLanguage.phrase(AiAnswerLanguage.DEVICE, it) },
  ): Pair<JSONObject, OverviewResponse> {
    var request: JSONObject? = null
    var result: OverviewResponse? = null
    val requester =
      ScreenOverviewRequester(
        context = RuntimeEnvironment.getApplication(),
        performRequest = { postData, callback ->
          request = postData
          callback.onResponse(
            GeminiResponse.builder()
              .setText(answer)
              .setFinishReason(DataFieldUtils.FINISH_REASON_STOP)
              .build()
          )
        },
        answerLanguage = answerLanguage,
      )
    requester.requestQuery(
      GeminiCommand.ScreenQuery(
        screenshot = byteArrayOf(1),
        a11yTree = tree,
        query = "Which devices are on the list?",
        chatHistory = null,
        listener =
          object : GeminiResponseCallback<OverviewResponse> {
            override fun onResponse(finishReason: FinishReason, response: OverviewResponse) {
              result = response
            }

            override fun onError(errorReason: ErrorReason) {}
          },
      ),
      JSONArray(),
    )
    return request!! to result!!
  }

  private fun prompt(request: JSONObject): String =
    request
      .getJSONArray("contents")
      .getJSONObject(0)
      .getJSONArray("parts")
      .let { parts -> (0 until parts.length()).map { parts.getJSONObject(it) } }
      .first { it.has("text") }
      .getString("text")

  @Test
  fun aQuestionAsksForTheLanguageOfAiAnswersAboutQuestions() {
    val (request, _) = ask("{}") { AiAnswerLanguage.phrase(AiAnswerLanguage.SOURCE, it) }

    assertTrue(prompt(request).contains("Write all text in the language of the question."))
  }

  @Test
  fun anAnswerIsReadAsJson() {
    val (request, result) = ask("""{"answer": "Two devices."}""")

    assertEquals(
      "application/json",
      request.getJSONObject("generationConfig").getString("responseMimeType"),
    )
    assertEquals("Two devices.", (result as OverviewResponse.QueryAnswer).answer.answer)
  }
}
