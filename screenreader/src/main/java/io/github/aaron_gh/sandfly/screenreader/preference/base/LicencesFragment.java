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

import android.os.Bundle;
import androidx.preference.Preference;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.utils.material.A11yAlertDialogWrapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Help & feedback > Licences and credits: the licence of the app, the attribution of the projects
 * it was built from, and the licences of the libraries that ship with it. Every text is in the APK,
 * so the screen works without a connection, and each opens in a dialog that a screen reader reads.
 */
public class LicencesFragment extends SandFlyBaseFragment {
  public LicencesFragment() {
    super(R.xml.licences_preferences);
  }

  @Override
  public CharSequence getTitle() {
    return getText(R.string.title_pref_licences);
  }

  @Override
  public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
    super.onCreatePreferences(savedInstanceState, rootKey);
    row("licence_apache", R.string.title_licence_apache, "apache-2.0.txt");
    row("licence_attribution", R.string.title_licence_attribution, "attribution.txt");
    row("licence_luajava", R.string.title_licence_luajava, "luajava.txt");
    row("licence_word_lists", R.string.title_licence_word_lists, "word-lists.txt");
    row("licence_emoji_names", R.string.title_licence_emoji_names, "emoji-names.txt");
    row("licence_libkuraji", R.string.title_licence_libkuraji, "libkuraji.txt");
    row(
        "licence_spelling_dictionaries",
        R.string.title_licence_spelling_dictionaries,
        "spelling-dictionaries.txt");
  }

  /** Opens the licence file [asset] under the title [titleRes] when the row [key] is clicked. */
  private void row(String key, int titleRes, String asset) {
    Preference preference = findPreference(key);
    if (preference == null) {
      return;
    }
    preference.setOnPreferenceClickListener(
        clicked -> {
          open(titleRes, asset);
          return true;
        });
  }

  private void open(int titleRes, String asset) {
    String text = read(asset);
    A11yAlertDialogWrapper.materialDialogBuilder(requireActivity())
        .setTitle(getText(titleRes))
        .setMessage(text == null ? getText(R.string.licence_unavailable) : text)
        .setPositiveButton(android.R.string.ok, null)
        .create()
        .show();
  }

  /** The text of the licence file [name] in the app's assets, or null if it can't be read. */
  private String read(String name) {
    try (InputStream input = requireContext().getAssets().open("licences/" + name)) {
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
