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


/** The pages of a document being read, one at a time. Read off the main thread. */
internal interface DocumentPages {
  /** How many pages the document has. */
  val count: Int

  /** The text of [index] when it has been read already, or null. */
  fun cached(index: Int): String?

  /** The text of [index], reading it when it hasn't been read, or null when it couldn't be. */
  fun text(index: Int): String?

  /** Releases what the document holds open. */
  fun close() {}
}

/** A document whose text was read at once, such as a Word file, a spreadsheet or an ebook. */
internal class ReadyPages(private val pages: List<String>) : DocumentPages {
  override val count: Int
    get() = pages.size

  override fun cached(index: Int): String? = pages.getOrNull(index)

  override fun text(index: Int): String? = cached(index)
}
