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
import android.content.SharedPreferences
import android.view.accessibility.AccessibilityEvent
import androidx.annotation.VisibleForTesting
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.macros.Macros
import io.github.aaron_gh.sandfly.utils.AccessibilityNodeInfoUtils
import org.json.JSONArray
import org.json.JSONObject

/**
 * Speech > Content blacklist: announcements that are not made in one app, added from the item
 * itself. An entry for an item's hint drops only the hint, so the item keeps its name and its type;
 * an entry for an item's own text drops that item's announcement. Nothing here changes what takes
 * focus or what navigation moves to, so a page still scrolls and nothing can be stranded.
 */
object ContentBlacklist {

  const val KEY = "pref_content_blacklist"

  /** An entry for the item's hint: only the hint is dropped. */
  private const val KIND_HINT = "hint"

  /** An entry for the item's own text: the whole announcement is dropped. */
  private const val KIND_ITEM = "item"

  /** An entry typed by hand: it drops the hint when it matches the hint, and the announcement when
   * it matches the item's own text. */
  private const val KIND_ANY = "any"

  /** An entry for the hint an item is given as it is read, which includes the extra announcement an
   * app gives for its actions: nothing about how to use the item is said. */
  private const val KIND_ACTIONS = "actions"

  /** An entry for words that are not said anywhere in an app: each is dropped wherever it is said. */
  private const val KIND_WORDS = "words"

  /** How an entry matches: the whole text, its beginning, its end, or any part of it. */
  const val MODE_EXACT = "exact"
  const val MODE_START = "start"
  const val MODE_END = "end"
  const val MODE_CONTAINS = "contains"

  /** Runs of white space in an item's text, matched as one space. Compiled once, not per item. */
  private val WHITESPACE = Regex("\\s+")

  /** The modes, in the order they are offered. */
  @JvmField val MODES: List<String> = listOf(MODE_EXACT, MODE_START, MODE_END, MODE_CONTAINS)

  private const val MAX_ENTRIES = 500

  /** What [prune] reads for a stored list it cannot parse: not a count of anything. */
  private const val UNREADABLE = -1
  private const val MAX_TEXT = 400

  private const val TAG = "ContentBlacklist"

  /** One entry: what it matches, the app it applies in, and what the item said when it was added. */
  data class Entry(
    val kind: String,
    val app: String,
    val appName: String,
    val match: String,
    val mode: String,
    val announcement: String,
    /**
     * The view id of the item the entry was added from, when it is for that item rather than the
     * whole app, or null for an entry that applies everywhere in the app.
     */
    val itemId: String? = null,
    /**
     * The item's class name, kept for an item that gives no view id so that it is still known, or
     * null.
     */
    val itemClass: String? = null,
  ) {
    val isHint: Boolean
      get() = kind == KIND_HINT

    val isActions: Boolean
      get() = kind == KIND_ACTIONS

    val isWords: Boolean
      get() = kind == KIND_WORDS

    val isItem: Boolean
      get() = kind == KIND_ITEM

    /** Whether the entry is for the one item it was added from, rather than the whole app. */
    val isForItem: Boolean
      get() = !itemId.isNullOrEmpty() || !itemClass.isNullOrEmpty()
  }

  /**
   * One of the things that can be dropped for an item, as the dialog that adds it offers them: what
   * [label] says, and the entry that [kind], [match] and [mode] would make.
   */
  class Candidate(
    val kind: String,
    val match: String,
    val mode: String,
    val label: String,
    /** Whether the dialog shows this part ticked when it opens: what is not wanted is ticked. */
    val startsTicked: Boolean,
  )

  /**
   * The entries in memory, by app, so that an item costs a lookup by its own app rather than a look
   * at every entry. Kept in step with what is stored by [remember].
   */
  @Volatile private var entriesByApp: Map<String, List<Entry>> = emptyMap()

