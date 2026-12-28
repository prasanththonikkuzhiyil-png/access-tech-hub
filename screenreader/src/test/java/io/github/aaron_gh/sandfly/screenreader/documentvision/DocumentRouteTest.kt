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

/** Every document reaches the online reader: as it is, or as a PDF made on the phone. */
class DocumentRouteTest {

  @Test
  fun aPdfAndAPictureAreSentAsTheyAre() {
    assertEquals(
      DocumentRoute.Route.DIRECT,
      DocumentRoute.routeFor(null, "application/pdf", "letter.pdf"),
    )
    assertEquals(
      DocumentRoute.Route.DIRECT,
      DocumentRoute.routeFor(null, "image/jpeg", "page.jpg"),
    )
    assertEquals(
      DocumentRoute.Route.DIRECT,
      DocumentRoute.routeFor(null, null, "scan.png"),
    )
  }

  @Test
  fun aWordFileIsSentAsItself() {
    assertEquals(
      DocumentRoute.Route.WORD,
      DocumentRoute.routeFor(DocumentText.Kind.WORD, null, "report.docx"),
    )
  }

  @Test
  fun everyOtherFormatIsLaidOutAsAPdfFirst() {
    for (kind in
      listOf(
        DocumentText.Kind.PLAIN,
        DocumentText.Kind.HTML,
        DocumentText.Kind.RTF,
        DocumentText.Kind.OPEN_DOCUMENT,
        DocumentText.Kind.SHEET,
        DocumentText.Kind.SLIDES,
        DocumentText.Kind.EPUB,
      )) {
      assertEquals(kind.name, DocumentRoute.Route.CONVERTED, DocumentRoute.routeFor(kind, null, "a"))
    }
  }

  @Test
  fun theTypeSentFillsInWhatTheProviderLeftOut() {
    assertEquals("application/pdf", DocumentRoute.typeFor(null, "letter.pdf"))
    assertEquals("image/png", DocumentRoute.typeFor("", "scan.png"))
    assertEquals("text/plain", DocumentRoute.typeFor("text/plain", "notes.txt"))
  }
}
