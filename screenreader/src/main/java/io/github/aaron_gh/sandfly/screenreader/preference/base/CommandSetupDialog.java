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

package io.github.aaron_gh.sandfly.screenreader.preference.base;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.utils.ClipboardUtils;
import io.github.aaron_gh.sandfly.utils.material.A11yAlertDialogWrapper;
import java.util.List;

/**
 * The setup a setting needs when Android only grants its permission with adb: why the permission is
 * needed, and every command that grants one, each under the name of the setting it is for, with a
 * button that copies it.
 */
public final class CommandSetupDialog {

  private CommandSetupDialog() {}

  /**
   * Shows the setup explained by the string {@code message}, and under it one block for each of
   * {@code commands}: the name of the setting, the command itself, and a button that copies the
   * command. The blocks are separate views, so that a screen reader can move past a command it does
   * not need straight to the button of the one it does.
   */
  public static void showCommands(
      @NonNull Context context,
      @StringRes int message,
      @NonNull List<AdbSetupCommands.Command> commands) {
    if (context instanceof Activity) {
      Activity activity = (Activity) context;
      // The screen can be gone by the time a grant fails.
      if (activity.isFinishing() || activity.isDestroyed()) {
        return;
      }
    }
    FragmentManager fragmentManager = null;
    if (context instanceof FragmentActivity) {
      FragmentManager supportFragmentManager =
          ((FragmentActivity) context).getSupportFragmentManager();
      // A dialog shown through the manager after the screen saved its state would throw.
      if (!supportFragmentManager.isStateSaved()) {
        fragmentManager = supportFragmentManager;
      }
    }
    A11yAlertDialogWrapper.Builder builder =
        fragmentManager != null
            ? A11yAlertDialogWrapper.materialDialogBuilder(context, fragmentManager)
            : A11yAlertDialogWrapper.materialDialogBuilder(context);
    View content =
        LayoutInflater.from(context).inflate(R.layout.dialog_command_setup, /* root= */ null);
    TextView messageView = content.findViewById(R.id.command_setup_message);
    messageView.setText(message);
    LinearLayout entries = content.findViewById(R.id.command_setup_entries);
    for (AdbSetupCommands.Command command : commands) {
      entries.addView(commandView(context, entries, command));
    }
    builder
        .setTitle(R.string.adb_setup_title)
        .setView(content)
        .setNegativeButton(R.string.close_string, null)
        .create()
        .show();
  }

  /**
   * One command of the dialog: the name of the setting it is for, the command, and a button that
   * copies it, named after the setting so that the buttons of the dialog are told apart.
   */
  private static View commandView(
      Context context, LinearLayout entries, AdbSetupCommands.Command command) {
    View entry =
        LayoutInflater.from(context)
            .inflate(R.layout.dialog_command_setup_entry, entries, /* attachToRoot= */ false);
    String label = context.getString(command.getLabel());
    TextView labelView = entry.findViewById(R.id.command_setup_entry_label);
    labelView.setText(label);
    TextView commandText = entry.findViewById(R.id.command_setup_entry_command);
    commandText.setText(command.getCommand());
    Button copy = entry.findViewById(R.id.command_setup_entry_copy);
    copy.setText(context.getString(R.string.action_copy_named_command, label));
    // Copying leaves the dialog open, so that the confirmation comes from a view still on screen,
    // and so that the next command can be copied from the same dialog.
    copy.setOnClickListener(
        view ->
            copyCommand(
                context,
                view,
                command.getCommand(),
                context.getString(R.string.command_copied_named, label)));
    return entry;
  }

  /**
   * Puts {@code command} on the clipboard and says that it copied it, through {@code source} so that
   * a screen reader speaks it.
   */
  static void copyCommand(
      @NonNull Context context, @NonNull View source, @NonNull String command) {
    copyCommand(context, source, command, context.getString(R.string.command_copied));
  }

  /** As {@link #copyCommand(Context, View, String)}, saying {@code announcement} instead. */
  static void copyCommand(
      @NonNull Context context,
      @NonNull View source,
      @NonNull String command,
      @NonNull CharSequence announcement) {
    if (!ClipboardUtils.copyToClipboard(context, command)) {
      return;
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      // Older Android shows nothing of its own, and a screen reader reads the toast.
      Toast.makeText(context, announcement, Toast.LENGTH_SHORT).show();
      return;
    }
    // From Android 13 the system's own confirmation does not say what was copied.
    source.announceForAccessibility(announcement);
  }
}
