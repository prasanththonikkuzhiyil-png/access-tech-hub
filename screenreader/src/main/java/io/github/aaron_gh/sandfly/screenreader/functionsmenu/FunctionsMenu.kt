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

package io.github.aaron_gh.sandfly.screenreader.functionsmenu

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.SandFlyService
import io.github.aaron_gh.sandfly.screenreader.blacklist.ContentBlacklist
import io.github.aaron_gh.sandfly.screenreader.compositor.SandFlyFeedbackProvider
import io.github.aaron_gh.sandfly.utils.AccessibilityNodeInfoUtils
import io.github.aaron_gh.sandfly.utils.AccessibilityServiceCompatUtils
import io.github.aaron_gh.sandfly.utils.DisplayUtils
import io.github.aaron_gh.sandfly.utils.material.A11yAlertDialogWrapper
import io.github.aaron_gh.sandfly.utils.widget.DialogUtils

/**
 * The Functions menu: text editing and clipboard commands in a dialog over any screen, opened by the
 * Open functions menu command. Every item runs the command of the same name, so each one can also be
 * put on a gesture of its own. Clear, Paste and Input are shown disabled while no text field has
 * focus; the rest work on the focused text of any screen. The bottom buttons are Input, Cancel and
 * Recognition, one under the other so that a large font makes them taller instead of cutting their
 * names. Recognition offers the commands that describe the screen or an image, and the Vision
 * folder holds the commands of the Vision group, such as Document Vision.
 *
 * The last item adds the item that was focused when the menu opened to the content blacklist for
 * its app, so that an announcement that is not wanted can be dropped without giving the command a
 * gesture of its own. It is given what the menu kept at that moment, because the menu takes the
 * app's focus and the item runs after the menu closes.
 *
 * The menu closes before it runs an item, and the command runs once focus is back on the screen
 * under it, as the editing menu does. Back closes it without running anything, and focus stays on
 * the item it was on.
 */
object FunctionsMenu {

  /**
   * One item of the menu: its title, the command it runs, whether it needs a text field, and whether
   * it acts on the item that was focused when the menu opened. The menu takes the app's focus, so an
   * item that needs the focused item is given what the menu kept when it opened, not the command.
   */
  internal class Item(
    @StringRes val title: Int,
    @StringRes val command: Int?,
    val needsTextField: Boolean = false,
    val usesMenuFocus: Boolean = false,
    /** The folder the row opens, or null when the row runs its command. */
    val folder: Folder? = null,
  )

  /** A folder of the menu, such as Vision, whose row opens the commands it holds. */
  internal enum class Folder(@StringRes val title: Int) {
    VISION(R.string.title_functions_menu_vision),
  }

  /** The three buttons at the bottom of the menu, in the order it shows them. */
  internal enum class BottomButton(
    @StringRes val title: Int,
    @StringRes val command: Int?,
    val needsTextField: Boolean,
    val opensRecognition: Boolean = false,
  ) {
    INPUT(R.string.functions_menu_input, R.string.shortcut_value_dictate, needsTextField = true),
    CANCEL(R.string.functions_menu_cancel, R.string.shortcut_value_back, needsTextField = false),

    /** Not a command of its own: it opens the chooser of the commands below. */
    RECOGNITION(
      R.string.title_functions_menu_recognition,
      command = null,
      needsTextField = false,
      opensRecognition = true,
    ),
  }

