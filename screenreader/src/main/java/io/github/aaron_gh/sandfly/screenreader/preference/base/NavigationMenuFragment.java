/*
 * Copyright (C) 2020 The Android Open Source Project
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
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.preference.search.SettingsSearch;

/**
 * Panel holding a set of navigation menu preferences, in the categories of navigation options, each
 * a folder that opens onto its options.
 */
public class NavigationMenuFragment extends SandFlyBaseFragment {

  // The key of the folder of navigation options that was opened, focused again on return from it.
  private @Nullable String openedFolder;

  // Prevents from runtime exception that will occur in some cases during state restore if the
  // no-argument constructor is not available.
  public NavigationMenuFragment() {
    super(R.xml.navigation_menu_preferences);
  }

  /** A folder says the name of its category in the app bar, not the name of the screen. */
  @Override
  public CharSequence getTitle() {
    Bundle args = getArguments();
    CharSequence folderTitle =
        args == null ? null : args.getCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE);
    return folderTitle != null
        ? folderTitle
        : getText(R.string.title_pref_category_navigation_menu);
  }

  /**
   * Opens the options of {@code pref}, a folder of one category, and remembers the folder, so that
   * Back from it leaves focus on the folder rather than at the top of the screen.
   */
  @Override
  public boolean onPreferenceStartScreen(PreferenceFragmentCompat caller, PreferenceScreen pref) {
    openedFolder = pref.getKey();
    return super.onPreferenceStartScreen(caller, pref);
  }

  @Override
  public void onResume() {
    super.onResume();
    showOpenedFolder();
  }

  /** After Back from a folder, focuses the folder it was opened from. */
  private void showOpenedFolder() {
    @Nullable String key = openedFolder;
    openedFolder = null;
    if (key == null) {
      return;
    }
    @Nullable Preference folder = findPreference(key);
    if (folder != null) {
      SettingsSearch.showRow(this, folder);
    }
  }
}
