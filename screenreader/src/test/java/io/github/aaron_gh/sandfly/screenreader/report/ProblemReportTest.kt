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

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProblemReportTest {
  private val bug =
    ProblemReport(
      type = "Incorrect behavior",
      area = "Speech",
      title = " Focus skips a row ",
      app = " ",
      description = "It skips.\n",
      steps = "1. Open\n2. Swipe",
      email = "",
      version = "Access Tech Screen Reader 1.1, build 790",
      device = listOf("Android 16 (API 36)"),
      log = null,
    )

  @Test
  fun theTextHasTheFilledFieldsAndLeavesTheEmptyOnesOut() {
    val text = bug.toText()
    assertTrue(text.contains("Type: Incorrect behavior"))
    assertTrue(text.contains("Area: Speech"))
    assertTrue(text.contains("Title: Focus skips a row\n"))
    assertTrue(text.contains("Description:\nIt skips.\n"))
    assertTrue(text.contains("Steps to reproduce:\n1. Open\n2. Swipe"))
    assertTrue(text.contains("Version: Access Tech Screen Reader 1.1, build 790"))
    assertTrue(text.contains("Device:\n- Android 16 (API 36)"))
    // The app and the email address are empty, so they have no line of their own.
    assertFalse(text.contains("App:"))
    assertFalse(text.contains("Email:"))
  }

  @Test
  fun aSuggestionHasNoSteps() {
    assertFalse(bug.copy(type = ProblemReport.SUGGESTION).toText().contains("Steps"))
  }

  @Test
  fun aReportWithoutALogSaysSo() {
    assertTrue(bug.toText().contains("Log: not included."))
  }

  @Test
  fun aLongLogKeepsItsEnd() {
    val log = "a".repeat(ProblemReport.MAX_LOG) + "end"
    val text = bug.copy(log = log).toText()
    assertTrue(text.endsWith("end\n"))
    assertTrue(text.contains("Log:\n"))
    // The end of the log, and not a character more than a report holds.
    assertTrue(text.length < ProblemReport.MAX_LOG + 1_000)
  }
}
