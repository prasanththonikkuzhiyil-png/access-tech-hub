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

import io.github.aaron_gh.sandfly.screenreader.R

/**
 * The commands of the Vision group, in the order a Vision folder lists them. They are ordinary
 * commands, each one also assignable on its own to a gesture, a key or a menu; the folder is only a
 * convenience that can be added to a menu when the user wants the whole set together.
 */
object VisionCommands {
  /** The commands' action values, as the commands themselves are named. */
  val values: List<String>
    get() = listOf("DOCUMENT_VISION", "MEDIA_VISION")

  /** The titles of [values], in the same order, for a folder built from them. */
  val titles: List<Int>
    get() = listOf(R.string.title_document_vision, R.string.title_media_vision)
}