  /** Reads the list into memory, so that a check while speaking costs no file access. */
  @JvmStatic
  fun load(prefs: SharedPreferences) {
    remember(read(prefs))
  }

  /** Keeps [list] as the entries in memory, indexed by app. */
  private fun remember(list: List<Entry>) {
    entriesByApp = list.groupBy { it.app }
  }

  /** The entries of [app], or none. */
  @VisibleForTesting
  internal fun entriesFor(app: String): List<Entry> = entriesByApp[app].orEmpty()

  /**
   * Drops what cannot be used from the stored list, and saves the list again when it dropped
   * anything: an entry with no app or no text to match, one with nothing to show in the list, and a
   * list that cannot be read at all. Called where the list is shown, so that an app left with
   * nothing in it by an older version goes away when the screen is opened.
   */
  @JvmStatic
  fun prune(prefs: SharedPreferences) {
    val stored =
      try {
        prefs.getString(KEY, null)?.let { JSONArray(it).length() } ?: return
      } catch (t: Throwable) {
        // A list that cannot be read cannot be used, so what is stored is written over.
        UNREADABLE
      }
    val usable = read(prefs).filter { it.announcement.isNotBlank() }
    if (stored == UNREADABLE || usable.size != stored) {
      write(prefs, usable)
    }
  }

  @JvmStatic
  fun read(prefs: SharedPreferences): List<Entry> {
    val text = prefs.getString(KEY, null) ?: return emptyList()
    return try {
      val array = JSONArray(text)
      (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val app = item.optString("app")
        val match = item.optString("match")
        if (app.isEmpty() || match.isEmpty()) {
          return@mapNotNull null
        }
        Entry(
          kind = item.optString("kind", KIND_ITEM),
          app = app,
          appName = item.optString("appName", app),
          match = match,
          mode = item.optString("mode", MODE_EXACT),
          announcement = item.optString("announcement", match),
          itemId = item.optString("itemId").takeIf { it.isNotEmpty() },
          itemClass = item.optString("itemClass").takeIf { it.isNotEmpty() },
        )
      }
    } catch (t: Throwable) {
      emptyList()
    }
  }

  @JvmStatic
  fun write(prefs: SharedPreferences, list: List<Entry>) {
    val kept = list.take(MAX_ENTRIES)
    val array = JSONArray()
    kept.forEach { entry ->
      val json =
        JSONObject()
          .put("kind", entry.kind)
          .put("app", entry.app)
          .put("appName", entry.appName)
          .put("match", entry.match)
          .put("mode", entry.mode)
          .put("announcement", entry.announcement)
      entry.itemId?.let { json.put("itemId", it) }
      entry.itemClass?.let { json.put("itemClass", it) }
      array.put(json)
    }
    prefs.edit().putString(KEY, array.toString()).apply()
    remember(kept)
  }

  /** The apps with entries, each with the name to show, in the order they were added. */
  @JvmStatic
  fun apps(prefs: SharedPreferences): List<Pair<String, String>> =
    read(prefs)
      .groupBy { it.app }
      .map { (app, list) -> app to (list.firstOrNull()?.appName ?: app) }

  @JvmStatic
  fun forApp(prefs: SharedPreferences, app: String): List<Entry> = read(prefs).filter { it.app == app }

  /**
   * What the item under focus said: the app, its hint and its own text, which is all an entry needs.
   * Kept when the Functions menu opens, because the focus goes with the menu, so that the item that
   * adds an entry can work on the item that was focused rather than on what is focused afterwards.
   */
  class Focused(
    val app: String,
    val hint: String?,
    val text: String?,
    /**
     * The hint the reader gives the item as it is read, which includes the extra announcement the
     * app gives for its actions, or null when nothing is said about using it.
     */
    val spokenHint: String? = null,
    /** The item's view id, which is what an entry added from it is limited to, or null. */
    val itemId: String? = null,
    /** The item's class name, kept when it gives no view id, or null. */
    val itemClass: String? = null,
  ) {

    /** What an entry would hold: the hint when the item has one, and its own text otherwise. */
    fun match(): String? = hint?.takeIf { it.isNotEmpty() } ?: text?.takeIf { it.isNotEmpty() }

    /** Whether the item said anything an entry can hold. */
    fun hasSomething(): Boolean = !match().isNullOrEmpty()

    /** Whether an entry would drop only the hint, the item keeping its name and its type. */
    fun isHint(): Boolean = !hint.isNullOrEmpty()
  }

