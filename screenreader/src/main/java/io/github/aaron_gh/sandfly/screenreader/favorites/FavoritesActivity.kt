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

package io.github.aaron_gh.sandfly.screenreader.favorites

import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.clipboard.ClipboardHistoryOverlay
import io.github.aaron_gh.sandfly.screenreader.notificationlist.NotificationReplyActivity.Companion.keepButtonCase
import io.github.aaron_gh.sandfly.utils.Favorites
import io.github.aaron_gh.sandfly.utils.widget.KeyboardSafeEditText

/**
 * The dialog that types a favorite, opened from the Favorites window while its window is closed:
 * Add saves a new favorite, and Edit changes the one it was opened for. The window shows again when
 * the dialog closes, with focus on the favorite's row. Leaving the dialog for another screen
 * discards the change, and the window doesn't show again.
 */
class FavoritesActivity : AppCompatActivity() {

  private var dialog: AlertDialog? = null

  // Whether the activity ended as the user chose, rather than by leaving for another screen.
  private var ended = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    showEditor(intent.getStringExtra(EXTRA_TEXT))
  }

  /** Shows the dialog for the favorite [original], or for a new one when it is null. */
  private fun showEditor(original: String?) {
    val field =
      KeyboardSafeEditText(this).apply {
        setText(original.orEmpty())
        inputType =
          InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        // Long texts scroll in the field, so that the buttons stay on the screen.
        maxLines = MAX_LINES
        setSelection(text?.length ?: 0)
      }
    val editor =
      AlertDialog.Builder(this)
        .setTitle(if (original == null) R.string.favorites_add_title else R.string.notification_edit)
        .setView(field)
        .setPositiveButton(R.string.granular_editing_save) { _, _ ->
          val edited = field.text?.toString().orEmpty()
          if (original == null) {
            Favorites.add(this, edited)
          } else {
            Favorites.replace(this, original, edited)
          }
          end(edited.take(Favorites.MAX_LENGTH))
        }
        .setNegativeButton(android.R.string.cancel) { _, _ -> end(original) }
        .setOnCancelListener { end(original) }
        .setOnDismissListener { if (!ended && !isChangingConfigurations) end(original) }
        .show()
    editor.keepButtonCase()
    editor.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
    // A favorite can't be blank.
    val save = editor.getButton(AlertDialog.BUTTON_POSITIVE)
    save?.isEnabled = !original.isNullOrBlank()
    field.addTextChangedListener(
      object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

        override fun afterTextChanged(s: Editable?) {
          save?.isEnabled = !s.isNullOrBlank()
        }
      }
    )
    field.requestFocus()
    dialog = editor
  }

  override fun onStop() {
    super.onStop()
    // The dialog is left for another screen.
    if (!ended && !isChangingConfigurations) {
      ended = true
      ClipboardHistoryOverlay.forgetSuspended()
      dialog?.dismiss()
      finish()
    }
  }

  override fun onDestroy() {
    dialog?.setOnDismissListener(null)
    dialog?.dismiss()
    dialog = null
    super.onDestroy()
  }

  /** Closes the activity and shows the Favorites window again, with focus on [focusText]. */
  private fun end(focusText: String?) {
    if (ended) return
    ended = true
    finish()
    ClipboardHistoryOverlay.resume(focusText)
  }

  companion object {
    /** The favorite to edit, which a new one leaves out. */
    const val EXTRA_TEXT = "text"
    private const val MAX_LINES = 12
  }
}
