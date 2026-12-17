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

package io.github.aaron_gh.sandfly.screenreader.preference

import android.content.Context
import io.github.aaron_gh.sandfly.screenreader.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/** Checks the shape of the Gestures screen: its folders, and the gestures inside them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GestureFoldersTest {

  private val context: Context = RuntimeEnvironment.getApplication()

  /** An element of the screen's XML: its name, its title and how deep it is. */
  private class Node(val name: String, val title: String?, val depth: Int)

  private fun nodes(): List<Node> {
    val android = "http://schemas.android.com/apk/res/android"
    val nodes = ArrayList<Node>()
    var depth = 0
    context.resources.getXml(R.xml.gesture_preferences).use { parser ->
      while (parser.next() != XmlPullParser.END_DOCUMENT) {
        when (parser.eventType) {
          XmlPullParser.START_TAG -> {
            val title = parser.getAttributeResourceValue(android, "title", 0)
            nodes +=
              Node(
                parser.name,
                if (title == 0) null else context.getString(title),
                depth,
              )
            depth++
          }
          XmlPullParser.END_TAG -> depth--
        }
      }
    }
    return nodes
  }

  @Test
  fun everyGestureIsStillOnTheScreen() {
    assertEquals(472, nodes().count { it.name.endsWith(".GestureListPreference") })
  }

  @Test
  fun theScreenIsGestureToolsThenTheShapeFolders() {
    assertEquals(
      listOf(
        "Gesture tools",
        "1 finger",
        "2 fingers",
        "3 fingers",
        "4 fingers",
        "Edges",
        "Corners",
        "Tap, then swipe",
        "Back tap",
        "Fingerprint gestures",
        "Shake",
      ),
      nodes().filter { it.depth == 1 && it.name.endsWith("PreferenceScreen") }.map { it.title },
    )
  }

  @Test
  fun gestureToolsHoldsTheSevenRows() {
    val all = nodes()
    val tools = all.indexOfFirst { it.depth == 1 && it.title == "Gesture tools" }
    assertTrue(tools >= 0)
    assertEquals(
      listOf(
        "Perform gesture",
        "Practice gestures",
        "Gesture trainer",
        "Gesture layout",
        "Reset gesture settings",
        "Export to file",
        "Import from file",
      ),
      all.drop(tools + 1).takeWhile { it.depth > 1 }.filter { it.depth == 2 }.map { it.title },
    )
  }

  @Test
  fun aFolderWithSeveralGroupsOpensOntoHeadings() {
    val all = nodes()
    val folder = all.indexOfFirst { it.depth == 1 && it.title == "1 finger" }
    assertTrue(folder >= 0)
    val inside = all.drop(folder + 1).takeWhile { it.depth > 1 }.filter { it.depth == 2 }
    assertEquals(18, inside.size)
    assertTrue(inside.all { it.name.endsWith(".AccessibilitySuitePreferenceCategory") })
    assertEquals("Swipes and taps", inside.first().title)
  }

  @Test
  fun aFolderWithOneGroupOpensOntoItsRows() {
    val all = nodes()
    val folder = all.indexOfFirst { it.depth == 1 && it.title == "3 fingers" }
    assertTrue(folder >= 0)
    val inside = all.drop(folder + 1).takeWhile { it.depth > 1 }.filter { it.depth == 2 }
    assertEquals(13, inside.size)
    assertTrue(inside.all { it.name.endsWith(".GestureListPreference") })
  }
}