  /** The items above the bottom buttons, in the order the menu shows them. */
  internal val ITEMS =
    listOf(
      Item(R.string.shortcut_clear_text, R.string.shortcut_value_clear_text, needsTextField = true),
      Item(R.string.title_select_text, R.string.shortcut_value_select_text),
      Item(android.R.string.copy, R.string.shortcut_value_copy),
      Item(R.string.shortcut_add_to_clipboard, R.string.shortcut_value_add_to_clipboard),
      Item(android.R.string.paste, R.string.shortcut_value_paste, needsTextField = true),
      Item(R.string.title_clipboard_history, R.string.shortcut_value_clipboard_history),
      Item(R.string.title_favorites, R.string.shortcut_value_favorites),
      Item(R.string.granular_editing_title, R.string.shortcut_value_granular_editing),
      Item(R.string.title_functions_menu_vision, command = null, folder = Folder.VISION),
      Item(
        R.string.shortcut_content_blacklist_add,
        R.string.shortcut_value_content_blacklist_add,
        usesMenuFocus = true,
      ),
    )

  /** The commands the Vision folder holds, in the order it shows them. */
  internal val VISION =
    listOf(Item(R.string.title_document_vision, R.string.shortcut_value_document_vision))

  /** The commands Recognition offers, in the order the chooser shows them. */
  internal val RECOGNITION =
    listOf(
      Item(R.string.title_summarize_view, R.string.shortcut_value_screen_overview),
      Item(R.string.title_read_text_on_screen, R.string.shortcut_value_read_text_on_screen),
      Item(R.string.title_ask_about_screen, R.string.shortcut_value_ask_about_screen),
      Item(R.string.title_image_caption, R.string.shortcut_value_describe_image),
      Item(R.string.title_read_text_in_image, R.string.shortcut_value_read_text_in_image),
      Item(R.string.title_ask_about_image, R.string.shortcut_value_ask_about_image),
    )

  /**
   * How long after the menu closes a command runs, for focus to be back on the screen under it, as
   * Paste and Clear need the field focused again.
   */
  private const val COMMAND_DELAY_MS = 300L

  /** Whether an item that needs a text field can run, given whether one has focus. */
  internal fun enabled(needsTextField: Boolean, hasTextField: Boolean): Boolean =
    !needsTextField || hasTextField

  /**
   * Shows the menu over the screen in use, and returns false when it can't be shown. [node] is the
   * focused item, or the text field being typed in, which decides whether Clear, Paste and Input are
   * enabled.
   */
  @JvmStatic
  fun show(service: SandFlyService, node: AccessibilityNodeInfoCompat?): Boolean {
    val context: Context =
      DisplayUtils.getDisplayContextByWindow(
        service,
        AccessibilityServiceCompatUtils.getActiveWidow(service),
      )
    val hasTextField = node != null && AccessibilityNodeInfoUtils.isEditField(node)
    // What the focused item said and the hint it is given as it is read, for the item that adds it
    // to the content blacklist: the app's focus has gone with the menu by the time that item runs.
    val focused =
      ContentBlacklist.focusedItem(
        node,
        SandFlyFeedbackProvider.spokenHint(
          service.getCompositorFlavor(),
          service,
          service.getGlobalVariables(),
          node,
        ),
      )
    var alert: A11yAlertDialogWrapper? = null

    fun closeAndRun(command: Int) {
      alert?.dismiss()
      val value = service.getString(command)
      Handler(Looper.getMainLooper()).postDelayed({ service.performCommand(value) }, COMMAND_DELAY_MS)
    }

    val column = column(context)
    val title = heading(context, R.string.title_functions_menu)
    column.addView(title)
    for (item in ITEMS) {
      column.addView(
        row(
          context,
          item.title,
          enabled(item.needsTextField, hasTextField),
          onClick = {
            val folder = item.folder
            if (folder != null) {
              alert?.dismiss()
              showFolder(service, context, hasTextField, folder)
            } else if (item.usesMenuFocus) {
              // No wait for the focus to come back: this item needs none, and it shows the item it
              // kept with Add and Cancel, so the menu closes first to leave that dialog on its own.
              alert?.dismiss()
              service.addToContentBlacklist(focused)
            } else {
              item.command?.let { closeAndRun(it) }
            }
          },
        ),
      )
    }
    for (button in BottomButton.entries) {
      column.addView(
        row(
          context,
          button.title,
          enabled(button.needsTextField, hasTextField),
          onClick = {
            if (button.opensRecognition) {
              alert?.dismiss()
              showRecognition(service, context, hasTextField)
            } else {
              button.command?.let { closeAndRun(it) }
            }
          },
        ),
      )
    }

    alert = showDialog(context, title, column) ?: return false
    return true
  }

