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
import androidx.preference.Preference;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.training.TutorialInitiator;
import io.github.aaron_gh.sandfly.screenreader.trainingcommon.tv.TvTutorialInitiator;
import io.github.aaron_gh.sandfly.screenreader.trainingcommon.tv.VendorConfigReader;
import io.github.aaron_gh.sandfly.utils.FormFactorUtils;

/** Fragment to display tutorial and help page. */
public class TutorialAndHelpFragment extends SandFlyBaseFragment {

  public TutorialAndHelpFragment() {
    super(R.xml.help_preferences);
  }

  @Override
  public CharSequence getTitle() {
    if (FormFactorUtils.isAndroidTv()) {
      return getString(
          TvTutorialInitiator.shouldShowTraining(VendorConfigReader.retrieveConfig(getActivity()))
              ? R.string.title_pref_category_tutorial
              : R.string.title_pref_category_help_no_tutorial);
    }
    return getText(R.string.title_pref_category_tutorial);
  }

  @Override
  public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
    super.onCreatePreferences(savedInstanceState, rootKey);

    assignTutorialIntent();
    assignPracticeGesturesIntent();
  }

  private void assignTutorialIntent() {
    final Preference prefTutorial = findPreferenceByResId(R.string.pref_tutorial_entry_point_key);

    if (prefTutorial == null) {
      return;
    }

    prefTutorial.setIntent(TutorialInitiator.createTutorialIntent(getActivity()));
  }

  private void assignPracticeGesturesIntent() {
    final Preference prefPracticeGestures =
        findPreferenceByResId(R.string.pref_practice_gestures_entry_point_key);

    if (prefPracticeGestures == null) {
      return;
    }

    prefPracticeGestures.setIntent(TutorialInitiator.createPracticeGesturesIntent(getActivity()));
  }
}