  /** What [node] said, or null when it says nothing that an entry can hold. */
  @JvmStatic fun focusedItem(node: AccessibilityNodeInfoCompat?): Focused? = focusedItem(node, null)

  /**
   * What [node] said, with the hint the reader gives it as it is read, or null when it says nothing
   * that an entry can hold.
   */
  @JvmStatic
  fun focusedItem(node: AccessibilityNodeInfoCompat?, spokenHint: String?): Focused? {
    if (node == null) {
      return null
    }
    val app = node.packageName?.toString() ?: return null
    return Focused(
      app,
      normalize(AccessibilityNodeInfoUtils.getHintText(node)?.toString()),
      normalize(itemText(node)),
      normalize(spokenHint),
      node.viewIdResourceName?.takeIf { it.isNotEmpty() },
      node.className?.toString()?.takeIf { it.isNotEmpty() },
    )
  }

  /**
   * What can be dropped for [focused], in the order the dialog offers it: the hint the reader gives
   * the item as it is read, which includes the extra announcement an app gives for its actions; the
   * app's own hint, when it is not that; and the item's own announcement.
   */
  @JvmStatic
  fun candidates(context: Context, focused: Focused?): List<Candidate> {
    if (focused == null) {
      return emptyList()
    }
    val list = ArrayList<Candidate>()
    val spoken = normalize(focused.spokenHint)?.take(MAX_TEXT)
    if (!spoken.isNullOrEmpty()) {
      list.add(
        Candidate(
          KIND_ACTIONS,
          spoken,
          MODE_CONTAINS,
          context.getString(R.string.content_blacklist_candidate_actions, spoken),
          /* startsTicked= */ true,
        )
      )
    }
    val hint = normalize(focused.hint)?.take(MAX_TEXT)
    if (!hint.isNullOrEmpty() && hint != spoken) {
      list.add(
        Candidate(
          KIND_HINT,
          hint,
          MODE_EXACT,
          context.getString(R.string.content_blacklist_candidate_hint, hint),
          /* startsTicked= */ true,
        )
      )
    }
    val text = normalize(focused.text)?.take(MAX_TEXT)
    if (!text.isNullOrEmpty()) {
      list.add(
        Candidate(
          KIND_ITEM,
          text,
          MODE_EXACT,
          context.getString(R.string.content_blacklist_candidate_item, text),
          /* startsTicked= */ false,
        )
      )
    }
    return list
  }

  /**
   * Adds the first thing [focused] offers, and returns what was added, or null when it has nothing
   * to remember.
   */
  @JvmStatic
  fun add(prefs: SharedPreferences, focused: Focused?, context: Context): Entry? =
    add(prefs, focused, context, candidates(context, focused).firstOrNull())

  /**
   * Adds [candidate] for the app [focused] is in, and returns what was added, or null when there is
   * nothing to remember. The entry keeps the kind and the matching the candidate carries: the hint
   * an item is given as it is read is matched as it is spoken, and a hint or an announcement of the
   * item is matched as it stands.
   */
  @JvmStatic
  fun add(
    prefs: SharedPreferences,
    focused: Focused?,
    context: Context,
    candidate: Candidate?,
  ): Entry? = addAll(prefs, focused, context, listOfNotNull(candidate)).firstOrNull()

