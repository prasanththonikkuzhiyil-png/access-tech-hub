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
import androidx.annotation.StringRes
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.notificationlist.SensitiveNotifications
import io.github.aaron_gh.sandfly.screenreader.speakerphone.SpeakerphoneSettings

/**
 * The adb commands that grant the permissions Android gives only through adb, with the name of the
 * setting each one is for, so that the commands are written in one place and the setup dialog can
 * list them together.
 *
 * A command is left out where Android has no such permission, so that the dialog never offers a
 * command that fails on the user's own device.
 */
object AdbSetupCommands {

  /** One command of the setup dialog: the setting it is for, and the command that grants it. */
  class Command(@StringRes val label: Int, val command: String)

  /** The command that grants the DUMP permission, which fixing stuck touch exploration needs. */
  @JvmStatic
  fun touchGrantCommand(context: Context): String =
    "adb shell pm grant ${context.packageName} android.permission.DUMP"

  /** The commands that work on this device, in the order the dialog lists them. */
  @JvmStatic
  fun all(context: Context): List<Command> {
    val commands =
      mutableListOf(Command(R.string.title_pref_touch, touchGrantCommand(context)))
    if (SpeakerphoneSettings.applies()) {
      commands.add(
        Command(R.string.title_pref_audio_output, SpeakerphoneSettings.grantCommand(context))
      )
    }
    if (SensitiveNotifications.applies()) {
      commands.add(
        Command(R.string.notification_category_title, SensitiveNotifications.grantCommand(context))
      )
    }
    return commands
  }
}
