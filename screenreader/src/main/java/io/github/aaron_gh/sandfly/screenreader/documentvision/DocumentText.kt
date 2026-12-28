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

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

/**
 * The text of a document that holds it already, read on the phone rather than by an AI service: a
 * text file, a web page, a word processor file, a spreadsheet, a slide show or an ebook. Nothing
 * here touches the network or the main thread, so a document whose text is already digital is read
 * exactly, at once and at no cost.
 *
 * <p>A document that holds its text as pictures, such as a scanned page or a photograph, has none,
 * and is read by [DocumentRecognition] instead.
 *
 * <p>The text is given in pages: the pages a format marks, or else blocks of about [PAGE_CHARS]
 * characters, so that the reader can go page by page through any document.
 */
object DocumentText {
  /** The most characters a page holds when the document has no pages of its own. */
  const val PAGE_CHARS = 1_200

  /** The largest file of a package that is read, which no text document comes near. */
  private const val MAX_ENTRY_BYTES = 24 * 1024 * 1024

  /** A document whose text the phone reads itself. */
  enum class Kind {
    /** A text file. */
    PLAIN,
    /** A web page or an HTML file. */
    HTML,
    /** A rich text file. */
    RTF,
    /** A Word document, .docx. */
    WORD,
    /** An OpenDocument text, .odt. */
    OPEN_DOCUMENT,
    /** An Excel workbook, .xlsx. */
    SHEET,
    /** A PowerPoint slide show, .pptx. */
    SLIDES,
    /** An ebook, .epub. */
    EPUB,
  }

  /**
   * The kind of the document named [name] of type [mimeType], or null when the phone doesn't read
   * its text, as for a PDF or a picture, whose text an AI service reads.
   */
  fun kindOf(mimeType: String?, name: String?): Kind? {
    val type = mimeType?.lowercase().orEmpty().substringBefore(';').trim()
    val extension = name?.substringAfterLast('.', "")?.lowercase().orEmpty()
    return when {
      type == "text/plain" || extension in PLAIN_EXTENSIONS -> Kind.PLAIN
      type == "text/html" || type == "application/xhtml+xml" || extension in HTML_EXTENSIONS ->
        Kind.HTML
      type == "application/rtf" || type == "text/rtf" || extension == "rtf" -> Kind.RTF
      type == WORD_TYPE || extension == "docx" -> Kind.WORD
      type == OPEN_DOCUMENT_TYPE || extension == "odt" -> Kind.OPEN_DOCUMENT
      type == SHEET_TYPE || extension == "xlsx" -> Kind.SHEET
      type == SLIDES_TYPE || extension == "pptx" -> Kind.SLIDES
      type == "application/epub+zip" || extension == "epub" -> Kind.EPUB
      else -> null
    }
  }

  /**
   * The pages of [bytes], a document of [kind]. A document with no text gives no pages, which the
   * reader says rather than showing an empty page.
   */
  fun pages(kind: Kind, bytes: ByteArray): List<String> {
    val text =
      when (kind) {
        Kind.PLAIN -> plain(bytes)
        Kind.HTML -> html(plain(bytes))
        Kind.RTF -> rtf(withoutSkippedGroups(plain(bytes)))
        Kind.WORD -> word(bytes)
        Kind.OPEN_DOCUMENT -> openDocument(bytes)
        Kind.SHEET -> sheet(bytes)
        Kind.SLIDES -> slides(bytes)
        Kind.EPUB -> epub(bytes)
      }
    return split(text)
  }

  /**
   * [text] in pages of about [max] characters, cut between blocks of text where it can be, so that
   * a page ends where a reader would pause.
   */
  fun split(text: String, max: Int = PAGE_CHARS): List<String> {
    val clean = text.replace("\r\n", "\n").replace('\r', '\n')
    val pages = mutableListOf<String>()
    val page = StringBuilder()
    fun flush() {
      val done = page.toString().trim()
      if (done.isNotEmpty()) pages.add(done)
      page.setLength(0)
    }
    for (paragraph in clean.split(Regex("\n{2,}"))) {
      val block = paragraph.trim()
      if (block.isEmpty()) continue
      if (block.length > max) {
        // One block longer than a page, such as a long line of a spreadsheet, is cut on a word.
        flush()
        var rest = block
        while (rest.length > max) {
          var cut = rest.lastIndexOf(' ', max)
          if (cut <= 0) cut = max
          pages.add(rest.substring(0, cut).trim())
          rest = rest.substring(cut).trim()
        }
        if (rest.isNotEmpty()) page.append(rest)
        continue
      }
      if (page.isNotEmpty() && page.length + 1 + block.length > max) flush()
      if (page.isNotEmpty()) page.append('\n')
      page.append(block)
    }
    flush()
    return pages
  }