  /**
   * Adds one entry for every part [chosen], for the app [focused] is in, in one write, and returns
   * what was added: nothing when nothing was chosen. An entry for this item that dropped its whole
   * announcement before is replaced by what was chosen, so that adding the item again is how a
   * person takes back the parts that entry dropped.
   */
  @JvmStatic
  fun addAll(
    prefs: SharedPreferences,
    focused: Focused?,
    context: Context,
    chosen: List<Candidate>,
  ): List<Entry> = addChosen(prefs, focused, context, chosen, emptyList())

  /**
   * Adds one entry for each part in [parts] and, when [words] is not empty, one entry for those
   * words, for the app [focused] is in, in one write, and returns what was added: nothing when
   * nothing was chosen. An entry for this item that dropped its whole announcement before is taken
   * away in the same write, whether the parts, the words or both were ticked, so that adding the
   * item again is how a person takes back what that entry dropped.
   */
  @JvmStatic
  fun addChosen(
    prefs: SharedPreferences,
    focused: Focused?,
    context: Context,
    parts: List<Candidate>,
    words: List<String>,
  ): List<Entry> {
    if (focused == null || focused.app.isEmpty()) {
      return emptyList()
    }
    val appName = Macros.appName(context, focused.app)
    val announcement = announcementOf(focused.hint, focused.text)
    val added = ArrayList<Entry>()
    for (candidate in parts) {
      val match = normalize(candidate.match)?.take(MAX_TEXT) ?: continue
      added.add(
        Entry(
          kind = candidate.kind,
          app = focused.app,
          appName = appName,
          match = match,
          mode = candidate.mode,
          announcement = if (candidate.kind == KIND_ACTIONS) match else announcement,
        )
      )
    }
    val keptWords = words.mapNotNull { normalize(it) }.filter { it.isNotEmpty() }.distinct()
    for (group in wordGroups(keptWords)) {
      added.add(
        Entry(
          kind = KIND_WORDS,
          app = focused.app,
          appName = appName,
          match = group,
          mode = MODE_CONTAINS,
          announcement = announcement,
          // A word added from an item is dropped on that item only. The class is kept only when
          // the item gives no view id, so that a control whose id survives a rebuild is known by
          // its id alone.
          itemId = focused.itemId,
          itemClass = if (focused.itemId.isNullOrEmpty()) focused.itemClass else null,
        )
      )
    }
    if (added.isEmpty()) {
      return emptyList()
    }
    val itemText = normalize(focused.text)
    val kept =
      read(prefs).filterNot { entry ->
        entry.app == focused.app &&
          (added.any { it.kind == entry.kind && it.match == entry.match } ||
            (entry.kind == KIND_ITEM && !itemText.isNullOrEmpty() && entry.match == itemText))
      }
    write(prefs, kept + added)
    return added
  }

  /**
   * The words of what an item says, in the order it says them and each one once, which the dialog
   * offers to tick: the item's own text, the app's hint, and the hint the reader gives it. A word is
   * returned as it reads, without the punctuation at either end.
   */
  @JvmStatic
  fun words(focused: Focused?): List<String> {
    if (focused == null) {
      return emptyList()
    }
    // One row per word, read as the word itself: the punctuation around a word is not part of it,
    // and a word the item says more than once is offered once, spelled as it was said first.
    val words = LinkedHashMap<String, String>()
    for (part in listOf(focused.text, focused.hint, focused.spokenHint)) {
      val normalized = normalize(part) ?: continue
      for (word in normalized.split(' ')) {
        val display = word.trim { !it.isLetterOrDigit() }
        if (display.isEmpty()) {
          continue
        }
        words.putIfAbsent(bare(display), display)
      }
    }
    return words.values.toList()
  }

  /**
   * Adds an entry for [words], which are not said anywhere in the app [focused] is in, and returns
   * it, or null when there is nothing to add.
   */
  @JvmStatic
  fun addWords(
    prefs: SharedPreferences,
    focused: Focused?,
    context: Context,
    words: List<String>,
  ): Entry? = addChosen(prefs, focused, context, emptyList(), words).firstOrNull()

