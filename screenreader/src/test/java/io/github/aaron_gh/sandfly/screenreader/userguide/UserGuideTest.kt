// Modified for Access Tech Screen Reader: see NOTICE.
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

package io.github.aaron_gh.sandfly.screenreader.userguide

import android.content.Context
import io.github.aaron_gh.sandfly.screenreader.keyboard.KeyComboManager
import io.github.aaron_gh.sandfly.utils.FormFactorUtils
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UserGuideTest {

  /** The page has every chapter and the lists made from the defaults of gestures and keymaps. */
  @Test
  fun buildsTheGuideWithItsGeneratedLists() {
    val context = RuntimeEnvironment.getApplication() as Context
    FormFactorUtils.initialize(context)
    val html = UserGuide.build(context, KeyComboManager.create(context))
    // For reading the page in a browser.
    File("build/user-guide-test.html").writeText(html)
    assertTrue(html.contains("<h2 id=\"getting-started\">1 "))
    assertTrue(html.contains("<h3 id=\"appendix-gestures-sandfly\">A.1 "))
    assertTrue(html.contains("<h3 id=\"appendix-gestures-voiceover\">A.2 "))
    assertTrue(html.contains("<h3 id=\"appendix-keyboard-shortcuts-sandfly\">B.1 "))
    // The developer API is in docs/developer/api.md, not in the guide.
    assertFalse(html.contains("id=\"api-scripting\""))
    assertFalse(html.contains("id=\"api-item-files\""))
    // Gestures and shortcuts are listed with their commands.
    assertTrue(Regex("<td>[^<]+</td><td>[^<]+</td>").findAll(html).count() > 200)
  }

  /** The Help action of the Voice profiles screen opens only that section. */
  @Test
  fun buildsTheSectionOfASettingsScreen() {
    val context = RuntimeEnvironment.getApplication() as Context
    FormFactorUtils.initialize(context)
    val html = UserGuide.build(context, KeyComboManager.create(context), "speech-voice-profiles")
    assertTrue(html.contains("<h3 id=\"speech-voice-profiles\">"))
    assertTrue(html.contains("<h4 id=\"speech-add-voice-profile\">"))
    assertFalse(html.contains("id=\"speech-emoji\""))
    assertFalse(html.contains("<nav"))
    assertTrue(html.contains("href=\"?section=contents\""))
  }

  /** Only the English chapters are packaged: the developer API is a repository document. */
  @Test
  fun packagesOnlyTheEnglishGuide() {
    val context = RuntimeEnvironment.getApplication() as Context
    // A folder is listed as "name/", which is why UserGuide.languageFolders strips it too.
    val listed = context.assets.list("user-guide")!!
    assertEquals(
      "assets=${listed.toList()}",
      setOf("en"),
      listed.map { it.substringBefore('/') }.toSet(),
    )
  }

  /**
   * The guide is English only, so a phone whose language had a guide of its own gets the English
   * one. These three languages used to have their chapters packaged.
   */
  @Test
  @Config(sdk = [35], qualifiers = "in-rID")
  fun buildsTheEnglishGuideOnAnIndonesianPhone() = assertTheEnglishGuide()

  @Test
  @Config(sdk = [35], qualifiers = "nl-rNL")
  fun buildsTheEnglishGuideOnADutchPhone() = assertTheEnglishGuide()

  @Test
  @Config(sdk = [35], qualifiers = "pl-rPL")
  fun buildsTheEnglishGuideOnAPolishPhone() = assertTheEnglishGuide()

  /** The English chapters, whatever language the phone is set to, and none of the translated ones. */
  private fun assertTheEnglishGuide() {
    val context = RuntimeEnvironment.getApplication() as Context
    FormFactorUtils.initialize(context)
    val html = UserGuide.build(context, KeyComboManager.create(context))
    val diag =
      "locale=${context.resources.configuration.locales[0]} assets=${context.assets.list("user-guide")?.toList()} head=${html.take(250)}"
    assertTrue(diag, html.contains("<html lang=\"en\""))
    assertTrue(diag, html.contains("<h2 id=\"getting-started\">1 Get started</h2>"))
    assertFalse(diag, html.contains("Pierwsze kroki"))
    assertFalse(diag, html.contains("Aan de slag"))
    assertFalse(diag, html.contains("Memulai"))
  }
}
