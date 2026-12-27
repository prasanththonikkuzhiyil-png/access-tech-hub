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
 * License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.aaron_gh.sandfly.screenreader.actor.gemini

import android.content.Context
import android.util.Base64
import android.util.Log
import io.github.aaron_gh.sandfly.gemineye.api.AccessibilityTree
import io.github.aaron_gh.sandfly.gemineye.screenoverview.json.MessageType
import io.github.aaron_gh.sandfly.gemineye.screenoverview.json.ParseException
import io.github.aaron_gh.sandfly.gemineye.screenoverview.json.Parser
import io.github.aaron_gh.sandfly.gemineye.screenoverview.json.ScreenOverview
import io.github.aaron_gh.sandfly.screenreader.BuildConfig
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.DataFieldUtils.GeminiResponse
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.GeminiActor.ErrorReason
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.GeminiActor.FinishReason
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.GeminiRestRequestPerformer.GeminiRestResponseCallback
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.screenqa.OverviewResponse
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.screenqa.ScreenTree
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sends screen overview and screen question requests to the Gemini REST API. Google's release
 * only supports these through its own server, so this builds the prompts and parses the JSON reply
 * into the types that the screen Q&A UI already uses.
 */
internal class ScreenOverviewRequester(
  private val context: Context,
  private val performRequest: (JSONObject, GeminiRestResponseCallback) -> Unit,
  /** What to tell the user about a failed request, or null for the general error message. */
  private val describeFailure: (GeminiFailure) -> String? = { null },
  /** The language of answers about a subject, for the prompt: see [AiAnswerLanguage.phrase]. */
  private val answerLanguage: (AiAnswerLanguage.Subject) -> String = {
    AiAnswerLanguage.phrase(AiAnswerLanguage.DEVICE, it)
  },
) {
  private val parser = Parser()

  fun requestOverview(command: GeminiCommand.ScreenOverview, safetySettings: JSONArray) {
    val tree = ScreenTree.fromNode(command.focusedNode)
    val key = keyOf(command)
    val prompt =
      "$OVERVIEW_INSTRUCTIONS\n${languageInstruction(AiAnswerLanguage.Subject.SCREEN)}\n\n" +
        "Nodes:\n${tree.description}"
    send(
      prompt,
      key,
      command.screenshot,
      safetySettings,
      command.listener,
      parse = { json ->
        OverviewResponse.Success(parser.parseScreenOverview(json), tree, command.screenshot)
      },
    )
  }

  fun requestQuery(command: GeminiCommand.ScreenQuery, safetySettings: JSONArray) {
    val key = keyOf(command)
    val history =
      command.chatHistory.orEmpty().joinToString(separator = "\n") { item ->
        val speaker = if (item.messageType == MessageType.USER) "USER" else "MODEL"
        "$speaker: ${item.message}"
      }
    val prompt =
      "$QUERY_INSTRUCTIONS\n${languageInstruction(AiAnswerLanguage.Subject.QUESTION)}\n\n" +
        "Nodes:\n${nodeList(command.a11yTree)}" +
        "\n\nConversation so far:\n$history\n\nQuestion: ${command.query}"
    send(
      prompt,
      key,
      command.screenshot,
      safetySettings,
      command.listener,
      parse = { json ->
        OverviewResponse.QueryAnswer(
          parser.parseScreenQueryAnswer(json),
          command.a11yTree,
          command.screenshot,
        )
      },
    )
  }

  private fun send(
    prompt: String,
    key: String,
    screenshot: ByteArray,
    safetySettings: JSONArray,
    listener: GeminiResponseCallback<OverviewResponse>,
    parse: (String) -> OverviewResponse,
  ) {
    if (screenshot.isEmpty()) {
      listener.onError(ErrorReason.NO_IMAGE)
      return
    }
    Log.d(TAG, "Prompt is ${prompt.length} characters")
    val postData =
      DataFieldUtils.createPostDataJson(
        prompt,
        Base64.encodeToString(screenshot, Base64.NO_WRAP),
        safetySettings,
      )
    postData.getJSONObject("generationConfig").put("responseMimeType", "application/json")
    performRequest(
      postData,
      object : GeminiRestResponseCallback {
        override fun onResponse(response: GeminiResponse) {
          val text = response.text()
          if (response.finishReason() != DataFieldUtils.FINISH_REASON_STOP || text == null) {
            Log.e(
              TAG,
              "Gemini gave no answer, finish reason ${response.finishReason()}, " +
                "block reason ${response.blockReason()}",
            )
            listener.onResponse(FinishReason.ERROR_BLOCKED, error(FinishReason.ERROR_BLOCKED))
            return
          }
          if (BuildConfig.DEBUG) {
            Log.d(TAG, "Model answer (${text.length} characters): ${text.take(1500)}")
          }
          // An empty answer or "null" parses to null, which fails Kotlin's null check rather than
          // throwing ParseException.
          val parsed =
            try {
              if (text.isBlank()) null else parse(ScreenJsonRepair.repair(text))
            } catch (e: ParseException) {
              Log.w(TAG, "Could not parse the screen answer (${text.length} characters)", e)
              null
            } catch (e: RuntimeException) {
              Log.w(TAG, "Could not parse the screen answer (${text.length} characters)", e)
              null
            }
          if (parsed != null) {
            AiAnswerCache.put(context, key, text)
            listener.onResponse(FinishReason.STOP, parsed)
          } else {
            listener.onResponse(
              FinishReason.ERROR_PARSING_RESULT,
              error(FinishReason.ERROR_PARSING_RESULT),
            )
          }
        }

        override fun onFailure(failure: GeminiFailure) {
          // The request performer has logged the failure.
          listener.onResponse(
            FinishReason.ERROR_RESPONSE,
            OverviewResponse.Error(
              errorReason = null,
              finishReason = FinishReason.ERROR_RESPONSE,
              message = describeFailure(failure),
            ),
          )
        }

        override fun onCancelled() {
          listener.onError(ErrorReason.JOB_CANCELLED)
        }
      },
    )
  }

  private fun error(finishReason: FinishReason) =
    OverviewResponse.Error(errorReason = null, finishReason = finishReason)

  private fun nodeList(tree: AccessibilityTree): String =
    (tree as? ScreenTree)?.description.orEmpty()

  /** Asks for the language of answers about [subject]. */
  private fun languageInstruction(subject: AiAnswerLanguage.Subject): String =
    "Write all text in ${answerLanguage(subject)}. Do not use markdown."

  /**
   * The key of the answer to [command]: what the screen shows, the question and the conversation
   * for [query], and the service and language in use. See [AiAnswerCache].
   */
  private fun keyOf(command: GeminiCommand): String =
    when (command) {
      is GeminiCommand.ScreenOverview -> AiAnswerCache.overviewKey(context, command.focusedNode)
      is GeminiCommand.ScreenQuery ->
        AiAnswerCache.questionKey(context, command.a11yTree, command.query, command.chatHistory)
      else -> ""
    }

  companion object {
    private const val TAG = "ScreenOverviewRequester"

    /**
     * The answer to [command] read from [json], a remembered one, or null when it cannot be read.
     */
    fun parseAnswer(command: GeminiCommand, json: String): OverviewResponse? =
      try {
        when (command) {
          is GeminiCommand.ScreenOverview ->
            OverviewResponse.Success(
              Parser().parseScreenOverview(json),
              ScreenTree.fromNode(command.focusedNode),
              command.screenshot,
            )
          is GeminiCommand.ScreenQuery ->
            OverviewResponse.QueryAnswer(
              Parser().parseScreenQueryAnswer(json),
              command.a11yTree,
              command.screenshot,
            )
          else -> null
        }
      } catch (e: RuntimeException) {
        Log.w(TAG, "A remembered answer could not be read", e)
        null
      }
    private const val UI_ELEMENT_FORMAT =
      """Each UI element is an object with these fields:
- "label": the name of the control as shown on screen.
- "description": what the control does, in one short sentence.
- "type": one of button, floating_action_button, text_field, header, checkbox, menu, slider, tab, link.
- "parent_container": one of tab_bar, top_navigation, bottom_navigation, side_menu, filters, post, list_item, main_content.
- "potentiallyMatchingNodes": a list of objects like {"uniqueId": 12}, with the numbers of the nodes that match the control, most likely first."""

    private const val OVERVIEW_INSTRUCTIONS =
      """You help a blind person who uses Access Tech Screen Reader understand their phone screen. You get a screenshot and a numbered list of the accessibility nodes on the screen.

Reply with only a JSON object with these fields:
- "summary": 2 to 4 sentences about what the screen is for and what is on it. Mention important content that the node list does not describe, such as images, charts, or text in images. Do not list every element.
- "top_images": up to 3 short descriptions of the most important images on the screen. Use an empty list if there are none.
- "top_ui_elements": up to 6 of the most useful controls on the screen.

$UI_ELEMENT_FORMAT"""

    private const val QUERY_INSTRUCTIONS =
      """You help a blind person who uses Access Tech Screen Reader understand their phone screen. You get a screenshot, a numbered list of the accessibility nodes on the screen, the conversation so far, and a question.

Reply with only a JSON object with these fields:
- "answer": the answer to the question, in plain text.
- "ui_elements": the controls that the answer refers to, or an empty list.

$UI_ELEMENT_FORMAT"""
  }
}
