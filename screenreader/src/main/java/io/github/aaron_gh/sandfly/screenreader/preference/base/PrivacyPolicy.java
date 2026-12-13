// Modified for Access Tech Screen Reader: see NOTICE.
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

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import androidx.fragment.app.FragmentActivity;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.utils.material.A11yAlertDialogWrapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * The privacy policy, read from the app's assets so that it is read with no connection, in a
 * dialog that a screen reader reads from the top. The address of the published policy is offered
 * as a second button, for a reader who would rather see it in a browser or share it.
 */
public final class PrivacyPolicy {
  private static final String ASSET = "privacy.md";

  private PrivacyPolicy() {}

  /** Shows the policy in a dialog over [activity]. */
  public static void show(FragmentActivity activity) {
    String text = read(activity);
    A11yAlertDialogWrapper.materialDialogBuilder(activity)
        .setTitle(activity.getText(R.string.title_pref_privacy_policy))
        .setMessage(text == null ? activity.getText(R.string.privacy_policy_unavailable) : text)
        .setPositiveButton(android.R.string.ok, null)
        .setNeutralButton(R.string.privacy_policy_open_in_browser, (dialog, which) -> openInBrowser(activity))
        .create()
        .show();
  }

  /** Opens the published policy in the browser, or shows its address where there is none. */
  private static void openInBrowser(Context context) {
    String url = context.getString(R.string.privacy_policy_url);
    try {
      context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    } catch (ActivityNotFoundException e) {
      // Watches often have no browser: show the address to open elsewhere.
      Toast.makeText(context, url, Toast.LENGTH_LONG).show();
    }
  }

  /** The text of the policy in the app's assets, or null if it can't be read. */
  private static String read(Context context) {
    try (InputStream input = context.getAssets().open(ASSET)) {
      ByteArrayOutputStream output = new ByteArrayOutputStream();
      byte[] buffer = new byte[8192];
      int count;
      while ((count = input.read(buffer)) > 0) {
        output.write(buffer, 0, count);
      }
      return output.toString("UTF-8");
    } catch (IOException e) {
      return null;
    }
  }
}
