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

import org.junit.Assert.assertEquals
import org.junit.Test

/** A service's answer comes back as the pages of the document, whichever service gave it. */
class DocumentAnswerTest {

  @Test
  fun sarvamGivesThePagesOfItsDocuments() {
    val json =
      "{\"job_id\":\"j\",\"status\":\"completed\",\"documents\":[" +
        "{\"pages\":[{\"content\":\"One\"},{\"content\":\"Two\"}]}," +
        "{\"content\":\"Three\"}]}"
    assertEquals(listOf("One", "Two", "Three"), DocumentAnswer.pagesOfSarvam(json))
  }

  @Test
  fun aDocumentWithoutPagesIsCutAtItsFormFeeds() {
    val json = "{\"documents\":[{\"content\":\"One\\u000CTwo\"}]}"
    assertEquals(listOf("One", "Two"), DocumentAnswer.pagesOfSarvam(json))
  }

  @Test
  fun aMarkdownResultIsReadToo() {
    val json = "{\"documents\":[{\"markdown\":\"# Title\\n\\nWords\"}]}"
    assertEquals(listOf("# Title\n\nWords"), DocumentAnswer.pagesOfSarvam(json))
  }

  @Test
  fun aResultThatIsNotJsonGivesNoPages() {
    assertEquals(emptyList<String>(), DocumentAnswer.pagesOfSarvam("not json"))
  }

  @Test
  fun aPageWithNoWordsIsLeftOut() {
    val json = "{\"documents\":[{\"pages\":[{\"content\":\"One\"},{\"content\":\"  \"}]}]}"
    assertEquals(listOf("One"), DocumentAnswer.pagesOfSarvam(json))
  }

  @Test
  fun geminiGivesThePagesItMarks() {
    val answer = "--- Page 1 ---\nFirst page\n--- Page 2 ---\nSecond page"
    assertEquals(listOf("First page", "Second page"), DocumentAnswer.pagesOfGemini(answer))
  }

  @Test
  fun anAnswerWithoutPageMarksIsOnePage() {
    assertEquals(listOf("All of it"), DocumentAnswer.pagesOfGemini("All of it"))
  }
}