  /** Offers the Recognition commands over the screen in use. */
  private fun showRecognition(service: SandFlyService, context: Context, hasTextField: Boolean) {
    var alert: A11yAlertDialogWrapper? = null
    val column = column(context)
    column.addView(heading(context, R.string.title_functions_menu_recognition))
    for (item in RECOGNITION) {
      column.addView(
        row(
          context,
          item.title,
          enabled(item.needsTextField, hasTextField),
          onClick = {
            alert?.dismiss()
            val command = item.command
            if (command != null) {
              val value = service.getString(command)
              Handler(Looper.getMainLooper())
                .postDelayed({ service.performCommand(value) }, COMMAND_DELAY_MS)
            }
          },
        ),
      )
    }
    alert = showDialog(context, null, column)
  }

  /** Offers the commands of [folder] over the screen in use, as Recognition offers its own. */
  private fun showFolder(
    service: SandFlyService,
    context: Context,
    hasTextField: Boolean,
    folder: Folder,
  ) {
    var alert: A11yAlertDialogWrapper? = null
    val column = column(context)
    column.addView(heading(context, folder.title))
    for (item in itemsOf(folder)) {
      column.addView(
        row(
          context,
          item.title,
          enabled(item.needsTextField, hasTextField),
          onClick = {
            alert?.dismiss()
            val command = item.command
            if (command != null) {
              val value = service.getString(command)
              Handler(Looper.getMainLooper())
                .postDelayed({ service.performCommand(value) }, COMMAND_DELAY_MS)
            }
          },
        ),
      )
    }
    alert = showDialog(context, null, column)
  }

  /** The items of [folder], in the order it shows them. */
  private fun itemsOf(folder: Folder): List<Item> =
    when (folder) {
      Folder.VISION -> VISION
    }

  /** Shows [column] in a Material dialog over the screen in use, focusing [title] first when given. */
  private fun showDialog(
    context: Context,
    title: TextView?,
    column: LinearLayout,
  ): A11yAlertDialogWrapper? {
    val builder =
      A11yAlertDialogWrapper.materialDialogBuilder(context)
        .setView(ScrollView(context).apply { addView(column) })
        .setCancelable(true)
    val alert =
      try {
        builder.create()
      } catch (e: RuntimeException) {
        return null
      }
    DialogUtils.setWindowTypeToDialog(alert.getWindow())
    alert.show()
    if (title != null) {
      // The first focus lands on the heading, which names the menu.
      title.post {
        title.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null)
      }
    }
    return alert
  }

  private fun column(context: Context): LinearLayout =
    LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
      val padding = dp(context, 8)
      setPadding(padding, padding, padding, padding)
    }

  /** The title of the menu, a heading that is focused first and that a screen reader names. */
  private fun heading(context: Context, @StringRes text: Int): TextView =
    TextView(context).apply {
      setText(text)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
      ViewCompat.setAccessibilityHeading(this, true)
      isFocusable = true
      isFocusableInTouchMode = true
      val padding = dp(context, 8)
      setPadding(padding, padding, padding, padding)
    }

  /** One full width button of the menu, disabled when it can't run on this screen. */
  private fun row(context: Context, @StringRes title: Int, canRun: Boolean, onClick: () -> Unit) =
    Button(context).apply {
      setText(title)
      isAllCaps = false
      gravity = Gravity.START or Gravity.CENTER_VERTICAL
      minHeight = dp(context, 48)
      isEnabled = canRun
      setOnClickListener { onClick() }
    }

  private fun dp(context: Context, value: Int): Int =
    (value * context.resources.displayMetrics.density).toInt()
}
