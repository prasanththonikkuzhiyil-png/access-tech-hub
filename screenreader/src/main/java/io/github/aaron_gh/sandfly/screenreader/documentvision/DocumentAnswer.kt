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

import org.json.JSONObject

/**
 * What a service's answer is turned into: the pages of the document, in the order they are read.
 * Kept apart from the calls, so that the turning is tested without a phone.
 */
internal object DocumentAnswer {
  /**
   * The pages of a Document AI Parse results JSON, whose documents hold their pages, or hold their
   * text when the document has no pages of its own.
   */
  fun pagesOfSarvam(json: String): List<String> {
    val root = try {
      JSONObject(json)
    } catch (e: Exception) {
      return emptyList()
    }
    val documents = root.optJSONArray("documents") ?: return emptyList()
    val pages = mutableListOf<String>()
    for (i in 0 until documents.length()) {
      val document = documents.optJSONObject(i) ?: continue
      val inner = document.optJSONArray("pages")
      if (inner != null && inner.length() > 0) {
        for (j in 0 until inner.length()) {
          val page = inner.optJSONObject(j) ?: continue
          textOf(page).takeIf { it.isNotEmpty() }?.let { pages.add(it) }
        }
      } else {
        for (page in textOf(document).split('\u000C')) {
          val text = page.trim()
          if (text.isNotEmpty()) pages.add(text)
        }
      }
    }
    return pages
  }

  /** The text a document or a page of a result holds, under whichever of its names. */
  private fun textOf(json: JSONObject): String {
    for (name in listOf("content", "markdown", "text", "md")) {
      val text = json.optString(name)
      if (text.isNotBlank()) return text.trim()
    }
    return ""
  }

  /**
   * The pages of Gemini's answer, which marks each page as the prompt asks, or else gives one page
   * when it marks none.
   */
  fun pagesOfGemini(answer: String): List<String> {
    val pages = mutableListOf<String>()
    var current = StringBuilder()
    for (line in answer.replace("\r\n", "\n").split('\n')) {
      if (PAGE_MARKER.matches(line.trim())) {
        val done = current.toString().trim()
        if (done.isNotEmpty()) pages.add(done)
        current = StringBuilder()
      } else {
        current.append(line).append('\n')
      }
    }
    val last = current.toString().trim()
    if (last.isNotEmpty()) pages.add(last)
    return pages
  }

  /** The page mark the prompt asks for, such as "--- Page 2 ---". */
  private val PAGE_MARKER = Regex("(?i)-{2,}\\s*page\\s+\\d+\\s*-{2,}")
}
