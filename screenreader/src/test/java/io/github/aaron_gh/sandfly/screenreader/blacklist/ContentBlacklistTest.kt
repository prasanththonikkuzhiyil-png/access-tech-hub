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

package io.github.aaron_gh.sandfly.screenreader.blacklist

import android.content.Context
import android.view.accessibility.AccessibilityEvent
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.preference.PreferenceManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * An entry is added from what the item said when the Functions menu opened, not from what is focused
 * when the menu closes, since the menu takes the app's focus with it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContentBlacklistTest {

  private val context: Context = RuntimeEnvironment.getApplication()
  private val prefs = PreferenceManager.getDefaultSharedPreferences(context)

  // Every test starts and ends with an empty list, so that no test depends on another one's order.
  @Before
  fun setUp() {
    prefs.edit().clear().commit()
  }

  @After
  fun tearDown() {
    prefs.edit().clear().commit()
  }

  @Test
  fun anItemKeptWhenTheMenuOpenedIsAddedAfterItCloses() {
    val focused =
      ContentBlacklist.Focused("com.example.chat", "Double tap and hold to record", "Record")

    val entry = ContentBlacklist.add(prefs, focused, context)

    assertNotNull(entry)
    val kept = ContentBlacklist.read(prefs)
    assertEquals(1, kept.size)
    assertEquals("com.example.chat", kept[0].app)
    assertEquals("Double tap and hold to record", kept[0].match)
    assertTrue(kept[0].isHint)
  }

  @Test
  fun anItemWithNoHintIsRememberedAsItsOwnText() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Record")

    val entry = ContentBlacklist.add(prefs, focused, context)

    assertNotNull(entry)
    val kept = ContentBlacklist.read(prefs)
    assertEquals("Record", kept[0].match)
    assertFalse(kept[0].isHint)
  }

  @Test
  fun anItemThatSaidNothingAddsNothing() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, null)

    assertNull(ContentBlacklist.add(prefs, focused, context))
    assertEquals(0, ContentBlacklist.read(prefs).size)
  }

  @Test
  fun nothingFocusedAddsNothing() {
    assertNull(ContentBlacklist.add(prefs, ContentBlacklist.focusedItem(null), context))
    assertEquals(0, ContentBlacklist.read(prefs).size)
  }

  @Test
  fun whatWouldBeAddedIsTheHintWhenTheItemHasOne() {
    val focused =
      ContentBlacklist.Focused("com.example.chat", "Double tap and hold to record", "Record")

    assertEquals("Double tap and hold to record", focused.match())
    assertTrue(focused.isHint())
    assertTrue(focused.hasSomething())
  }

  @Test
  fun whatWouldBeAddedIsTheItemsOwnTextWhenItHasNoHint() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Record")

    assertEquals("Record", focused.match())
    assertFalse(focused.isHint())
    assertTrue(focused.hasSomething())
  }

  @Test
  fun anItemThatSaidNothingHasNothingToShow() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, null)

    assertNull(focused.match())
    assertFalse(focused.hasSomething())
  }

  @Test
  fun aFailedAddLeavesTheAppsThatHaveEntries() {
    assertNotNull(
      ContentBlacklist.add(
        prefs, ContentBlacklist.Focused("com.example.chat", null, "Record"), context))

    assertNull(
      ContentBlacklist.add(
        prefs, ContentBlacklist.Focused("com.example.mail", null, null), context))

    val apps = ContentBlacklist.apps(prefs)
    assertEquals(1, apps.size)
    assertEquals("com.example.chat", apps[0].first)
  }

  @Test
  fun theEntriesInMemoryAreIndexedByApp() {
    ContentBlacklist.add(prefs, ContentBlacklist.Focused("com.example.chat", null, "Record"), context)
    ContentBlacklist.add(prefs, ContentBlacklist.Focused("com.example.mail", null, "Inbox"), context)

    ContentBlacklist.load(prefs)

    assertEquals(1, ContentBlacklist.entriesFor("com.example.chat").size)
    assertEquals("Record", ContentBlacklist.entriesFor("com.example.chat")[0].match)
    assertEquals(1, ContentBlacklist.entriesFor("com.example.mail").size)
    assertTrue(ContentBlacklist.entriesFor("com.example.none").isEmpty())
  }

  @Test
  fun anEntryIsIndexedWhenItIsAdded() {
    ContentBlacklist.load(prefs)
    assertTrue(ContentBlacklist.entriesFor("com.example.chat").isEmpty())

    ContentBlacklist.add(prefs, ContentBlacklist.Focused("com.example.chat", null, "Record"), context)

    assertEquals(1, ContentBlacklist.entriesFor("com.example.chat").size)
  }

  @Test
  fun anAppWithNoEntriesDoesNotReadTheTextAtAll() {
    ContentBlacklist.load(prefs)
    var read = false

    val silenced =
      ContentBlacklist.isSilenced("com.example.none", hint = true) {
        read = true
        "Record"
      }

    assertFalse(silenced)
    // The early return is the point: an app with no entries never reaches the item's text.
    assertFalse(read)
  }

  @Test
  fun anAppWithEntriesReadsTheTextAndMatchesIt() {
    ContentBlacklist.add(prefs, ContentBlacklist.Focused("com.example.chat", null, "Record"), context)

    assertTrue(ContentBlacklist.isSilenced("com.example.chat", hint = false) { "Record" })
    assertFalse(ContentBlacklist.isSilenced("com.example.chat", hint = false) { "Something else" })
    // A hint entry says nothing about the item's own text.
    assertFalse(ContentBlacklist.isSilenced("com.example.chat", hint = true) { "Record" })
  }

  @Test
  fun pruneDropsAnEntryWithNothingToShow() {
    ContentBlacklist.write(
      prefs,
      listOf(
        ContentBlacklist.Entry(
          "item", "com.example.chat", "Chat", "Record", ContentBlacklist.MODE_EXACT, ""),
        ContentBlacklist.Entry(
          "item", "com.example.mail", "Mail", "Inbox", ContentBlacklist.MODE_EXACT, "Inbox"),
      ),
    )

    ContentBlacklist.prune(prefs)

    val kept = ContentBlacklist.read(prefs)
    assertEquals(1, kept.size)
    assertEquals("com.example.mail", kept[0].app)
  }

  @Test
  fun pruneLeavesAUsableListAsItIs() {
    ContentBlacklist.add(prefs, ContentBlacklist.Focused("com.example.chat", null, "Record"), context)
    val stored = prefs.getString(ContentBlacklist.KEY, null)

    ContentBlacklist.prune(prefs)

    assertEquals(stored, prefs.getString(ContentBlacklist.KEY, null))
  }

  @Test
  fun pruneClearsAListThatCannotBeRead() {
    prefs.edit().putString(ContentBlacklist.KEY, "not a list").commit()

    ContentBlacklist.prune(prefs)

    // The value that cannot be read is written over, not left where it was.
    assertEquals("[]", prefs.getString(ContentBlacklist.KEY, null))
    assertTrue(ContentBlacklist.read(prefs).isEmpty())
  }

  @Test
  fun anAppGoesAwayWithItsLastEntry() {
    val entry =
      ContentBlacklist.add(
        prefs, ContentBlacklist.Focused("com.example.chat", null, "Record"), context)
    assertNotNull(entry)
    assertEquals(1, ContentBlacklist.apps(prefs).size)

    ContentBlacklist.remove(prefs, entry!!)

    assertTrue(ContentBlacklist.apps(prefs).isEmpty())
  }

  /** An item with a text and a hint, the way an app publishes a button that says how it is used. */
  private fun item(app: String, text: String?, hint: String?): AccessibilityNodeInfoCompat {
    val node = AccessibilityNodeInfoCompat.obtain()
    node.packageName = app
    node.text = text
    node.hintText = hint
    return node
  }

  /** An item of the kind an app draws, with its view id when it has one. */
  private fun itemWithId(
    app: String,
    id: String?,
    text: String?,
  ): AccessibilityNodeInfoCompat {
    val node = item(app, text, null)
    node.className = "android.widget.ImageButton"
    if (id != null) {
      node.viewIdResourceName = id
    }
    return node
  }

  @Test
  fun aFocusOnAnItemIsCheckedAgainstItsEntry() {
    // Added from the item, which said the hint as its own announcement.
    ContentBlacklist.add(
      prefs,
      ContentBlacklist.Focused("com.example.chat", null, "Double tap and hold to record"),
      context,
    )
    val node = item("com.example.chat", "Record", "Double tap and hold to record")

    // A focus on the item says it, so the entry is checked there as on a content change.
    assertTrue(
      ContentBlacklist.isItemSilenced(AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED, node),
    )
    assertTrue(ContentBlacklist.isItemSilenced(AccessibilityEvent.TYPE_VIEW_FOCUSED, node))
  }

  @Test
  fun anItemEntryIsNotCheckedOnAnEventThatIsNotTheItemSpeaking() {
    ContentBlacklist.add(
      prefs,
      ContentBlacklist.Focused("com.example.chat", null, "Double tap and hold to record"),
      context,
    )
    val node = item("com.example.chat", "Record", "Double tap and hold to record")

    // Activating the item says what happened, not what the item is: it stays spoken.
    assertFalse(ContentBlacklist.isItemSilenced(AccessibilityEvent.TYPE_VIEW_CLICKED, node))
  }

  @Test
  fun anEntryForTheHintDoesNotDropTheWholeAnnouncement() {
    ContentBlacklist.add(
      prefs,
      ContentBlacklist.Focused("com.example.chat", "Double tap and hold to record", "Record"),
      context,
    )
    val node = item("com.example.chat", "Record", "Double tap and hold to record")

    assertTrue(ContentBlacklist.isHintSilenced(node))
    // The list says a hint entry drops the hint; the item still says its name and its type.
    assertFalse(
      ContentBlacklist.isItemSilenced(AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED, node),
    )
  }

  @Test
  fun anEntryAddedFromTheHintIsFoundInTheItemsOwnText() {
    // Added from the item's hint, which said the item's own text as well.
    ContentBlacklist.add(
      prefs,
      ContentBlacklist.Focused("com.example.chat", "Record", "Something else"),
      context,
    )
    val node = item("com.example.chat", "Record", "Double tap and hold to record")

    assertTrue(ContentBlacklist.isHintSilenced(node))
  }

  @Test
  fun anEntryForAnotherAppDropsNothingHere() {
    ContentBlacklist.add(
      prefs,
      ContentBlacklist.Focused("com.example.other", null, "Double tap and hold to record"),
      context,
    )
    val node = item("com.example.chat", "Record", "Double tap and hold to record")

    assertFalse(ContentBlacklist.isHintSilenced(node))
    assertFalse(
      ContentBlacklist.isItemSilenced(AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED, node),
    )
  }

  @Test
  fun oneAddWritesAnEntryForEachTickedPart() {
    val focused =
      ContentBlacklist.Focused(
        "com.example.chat",
        "Double tap and hold to record",
        "Record",
        "Double tap to activate, double tap and hold to record",
      )
    val candidates = ContentBlacklist.candidates(context, focused)
    assertEquals(3, candidates.size)

    val added =
      ContentBlacklist.addAll(prefs, focused, context, candidates.filter { it.startsTicked })

    assertEquals(2, added.size)
    val kept = ContentBlacklist.read(prefs)
    assertEquals(2, kept.size)
    assertTrue(kept.any { it.isActions })
    assertTrue(kept.any { it.isHint })
    // The name and its type are unticked to begin with, so the item keeps them.
    assertFalse(kept.any { !it.isHint && !it.isActions })
  }

  @Test
  fun nothingTickedWritesNothing() {
    val focused = ContentBlacklist.Focused("com.example.chat", "Hint", "Record")

    val added = ContentBlacklist.addAll(prefs, focused, context, emptyList())

    assertTrue(added.isEmpty())
    assertTrue(ContentBlacklist.read(prefs).isEmpty())
  }

  @Test
  fun addingTheItemAgainTakesBackTheEntryThatDroppedAllOfIt() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Record")
    // An entry of the kind that drops the item's whole announcement, as an older version saved it.
    ContentBlacklist.add(prefs, focused, context)
    assertEquals(1, ContentBlacklist.read(prefs).size)

    val again =
      ContentBlacklist.Focused(
        "com.example.chat",
        "Double tap and hold to record",
        "Record",
        "Double tap to activate, double tap and hold to record",
      )
    ContentBlacklist.addAll(
      prefs,
      again,
      context,
      ContentBlacklist.candidates(context, again).filter { it.startsTicked },
    )

    val kept = ContentBlacklist.read(prefs)
    assertFalse(kept.any { !it.isHint && !it.isActions })
  }

  @Test
  fun aWordEntryDropsTheWordWhereverItIsSaidInTheApp() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Voice note record button")
    ContentBlacklist.addWords(prefs, focused, context, listOf("record"))

    assertEquals(
      "Voice note button",
      ContentBlacklist.dropWords("com.example.chat", "Voice note record button").toString(),
    )
    // Anywhere in the app, not only on the item it was added from, and without regard to case:
    // the word is not said in this app, so "Record" in another sentence goes as well.
    assertEquals(
      "a voice note",
      ContentBlacklist.dropWords("com.example.chat", "Record a voice note").toString(),
    )
  }

  @Test
  fun aWordEntryDropsNothingInAnotherApp() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Voice note record button")
    ContentBlacklist.addWords(prefs, focused, context, listOf("record"))

    assertEquals(
      "Voice note record button",
      ContentBlacklist.dropWords("com.example.other", "Voice note record button").toString(),
    )
  }

  @Test
  fun aWordIsMatchedAsAWholeWordOnly() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Record")
    ContentBlacklist.addWords(prefs, focused, context, listOf("record"))

    // "Recording" is a different word and stays; the exact word "record" is not said.
    assertEquals(
      "Recording is not",
      ContentBlacklist.dropWords("com.example.chat", "Recording is not record").toString(),
    )
  }

  @Test
  fun everyWordTickedLeavesNothingToSay() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Record")
    ContentBlacklist.addWords(prefs, focused, context, listOf("record"))

    assertEquals("", ContentBlacklist.dropWords("com.example.chat", "Record").toString())
  }

  @Test
  fun aWordAddedFromAnItemIsDroppedOnThatItemOnly() {
    val recordButton =
      ContentBlacklist.Focused(
        "com.example.chat",
        "Double tap and hold to record",
        "Record",
        null,
        "com.example.chat:id/voice_note",
        "android.widget.ImageButton",
      )
    ContentBlacklist.addWords(prefs, recordButton, context, listOf("record", "message"))

    val theButton = itemWithId("com.example.chat", "com.example.chat:id/voice_note", "Record")
    // The item the words were added from says neither word any more.
    assertEquals(
      "",
      ContentBlacklist.dropWords("com.example.chat", "Record message", theButton).toString(),
    )
    // Another item of the same app keeps them: the same words in a chat row are still said.
    val aMessage = itemWithId("com.example.chat", "com.example.chat:id/bubble", "Message sent")
    assertEquals(
      "Message sent",
      ContentBlacklist.dropWords("com.example.chat", "Message sent", aMessage).toString(),
    )
    // With no item to compare, nothing is dropped: the words belong to one item.
    assertEquals(
      "Message sent",
      ContentBlacklist.dropWords("com.example.chat", "Message sent").toString(),
    )
  }

  @Test
  fun aWordAddedWithoutAnItemStillDropsEverywhereInTheApp() {
    // What an entry from an earlier version looks like: it has no item, so it applies to the app.
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Voice note record button")
    ContentBlacklist.addWords(prefs, focused, context, listOf("record"))

    val anyItem = itemWithId("com.example.chat", "com.example.chat:id/bubble", "Record a voice note")
    assertEquals(
      "a voice note",
      ContentBlacklist.dropWords("com.example.chat", "Record a voice note", anyItem).toString(),
    )
  }

  @Test
  fun anItemWithNoViewIdIsKnownByItsClassAndWhatItSaid() {
    val recordButton =
      ContentBlacklist.Focused(
        "com.example.chat",
        null,
        "Record",
        null,
        null,
        "android.widget.ImageButton",
      )
    ContentBlacklist.addWords(prefs, recordButton, context, listOf("record"))

    val same = itemWithId("com.example.chat", null, "Record")
    assertEquals("", ContentBlacklist.dropWords("com.example.chat", "Record", same).toString())

    // The same class saying something else is a different item, so the word stays.
    val another = itemWithId("com.example.chat", null, "Record a voice note")
    assertEquals(
      "Record a voice note",
      ContentBlacklist.dropWords("com.example.chat", "Record a voice note", another).toString(),
    )
  }

  @Test
  fun theWordsOfferedAreTheItemsOwnInOrder() {
    val focused =
      ContentBlacklist.Focused(
        "com.example.chat",
        "Double tap and hold to record",
        "Voice note record button",
        "Double tap to activate",
      )

    assertEquals(
      listOf("Voice", "note", "record", "button", "Double", "tap", "and", "hold", "to", "activate"),
      ContentBlacklist.words(focused),
    )
  }

  @Test
  fun aWordRowReadsTheWordItselfAndNeverTwice() {
    val focused =
      ContentBlacklist.Focused(
        "com.example.chat",
        "Double tap and hold to record",
        "Voice message, Button. Double",
      )

    // No punctuation around a word, and the second "Double" is not a row of its own.
    assertEquals(
      listOf("Voice", "message", "Button", "Double", "tap", "and", "hold", "to", "record"),
      ContentBlacklist.words(focused),
    )
  }

  @Test
  fun addingTheItemAgainWithOnlyWordsTakesBackTheEntryThatSilencedItsName() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Voice note record button")
    // An entry of the kind that drops the item's whole announcement, as an older version saved it.
    ContentBlacklist.add(prefs, focused, context)
    assertTrue(ContentBlacklist.read(prefs).any { it.isItem })

    // Re-added with only a word ticked: no part at all.
    ContentBlacklist.addChosen(prefs, focused, context, emptyList(), listOf("record"))

    val kept = ContentBlacklist.read(prefs)
    assertFalse(kept.any { it.isItem })
    assertTrue(kept.any { it.isWords })
    // The name is said again, with the ticked word dropped out of it.
    assertEquals(
      "Voice note button",
      ContentBlacklist.dropWords("com.example.chat", "Voice note record button").toString(),
    )
  }

  @Test
  fun addingOnlyAPartLeavesWordsAlreadyAddedFromThatItemAlone() {
    val focused =
      ContentBlacklist.Focused(
        "com.example.chat",
        "Double tap and hold to record",
        "Voice note record button",
      )
    ContentBlacklist.addWords(prefs, focused, context, listOf("record"))

    val parts = ContentBlacklist.candidates(context, focused).filter { it.startsTicked }
    assertTrue(parts.isNotEmpty())
    ContentBlacklist.addAll(prefs, focused, context, parts)

    // The dialog opens on the defaults and never shows what is already set, so adding a part cannot
    // take a word away: only what is ticked is written, and only the whole-item entry is replaced.
    val kept = ContentBlacklist.read(prefs)
    assertTrue(kept.any { it.isWords })
    assertTrue(kept.any { it.isHint })
  }

  @Test
  fun wordsThatFitInOneEntryAreAddedInOne() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Record")
    val words = (1..40).map { "word$it" }

    val added = ContentBlacklist.addChosen(prefs, focused, context, emptyList(), words)

    assertEquals(1, added.size)
    assertTrue(added[0].isWords)
    assertEquals(words.joinToString(" "), added[0].match)
  }

  @Test
  fun moreWordsThanOneEntryHoldsAreSplitAndNoneIsCut() {
    val focused = ContentBlacklist.Focused("com.example.chat", null, "Record")
    val words = (1..60).map { "word$it" }

    val added = ContentBlacklist.addChosen(prefs, focused, context, emptyList(), words)

    assertTrue(added.size > 1)
    // Every word is stored, in the order it was ticked, and each entry is under the limit.
    val stored =
      ContentBlacklist.read(prefs).filter { it.isWords }.flatMap { it.match.split(' ') }
    assertEquals(words, stored)
    for (entry in ContentBlacklist.read(prefs).filter { it.isWords }) {
      assertTrue(entry.match.length <= 400)
    }
  }
}
