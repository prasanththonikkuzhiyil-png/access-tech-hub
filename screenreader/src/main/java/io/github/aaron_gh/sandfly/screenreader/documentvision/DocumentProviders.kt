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

import android.content.Context
import android.content.SharedPreferences
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiProvider

/**
 * The AI services Document Vision reads with, what each can take, and the order they are asked in.
 * Only services set up on the phone are used, and one that fails, refuses or times out is passed
 * over for the next.
 *
 * <p>The order puts first the services that read a whole document and are documented for Indian
 * languages and handwriting, then the services that read a whole document, then those that read a
 * page as a picture. A service the user chooses is asked first and the rest of the order follows it.
 */
object DocumentProviders {
  /** What a service can be sent. */
  enum class Capability {
    /** A whole document: a PDF, and for some services a Word, Office or OpenDocument file. */
    DOCUMENT,
    /** One page as a picture, which every service that reads images can do. */
    IMAGE,
  }

  /** The setting that names the service to read with, or [AUTOMATIC]. */
  const val PREF = "pref_document_vision_provider"
  const val AUTOMATIC = "auto"

  /** The services, in the order they are asked when the user hasn't chosen one. */
  private val ORDER =
    listOf(
      AiProvider.SARVAM,
      AiProvider.GEMINI,
      AiProvider.OPENROUTER,
      AiProvider.MISTRAL,
      AiProvider.OPENAI,
      AiProvider.CLAUDE,
      AiProvider.ZHIPU,
      AiProvider.KIMI,
      AiProvider.DEEPSEEK,
      AiProvider.QWEN,
      AiProvider.SILICONFLOW,
      AiProvider.GROQ,
      AiProvider.OLLAMA,
      AiProvider.OTHER,
    )

  /** The services that read a whole document, from their own documentation. */
  private val DOCUMENT =
    setOf(
      AiProvider.SARVAM,
      AiProvider.GEMINI,
      AiProvider.MISTRAL,
      AiProvider.OPENAI,
      AiProvider.CLAUDE,
      AiProvider.ZHIPU,
      AiProvider.KIMI,
      AiProvider.DEEPSEEK,
    )

  /** The service that reads Office and OpenDocument files themselves, charts and pictures included. */
  private val OFFICE_READER = AiProvider.GEMINI

  /** What [provider] can be sent. */
  fun capabilities(provider: AiProvider): Set<Capability> =
    if (provider in DOCUMENT) {
      setOf(Capability.DOCUMENT, Capability.IMAGE)
    } else {
      setOf(Capability.IMAGE)
    }

  /** Whether [provider] reads a Word, Office or OpenDocument file itself. */
  fun readsOffice(provider: AiProvider): Boolean = provider == OFFICE_READER

  /** The services set up on this phone, in the order they are asked. */
  fun configured(prefs: SharedPreferences): List<AiProvider> =
    ORDER.filter { it != AiProvider.NONE && it.isReady(prefs) }

  /** The service the user chose, or null for the automatic order. */
  fun chosen(prefs: SharedPreferences): AiProvider? =
    AiProvider.of(prefs.getString(PREF, null)?.takeIf { it != AUTOMATIC })

  fun setChosen(prefs: SharedPreferences, provider: AiProvider?) {
    prefs.edit().putString(PREF, provider?.id ?: AUTOMATIC).apply()
  }

  /**
   * The services to ask, in order: the chosen one first when it is set up, then the automatic
   * order, without repeating it.
   */
  fun candidates(prefs: SharedPreferences): List<AiProvider> {
    val configured = configured(prefs)
    val chosen = chosen(prefs)?.takeIf { it in configured } ?: return configured
    return listOf(chosen) + configured.filter { it != chosen }
  }

  /** The name of [provider] as a listener hears it, such as "Sarvam AI". */
  fun name(context: Context, provider: AiProvider?): String =
    if (provider == null) context.getString(R.string.document_vision_read_online)
    else context.getString(provider.label)

  /** The name shown for a service in the settings list. */
  fun summary(context: Context, provider: AiProvider?): String =
    if (provider == null) context.getString(R.string.document_vision_provider_automatic)
    else name(context, provider)
}
