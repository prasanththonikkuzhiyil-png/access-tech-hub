/* Copyright 2026 SandFly contributors. Licensed under the Apache License, Version 2.0. */
package io.github.aaron_gh.sandfly.screenreader.preference.base;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.recognition.LiveRecognition;
import io.github.aaron_gh.sandfly.utils.FeatureSupport;

/**
 * Reading controls: the rows that set how reading controls behave, and the two screens that set the
 * standard list and the web list.
 */
public class SelectorMenuFragment extends SandFlyBaseFragment {

  // Prevents from runtime exception that will occur in some cases during state restore if the
  // no-argument constructor is not available.
  public SelectorMenuFragment() {
    super(R.xml.selector_menu_top_preferences);
  }

  @Override
  public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
    super.onCreatePreferences(savedInstanceState, rootKey);
    PreferenceScreen screen = getPreferenceScreen();
    if (screen == null) {
      return;
    }
    if (!LiveRecognition.isSupported(requireContext())
        || !FeatureSupport.doesServiceHandleDoubleTap()) {
      Preference liveRecognition =
          screen.findPreference(getString(R.string.pref_selector_live_recognition_key));
      if (liveRecognition != null) {
        liveRecognition.setVisible(false);
      }
    }
    if (!FeatureSupport.doesServiceHandleDoubleTap()) {
      Preference textEntities =
          screen.findPreference(getString(R.string.pref_selector_text_entities_key));
      if (textEntities != null) {
        textEntities.setVisible(false);
      }
      Preference clipboardHistory =
          screen.findPreference(getString(R.string.pref_selector_clipboard_history_key));
      if (clipboardHistory != null) {
        clipboardHistory.setVisible(false);
      }
      Preference wordSuggestions =
          screen.findPreference(getString(R.string.pref_selector_word_suggestions_key));
      if (wordSuggestions != null) {
        wordSuggestions.setVisible(false);
      }
    }
  }

  @Override
  public CharSequence getTitle() {
    return getText(R.string.title_pref_category_selector_menu);
  }
}
