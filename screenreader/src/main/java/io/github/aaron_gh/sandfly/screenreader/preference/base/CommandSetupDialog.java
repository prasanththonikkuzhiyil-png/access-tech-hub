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
import android.content.DialogInterface;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.utils.ClipboardUtils;
import io.github.aaron_gh.sandfly.utils.material.A11yAlertDialogWrapper;

/**
 * The setup a setting needs when Android only grants its permission with adb: why the permission is
 * needed, the command itself, and a button that copies it.
 */
public final class CommandSetupDialog {

  private CommandSetupDialog() {}

  /**
   * Shows the setup for the setting titled {@code title}, explained by the string {@code message},
   * with {@code command} under the explanation and a button that copies it. The explanation and the
   * command are separate views, so that the command can be skipped on the way to the button.
   */
  public static void show(
      @NonNull Context context,
      @NonNull CharSequence title,
      @StringRes int message,
      @NonNull String command) {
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
    TextView commandView = content.findViewById(R.id.command_setup_command);
    commandView.setText(command);
    A11yAlertDialogWrapper dialog =
        builder
            .setTitle(title)
            .setView(content)
            .setNegativeButton(R.string.close_string, null)
            .setPositiveButton(R.string.action_copy_command, null)
            .create();
    dialog.show();
    Button copy = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
    if (copy != null) {
      // Copying leaves the dialog open, so that the confirmation comes from a view still on screen.
      copy.setOnClickListener(view -> copyCommand(context, view, command));
    }
  }

  /**
   * Puts {@code command} on the clipboard and says that it copied it, through {@code source} so that
   * a screen reader speaks it.
   */
  static void copyCommand(
      @NonNull Context context, @NonNull View source, @NonNull String command) {
    if (!ClipboardUtils.copyToClipboard(context, command)) {
      return;
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      // Older Android shows nothing of its own, and a screen reader reads the toast.
      Toast.makeText(context, R.string.command_copied, Toast.LENGTH_SHORT).show();
      return;
    }
    // From Android 13 the system's own confirmation does not say what was copied.
    source.announceForAccessibility(context.getString(R.string.command_copied));
  }
}
