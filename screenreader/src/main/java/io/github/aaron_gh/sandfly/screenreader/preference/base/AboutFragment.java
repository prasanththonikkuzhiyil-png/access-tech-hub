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

package io.github.aaron_gh.sandfly.screenreader.preference.base;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import androidx.preference.Preference;
import io.github.aaron_gh.sandfly.screenreader.BuildConfig;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.utils.ClipboardUtils;

/**
 * About: the app's name, version and device details, and the version history, the licences and the
 * privacy policy. The last row of the main settings screen opens it.
 */
public class AboutFragment extends SandFlyBaseFragment {
  private static final String KEY_ABOUT_VERSION = "pref_about_version";
  private static final String KEY_ABOUT_COPY_VERSION = "pref_about_copy_version";

  public AboutFragment() {
    super(R.xml.about_preferences);
  }

  @Override
  public CharSequence getTitle() {
    // The row that opens this screen is on the main settings screen, which doesn't pass its title.
    return getText(R.string.title_pref_category_about);
  }

  @Override
  public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
    super.onCreatePreferences(savedInstanceState, rootKey);

    Preference version = findPreference(KEY_ABOUT_VERSION);
    if (version != null) {
      version.setSummary(
          getString(R.string.about_version_summary, versionName(), BuildConfig.COMMIT_COUNT));
    }
    Preference copy = findPreference(KEY_ABOUT_COPY_VERSION);
    if (copy != null) {
      copy.setOnPreferenceClickListener(
          clicked -> {
            copyVersionDetails();
            return true;
          });
    }
    Preference versionHistory = findPreference(getString(R.string.pref_version_history_key));
    if (versionHistory != null) {
      versionHistory.setOnPreferenceClickListener(
          clicked -> {
            HelpLinks.start(
                requireContext(),
                new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.version_history_url))));
            return true;
          });
    }
    Preference privacyPolicy = findPreference(getString(R.string.pref_privacy_policy_key));
    if (privacyPolicy != null) {
      // The policy is in the app, so that it is read with no connection.
      privacyPolicy.setOnPreferenceClickListener(
          clicked -> {
            PrivacyPolicy.show(requireActivity());
            return true;
          });
    }
  }

  /** The app's version name, as the package manager reports it. */
  private String versionName() {
    try {
      String name =
          requireContext()
              .getPackageManager()
              .getPackageInfo(requireContext().getPackageName(), 0)
              .versionName;
      if (name != null) {
        return name;
      }
    } catch (PackageManager.NameNotFoundException e) {
      // The app is installed, so this can't happen; the build's own version answers anyway.
    }
    return BuildConfig.SANDFLY_VERSION;
  }

  /** Puts the app's version and the phone's details on the clipboard, and says that it copied. */
  private void copyVersionDetails() {
    String details =
        getString(
            R.string.about_version_details,
            getString(R.string.app_label),
            versionName(),
            BuildConfig.COMMIT_COUNT,
            Build.VERSION.RELEASE,
            Build.MANUFACTURER + " " + Build.MODEL);
    if (!ClipboardUtils.copyToClipboard(requireContext(), details)) {
      return;
    }
    // Copied, the word every other copy in the app says.
    getListView().announceForAccessibility(getString(R.string.notification_copied));
  }
}