  /**
   * [text] without the words that are not said for [node]: each is dropped wherever it appears in
   * what is about to be said, matched as a whole word and without regard to case. Empty when every
   * word of [text] is one of them.
   */
  @JvmStatic
  fun dropWords(app: String?, text: CharSequence?): CharSequence = dropWords(app, text, null)

  /**
   * [text] without the words that are not said for [node]. A word added from an item is dropped on
   * that item only, so the entry is applied when [node] is the item it was added from; an entry
   * from an earlier version has no item and is dropped anywhere in the app, as it was before.
   */
  @JvmStatic
  fun dropWords(
    app: String?,
    text: CharSequence?,
    node: AccessibilityNodeInfoCompat?,
  ): CharSequence {
    val said = text ?: return ""
    if (app.isNullOrEmpty() || said.isEmpty()) {
      return said
    }
    val appEntries = entriesByApp[app] ?: return said
    val words = HashSet<String>()
    // A word of an item other than this one that this text says: kept to say why it is still said.
    var leftForAnotherItem: Entry? = null
    for (entry in appEntries) {
      if (entry.kind != KIND_WORDS) {
        continue
      }
      if (!isTheEntrysItem(entry, node)) {
        if (leftForAnotherItem == null && saysAnyWord(entry, said)) {
          leftForAnotherItem = entry
        }
        continue
      }
      for (word in entry.match.split(' ')) {
        val stripped = bare(word)
        if (stripped.isNotEmpty()) {
          words.add(stripped)
        }
      }
    }
    if (leftForAnotherItem != null) {
      // A problem report shows why a word added on one item is still said on another one.
      LogUtils.d(
        TAG,
        "A word entry for another item still applies to this text: app=%s, the entry's item=%s,"
            + " this item=%s, words=%s",
        app,
        leftForAnotherItem.itemId ?: leftForAnotherItem.itemClass ?: "none",
        itemIdentity(node),
        leftForAnotherItem.match,
      )
    }
    if (words.isEmpty()) {
      return said
    }
    val kept = ArrayList<String>()
    for (token in said.toString().split(' ')) {
      if (token.isEmpty() || bare(token) in words) {
        continue
      }
      kept.add(token)
    }
    return kept.joinToString(" ")
  }

  /**
   * Whether [node] is the item [entry] was added from. An entry with no item applies to every item
   * of its app, as every entry did before a word was limited to the item it came from.
   */
  private fun isTheEntrysItem(entry: Entry, node: AccessibilityNodeInfoCompat?): Boolean {
    if (!entry.isForItem) {
      return true
    }
    if (node == null) {
      return false
    }
    if (!entry.itemId.isNullOrEmpty()) {
      return entry.itemId == node.viewIdResourceName
    }
    // No view id: the item is known by its class and by what it said when the entry was added.
    val said =
      announcementOf(
        normalize(AccessibilityNodeInfoUtils.getHintText(node)?.toString()),
        normalize(itemText(node)),
      )
    return entry.itemClass == node.className?.toString() &&
      normalize(said) == normalize(entry.announcement)
  }

  /** Whether [text] says any of the words of [entry]. */
  private fun saysAnyWord(entry: Entry, text: CharSequence): Boolean {
    val tokens = text.toString().split(' ').map { bare(it) }.toHashSet()
    return entry.match.split(' ').any { bare(it).isNotEmpty() && bare(it) in tokens }
  }

  /** What [node] is, for a log line: its view id, else its class, else nothing. */
  private fun itemIdentity(node: AccessibilityNodeInfoCompat?): String =
    node?.viewIdResourceName?.takeIf { it.isNotEmpty() }
      ?: node?.className?.toString()?.takeIf { it.isNotEmpty() }
      ?: "none"