  /** [bytes] read as text, honouring a byte order mark and falling back to Latin-1. */
  private fun plain(bytes: ByteArray): String {
    if (bytes.size >= 3 &&
      bytes[0] == 0xEF.toByte() &&
      bytes[1] == 0xBB.toByte() &&
      bytes[2] == 0xBF.toByte()
    ) {
      return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
    }
    if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
      return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
    }
    if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
      return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
    }
    val utf8 = String(bytes, Charsets.UTF_8)
    // U+FFFD is what UTF-8 makes of bytes that aren't UTF-8, so the file is in an older encoding.
    return if (utf8.indexOf('\uFFFD') >= 0) String(bytes, Charsets.ISO_8859_1) else utf8
  }

  /** The words of an HTML or XHTML document, a line for each paragraph, list item and row. */
  private fun html(source: String): String {
    var text = source.replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1\\s*>"), " ")
    text = text.replace(Regex("(?is)<!--.*?-->"), " ")
    text =
      text.replace(
        Regex(
          "(?i)<br\\s*/?>|</(p|div|h[1-6]|li|tr|section|article|blockquote|pre|table|ul|ol|dt|dd|figcaption)\\s*>"
        ),
        "\n",
      )
    text = text.replace(Regex("(?i)</t[dh]\\s*>"), "\t")
    text = text.replace(Regex("<[^>]*>"), "")
    return tidy(unescape(text))
  }

  /** The words of a rich text file: its control words say where paragraphs and tabs are. */
  private fun rtf(source: String): String {
    val out = StringBuilder()
    var i = 0
    while (i < source.length) {
      val character = source[i]
      if (character != '\\') {
        if (character != '{' && character != '}' && character != '\r' && character != '\n') {
          out.append(character)
        }
        i++
        continue
      }
      val next = source.getOrNull(i + 1)
      if (next == null) {
        i++
        continue
      }
      when {
        // A quoted byte, such as \'e9 for an accented letter.
        next == '\'' -> {
          val hex = source.substring(i + 2, minOf(i + 4, source.length))
          hex.toIntOrNull(16)?.let { out.append(it.toChar()) }
          i += 4
        }
        next == '\\' || next == '{' || next == '}' -> {
          out.append(next)
          i += 2
        }
        // A non-breaking space, and an optional hyphen.
        next == '~' -> {
          out.append(' ')
          i += 2
        }
        next == '_' -> {
          out.append('-')
          i += 2
        }
        next == '-' -> i += 2
        // A destination that says nothing the reader wants, such as the generator's name.
        next == '*' -> i = endOfGroup(source, i - 1)
        next.isLetter() -> {
          var end = i + 1
          while (end < source.length && source[end].isLetter()) end++
          val word = source.substring(i + 1, end)
          var after = end
          if (after < source.length && (source[after] == '-' || source[after].isDigit())) {
            while (after < source.length && (source[after].isDigit() || source[after] == '-')) after++
          }
          val parameter = source.substring(end, after).toIntOrNull()
          i = after
          // A space ends a control word and is not part of the text.
          if (i < source.length && source[i] == ' ') i++
          when (word) {
            "par", "line", "sect", "page" -> out.append('\n')
            "tab" -> out.append('\t')
            "cell", "row" -> out.append('\t')
            "u" ->
              if (parameter != null) {
                // A negative number is a Unicode code point above 32767.
                val point = if (parameter < 0) parameter + 65536 else parameter
                out.append(point.toChar())
                // The \u control word is followed by a stand-in character for older readers.
                if (i < source.length && source[i] != '\\') i++
              }
            "emdash" -> out.append('\u2014')
            "endash" -> out.append('\u2013')
            "lquote" -> out.append('\u2018')
            "rquote" -> out.append('\u2019')
            "ldblquote" -> out.append('\u201C')
            "rdblquote" -> out.append('\u201D')
            "bullet" -> out.append('\u2022')
            else -> {}
          }
        }
        else -> i += 2
      }
    }
    return tidy(out.toString())
  }

  /** [source] without the groups of a rich text file that hold nothing the reader wants. */
  private fun withoutSkippedGroups(source: String): String {
    val out = StringBuilder()
    var i = 0
    while (i < source.length) {
      if (source[i] != '{') {
        out.append(source[i])
        i++
        continue
      }
      val end = endOfGroup(source, i)
      if (isSkippedGroup(source, i, end)) {
        i = end
        continue
      }
      out.append('{')
      i++
    }
    return out.toString()
  }

  /** Whether the group from [open] to [end] holds a destination the reader doesn't want. */
  private fun isSkippedGroup(source: String, open: Int, end: Int): Boolean {
    var i = open + 1
    while (i < end && source[i].isWhitespace()) i++
    if (i >= end || source[i] != '\\') return false
    if (source.getOrNull(i + 1) == '*') return true
    var word = i + 1
    while (word < end && source[word].isLetter()) word++
    return source.substring(i + 1, word) in SKIPPED_RTF_GROUPS
  }

  /** The index just after the group that starts at [open], so that its contents are skipped. */
  private fun endOfGroup(source: String, open: Int): Int {
    if (open < 0 || open >= source.length || source[open] != '{') return open + 1
    var depth = 0
    var i = open
    while (i < source.length) {
      when (source[i]) {
        '\\' -> i++
        '{' -> depth++
        '}' -> {
          depth--
          if (depth == 0) return i + 1
        }
      }
      i++
    }
    return source.length
  }

  /** The words of a Word document, a line for each paragraph. */
  private fun word(bytes: ByteArray): String {
    val xml = entry(bytes, "word/document.xml") ?: return ""
    return xmlText(String(xml, Charsets.UTF_8), "w")
  }

  /** The words of an OpenDocument text, a line for each paragraph and heading. */
  private fun openDocument(bytes: ByteArray): String {
    val xml = entry(bytes, "content.xml") ?: return ""
    return xmlText(String(xml, Charsets.UTF_8), "text")
  }

  /** The cells of an Excel workbook, a line for each row, one sheet after another. */
  private fun sheet(bytes: ByteArray): String {
    val files = entries(bytes)
    val shared = sharedStrings(files["xl/sharedStrings.xml"])
    val sheets = files.entries.filter { SHEET_ENTRY.matches(it.key) }.sortedBy { it.key }
    val out = StringBuilder()
    for (file in sheets) {
      out.append('\n').append(named("Sheet ", file.key)).append('\n')
      val text = String(file.value, Charsets.UTF_8)
      for (row in text.split("</row>")) {
        val cells = StringBuilder()
        for (cell in CELL.findAll(row)) {
          val value = cellValue(cell.value, shared)
          if (value.isEmpty()) continue
          if (cells.isNotEmpty()) cells.append('\t')
          cells.append(value)
        }
        if (cells.isNotEmpty()) out.append(cells).append('\n')
      }
    }
    return out.toString()
  }

  /** The words of a PowerPoint slide show, one slide after another. */
  private fun slides(bytes: ByteArray): String {
    val shows = entries(bytes).entries.filter { SLIDE_ENTRY.matches(it.key) }.sortedBy { it.key }
    val out = StringBuilder()
    for (slide in shows) {
      out.append('\n').append(named("Slide ", slide.key)).append('\n')
      out.append(xmlText(String(slide.value, Charsets.UTF_8), "a")).append('\n')
    }
    return out.toString()
  }

  /** The words of an ebook, chapter by chapter, in the order its package gives them. */
  private fun epub(bytes: ByteArray): String {
    val files = entries(bytes)
    val container = files["META-INF/container.xml"]?.let { String(it, Charsets.UTF_8) }
    val packagePath = container?.let { ROOTFILE.find(it)?.groupValues?.getOrNull(1) }?.trim().orEmpty()
    val chapters = mutableListOf<String>()
    if (packagePath.isNotEmpty()) {
      val opf = files[packagePath]?.let { String(it, Charsets.UTF_8) }
      if (opf != null) {
        val base = packagePath.substringBeforeLast('/', "")
        val byId = mutableMapOf<String, String>()
        for (item in ITEM.findAll(opf)) {
          val id = item.groupValues[1]
          val href = item.groupValues[2]
          if (id.isNotEmpty() && href.isNotEmpty()) byId[id] = href
        }
        for (reference in ITEMREF.findAll(opf)) {
          val href = byId[reference.groupValues[1]] ?: continue
          files[resolve(base, href)]?.let { chapters.add(html(String(it, Charsets.UTF_8))) }
        }
      }
    }
    if (chapters.isEmpty()) {
      // A package that doesn't name its chapters in order: the files as they are named.
      for (file in files.entries.filter { CHAPTER_ENTRY.matches(it.key) }.sortedBy { it.key }) {
        chapters.add(html(String(file.value, Charsets.UTF_8)))
      }
    }
    return chapters.joinToString("\n\n")
  }

  /** The text of an OOXML or OpenDocument part, a line for each paragraph it marks. */
  private fun xmlText(xml: String, prefix: String): String {
    var text = xml.replace(Regex("(?i)</$prefix:p\\s*>"), "\n")
    text = text.replace(Regex("(?i)</$prefix:h\\s*>"), "\n")
    text = text.replace(Regex("(?i)</$prefix:tr\\s*>"), "\n")
    text = text.replace(Regex("(?i)</$prefix:tc\\s*>"), "\t")
    text = text.replace(Regex("(?i)<$prefix:tab\\s*/>"), "\t")
    text = text.replace(Regex("(?i)<$prefix:line-break\\s*/>|<$prefix:br\\s*/>"), "\n")
    text = text.replace(Regex("(?i)<$prefix:s(\\s[^>]*)?/>"), " ")
    text = text.replace(Regex("<[^>]*>"), "")
    return tidy(unescape(text))
  }

  /** The strings an Excel workbook keeps once and its cells point at. */
  private fun sharedStrings(xml: ByteArray?): List<String> {
    if (xml == null) return emptyList()
    val text = String(xml, Charsets.UTF_8)
    return text.split("</si>").map { tidy(unescape(it.replace(Regex("<[^>]*>"), ""))) }
  }

  /** The value of one cell of an Excel row, or empty when the cell is empty. */
  private fun cellValue(cell: String, shared: List<String>): String {
    val type = CELL_TYPE.find(cell)?.groupValues?.getOrNull(1).orEmpty()
    val value = VALUE.find(cell)?.groupValues?.getOrNull(1).orEmpty()
    if (value.isEmpty()) return ""
    if (type == "s") {
      val index = value.toIntOrNull() ?: return ""
      return shared.getOrNull(index).orEmpty()
    }
    return unescape(value).trim()
  }

  /** What a file of a package is shown by: "Sheet 1" for xl/worksheets/sheet1.xml. */
  private fun named(prefix: String, path: String): String =
    prefix + path.substringAfterLast('/').filter { it.isDigit() }

  /** [href] as a path in the package, which [base] is relative to. */
  private fun resolve(base: String, href: String): String {
    val parts = mutableListOf<String>()
    if (base.isNotEmpty()) parts.addAll(base.split('/'))
    for (part in href.substringBefore('#').split('/')) {
      when (part) {
        "", "." -> {}
        ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.size - 1)
        else -> parts.add(part)
      }
    }
    return parts.joinToString("/")
  }

  /** The files of a package, such as a Word document or an ebook, by path. */
  private fun entries(bytes: ByteArray): Map<String, ByteArray> {
    val files = LinkedHashMap<String, ByteArray>()
    try {
      ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
        while (true) {
          val entry = zip.nextEntry ?: break
          if (!entry.isDirectory) {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            while (out.size() < MAX_ENTRY_BYTES) {
              val read = zip.read(buffer)
              if (read <= 0) break
              out.write(buffer, 0, read)
            }
            files[entry.name] = out.toByteArray()
          }
          zip.closeEntry()
        }
      }
    } catch (e: Exception) {
      // Not a package, or a broken one: what was read before the failure is still read.
    }
    return files
  }

  /** One file of a package, or null when the package has no such file. */
  private fun entry(bytes: ByteArray, path: String): ByteArray? = entries(bytes)[path]

  /** [text] with its lines trimmed, runs of spaces made one, and empty lines made single. */
  private fun tidy(text: String): String {
    val lines =
      text.replace("\r\n", "\n").replace('\r', '\n').split('\n').map { line ->
        line.replace(Regex("[ \t\u00A0]+"), " ").trim()
      }
    val out = StringBuilder()
    var blank = true
    for (line in lines) {
      if (line.isEmpty()) {
        if (!blank) out.append('\n')
        blank = true
      } else {
        if (out.isNotEmpty() && !blank) out.append('\n')
        out.append(line)
        blank = false
      }
    }
    return out.toString().trim()
  }

  /** [text] with the character references HTML and XML files use made into characters. */
  private fun unescape(text: String): String {
    if (text.indexOf('&') < 0) return text
    var out = text
    for ((name, character) in ENTITIES) {
      out = out.replace(name, character)
    }
    out =
      Regex("&#(\\d{1,7});").replace(out) { match ->
        match.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: match.value
      }
    out =
      Regex("&#[xX]([0-9a-fA-F]{1,6});").replace(out) { match ->
        match.groupValues[1].toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: match.value
      }
    return out
  }

  private val PLAIN_EXTENSIONS = setOf("txt", "text", "log", "md", "markdown", "csv")
  private val HTML_EXTENSIONS = setOf("html", "htm", "xhtml")
  private const val WORD_TYPE =
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
  private const val OPEN_DOCUMENT_TYPE = "application/vnd.oasis.opendocument.text"
  private const val SHEET_TYPE =
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
  private const val SLIDES_TYPE =
    "application/vnd.openxmlformats-officedocument.presentationml.presentation"

  /** The destinations of a rich text file that hold nothing the reader wants. */
  private val SKIPPED_RTF_GROUPS =
    setOf(
      "fonttbl",
      "colortbl",
      "stylesheet",
      "info",
      "pict",
      "object",
      "header",
      "footer",
      "headerl",
      "headerr",
      "footerl",
      "footerr",
      "themedata",
      "datastore",
      "latentstyles",
      "listtable",
      "listoverridetable",
      "rsidtbl",
      "generator",
      "xmlnstbl",
      "filetbl",
      "revtbl",
    )

  private val ENTITIES =
    listOf(
      "&nbsp;" to " ",
      "&amp;" to "&",
      "&lt;" to "<",
      "&gt;" to ">",
      "&quot;" to "\"",
      "&apos;" to "'",
      "&ndash;" to "\u2013",
      "&mdash;" to "\u2014",
      "&lsquo;" to "\u2018",
      "&rsquo;" to "\u2019",
      "&ldquo;" to "\u201C",
      "&rdquo;" to "\u201D",
      "&hellip;" to "\u2026",
      "&bull;" to "\u2022",
    )

  private val SHEET_ENTRY = Regex("xl/worksheets/sheet\\d+\\.xml")
  private val SLIDE_ENTRY = Regex("ppt/slides/slide\\d+\\.xml")
  private val CHAPTER_ENTRY = Regex(".*\\.(xhtml|html|htm)")
  private val CELL = Regex("(?is)<c\\b[^>]*>.*?</c>|<c\\b[^>]*/>")
  private val CELL_TYPE = Regex("(?is)\\st=\"([^\"]*)\"")
  private val VALUE = Regex("(?is)<v>(.*?)</v>")
  private val ROOTFILE = Regex("(?is)full-path=\"([^\"]+)\"")
  private val ITEM = Regex("(?is)<item\\b[^>]*\\bid=\"([^\"]*)\"[^>]*\\bhref=\"([^\"]*)\"")
  private val ITEMREF = Regex("(?is)<itemref\\b[^>]*\\bidref=\"([^\"]*)\"")
}
