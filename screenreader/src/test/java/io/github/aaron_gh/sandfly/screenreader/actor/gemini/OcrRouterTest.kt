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

package io.github.aaron_gh.sandfly.screenreader.actor.gemini

import android.graphics.Bitmap
import android.os.Looper
import io.github.aaron_gh.sandfly.screenreader.BuildConfig
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A service that runs out of credits is passed over for the next one, and is the service named when
 * none could read the image.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OcrRouterTest {
  private val context = RuntimeEnvironment.getApplication()

  private fun ranOut() = GeminiFailure(GeminiFailure.Kind.QUOTA, 402, message = "insufficient_quota")

  @Test
  fun aServiceThatRanOutIsPassedOverForTheNextOne() {
    val asked = mutableListOf<AiProvider>()
    val (text, refusal) =
      OcrRouter.firstText(listOf(AiProvider.SARVAM, AiProvider.GEMINI)) { provider ->
        asked.add(provider)
        if (provider == AiProvider.SARVAM) throw OcrRouter.Refused(ranOut())
        "Text from Gemini"
      }
    assertEquals(listOf(AiProvider.SARVAM, AiProvider.GEMINI), asked)
    assertEquals("Text from Gemini", text)
    assertNull(refusal)
  }

  @Test
  fun theRunOutIsWhatIsSaidWhenNoServiceReads() {
    val (text, refusal) =
      OcrRouter.firstText(listOf(AiProvider.SARVAM, AiProvider.GEMINI)) { provider ->
        if (provider == AiProvider.SARVAM) throw OcrRouter.Refused(ranOut())
        throw OcrRouter.Refused(GeminiFailure(GeminiFailure.Kind.NO_CONNECTION))
      }
    assertNull(text)
    assertEquals(AiProvider.SARVAM, refusal?.provider)
    val spoken = OcrRouter.message(context, refusal)
    assertTrue(spoken, spoken.contains(context.getString(R.string.ai_provider_sarvam)))
    assertFalse(spoken, spoken.contains(context.getString(R.string.ai_provider_gemini)))
  }

  @Test
  fun thePhoneReadsItWhenNoServiceIsSetUp() {
    // A key built into the app would be a service, and the phone would not be asked first.
    assumeTrue(BuildConfig.GEMINI_API_KEY.isEmpty())
    SharedPreferencesUtils.getSharedPreferences(context).edit().clear().commit()
    var fallbacks = 0
    val read = mutableListOf<String?>()
    OcrRouter.read(
      context,
      Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888),
      "en-IN",
      fallback = { report ->
        fallbacks++
        report("Text from the phone")
      },
      done = { text, refusal -> read.add(if (refusal == null) text else refusal.failure.logMessage) },
    )
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals(1, fallbacks)
    assertEquals(listOf("Text from the phone"), read)
  }

  @Test
  fun aPaymentRequiredIsAUsageLimit() {
    assertEquals(GeminiFailure.Kind.QUOTA, SarvamOcr.kindOf(402))
    assertEquals(GeminiFailure.Kind.QUOTA, SarvamOcr.kindOf(429))
    assertEquals(GeminiFailure.Kind.API_KEY, SarvamOcr.kindOf(401))
    assertEquals(GeminiFailure.Kind.BUSY, SarvamOcr.kindOf(503))
    assertEquals(GeminiFailure.Kind.OTHER, SarvamOcr.kindOf(400))
  }

  @Test
  fun aRefusalNamesItsOwnService() {
    val refusal =
      OcrRouter.Refusal(AiProvider.GEMINI, GeminiFailure(GeminiFailure.Kind.API_KEY, 403))
    val spoken = OcrRouter.message(context, refusal)
    assertTrue(spoken, spoken.contains(context.getString(R.string.ai_provider_gemini)))
    assertFalse(spoken, spoken.contains(context.getString(R.string.ai_provider_sarvam)))
  }

  @Test
  fun aFailureWithNoConnectionSaysSo() {
    val refusal =
      OcrRouter.Refusal(AiProvider.SARVAM, GeminiFailure(GeminiFailure.Kind.NO_CONNECTION))
    assertEquals(context.getString(R.string.ocr_no_connection), OcrRouter.message(context, refusal))
  }
}
