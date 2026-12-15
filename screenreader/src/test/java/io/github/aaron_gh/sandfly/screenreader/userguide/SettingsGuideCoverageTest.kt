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
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * Every settings screen a user can open has a Help action, and the section that action opens names
 * the screen as the screen names itself.
 *
 * The name of a screen is the title of the row that opens it, in a preference XML. Its section is
 * the one [SettingsGuideSections] maps its fragment to. A screen with no mapping has no Help, and a
 * section that never uses the row's words sends a user looking for something the guide calls
 * something else.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsGuideCoverageTest {

  /**
   * Rows whose words differ from the section they open, with a word the guide uses for the same
   * screen instead.
   */
  private val knownNameGaps =
    mapOf(
      // The row says Recent apps (Overview); the section is The Access Tech Screen Reader overview.
      "Recent apps (Overview)" to "overview",
      // The row says Shizuku and root; the section is titled Shizuku.
      "Shizuku and root" to "shizuku",
    )

  /**
   * Screens whose Help opens a section chosen at runtime rather than by the map, such as the app
   * gestures screen opened from Keyboard shortcuts.
   */
  private val runtimeSections = setOf("Keyboard shortcuts in apps")

  /** A row of a preference XML that opens a screen, with the words the row shows. */
  private class Screen(val xml: String, val fragment: String, val title: String)

  @Test
  fun everySettingsScreenHasASectionThatNamesIt() {
    val context = RuntimeEnvironment.getApplication() as Context
    val sections = guideSections()
    assertTrue("no headings were read from the English guide", sections.isNotEmpty())

    val names = preferenceXmlNames()
    val found = screens(context, names)
    val rows = found.screens
    assertTrue(
      "looked for preference XML in ${preferenceXmlDirs().joinToString()}, found ${names.size} files, " +
        "${found.inBuild} of them in this build, and ${rows.size} rows that open a screen",
      rows.size > 50,
    )

    val withoutHelp = mutableListOf<String>()
    val wrongName = mutableListOf<String>()
    for (screen in rows) {
      if (screen.title in runtimeSections) continue
      if (screen.title.contains("%")) continue
      val name = "${screen.xml}: ${screen.fragment.substringAfterLast('.')} \"${screen.title}\""
      val anchor = SettingsGuideSections.SECTIONS[screen.fragment]
      if (anchor == null) {
        withoutHelp += name
        continue
      }
      val section = sections[anchor]
      if (section == null) {
        withoutHelp += "$name opens $anchor, which no heading has"
        continue
      }
      val text = normalise(section)
      val expected = knownNameGaps[screen.title] ?: normalise(screen.title)
      if (expected !in text) wrongName += "$name opens $anchor, which does not use those words"
    }
    assertEquals(emptyList<String>(), withoutHelp)
    assertEquals(emptyList<String>(), wrongName)
  }

  /** The rows that open a screen, and how many of the files were in this build. */
  private class Found(val screens: List<Screen>, val inBuild: Int)

  /** The screens that a row of a preference XML opens, in the order of the XML files. */
  private fun screens(context: Context, names: List<String>): Found {
    val android = "http://schemas.android.com/apk/res/android"
    val screens = mutableListOf<Screen>()
    var inBuild = 0
    for (name in names) {
      // A file of another build, such as the watch build, is not in this one's resources.
      val id =
        context.resources.getIdentifier(name, "xml", null)
          .takeIf { it != 0 } ?: context.resources.getIdentifier(name, "xml", context.packageName)
      if (id == 0) continue
      inBuild++
      val parser = context.resources.getXml(id)
      try {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
          if (parser.eventType != XmlPullParser.START_TAG) continue
          // android:fragment is in the android namespace, so a null namespace does not find it.
          val fragment = parser.getAttributeValue(android, "fragment") ?: continue
          val title = parser.getAttributeResourceValue(android, "title", 0)
          if (title == 0) continue
          screens += Screen(name, fragment, context.getString(title))
        }
      } finally {
        parser.close()
      }
    }
    return Found(screens, inBuild)
  }

  /** The names of the preference XML files of this module, from the res folders of its sources. */
  private fun preferenceXmlNames(): List<String> =
    preferenceXmlDirs()
      .flatMap { dir -> dir.listFiles { file -> file.name.endsWith(".xml") }.orEmpty().map { it.nameWithoutExtension } }
      .distinct()
      .sorted()

  /**
   * The res/xml folders of this module's sources, whether the test runs in the module's folder or in
   * the folder of the whole project.
   */
  private fun preferenceXmlDirs(): List<File> =
    listOf(File("."), File("screenreader"))
      .map { module -> File(module, "src") }
      .filter { it.isDirectory }
      .flatMap { src -> src.listFiles().orEmpty().toList() }
      .map { sourceSet -> File(sourceSet, "res/xml") }
      .filter { it.isDirectory }

  /** The text of each heading of the English guide and the headings under it, by heading ID. */
  private fun guideSections(): Map<String, String> {
    val root = File("../docs").takeIf { it.isDirectory } ?: File("docs")
    val folder = File(root, "user-guide/en")
    val lines = mutableMapOf<String, List<String>>()
    val headings = mutableListOf<Heading>()
    for (file in folder.listFiles { file -> file.name.endsWith(".md") }.orEmpty().sortedBy { it.name }) {
      val text = file.readText().lines()
      lines[file.name] = text
      for ((index, line) in text.withIndex()) {
        val match = HEADING.find(line) ?: continue
        headings += Heading(match.groupValues[2], file.name, index, match.groupValues[1].length)
      }
    }
    val sections = mutableMapOf<String, String>()
    for ((position, heading) in headings.withIndex()) {
      var end = lines[heading.file]!!.size
      for (other in headings.subList(position + 1, headings.size)) {
        if (other.file == heading.file && other.level <= heading.level) {
          end = other.index
          break
        }
      }
      sections[heading.id] = lines[heading.file]!!.subList(heading.index, end).joinToString("\n")
    }
    return sections
  }

  private class Heading(val id: String, val file: String, val index: Int, val level: Int)

  private fun normalise(text: String): String =
    text
      .replace("\\", "")
      .replace('\u2019', '\'')
      .replace('\u201c', '"')
      .replace('\u201d', '"')
      .replace(Regex("\\s+"), " ")
      .trim()
      .lowercase()

  private companion object {
    private val HEADING = Regex("""^(#{2,6})\s+.*?\{#([A-Za-z0-9_-]+)\}\s*$""")
  }
}
