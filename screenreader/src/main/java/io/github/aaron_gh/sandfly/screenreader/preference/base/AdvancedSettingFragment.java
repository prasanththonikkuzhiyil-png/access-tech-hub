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

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.preference.Preference;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.backup.SettingsBackup;
import io.github.aaron_gh.sandfly.screenreader.distribution.Distribution;
import io.github.aaron_gh.sandfly.screenreader.trainer.GestureTrainerActivity;
import io.github.aaron_gh.sandfly.screenreader.training.TutorialInitiator;
import io.github.aaron_gh.sandfly.screenreader.trainingcommon.tv.TvTutorialInitiator;
import io.github.aaron_gh.sandfly.screenreader.trainingcommon.tv.VendorConfigReader;
import io.github.aaron_gh.sandfly.screenreader.utils.SandFlyFeatureSupport;
import io.github.aaron_gh.sandfly.screenreader.welcome.Welcome;
import io.github.aaron_gh.sandfly.utils.FormFactorUtils;
import io.github.aaron_gh.sandfly.utils.PreferenceSettingsUtils;
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils;

/**
 * A small screen of the main settings screen, such as Pause and turn off or Updates and
 * installation. It sets up whichever of the settings below its screen has.
 */
public class AdvancedSettingFragment extends SandFlyBaseFragment {
  private final int titleResId;

  public AdvancedSettingFragment() {
    this(R.xml.pause_preferences, R.string.title_pref_pause);
  }

  protected AdvancedSettingFragment(int xmlResId, int titleResId) {
    super(xmlResId);
    this.titleResId = titleResId;
  }

  @Override
  public CharSequence getTitle() {
    return getText(titleResId);
  }

  @Override
  public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
    super.onCreatePreferences(savedInstanceState, rootKey);
    // TODO hide preference until the feature stable.
    if (!SandFlyFeatureSupport.supportSandFlyExitBanner(getContext())) {
      PreferenceSettingsUtils.hidePreference(
          getContext(), getPreferenceScreen(), R.string.pref_show_exit_watermark_key);
    }
    Preference exitWatermark = findPreference(getString(R.string.pref_show_exit_watermark_key));
    if (exitWatermark != null) {
      // Once the user sets the switch, SandFly no longer turns it off automatically.
      exitWatermark.setOnPreferenceChangeListener(
          (preference, newValue) -> {
            SharedPreferencesUtils.getSharedPreferences(requireContext())
                .edit()
                .putBoolean(getString(R.string.pref_show_exit_watermark_user_set_key), true)
                .apply();
            return true;
          });
    }
    Distribution.setUpPreferences(this);
    SettingsBackup.setUpPreferences(this);
    setUpHelp(this);
  }

  /**
   * Sets up the tutorial, or on a TV its help screen, gesture practice and the gesture trainer,
   * on whichever screen has them. They are on the home page now, so the home page calls this too.
   */
  static void setUpHelp(SandFlyBaseFragment fragment) {
    Preference tutorial =
        fragment.findPreference(fragment.getString(R.string.pref_tutorial_and_help_key));
    if (tutorial != null) {
      if (FormFactorUtils.isAndroidTv()) {
        tutorial.setTitle(
            TvTutorialInitiator.shouldShowTraining(
                    VendorConfigReader.retrieveConfig(fragment.getContext()))
                ? R.string.title_pref_category_tutorial
                : R.string.title_pref_category_help_no_tutorial);
        tutorial.setFragment(TutorialAndHelpFragment.class.getName());
      } else {
        tutorial.setIntent(TutorialInitiator.createTutorialIntent(fragment.getActivity()));
      }
    }
    Preference practice = fragment.findPreference("pref_practice_gestures_help");
    if (practice != null) {
      if (FormFactorUtils.isAndroidWear() || FormFactorUtils.isAndroidTv()) {
        practice.setVisible(false);
      } else {
        practice.setIntent(TutorialInitiator.createPracticeGesturesIntent(fragment.getContext()));
      }
    }
    Preference trainer =
        fragment.findPreference(fragment.getString(R.string.pref_gesture_trainer_entry_point_key));
    if (trainer != null) {
      if (FormFactorUtils.isAndroidWear() || FormFactorUtils.isAndroidTv()) {
        trainer.setVisible(false);
      } else {
        trainer.setIntent(GestureTrainerActivity.intent(fragment.getContext()));
      }
    }
    // The welcome screen of a fresh install, shown again from here. Only the phone build has the
    // screen, so elsewhere Welcome answers null and the row goes.
    Preference welcome =
        fragment.findPreference(fragment.getString(R.string.pref_welcome_screen_key));
    if (welcome != null) {
      Context context = fragment.getContext();
      Intent welcomeIntent = context == null ? null : Welcome.intent(context);
      if (welcomeIntent == null) {
        welcome.setVisible(false);
      } else {
        welcome.setIntent(welcomeIntent);
      }
    }
  }

  @Override
  public void onResume() {
    super.onResume();
    Distribution.onPreferencesResumed(this);
  }
}
