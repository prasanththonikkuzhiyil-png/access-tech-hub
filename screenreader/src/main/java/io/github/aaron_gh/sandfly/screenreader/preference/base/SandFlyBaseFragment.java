/*
 * Copyright (C) 2021 The Android Open Source Project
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
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentFactory;
import androidx.preference.DropDownPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.preference.SeekBarPreference;
import androidx.preference.TwoStatePreference;
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreferenceCategory;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.preference.SandFlyPreferenceFilter;
import io.github.aaron_gh.sandfly.screenreader.preference.search.LiveSearch;
import io.github.aaron_gh.sandfly.screenreader.preference.search.SettingsSearch;
import io.github.aaron_gh.sandfly.utils.preference.BasePreferencesFragment;
import org.checkerframework.checker.nullness.qual.Nullable;

/** Panel holding a set of base fragment for preferences. */
public abstract class SandFlyBaseFragment extends BasePreferencesFragment
    implements PreferenceFragmentCompat.OnPreferenceStartScreenCallback {
  private static final int INVALID_VALUE = -1;

  /** Argument of a screen: the title the app bar shows for it, such as the name of its folder. */
  public static final String ARG_SCREEN_TITLE = "settings_screen_title";

  /** Argument of a screen: the key of the folder whose rows it shows, if it shows a folder. */
  public static final String ARG_ROOT_KEY = PreferenceFragmentCompat.ARG_PREFERENCE_ROOT;

  private final int xmlResId;

  @Nullable private LiveSearch liveSearch;

  public SandFlyBaseFragment() {
    xmlResId = INVALID_VALUE;
  }

  public SandFlyBaseFragment(int xmlResId) {
    this.xmlResId = xmlResId;
  }

  /**
   * This function is used to get the sub title which the fragment likes to show on app bar. The
   * child class implements this function and will show sub title on app bar. If the child class
   * doesn't implement this function, sub title will not show anything.
   *
   * @return The sub title of the fragment will show on app bar.
   */
  @Override
  public @Nullable CharSequence getSubTitle() {
    return null;
  }

  @Override
  public int getXmlResId() {
    return xmlResId;
  }

  /** Preferences managed by this fragment. */
  @Override
  public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
    if (xmlResId != INVALID_VALUE) {
      super.onCreatePreferences(savedInstanceState, rootKey);

      final Context context = getContext();
      if (context == null) {
        return;
      }
      SandFlyPreferenceFilter sandFlyPreferenceFilter = new SandFlyPreferenceFilter(context);
      sandFlyPreferenceFilter.filterPreferences(getPreferenceScreen());
    }
  }

  /**
   * Opens the rows of the folder [pref] as a screen of their own, in place of the screen that lists
   * the folder. Back returns to the screen that listed it.
   */
  @Override
  public boolean onPreferenceStartScreen(PreferenceFragmentCompat caller, PreferenceScreen pref) {
    return showFolder(this, folderArgs(pref.getKey(), pref.getTitle(), null));
  }

  /** The arguments of a screen that shows the rows of the folder [key], titled [title]. */
  public static Bundle folderArgs(
      @Nullable String key, @Nullable CharSequence title, @Nullable String foundKey) {
    Bundle args = new Bundle();
    if (key != null) {
      args.putString(ARG_ROOT_KEY, key);
    }
    if (title != null) {
      args.putCharSequence(ARG_SCREEN_TITLE, title);
    }
    if (foundKey != null) {
      args.putString(SettingsSearch.ARG_FOUND_KEY, foundKey);
    }
    return args;
  }

  /**
   * Shows the screen that [args] describe, as a screen of the same kind in place of the screen of
   * [caller]. Returns false when [args] name no folder.
   */
  public static boolean showFolder(PreferenceFragmentCompat caller, Bundle args) {
    if (args.getString(ARG_ROOT_KEY) == null) {
      return false;
    }
    FragmentFactory factory =
        caller.requireActivity().getSupportFragmentManager().getFragmentFactory();
    Fragment folder =
        factory.instantiate(caller.requireContext().getClassLoader(), caller.getClass().getName());
    folder.setArguments(args);
    caller
        .getParentFragmentManager()
        .beginTransaction()
        .replace(caller.getId(), folder)
        .addToBackStack(/* name= */ null)
        .commit();
    return true;
  }

  /**
   * Returns the search field of the screen, which stays above its list, or null for a screen
   * without one. Called once, as the fragment is created, before {@link #onCreatePreferences}.
   */
  @Nullable
  protected LiveSearch createLiveSearch() {
    return null;
  }

  /** Returns the search field that {@link #createLiveSearch} made, or null. */
  @Nullable
  protected LiveSearch getLiveSearch() {
    return liveSearch;
  }

  @Override
  public void onCreate(@Nullable Bundle savedInstanceState) {
    liveSearch = createLiveSearch();
    if (liveSearch != null) {
      liveSearch.restore(savedInstanceState);
    }
    super.onCreate(savedInstanceState);
  }

  @NonNull
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    View view = super.onCreateView(inflater, container, savedInstanceState);
    LiveSearch search = liveSearch;
    if (search == null) {
      return view;
    }
    LayoutInflater themedInflater = inflater.cloneInContext(requireContext());
    return search.createView(
        view,
        parent -> onCreateRecyclerView(themedInflater, parent, savedInstanceState),
        onCreateAdapter(search.getResultsScreen()));
  }

  @Override
  public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    showChevronsOnRowsThatOpenScreens(getPreferenceScreen());
    SettingsSearch.showFound(this);
  }

  /**
   * Gives every row that opens a screen of its own the arrow that says so, and leaves the rows with
   * a control of their own alone. The arrow is not read out: the row already says it opens.
   */
  private static void showChevronsOnRowsThatOpenScreens(@Nullable PreferenceGroup group) {
    if (group == null) {
      return;
    }
    for (int i = 0; i < group.getPreferenceCount(); i++) {
      Preference preference = group.getPreference(i);
      if (opensAScreen(preference) && !hasItsOwnControl(preference)) {
        preference.setWidgetLayoutResource(R.layout.preference_widget_chevron);
      }
      if (preference instanceof PreferenceGroup) {
        showChevronsOnRowsThatOpenScreens((PreferenceGroup) preference);
      }
    }
  }

  /** Whether the row opens a screen of its own: a settings screen, a folder or an activity. */
  private static boolean opensAScreen(Preference preference) {
    if (preference.getFragment() != null || preference.getIntent() != null) {
      return true;
    }
    if (!(preference instanceof PreferenceScreen)) {
      return false;
    }
    // A folder holds the rows of the screen it opens; getPreferenceCount is a group's method.
    return ((PreferenceScreen) preference).getPreferenceCount() > 0;
  }

  /** Whether the row shows a control of its own, such as a switch, in place of an arrow. */
  private static boolean hasItsOwnControl(Preference preference) {
    return preference instanceof TwoStatePreference
        || preference instanceof SeekBarPreference
        || preference instanceof DropDownPreference;
  }

  @Override
  public void onSaveInstanceState(@NonNull Bundle outState) {
    super.onSaveInstanceState(outState);
    if (liveSearch != null) {
      liveSearch.save(outState);
    }
  }

  @Override
  public void onDestroyView() {
    if (liveSearch != null) {
      liveSearch.destroyView();
    }
    super.onDestroyView();
  }

  /**
   * Collapses every category of the screen, and the categories inside them. Call after the
   * preferences have their final visibility.
   */
  protected void collapseCategories() {
    PreferenceScreen screen = getPreferenceScreen();
    Context context = getContext();
    if (screen == null || context == null) {
      return;
    }
    collapseCategories(
        screen,
        context.getString(R.string.category_collapsed),
        context.getString(R.string.category_expanded));
  }

  /**
   * Forgets which categories of the screen, and the categories inside them, the user expanded, so
   * that {@link #collapseCategories()} collapses them all. Call before it.
   */
  protected void forgetExpandedCategories() {
    PreferenceScreen screen = getPreferenceScreen();
    if (screen != null) {
      forgetExpandedCategories(screen);
    }
  }

  private static void forgetExpandedCategories(PreferenceGroup group) {
    for (int i = 0; i < group.getPreferenceCount(); i++) {
      if (group.getPreference(i) instanceof AccessibilitySuitePreferenceCategory category) {
        forgetExpandedCategories(category);
        category.forgetExpanded();
      }
    }
  }

  private static void collapseCategories(
      PreferenceGroup group, CharSequence collapsed, CharSequence expanded) {
    for (int i = 0; i < group.getPreferenceCount(); i++) {
      Preference preference = group.getPreference(i);
      if (preference instanceof AccessibilitySuitePreferenceCategory category) {
        collapseCategories(category, collapsed, expanded);
        category.setCollapsible(collapsed, expanded);
      }
    }
  }

  /** Turns a preference on or off, selecting the preference by key-resource-ID. */
  public void setEnabled(Context context, int preferenceKeyResId, boolean enable) {
    Preference preference = findPreference(context.getString(preferenceKeyResId));
    if (preference != null) {
      preference.setEnabled(enable);
    }
  }

  /** Returns the preference associated with the specified resource identifier. */
  public Preference findPreferenceByResId(@StringRes int resId) {
    return findPreference(getString(resId));
  }
}
