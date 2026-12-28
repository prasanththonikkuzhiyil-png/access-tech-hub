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

import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What each AI service can be sent, and which one reads a whole Office file. */
class DocumentProvidersTest {

  @Test
  fun aServiceThatReadsAWholeDocumentCanAlsoReadAPage() {
    assertEquals(
      setOf(DocumentProviders.Capability.DOCUMENT, DocumentProviders.Capability.IMAGE),
      DocumentProviders.capabilities(AiProvider.SARVAM),
    )
    assertEquals(
      setOf(DocumentProviders.Capability.DOCUMENT, DocumentProviders.Capability.IMAGE),
      DocumentProviders.capabilities(AiProvider.OPENAI),
    )
  }

  @Test
  fun aServiceThatReadsOnlyPicturesIsGivenAPageAtATime() {
    assertEquals(
      setOf(DocumentProviders.Capability.IMAGE),
      DocumentProviders.capabilities(AiProvider.GROQ),
    )
    assertEquals(
      setOf(DocumentProviders.Capability.IMAGE),
      DocumentProviders.capabilities(AiProvider.OLLAMA),
    )
  }

  @Test
  fun onlyGeminiReadsOfficeFilesThemselves() {
    assertTrue(DocumentProviders.readsOffice(AiProvider.GEMINI))
    assertFalse(DocumentProviders.readsOffice(AiProvider.SARVAM))
    assertFalse(DocumentProviders.readsOffice(AiProvider.OPENAI))
  }

  @Test
  fun noServiceIsSentNothing() {
    for (provider in AiProvider.entries) {
      assertTrue(provider.id, DocumentProviders.capabilities(provider).isNotEmpty())
    }
  }
}
