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

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import androidx.annotation.StringRes;
import androidx.preference.Preference;
import io.github.aaron_gh.sandfly.screenreader.R;

/**
 * Help and feedback > Community: the WhatsApp group, the Telegram channel, and the app's YouTube,
 * Facebook and Instagram pages, each opened by tapping its row. No address is on screen.
 */
public class CommunityFragment extends SandFlyBaseFragment {

  public CommunityFragment() {
    super(R.xml.community_preferences);
  }

  @Override
  public CharSequence getTitle() {
    return getText(R.string.title_pref_help_community);
  }

  @Override
  public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
    super.onCreatePreferences(savedInstanceState, rootKey);
    open("community_whatsapp_group", R.string.community_whatsapp_group_url);
    open("community_telegram_channel", R.string.community_telegram_channel_url);
    open("community_youtube", R.string.community_youtube_url);
    open("community_facebook", R.string.community_facebook_url);
    open("community_instagram", R.string.community_instagram_url);
  }

  /** Opens the address {@code urlRes} when the row with the key {@code key} is clicked. */
  private void open(String key, @StringRes int urlRes) {
    Preference preference = findPreference(key);
    if (preference == null) {
      return;
    }
    preference.setOnPreferenceClickListener(
        clicked -> {
          HelpLinks.start(
              requireContext(),
              new Intent(Intent.ACTION_VIEW, Uri.parse(getString(urlRes))));
          return true;
        });
  }
}