  /**
   * [words] in as many groups as they need, each joined into one entry's text under [MAX_TEXT]
   * characters. A word is never cut: one longer than that is a group of its own, so that nothing
   * ticked is dropped without being stored.
   */
  private fun wordGroups(words: List<String>): List<String> {
    val groups = ArrayList<String>()
    val group = StringBuilder()
    for (word in words) {
      if (group.isNotEmpty() && group.length + 1 + word.length > MAX_TEXT) {
        groups.add(group.toString())
        group.setLength(0)
      }
      if (group.isNotEmpty()) {
        group.append(' ')
      }
      group.append(word)
    }
    if (group.isNotEmpty()) {
      groups.add(group.toString())
    }
    return groups
  }

  /** [word] without the punctuation around it, lowercased, so that one word can be compared to it. */
  private fun bare(word: String): String = word.trim { !it.isLetterOrDigit() }.lowercase()

  /**
   * Adds an entry typed by hand for [app], with [mode], and returns it, or null when [text] is
   * blank. A typed entry drops the hint when it matches the item's hint, and the item's own
   * announcement when it matches the item's text.
   */
  @JvmStatic
  fun addTyped(
    prefs: SharedPreferences,
    app: String,
    appName: String,
    text: String,
    mode: String,
  ): Entry? {
    val match = normalize(text)?.take(MAX_TEXT) ?: return null
    if (app.isEmpty()) {
      return null
    }
    val entry = Entry(KIND_ANY, app, appName, match, mode, match)
    write(
      prefs,
      read(prefs)
        .filterNot { it.app == app && it.kind == KIND_ANY && it.match == match && it.mode == mode } +
        entry,
    )
    return entry
  }

  @JvmStatic
  fun remove(prefs: SharedPreferences, entry: Entry) {
    write(prefs, read(prefs).filterNot { it == entry })
  }

  @JvmStatic
  fun removeAll(prefs: SharedPreferences, app: String) {
    write(prefs, read(prefs).filterNot { it.app == app })
  }

  /**
   * Whether this item's hint is not to be said in its app. An entry is matched against the hint as
   * well as against the item's own text, so that an entry added from either part of what the item
   * says is found wherever that part is read.
   */
  @JvmStatic
  fun isHintSilenced(node: AccessibilityNodeInfoCompat?): Boolean {
    if (node == null) {
      return false
    }
    val app = node.packageName?.toString() ?: return false
    return isSilenced(
      app,
      /* hint= */ true,
      { AccessibilityNodeInfoUtils.getHintText(node)?.toString() },
      { itemText(node) },
    )
  }

  /**
   * Whether this item's own announcement is not to be made in its app. An entry is matched against
   * the item's own text as well as against its hint, so that an entry added from either part of what
   * the item says drops the announcement that part is in.
   */
  @JvmStatic
  fun isItemSilenced(node: AccessibilityNodeInfoCompat?): Boolean {
    if (node == null) {
      return false
    }
    val app = node.packageName?.toString() ?: return false
    return isSilenced(
      app,
      /* hint= */ false,
      { itemText(node) },
      { AccessibilityNodeInfoUtils.getHintText(node)?.toString() },
    )
  }

  /**
   * Whether the item an event is about is one whose own announcement is dropped: a focus on it, or
   * the content change, selection or announcement it sends by itself changing. A script rule stays
   * on the three it was checked on; only the content blacklist covers a focus.
   */
  @JvmStatic
  fun isItemSilenced(event: Int, node: AccessibilityNodeInfoCompat?): Boolean =
    saysTheItemItself(event) && isItemSilenced(node)

  /** Whether [event] is one whose feedback says the item itself. */
  @JvmStatic
  fun saysTheItemItself(event: Int): Boolean =
    event == AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED ||
      event == AccessibilityEvent.TYPE_VIEW_FOCUSED ||
      event == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
      event == AccessibilityEvent.TYPE_VIEW_SELECTED ||
      event == AccessibilityEvent.TYPE_ANNOUNCEMENT

