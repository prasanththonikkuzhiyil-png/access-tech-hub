/*
 * Copyright (C) 2023 Google Inc.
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

package io.github.aaron_gh.sandfly.braille.brailledisplay.settings;

import static io.github.aaron_gh.sandfly.braille.common.BrailleUserPreferences.BRAILLE_SHARED_PREFS_FILENAME;

import android.content.SharedPreferences;
import android.content.SharedPreferences.OnSharedPreferenceChangeListener;
import android.os.Bundle;
import androidx.preference.Preference;
import androidx.preference.Preference.OnPreferenceChangeListener;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreference;
import io.github.aaron_gh.sandfly.braille.brailledisplay.R;
import io.github.aaron_gh.sandfly.braille.common.BrailleUserPreferences;
import io.github.aaron_gh.sandfly.utils.PreferenceSettingsUtils;
import io.github.aaron_gh.sandfly.utils.preference.PreferencesActivity;

/** Shows the Braille grade for the currently state. */
public class BrailleGradeActivity extends PreferencesActivity {

  @Override
  protected PreferenceFragmentCompat createPreferenceFragment() {
    return new BrailleGradeFragment();
  }

  /** Fragment of BrailleGradeActivity. */
  public static final class BrailleGradeFragment extends PreferenceFragmentCompat {
    /** On for contracted braille, off for uncontracted: the whole of the setting. */
    private SwitchPreference contractedPref;
    private PreferenceCategory tipsPref;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
      getPreferenceManager().setSharedPreferencesName(BRAILLE_SHARED_PREFS_FILENAME);
      BrailleUserPreferences.getSharedPreferences(getContext(), BRAILLE_SHARED_PREFS_FILENAME)
          .registerOnSharedPreferenceChangeListener(onSharedPreferenceChangeListener);
      PreferenceSettingsUtils.addPreferencesFromResource(this, R.xml.braille_grade);
      contractedPref = findPreference(getString(R.string.pref_key_braille_grade_contracted));
      if (contractedPref != null) {
        contractedPref.setOnPreferenceChangeListener(
            new OnPreferenceChangeListener() {
              @Override
              public boolean onPreferenceChange(Preference preference, Object newValue) {
                // The switch shows the setting rather than holding a copy of it, so the one
                // stored value stays the only one.
                BrailleUserPreferences.writeContractedMode(getContext(), (Boolean) newValue);
                return true;
              }
            });
      }
      tipsPref = findPreference(getString(R.string.pref_key_braille_grade_tips));
      if (tipsPref != null) {
        Preference preference = new Preference(getContext());
        preference.setSummary(R.string.bd_braille_grade_tips);
        tipsPref.addPreference(preference);
      }

      onModelChanged();
    }

    @Override
    public void onDestroy() {
      super.onDestroy();
      BrailleUserPreferences.getSharedPreferences(getContext(), BRAILLE_SHARED_PREFS_FILENAME)
          .unregisterOnSharedPreferenceChangeListener(onSharedPreferenceChangeListener);
    }

    private void onModelChanged() {
      if (contractedPref != null) {
        contractedPref.setChecked(BrailleUserPreferences.readContractedMode(getContext()));
      }
    }

    private final OnSharedPreferenceChangeListener onSharedPreferenceChangeListener =
        new OnSharedPreferenceChangeListener() {
          @Override
          public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
            if (key.equals(getString(R.string.pref_braille_contracted_mode))) {
              onModelChanged();
            }
          }
        };
  }
}
