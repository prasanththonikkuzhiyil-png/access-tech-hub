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

package io.github.aaron_gh.sandfly.screenreader.report

/**
 * A problem report, which goes to the developer as the text of an email that the reporter's own
 * mail app sends.
 */
data class ProblemReport(
  val type: String,
  val area: String?,
  val title: String,
  val app: String?,
  val description: String,
  val steps: String?,
  val email: String?,
  val version: String,
  val device: List<String>,
  val log: String?,
) {
  val isSuggestion: Boolean
    get() = type == SUGGESTION

  /** The title on one line: pasted or dictated text can break it. */
  val oneLineTitle: String
    get() = title.replace(Regex("\\s+"), " ").trim()

  /**
   * The report as the body of the email: the fields that were filled in, the version, the device,
   * and the end of the log, or a line saying that no log is included.
   */
  fun toText(): String =
    buildString {
      appendLine("Access Tech Screen Reader problem report")
      appendLine()
      appendLine("Type: $type")
      appendField("Area", area)
      appendLine("Title: $oneLineTitle")
      appendField("App", app)
      appendLine()
      appendLine("Description:")
      appendLine(description.trim())
      if (!isSuggestion) {
        val steps = steps?.trim().orEmpty()
        if (steps.isNotEmpty()) {
          appendLine()
          appendLine("Steps to reproduce:")
          appendLine(steps)
        }
      }
      appendField("Email", email, before = true)
      appendLine()
      appendLine("Version: $version")
      if (device.isNotEmpty()) {
        appendLine("Device:")
        device.forEach { appendLine("- $it") }
      }
      appendLine()
      val log = log?.takeLast(MAX_LOG).orEmpty()
      if (log.isEmpty()) {
        appendLine("Log: not included.")
      } else {
        appendLine("Log:")
        appendLine(log)
      }
    }

  private fun StringBuilder.appendField(name: String, value: String?, before: Boolean = false) {
    val text = value?.trim().orEmpty()
    if (text.isEmpty()) return
    if (before) appendLine()
    appendLine("$name: $text")
  }

  companion object {
    const val SUGGESTION = "Suggestion"
    const val DEFAULT_TYPE = "Incorrect behavior"
    const val MAX_TITLE = 200
    const val MAX_APP = 100
    const val MAX_TEXT = 10_000
    const val MAX_EMAIL = 254

    /**
     * The most of the log that a report holds: 100,000 characters, about 1,500 lines. An email
     * intent can carry about 1 MB, and a character takes two bytes of that, so a longer log would
     * fail to reach the mail app.
     */
    const val MAX_LOG = 100_000
  }
}
