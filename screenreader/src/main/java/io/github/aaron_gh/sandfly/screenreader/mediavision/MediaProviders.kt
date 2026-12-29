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

package io.github.aaron_gh.sandfly.screenreader.mediavision

import android.content.SharedPreferences
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiProvider
import io.github.aaron_gh.sandfly.screenreader.documentvision.DocumentProviders

/**
 * Which of the AI services set up on the phone can read what Media Vision is given, and the order
 * they are asked in: the user's own choice first, then the order Document Vision already uses, so
 * that a phone set up for documents needs nothing new.
 *
 * <p>Every service is used for what its own documentation says it takes. A service that takes
 * nothing of the kind is passed over, and when none of the set-up services takes it the screen says
 * so rather than failing.
 */
object MediaProviders {
  /** What a service can be sent. */
  enum class Capability {
    /** A picture, to describe what it shows. */
    IMAGE,
    /** A video, to describe what it shows and what it says. */
    VIDEO,
    /** Sound, to transcribe word for word. */
    AUDIO,
  }

  /** The services that take a video itself, from their documentation: Gemini alone, today. */
  private val VIDEO = setOf(AiProvider.GEMINI)

  /**
   * The services that transcribe sound, from their documentation: Sarvam's speech-to-text, Gemini's
   * inline audio, and the OpenAI-compatible transcription endpoint that OpenAI and Groq take.
   * Mistral documents transcription too, but its model name is not verified here yet, so a Mistral
   * key is passed over rather than sent a request that would fail.
   */
  private val AUDIO =
    setOf(AiProvider.SARVAM, AiProvider.GEMINI, AiProvider.OPENAI, AiProvider.GROQ)

  /** The services that describe a picture: every service Document Vision can send a page to. */
  private val IMAGE =
    AiProvider.entries.filter { DocumentProviders.Capability.IMAGE in DocumentProviders.capabilities(it) }.toSet()

  /** Whether [provider] can be sent [capability]. */
  @JvmStatic
  fun handles(provider: AiProvider, capability: Capability): Boolean =
    when (capability) {
      Capability.IMAGE -> provider in IMAGE
      Capability.VIDEO -> provider in VIDEO
      Capability.AUDIO -> provider in AUDIO
    }

  /**
   * The services to ask for [capability], in order: those set up on this phone that take it, the
   * user's chosen one first. Empty when none of them takes it.
   */
  @JvmStatic
  fun candidates(prefs: SharedPreferences, capability: Capability): List<AiProvider> =
    DocumentProviders.candidates(prefs).filter { handles(it, capability) }

  /** Whether any service set up on this phone takes [capability]. */
  @JvmStatic
  fun anyCandidate(prefs: SharedPreferences, capability: Capability): Boolean =
    candidates(prefs, capability).isNotEmpty()
}
