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

import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.ByteArrayOutputStream

/**
 * A PDF made on the phone from the text a document holds, for the formats the online reader doesn't
 * take: a spreadsheet, a slide show, an OpenDocument text, an ebook, a web page, a rich text file or
 * a plain text file. The text is laid out a page at a time, in the same words the document has, so
 * that the recognition reads a document it knows and the page numbers the user hears are the pages
 * of the PDF.
 */
object DocumentPdf {
  /** A4 at 72 points an inch, which every reader and the service take. */
  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN = 48
  private const val TEXT_SIZE = 12f
  private const val LINE_SPACING = 1.3f

  /**
   * The pages of [text] as a PDF, or null when it can't be made. [title] names the document in its
   * properties.
   */
  fun of(text: String, title: String): ByteArray? {
    val pages = DocumentText.split(text, PAGE_CHARS)
    if (pages.isEmpty()) return null
    val document = PdfDocument()
    val paint = TextPaint().apply {
      textSize = TEXT_SIZE
      isAntiAlias = true
      color = android.graphics.Color.BLACK
    }
    try {
      var number = 1
      for (page in pages) {
        val width = PAGE_WIDTH - 2 * MARGIN
        val layout =
          StaticLayout.Builder.obtain(page, 0, page.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, LINE_SPACING)
            .setIncludePad(false)
            .build()
        // A page of text longer than the paper is carried on to the next page.
        var startLine = 0
        while (startLine < layout.lineCount) {
          val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create()
          val pdfPage = document.startPage(info)
          val canvas = pdfPage.canvas
          val top = MARGIN - layout.getLineTop(startLine)
          canvas.save()
          canvas.translate(MARGIN.toFloat(), top.toFloat())
          layout.draw(canvas)
          canvas.restore()
          document.finishPage(pdfPage)
          number++
          // The first line that doesn't fit on the page just finished.
          val bottom = MARGIN + (PAGE_HEIGHT - 2 * MARGIN)
          var line = startLine
          while (line < layout.lineCount && layout.getLineBottom(line) + top <= bottom) line++
          startLine = if (line == startLine) startLine + 1 else line
        }
      }
      val out = ByteArrayOutputStream()
      document.writeTo(out)
      return out.toByteArray()
    } catch (e: Exception) {
      return null
    } finally {
      document.close()
    }
  }

  /** The most characters a page of the PDF holds. */
  private const val PAGE_CHARS = 2_400
}
