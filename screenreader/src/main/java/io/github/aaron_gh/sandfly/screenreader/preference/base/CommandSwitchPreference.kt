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

package io.github.aaron_gh.sandfly.screenreader.preference.base

import android.content.Context
import android.util.AttributeSet
import androidx.annotation.StringRes
import androidx.core.util.Consumer
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.core.view.accessibility.AccessibilityViewCommand
import androidx.preference.PreferenceViewHolder
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuiteSwitchPreference
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.shizuku.ShizukuGrants

/**
 * A switch for a setting that needs a permission granted with adb. While [command] is set, the
 * switch has a "Copy command" action that copies it to the clipboard. With [setupMessage] set, the
 * setup dialog opens when the permission can't be granted. With [grant] set, turning the switch on
 * grants the permission through Shizuku when it is running.
 */
class CommandSwitchPreference
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null) :
  AccessibilitySuiteSwitchPreference(context, attrs) {

  /** The adb command that grants the permission, or null once it is granted. */
  var command: String? = null
    set(value) {
      if (field != value) {
        field = value
        notifyChanged()
      }
    }

  /** The permission that Shizuku can grant for this setting, or null. */
  var grant: ShizukuGrants.Grant? = null

  /** Whether the switch turns back off when the permission can't be granted. */
  var needsGrant = false

  /** The explanation the setup dialog shows, or 0 when the setting has no setup dialog. */
  @StringRes var setupMessage = 0

  /** Runs after a grant through Shizuku, whether or not it worked, to update the setting. */
  var onGrantFinished: Runnable? = null

  /**
   * Runs the setting's action for the new checked state when the switch is toggled, instead of
   * granting a permission. It gets the new state and reports back whether it worked, so that the
   * switch turns back if it didn't.
   */
  fun interface Toggle {
    fun run(checked: Boolean, done: Consumer<Boolean>)
  }

  var onToggle: Toggle? = null

  override fun onClick() {
    super.onClick()
    onToggle?.let { toggle ->
      val wanted = isChecked
      toggle.run(
        wanted,
        Consumer { worked ->
          if (!worked) {
            isChecked = !wanted
            showSetupDialog()
          }
        },
      )
      return
    }
    val grant = grant ?: return
    if (!isChecked || command == null) return
    ShizukuGrants.request(context, grant) { granted ->
      if (!granted) {
        if (needsGrant) {
          isChecked = false
        }
        // Without Shizuku there is nothing to grant the permission, so say what to do instead.
        showSetupDialog()
      }
      onGrantFinished?.run()
    }
  }

  override fun onBindViewHolder(holder: PreferenceViewHolder) {
    super.onBindViewHolder(holder)
    // Rows are reused for other preferences, so every bind removes or replaces the action.
    ViewCompat.removeAccessibilityAction(holder.itemView, ACTION_COPY_COMMAND)
    val text = command ?: return
    val label = context.getString(R.string.action_copy_command)
    ViewCompat.replaceAccessibilityAction(
      holder.itemView,
      AccessibilityActionCompat(ACTION_COPY_COMMAND, label),
      label,
      AccessibilityViewCommand { _, _ ->
        CommandSetupDialog.copyCommand(context, holder.itemView, text)
        true
      },
    )
  }

  /**
   * Shows the setup dialog, if the setting has one and still needs it. The dialog lists every
   * command that grants a permission adb gives, not only this setting's, so that one visit to it
   * sets up the rest as well.
   */
  private fun showSetupDialog() {
    if (command == null) return
    val message = setupMessage
    if (message == 0) return
    CommandSetupDialog.showCommands(context, message, AdbSetupCommands.all(context))
  }

  private companion object {
    val ACTION_COPY_COMMAND = R.id.accessibility_custom_action_0
  }
}
