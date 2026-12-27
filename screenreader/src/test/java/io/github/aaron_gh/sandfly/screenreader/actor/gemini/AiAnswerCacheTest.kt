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

import android.content.Context
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.google.protobuf.ByteString
import io.github.aaron_gh.sandfly.gemineye.api.AccessibilityTree
import io.github.aaron_gh.sandfly.gemineye.api.NodeId
import io.github.aaron_gh.sandfly.gemineye.screenoverview.json.ChatHistoryItem
import io.github.aaron_gh.sandfly.gemineye.screenoverview.json.MessageType
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.screenqa.ScreenTree
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiAnswerCacheTest {
  private lateinit var context: Context

  private val tree =
    object : AccessibilityTree {
      override fun findNodeById(nodeId: NodeId): AccessibilityNodeInfoCompat? = null

      override fun serialize(): ByteString = ByteString.EMPTY
    }

  private fun image(bytes: Int) = ByteArray(3) { bytes.toByte() }

  /** A visible item of an app, the only difference between two of them being the app. */
  private fun node(pkg: String) =
    AccessibilityNodeInfoCompat.obtain().apply {
      packageName = pkg
      text = "Connected"
      isVisibleToUser = true
    }

  private fun history(vararg messages: String) =
    messages.map { ChatHistoryItem(it, MessageType.USER) }

  @Before
  fun setUp() {
    context = RuntimeEnvironment.getApplication()
    AiAnswerCache.clear(context)
    SharedPreferencesUtils.getSharedPreferences(context)
      .edit()
      .putBoolean(AiAnswerCache.PREF_REMEMBER, true)
      .commit()
  }

  @Test
  fun theSameContentGivesTheSameKey() {
    val first = AiAnswerCache.imageKey(context, "DESCRIPTION", "describe", null, image(1))
    val again = AiAnswerCache.imageKey(context, "DESCRIPTION", "describe", null, image(1))

    assertEquals(first, again)
  }

  @Test
  fun otherContentGivesAnotherKey() {
    val first = AiAnswerCache.imageKey(context, "DESCRIPTION", "describe", null, image(1))

    assertNotEquals(first, AiAnswerCache.imageKey(context, "DESCRIPTION", "describe", null, image(2)))
    assertNotEquals(first, AiAnswerCache.imageKey(context, "DESCRIPTION", "another", null, image(1)))
    assertNotEquals(first, AiAnswerCache.imageKey(context, "QUESTION", "describe", null, image(1)))
  }

  @Test
  fun aQuestionIsPartOfTheKey() {
    val first = AiAnswerCache.questionKey(context, tree, "Is the light on?", null)
    val other = AiAnswerCache.questionKey(context, tree, "What is on the desk?", null)

    assertNotEquals(first, other)
    assertEquals(first, AiAnswerCache.questionKey(context, tree, "Is the light on?", null))
  }

  @Test
  fun theConversationIsPartOfTheKey() {
    val first = AiAnswerCache.questionKey(context, tree, "And now?", history("What is this?"))

    assertNotEquals(first, AiAnswerCache.questionKey(context, tree, "And now?", null))
  }

  @Test
  fun theAppIsPartOfTheKeyOfADescription() {
    val first = AiAnswerCache.overviewKey(context, node("com.tailscale.ipn"))
    val other = AiAnswerCache.overviewKey(context, node("com.example.other"))

    assertNotEquals(first, other)
    assertEquals(first, AiAnswerCache.overviewKey(context, node("com.tailscale.ipn")))
  }

  @Test
  fun theAppIsPartOfTheKeyOfAQuestion() {
    val first =
      AiAnswerCache.questionKey(context, ScreenTree.fromNode(node("com.tailscale.ipn")), "What is this?", null)
    val other =
      AiAnswerCache.questionKey(context, ScreenTree.fromNode(node("com.example.other")), "What is this?", null)

    assertNotEquals(first, other)
  }

  @Test
  fun anAnswerIsRememberedInMemory() {
    val key = AiAnswerCache.imageKey(context, "DESCRIPTION", "describe", null, image(1))
    AiAnswerCache.put(context, key, "A dog on a beach.")

    assertEquals("A dog on a beach.", AiAnswerCache.get(context, key))
  }

  @Test
  fun anAnswerIsRememberedOnDiskForTheNextStart() {
    val key = AiAnswerCache.imageKey(context, "DESCRIPTION", "describe", null, image(1))
    AiAnswerCache.put(context, key, "A dog on a beach.")
    val file = File(File(context.cacheDir, AiAnswerCache.DIR), fileNames().first())

    assertEquals(true, file.isFile)
    // The memory list is dropped, as it is when the process ends; the answer is still there.
    AiAnswerCache.clearMemoryForTest()
    assertEquals("A dog on a beach.", AiAnswerCache.get(context, key))
  }

  @Test
  fun turningRememberingOffSendsEveryLook() {
    val key = AiAnswerCache.imageKey(context, "DESCRIPTION", "describe", null, image(1))
    AiAnswerCache.put(context, key, "A dog on a beach.")
    SharedPreferencesUtils.getSharedPreferences(context)
      .edit()
      .putBoolean(AiAnswerCache.PREF_REMEMBER, false)
      .commit()

    assertNull(AiAnswerCache.get(context, key))
    AiAnswerCache.put(context, key, "A cat.")
    assertNull(AiAnswerCache.get(context, key))
  }

  @Test
  fun nothingIsRememberedWhenTheAnswerIsEmpty() {
    val key = AiAnswerCache.imageKey(context, "DESCRIPTION", "describe", null, image(1))
    AiAnswerCache.put(context, key, "  ")

    assertNull(AiAnswerCache.get(context, key))
  }

  @Test
  fun clearingForgetsEverything() {
    val key = AiAnswerCache.imageKey(context, "DESCRIPTION", "describe", null, image(1))
    AiAnswerCache.put(context, key, "A dog on a beach.")

    AiAnswerCache.clear(context)

    assertNull(AiAnswerCache.get(context, key))
    assertEquals(0, fileNames().size)
  }

  private fun fileNames(): List<String> =
    File(context.cacheDir, AiAnswerCache.DIR).list()?.toList().orEmpty()
}
