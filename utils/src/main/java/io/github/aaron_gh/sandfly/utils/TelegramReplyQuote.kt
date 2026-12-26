/*
 * Copyright 2026 Backtalk contributors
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

package io.github.aaron_gh.sandfly.utils

import android.text.SpannableStringBuilder
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat

/**
 * The quote of the message a Telegram message replies to. Telegram and its forks expose it as a
 * child of the message, "Reply, name, text", with no class name, which a swipe lands on after the
 * message, or not when the quote is scrolled off the screen. The Go to quoted message action clicks
 * it, which shows the quoted message.
 */
object TelegramReplyQuote {
  /** The sender and text of a quote. */
  data class Quote(val name: CharSequence, val text: CharSequence)

  private val PACKAGE_PREFIXES =
    listOf(
      "org.telegram.",
      "tw.nekomimi.",
      "xyz.nextalone.nagram",
      "nekox.messenger",
      "com.exteragram.",
      "uz.unnarsx.cherrygram",
      "it.octogram.",
      "app.nicegram",
      "org.forkgram.",
    )

  @JvmStatic
  fun isTelegram(packageName: CharSequence?): Boolean {
    val name = packageName?.toString() ?: return false
    return PACKAGE_PREFIXES.any { name.startsWith(it) }
  }

  /** The reply quote among [message]'s children, which a click takes to the quoted message. */
  @JvmStatic
  fun quoteNodeOf(message: AccessibilityNodeInfoCompat): AccessibilityNodeInfoCompat? {
    if (!isTelegram(message.packageName) || !isMessage(message)) return null
    for (i in 0 until minOf(message.childCount, MAX_CHILDREN)) {
      val child = message.getChild(i) ?: continue
      if (looksLikeQuote(child)) return child
    }
    return null
  }

  /**
   * The message in [list] that [quote], a reply quote of [reply], quotes: the message whose text
   * contains the quoted text, the quoted sender's own first. Null when it isn't on the screen.
   */
  @JvmStatic
  fun quotedMessageIn(
    list: AccessibilityNodeInfoCompat,
    reply: AccessibilityNodeInfoCompat,
    quote: Quote,
  ): AccessibilityNodeInfoCompat? {
    val start = normalize(quote.text.toString().trimEnd().removeSuffix(ELLIPSIS.toString())).trim()
    if (start.isEmpty()) return null
    val messages =
      (0 until minOf(list.childCount, MAX_MESSAGES)).mapNotNull { i ->
        list.getChild(i)?.takeIf { it != reply && isMessage(it) }
      }
    val matching = messages.filter { fullText(it.text.toString(), start) != null }
    return matching.firstOrNull { it.text.toString().startsWith(quote.name) } ?: matching.firstOrNull()
  }

  /**
   * The text of a message, [messageText], from where it starts as [start], without the time it
   * was sent or received, which is its last line. Null when it doesn't contain [start].
   */
  @JvmStatic
  fun fullText(messageText: String, start: String): String? {
    val lines = messageText.split('\n')
    if (lines.size < 2) return null
    val body = normalize(lines.dropLast(1).joinToString(" "))
    val at = body.indexOf(start)
    if (at < 0) return null
    return body.substring(at).trim()
  }

  /** Telegram puts the quoted text on one line. */
  private fun normalize(text: String): String = text.replace(SPACES, " ")

  /**
   * [description] of a message with [quote] at the end, after the time it was sent or received.
   * [format] puts the name and the quoted text together, such as "replying to %1$s: %2$s".
   */
  @JvmStatic
  fun withQuote(description: CharSequence, quote: Quote, format: String, separator: CharSequence): CharSequence {
    val said = String.format(format, quote.name, quote.text)
    if (description.isEmpty()) return said
    return SpannableStringBuilder(description).append(separator).append(said)
  }

  /** "Reply, name, text" split into the name and the text; the first word is Telegram's "Reply". */
  @JvmStatic
  fun parse(description: CharSequence?): Quote? {
    val text = description?.toString() ?: return null
    val afterLabel = text.indexOf(", ")
    if (afterLabel < 0) return null
    val afterName = text.indexOf(", ", afterLabel + 2)
    if (afterName < 0) return null
    val name = text.substring(afterLabel + 2, afterName).trim()
    val quoted = text.substring(afterName + 2).trim()
    if (name.isEmpty() || quoted.isEmpty()) return null
    return Quote(name, quoted)
  }

  private fun looksLikeQuote(node: AccessibilityNodeInfoCompat): Boolean =
    isTelegram(node.packageName) &&
      node.className.isNullOrEmpty() &&
      node.isClickable &&
      node.contentDescription?.let { parse(it) } != null

  /** A message in the chat: a focusable view group with the message as its text. */
  @JvmStatic
  fun isMessage(node: AccessibilityNodeInfoCompat): Boolean =
    node.className?.toString() == "android.view.ViewGroup" &&
      node.isFocusable &&
      !node.text.isNullOrEmpty()

  private const val MAX_CHILDREN = 50
  private const val MAX_MESSAGES = 100
  private val SPACES = Regex("\\s+")
  private const val ELLIPSIS = '…'
}
