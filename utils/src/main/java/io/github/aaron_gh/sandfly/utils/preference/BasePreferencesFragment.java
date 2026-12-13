/*
 * Copyright (C) 2021 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.aaron_gh.sandfly.utils.preference;

import android.app.ActionBar;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import io.github.aaron_gh.sandfly.utils.PreferenceSettingsUtils;
import io.github.aaron_gh.sandfly.utils.R;
import org.checkerframework.checker.nullness.qual.Nullable;

/** Fragment that holds the preference user interface controls. */
public abstract class BasePreferencesFragment extends PreferenceFragmentCompat {
  /**
   * Gets the title which the fragment likes to show on app bar. The child class must implement this
   * function.
   *
   * @return The title of the fragment will show on app bar.
   */
  protected abstract CharSequence getTitle();

  /**
   * This function is used to get the sub title which the fragment likes to show on app bar. The
   * child class implements this function and will show sub title on app bar. If the child class
   * doesn't implement this function, sub title will not show anything.
   *
   * @return The sub title of the fragment will show on app bar.
   */
  protected abstract @Nullable CharSequence getSubTitle();

  /**
   * Gets the res id of XML to create the fragment
   *
   * @return The res id of XML.
   */
  protected abstract int getXmlResId();

  @Override
  public void onResume() {
    super.onResume();

    allowTitlesToWrap(getPreferenceScreen());

    FragmentActivity activity = getActivity();
    activity.setTitle(getTitle());

    @Nullable CharSequence subTitle = getSubTitle();
    if (subTitle != null) {
      ActionBar actionBar = activity.getActionBar();
      if (actionBar != null) {
        actionBar.setSubtitle(subTitle);
      }
    }
  }

  @Override
  public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
    if (rootKey == null) {
      PreferenceSettingsUtils.addPreferencesFromResource(this, getXmlResId());
    } else {
      // A folder of the screen: the fragment shows the rows inside it.
      PreferenceSettingsUtils.addPreferencesFromResource(this, getXmlResId(), rootKey);
    }
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    allowTitlesToWrap(getPreferenceScreen());
    keepLastRowAboveNavigationBar();
    showDividerBetweenRows();
  }

  /** Draws a thin line between the rows, the same on every screen and on every device. */
  private void showDividerBetweenRows() {
    Context context = getContext();
    if (context == null) {
      return;
    }
    setDivider(new ColorDrawable(ContextCompat.getColor(context, R.color.google_grey300)));
    setDividerHeight(Math.max(1, Math.round(context.getResources().getDisplayMetrics().density)));
  }

  /**
   * The app draws edge to edge, so the list runs to the bottom of the screen and its last row was
   * behind the navigation bar. The list is padded by the height of the bars instead, and the
   * padding is drawn over, so the last row can be scrolled clear of them.
   */
  private void keepLastRowAboveNavigationBar() {
    // A view group, not a view: drawing over the padding is what a group does.
    ViewGroup list = getListView();
    list.setClipToPadding(false);
    ViewCompat.setOnApplyWindowInsetsListener(
        list,
        (view, insets) -> {
          Insets bars =
              insets.getInsets(
                  WindowInsetsCompat.Type.systemBars()
                      | WindowInsetsCompat.Type.displayCutout());
          view.setPadding(
              view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(), bars.bottom);
          return insets;
        });
  }

  /**
   * Lets the title of every setting on the screen take as many lines as it needs. A setting's title
   * is one line by default, so a long one was cut to "Automatically check f.." and the rest of it
   * could not be read, by eye or by screen reader. Screens that add settings as they go call this
   * again when they are shown.
   */
  protected void allowTitlesToWrap(@Nullable PreferenceGroup group) {
    if (group == null) {
      return;
    }
    for (int i = 0; i < group.getPreferenceCount(); i++) {
      Preference preference = group.getPreference(i);
      preference.setSingleLineTitle(false);
      if (preference instanceof PreferenceGroup) {
        allowTitlesToWrap((PreferenceGroup) preference);
      }
    }
  }
}
