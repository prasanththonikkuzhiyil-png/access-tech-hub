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

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A document that holds its text is read on the phone, exactly, and given in pages. */
class DocumentTextTest {

  @Test
  fun kindIsKnownByTypeAndName() {
    assertEquals(DocumentText.Kind.PLAIN, DocumentText.kindOf(null, "notes.txt"))
    assertEquals(DocumentText.Kind.PLAIN, DocumentText.kindOf("text/plain", null))
    assertEquals(
      DocumentText.Kind.WORD,
      DocumentText.kindOf(
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        null,
      ),
    )
    assertEquals(DocumentText.Kind.EPUB, DocumentText.kindOf(null, "book.epub"))
    assertEquals(DocumentText.Kind.SHEET, DocumentText.kindOf(null, "budget.xlsx"))
    // A PDF and a picture hold pictures of their text, which an AI service reads.
    assertNull(DocumentText.kindOf("application/pdf", "letter.pdf"))
    assertNull(DocumentText.kindOf("image/jpeg", "page.jpg"))
  }

  @Test
  fun textIsCutIntoPagesBetweenBlocks() {
    val text = "a".repeat(1_500) + "\n\n" + "b".repeat(300)
    val pages = DocumentText.split(text, 1_000)
    assertEquals(2, pages.size)
    assertEquals(1_000, pages[0].length)
    assertTrue(pages[1].startsWith("a"))
    assertTrue(pages[1].endsWith("b"))
  }

  @Test
  fun shortBlocksAreKeptTogetherUntilThePageIsFull() {
    val block = "x".repeat(400)
    val pages = DocumentText.split("$block\n\n$block\n\n$block", 1_000)
    assertEquals(2, pages.size)
    assertEquals(801, pages[0].length)
    assertEquals(400, pages[1].length)
  }

  @Test
  fun aWordDocumentGivesItsParagraphs() {
    val bytes =
      zip(
        "word/document.xml" to
          "<w:document><w:body><w:p><w:r><w:t>Hello</w:t></w:r>" +
          "<w:r><w:t xml:space=\"preserve\"> world</w:t></w:r></w:p>" +
          "<w:p><w:r><w:t>Second paragraph</w:t></w:r></w:p></w:body></w:document>"
      )
    assertEquals(listOf("Hello world\nSecond paragraph"), DocumentText.pages(DocumentText.Kind.WORD, bytes))
  }

  @Test
  fun anHtmlDocumentGivesItsWords() {
    val bytes =
      "<html><body><h1>Title</h1><p>One &amp; two</p><ul><li>Item</li></ul></body></html>"
        .toByteArray()
    assertEquals(
      listOf("Title\nOne & two\nItem"),
      DocumentText.pages(DocumentText.Kind.HTML, bytes),
    )
  }

  @Test
  fun aRichTextFileGivesItsParagraphsWithoutItsTables() {
    val bytes = "{\\rtf1\\ansi{\\fonttbl\\f0 Arial;}\\f0 Hello\\par World}".toByteArray()
    assertEquals(listOf("Hello\nWorld"), DocumentText.pages(DocumentText.Kind.RTF, bytes))
  }

  @Test
  fun aWorkbookGivesItsRowsWithItsSharedStrings() {
    val bytes =
      zip(
        "xl/sharedStrings.xml" to
          "<sst><si><t>Name</t></si><si><t>Age</t></si><si><t>Asha</t></si></sst>",
        "xl/worksheets/sheet1.xml" to
          "<worksheet><sheetData><row r=\"1\"><c r=\"A1\" t=\"s\"><v>0</v></c>" +
          "<c r=\"B1\" t=\"s\"><v>1</v></c></row><row r=\"2\"><c r=\"A2\" t=\"s\"><v>2</v></c>" +
          "<c r=\"B2\"><v>30</v></c></row></sheetData></worksheet>",
      )
    assertEquals(
      listOf("Sheet 1\nName\tAge\nAsha\t30"),
      DocumentText.pages(DocumentText.Kind.SHEET, bytes),
    )
  }

  @Test
  fun anEbookFollowsTheOrderOfItsSpine() {
    val bytes =
      zip(
        "META-INF/container.xml" to
          "<container><rootfiles><rootfile full-path=\"OEBPS/content.opf\"/></rootfiles></container>",
        "OEBPS/content.opf" to
          "<package><manifest><item id=\"c1\" href=\"one.xhtml\"/>" +
          "<item id=\"c2\" href=\"two.xhtml\"/></manifest>" +
          "<spine><itemref idref=\"c2\"/><itemref idref=\"c1\"/></spine></package>",
        "OEBPS/one.xhtml" to "<html><body><p>First</p></body></html>",
        "OEBPS/two.xhtml" to "<html><body><p>Second</p></body></html>",
      )
    assertEquals(listOf("Second\nFirst"), DocumentText.pages(DocumentText.Kind.EPUB, bytes))
  }

  @Test
  fun aSlideShowGivesItsSlidesInOrder() {
    val bytes =
      zip(
        "ppt/slides/slide1.xml" to
          "<p:sld><p:cSld><a:p><a:r><a:t>Hello</a:t></a:r></a:p></p:cSld></p:sld>",
        "ppt/slides/slide2.xml" to
          "<p:sld><p:cSld><a:p><a:r><a:t>Second</a:t></a:r></a:p></p:cSld></p:sld>",
      )
    assertEquals(
      listOf("Slide 1\nHello\nSlide 2\nSecond"),
      DocumentText.pages(DocumentText.Kind.SLIDES, bytes),
    )
  }

  @Test
  fun anOpenDocumentTextGivesItsParagraphsAndHeadings() {
    val bytes =
      zip(
        "content.xml" to
          "<office:document-content><text:p>One</text:p><text:h>Heading</text:h>" +
          "<text:p>Two</text:p></office:document-content>"
      )
    assertEquals(
      listOf("One\nHeading\nTwo"),
      DocumentText.pages(DocumentText.Kind.OPEN_DOCUMENT, bytes),
    )
  }

  @Test
  fun aPackageWithoutItsFileGivesNoText() {
    assertEquals(emptyList<String>(), DocumentText.pages(DocumentText.Kind.WORD, zip()))
  }

  private fun zip(vararg files: Pair<String, String>): ByteArray {
    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
      for ((name, text) in files) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(text.toByteArray())
        zip.closeEntry()
      }
    }
    return out.toByteArray()
  }
}