  /**
   * Whether the extra announcement an app gives for an item's actions, assembled as [text], is not
   * to be said in its app: an entry of kind hint or any that matches it, as the app's own hint is
   * matched.
   */
  @JvmStatic
  fun isActionsHintSilenced(node: AccessibilityNodeInfoCompat?, text: CharSequence?): Boolean {
    if (node == null) {
      return false
    }
    val app = node.packageName?.toString() ?: return false
    return isSilenced(app, /* hint= */ true) { text?.toString() }
  }

  /**
   * Whether the hint [text] the reader gives an item as it is read is not to be said in its app: an
   * entry for that hint, matched against it as it is spoken.
   */
  @JvmStatic
  fun isSpokenHintSilenced(node: AccessibilityNodeInfoCompat?, text: CharSequence?): Boolean {
    if (node == null) {
      return false
    }
    val app = node.packageName?.toString() ?: return false
    return isSilencedByKind(app, KIND_ACTIONS) { text?.toString() }
  }

  /** Whether [text] is not to be said in [app], for an entry of [kind]. */
  private fun isSilencedByKind(app: String, kind: String, text: () -> String?): Boolean {
    val appEntries = entriesByApp[app] ?: return false
    val normalized = normalize(text()) ?: return false
    return appEntries.any { it.kind == kind && matches(it.mode, it.match, normalized) }
  }

  /**
   * Whether [text], an item's hint or its own text, is not to be said in [app]. The app's entries
   * are looked at first, so an app with no entries costs a lookup and nothing else: [text] is not
   * read from the item and not normalized.
   */
  @VisibleForTesting
  internal fun isSilenced(app: String, hint: Boolean, text: () -> String?): Boolean =
    isSilenced(app, hint, text, { null })

  /**
   * Whether [text] or [alsoText] is not to be said in [app], for an entry of the kind [hint] names:
   * the hint of an item or its own text. An entry is matched against both, so that what an entry was
   * added from is found wherever the item says it.
   */
  @VisibleForTesting
  internal fun isSilenced(
    app: String,
    hint: Boolean,
    text: () -> String?,
    alsoText: () -> String?,
  ): Boolean {
    val appEntries = entriesByApp[app] ?: return false
    return listOf(text, alsoText).any { candidate ->
      val normalized = normalize(candidate()) ?: return@any false
      appEntries.any { entry ->
        val kindMatches =
          if (hint) {
            entry.kind == KIND_HINT || entry.kind == KIND_ANY
          } else {
            entry.kind == KIND_ITEM || entry.kind == KIND_ANY
          }
        kindMatches && matches(entry.mode, entry.match, normalized)
      }
    }
  }

  /** Whether [text] matches the stored text [stored] the way [mode] says. */
  private fun matches(mode: String, stored: String, text: String): Boolean =
    when (mode) {
      MODE_START -> text.startsWith(stored, ignoreCase = true)
      MODE_END -> text.endsWith(stored, ignoreCase = true)
      MODE_CONTAINS -> text.contains(stored, ignoreCase = true)
      else -> text.equals(stored, ignoreCase = true)
    }

  /** The item's own text, or its content description when it has none. */
  private fun itemText(node: AccessibilityNodeInfoCompat): String? {
    val text = node.text?.toString()?.takeIf { it.isNotBlank() }
    if (text != null) {
      return text
    }
    return node.contentDescription?.toString()?.takeIf { it.isNotBlank() }
  }

  /** What the item said when it was added, kept so that the entry is recognised in the list. */
  private fun announcementOf(hint: String?, text: String?): String {
    val parts = ArrayList<String>()
    val label = text
    if (!label.isNullOrEmpty()) {
      parts.add(label)
    }
    if (!hint.isNullOrEmpty() && hint != text) {
      parts.add(hint)
    }
    return parts.joinToString(". ").take(MAX_TEXT)
  }

  private fun normalize(text: String?): String? {
    val trimmed = text?.trim() ?: return null
    if (trimmed.isEmpty()) {
      return null
    }
    return trimmed.replace(WHITESPACE, " ")
  }
}
