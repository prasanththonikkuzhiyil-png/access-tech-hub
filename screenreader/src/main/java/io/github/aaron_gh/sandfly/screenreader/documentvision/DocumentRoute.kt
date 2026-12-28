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

/**
 * How a document reaches the online reader. Sarvam's Document AI Parse takes a PDF, a scan or a
 * photo, and a Word file: those go as they are. Every other format is turned into a PDF on the
 * phone first, from the text it holds, so that the same recognition reads it and nothing is lost to
 * a format the service doesn't take.
 */
object DocumentRoute {
  /** What is sent to the service. */
  enum class Route {
    /** The file itself: a PDF, a picture or a Word document. */
    DIRECT,
    /** A Word file, and a PDF made from it when the service won't take the file itself. */
    WORD,
    /** A PDF made on the phone from the text the document holds. */
    CONVERTED,
  }

  /**
   * The route for a document of type [mimeType] named [name]. [kind] is the format whose text the
   * phone can read, or null for a PDF or a picture.
   */
  fun routeFor(kind: DocumentText.Kind?, mimeType: String?, name: String?): Route {
    val type = mimeType?.lowercase().orEmpty().substringBefore(';').trim()
    val extension = name?.substringAfterLast('.', "")?.lowercase().orEmpty()
    return when {
      kind == DocumentText.Kind.WORD -> Route.WORD
      kind != null -> Route.CONVERTED
      type == "application/pdf" || extension == "pdf" -> Route.DIRECT
      type.startsWith("image/") -> Route.DIRECT
      extension in setOf("jpg", "jpeg", "png", "tif", "tiff", "webp", "heic", "bmp") -> Route.DIRECT
      // Anything else the phone can't name is sent as it is and read as a document or a picture.
      else -> Route.DIRECT
    }
  }

  /** The type sent for a file of [mimeType] named [name], when the provider leaves the type out. */
  fun typeFor(mimeType: String?, name: String?): String {
    val type = mimeType?.lowercase().orEmpty().substringBefore(';').trim()
    if (type.isNotEmpty() && type != "application/octet-stream") return type
    return when (name?.substringAfterLast('.', "")?.lowercase().orEmpty()) {
      "pdf" -> "application/pdf"
      "png" -> "image/png"
      "tif", "tiff" -> "image/tiff"
      "jpg", "jpeg" -> "image/jpeg"
      "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
      else -> "image/jpeg"
    }
  }
}
