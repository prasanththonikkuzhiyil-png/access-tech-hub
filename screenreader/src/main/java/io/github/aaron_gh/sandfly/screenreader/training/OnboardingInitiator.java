/*
 * Copyright (C) 2020 Google Inc.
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

package io.github.aaron_gh.sandfly.screenreader.training;

import static io.github.aaron_gh.sandfly.screenreader.trainingcommon.TrainingConfig.TrainingId.TRAINING_ID_FIRST_RUN_AFTER_UPDATED_ON_BOARDING_SANDFLY;
import static io.github.aaron_gh.sandfly.screenreader.trainingcommon.TrainingConfig.TrainingId.TRAINING_ID_ON_BOARDING_SANDFLY;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import androidx.annotation.StringRes;
import androidx.annotation.VisibleForTesting;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.trainingcommon.TrainingActivity;
import io.github.aaron_gh.sandfly.utils.FormFactorUtils;
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils;

/** Starts a {@link TrainingActivity} to show onboarding. */
public class OnboardingInitiator {

  // LINT.IfChange(onboarding_update)
  @StringRes @VisibleForTesting
  public static final int NEW_FEATURE_SHOWN_KEY = R.string.pref_update_welcome_sandfly_0_8_0_shown_key;

  /** A list of legacy preferences for old onboardings. */
  @VisibleForTesting
  static final int[] legacyKey = {
    R.string.pref_update_talkback91_shown_key,
    R.string.pref_update_welcome_12_2_shown_key,
    R.string.pref_update_welcome_13_0_shown_key,
    R.string.pref_update_welcome_13_1_shown_key,
    R.string.pref_update_welcome_14_0_shown_key,
    R.string.pref_update_welcome_14_1_shown_key,
    R.string.pref_update_welcome_14_2_shown_key,
    R.string.pref_update_welcome_15_0_shown_key,
    R.string.pref_update_welcome_15_1_shown_key,
    R.string.pref_update_welcome_15_2_shown_key,
    R.string.pref_update_welcome_16_0_shown_key,
    R.string.pref_update_welcome_16_1_shown_key,
    R.string.pref_update_welcome_16_2_shown_key,
    R.string.pref_update_welcome_sandfly_0_2_0_shown_key,
    R.string.pref_update_welcome_sandfly_0_3_0_shown_key,
    R.string.pref_update_welcome_sandfly_0_4_0_shown_key,
    R.string.pref_update_welcome_sandfly_0_5_0_shown_key,
    R.string.pref_update_welcome_sandfly_0_6_0_shown_key,
    R.string.pref_update_welcome_sandfly_0_7_0_shown_key,
  };

  // LINT.ThenChange(
  // //depot/google3/java/io/github/aaron_gh/sandfly/screenreader/res/values/donottranslate.xml:onboarding_update,
  // //depot/google3/java/io/github/aaron_gh/sandfly/screenreader/overlay/handset/com/android/talkback/training/OnboardingConfigs.java:onboarding_update)

  /** Sets onboarding preferences to true to ignore onboarding. */
  public static void markAllOnboardingAsShown(Context context) {
    SharedPreferences prefs = SharedPreferencesUtils.getSharedPreferences(context);
    if (!hasOnboardingForNewFeaturesBeenShown(prefs, context)) {
      markOnboardingForNewFeaturesAsShown(prefs, context);
    }
  }

  /** Checks if onboarding has been shown. */
  public static boolean hasOnboardingForNewFeaturesBeenShown(
      SharedPreferences prefs, Context context) {
    return SharedPreferencesUtils.getBooleanPref(
        prefs, context.getResources(), NEW_FEATURE_SHOWN_KEY, false);
  }

  /**
   * Whether the new features pages open by themselves after an update. Off from 1.18: an update
   * opens no screen on its own, and the New features row in Help and feedback shows the pages when
   * the user opens it. A method rather than a constant, so that the code after it stays reachable
   * for a build that turns the pages back on.
   */
  private static boolean opensNewFeaturesAfterUpdate() {
    return false;
  }

  /**
   * Shows onboarding if users update TalkBack, or shows a updated notification if users update to
   * Android R after having new TalkBack.
   *
   * @return {@code true} if the onboarding for new features is initiated
   */
  public static boolean showOnboardingIfNecessary(Context context) {
    if (!opensNewFeaturesAfterUpdate()) {
      return false;
    }
    if (FormFactorUtils.isAndroidTv() || FormFactorUtils.isAndroidWear()) {
      return false;
    }

    SharedPreferences prefs = SharedPreferencesUtils.getSharedPreferences(context);

    if (hasOnboardingForNewFeaturesBeenShown(prefs, context)) {
      return false;
    }
    context.startActivity(createOnboardingIntent(context, /* showExitBanner= */ true));
    markOnboardingForNewFeaturesAsShown(prefs, context);
    return true;
  }

  /** Returns an intent to start onboarding for settings. */
  public static Intent createOnboardingIntentForSettings(Context context) {
    return TrainingActivity.createTrainingIntent(
        context, TRAINING_ID_ON_BOARDING_SANDFLY, /* showExitBanner= */ false);
  }

  /** Returns an intent to start onboarding. */
  public static Intent createOnboardingIntent(Context context, boolean showExitBanner) {
    return TrainingActivity.createTrainingIntent(
        context, TRAINING_ID_FIRST_RUN_AFTER_UPDATED_ON_BOARDING_SANDFLY, showExitBanner);
  }

  /** Sets the preference of showing new feature pages and removes legacy of preferences. */
  private static void markOnboardingForNewFeaturesAsShown(
      SharedPreferences prefs, Context context) {
    prefs.edit().putBoolean(context.getString(NEW_FEATURE_SHOWN_KEY), true).apply();
    removeLegacyPref(prefs, context);
  }

  private static void removeLegacyPref(SharedPreferences prefs, Context context) {
    Editor editor = prefs.edit();
    for (int key : legacyKey) {
      editor.remove(context.getString(key));
    }
    editor.apply();
  }

  private OnboardingInitiator() {}
}
