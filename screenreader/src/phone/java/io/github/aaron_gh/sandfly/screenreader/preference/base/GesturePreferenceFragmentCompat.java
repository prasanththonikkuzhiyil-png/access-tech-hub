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

package io.github.aaron_gh.sandfly.screenreader.preference.base;

import static io.github.aaron_gh.sandfly.screenreader.preference.base.GestureListPreference.TYPE_ACTION_ITEM;
import static io.github.aaron_gh.sandfly.screenreader.preference.base.GestureListPreference.TYPE_GROUP;
import static io.github.aaron_gh.sandfly.screenreader.preference.base.GestureListPreference.TYPE_TITLE;

import android.content.Context;
import android.os.Bundle;
import android.os.Parcelable;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.RecyclerView.LayoutManager;
import androidx.recyclerview.widget.RecyclerView.Recycler;
import androidx.recyclerview.widget.RecyclerView.State;
import android.text.TextUtils;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.CollectionInfoCompat;
import androidx.preference.Preference;
import androidx.preference.Preference.OnPreferenceClickListener;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreference;
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreferenceCategory;
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuiteRadioButtonPreference;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.gesture.AppShortcutActions;
import io.github.aaron_gh.sandfly.screenreader.preference.base.GestureListPreference.ActionItem;
import io.github.aaron_gh.sandfly.screenreader.preference.search.LiveSearch;
import io.github.aaron_gh.sandfly.screenreader.preference.search.SettingsSearch;
import io.github.aaron_gh.sandfly.screenreader.scripting.ScriptRuntime;
import io.github.aaron_gh.sandfly.screenreader.trainer.GestureTrainerActivity;
import io.github.aaron_gh.sandfly.screenreader.trainer.TrainerExercises;
import io.github.aaron_gh.sandfly.utils.FormFactorUtils;
import io.github.aaron_gh.sandfly.utils.PreferenceSettingsUtils;
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A fragment contains a customized list view for TalkBack supported actions.
 *
 * <p>Note: This class is only for Phone.
 */
public class GesturePreferenceFragmentCompat extends SandFlyBaseFragment {
  private static final String TAG = "GesturePreferenceFragmentCompat";

  private static final String GESTURE_TITLE = "GESTURE_TITLE";
  private static final String GESTURE_INITIAL_VALUE = "GESTURE_INITIAL_VALUE";
  private static final String GESTURE_DEFAULT_ROW_TEXT = "GESTURE_DEFAULT_ROW_TEXT";
  private static final String GESTURE_KEY = "GESTURE_KEY";
  private static final String COMMAND_SETTING_RESULT_KEY = "COMMAND_SETTING_RESULT_KEY";
  private static final String COMMAND_SETTING_TAG = "COMMAND_SETTING_TAG";
  private static final String COMMAND_SETTING_CHOICE_LABELS = "COMMAND_SETTING_CHOICE_LABELS";
  private static final String COMMAND_SETTING_CHOICE_VALUES = "COMMAND_SETTING_CHOICE_VALUES";

  /** The command chosen for a command setting, in the fragment result. */
  public static final String RESULT_COMMAND = "command";

  /** The tag given with {@link #commandSettingArguments}, in the fragment result. */
  public static final String RESULT_TAG = "tag";

  /** Argument of the list: the key of the row of the gesture it assigns a command to. */
  private static final String ARG_ROW_KEY = "command_row_key";

  /** The start of the keys of the categories of commands, each a folder. */
  private static final String FOLDER_KEY_PREFIX = "pref_folder_command_";

  private Parcelable[] items;
  private CharSequence title;
  private String initialValue;
  private String preferenceKey;

  /** The key of the folder of commands this screen shows, or null for the list of folders. */
  private @Nullable String folderKey;

  /** The list of folders, which a folder screen keeps in place of the folder it shows. */
  private @Nullable PreferenceScreen rootScreen;

  // The key of the folder of commands that was opened, focused again on return from it.
  private @Nullable String openedFolder;

  // The gesture's preference key without a layout, set or profile, for Try gesture, or null for a
  // script's command setting.
  @Nullable private String gestureKey;

  // For a script's command setting: the key of the fragment result that gets the chosen command,
  // or null when the list assigns a command to a gesture.
  @Nullable private String resultKey;
  @Nullable private String resultTag;
  private String[] choiceLabels = new String[0];
  private String[] choiceValues = new String[0];

  private final OnPreferenceClickListener onPreferenceClickListener =
      new OnPreferenceClickListener() {
        @Override
        public boolean onPreferenceClick(Preference preference) {
          return choose((ActionItem) items[preference.getOrder()]);
        }
      };

  /**
   * Assigns the command of {@code item} to the gesture and closes the list. Returns false when it
   * is already assigned.
   */
  private boolean choose(ActionItem item) {
    boolean checked = TextUtils.equals(item.value, initialValue);
    if (resultKey != null) {
      if (!checked) {
        Bundle result = new Bundle();
        result.putString(RESULT_COMMAND, item.value);
        result.putString(RESULT_TAG, resultTag);
        getParentFragmentManager().setFragmentResult(resultKey, result);
      }
      popBackStack();
      return !checked;
    }
    if (checked) {
      // The selected action is clicked again and it is going to be unchecked. We should
      // return false to ignore it and don't set the value to targetGestureListPreference.
      popBackStack();
      return false;
    }

    GestureListPreference.save(getContext(), preferenceKey, item.value);
    popBackStack();
    return true;
  }

  /** Finds commands by name or category, and assigns the one chosen. */
  @Override
  protected LiveSearch createLiveSearch() {
    return new LiveSearch(
        this,
        getString(android.R.string.search_go),
        R.plurals.commands_search_results,
        this::findCommands);
  }

  private List<LiveSearch.Result> findCommands(List<String> words) {
    List<ActionItem> actions = new ArrayList<>();
    List<SettingsSearch.Candidate> candidates = new ArrayList<>();
    @Nullable String category = null;
    for (Parcelable parcelable : items) {
      ActionItem item = (ActionItem) parcelable;
      if (item.viewType == TYPE_TITLE) {
        category = item.text;
      } else if (item.viewType == TYPE_ACTION_ITEM) {
        actions.add(item);
        // A command of a group, such as a script's, is found by its name with the group's.
        candidates.add(
            new SettingsSearch.Candidate(
                item.fullText,
                Collections.singletonList(category),
                /* path= */ null,
                /* alwaysShowDetails= */ true));
      }
    }
    List<LiveSearch.Result> results = new ArrayList<>();
    for (int index : SettingsSearch.find(candidates, words)) {
      ActionItem item = actions.get(index);
      SettingsSearch.Candidate candidate = candidates.get(index);
      results.add(
          new LiveSearch.Result(
              item.value + "#" + index,
              candidate.getName(),
              SettingsSearch.summary(candidate, words),
              () -> {
                if (isAdded()) {
                  choose(item);
                }
              }));
    }
    return results;
  }

  /** Creates the fragment from given {@link GestureListPreference}. */
  @Nullable
  public static GesturePreferenceFragmentCompat create(GestureListPreference preference) {
    // Do nothing.
    return null;
  }

  public static Bundle createBundleForFragmentArguments(GestureListPreference preference) {
    Bundle bundle = new Bundle();
    bundle.putString(ARG_ROW_KEY, preference.getKey());
    bundle.putCharSequence(GESTURE_TITLE, preference.getTitle());
    bundle.putString(GESTURE_INITIAL_VALUE, preference.getCurrentValue());
    // The command list is rebuilt in the fragment: it is too large to keep in saved state.
    bundle.putString(GESTURE_DEFAULT_ROW_TEXT, preference.getDefaultRowText());
    bundle.putString(GESTURE_KEY, preference.getGestureKey());
    return bundle;
  }

  /**
   * Returns the arguments that open the list for a script's command setting, titled {@code title},
   * with {@code current} chosen. The list has the script's own choices first, then Unassigned, with
   * an empty value, then the commands that scripts may run. Choosing one gives {@link
   * #RESULT_COMMAND} and {@code tag} as the fragment result {@code resultKey}, and closes the list.
   */
  public static Bundle commandSettingArguments(
      CharSequence title,
      String current,
      String resultKey,
      String tag,
      String[] choiceLabels,
      String[] choiceValues) {
    Bundle bundle = new Bundle();
    bundle.putCharSequence(GESTURE_TITLE, title);
    bundle.putString(GESTURE_INITIAL_VALUE, current);
    bundle.putString(COMMAND_SETTING_RESULT_KEY, resultKey);
    bundle.putString(COMMAND_SETTING_TAG, tag);
    bundle.putStringArray(COMMAND_SETTING_CHOICE_LABELS, choiceLabels);
    bundle.putStringArray(COMMAND_SETTING_CHOICE_VALUES, choiceValues);
    return bundle;
  }

  @NonNull
  @Override
  public LayoutManager onCreateLayoutManager() {
    return new LinearLayoutManager(requireContext()) {
      @Override
      public int getSelectionModeForAccessibility(
          @NonNull Recycler recycler, @NonNull State state) {
        return CollectionInfoCompat.SELECTION_MODE_SINGLE;
      }
    };
  }

  /** Pops back the fragment and restores the a11y importance attribute for the parent fragment. */
  private void popBackStack() {
    FragmentActivity activity = getActivity();
    if (activity == null) {
      return;
    }
    FragmentManager fragmentManager = getParentFragmentManager();
    fragmentManager.popBackStackImmediate();
    if (fragmentManager.getBackStackEntryCount() == 0) {
      activity.finish();
    }
  }

  /** A folder says the name of its category in the app bar, not the name of the gesture. */
  @Override
  protected CharSequence getTitle() {
    Bundle args = getArguments();
    CharSequence folderTitle =
        args == null ? null : args.getCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE);
    return folderTitle != null ? folderTitle : title;
  }

  /**
   * Opens the commands of {@code pref}, a folder of one category, and remembers the folder, so that
   * Back from it leaves focus on the folder.
   */
  @Override
  public boolean onPreferenceStartScreen(PreferenceFragmentCompat caller, PreferenceScreen pref) {
    openedFolder = pref.getKey();
    Bundle args = getArguments() == null ? new Bundle() : new Bundle(getArguments());
    args.putString(SandFlyBaseFragment.ARG_ROOT_KEY, pref.getKey());
    args.putCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE, pref.getTitle());
    return SandFlyBaseFragment.showFolder(this, args);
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
    PreferenceScreen root = rootScreen;
    @Nullable Preference folder = root == null ? null : root.findPreference(key);
    if (folder != null) {
      SettingsSearch.showRow(this, folder);
    }
  }

  /** Shows the folder of commands {@code folderKey} as the whole screen, or the list of folders. */
  private void showFolder() {
    PreferenceScreen root = rootScreen;
    @Nullable String key = folderKey;
    if (root == null || key == null) {
      return;
    }
    @Nullable Preference folder = root.findPreference(key);
    if (folder instanceof PreferenceScreen) {
      PreferenceSettingsUtils.setPreferenceScreen(this, (PreferenceScreen) folder);
    }
  }

  @Override
  public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
    Bundle bundle = getArguments();
    if (bundle == null) {
      throw new IllegalArgumentException();
    }
    title = bundle.getCharSequence(GESTURE_TITLE);
    initialValue = bundle.getString(GESTURE_INITIAL_VALUE);
    preferenceKey = bundle.getString(ARG_ROW_KEY, "");
    folderKey = rootKey;
    gestureKey = bundle.getString(GESTURE_KEY);
    resultKey = bundle.getString(COMMAND_SETTING_RESULT_KEY);
    resultTag = bundle.getString(COMMAND_SETTING_TAG);
    String[] labels = bundle.getStringArray(COMMAND_SETTING_CHOICE_LABELS);
    String[] values = bundle.getStringArray(COMMAND_SETTING_CHOICE_VALUES);
    if (labels != null && values != null) {
      choiceLabels = labels;
      choiceValues = values;
    }
    String defaultRowText = bundle.getString(GESTURE_DEFAULT_ROW_TEXT);
    showCommands(defaultRowText);
    // Shizuku's app shortcuts can change the App shortcuts category.
    AppShortcutActions.refresh(
        requireContext(),
        () -> {
          if (isAdded()) {
            showCommands(defaultRowText);
            @Nullable LiveSearch search = getLiveSearch();
            if (search != null) {
              search.refresh();
            }
          }
        });
  }

  private void showCommands(@Nullable String defaultRowText) {
    Context context = requireContext();
    items =
        (resultKey != null
                ? GestureListPreference.buildCommandSettingItems(
                    context, choiceLabels, choiceValues, ScriptRuntime.runnableCommands(context))
                : GestureListPreference.buildActionItems(context, defaultRowText))
            .toArray(new ActionItem[0]);
    PreferenceScreen screen = createPreferenceScreen();
    rootScreen = screen;
    PreferenceSettingsUtils.setPreferenceScreen(this, screen);
    showFolder();
  }

  private PreferenceScreen createPreferenceScreen() {
    PreferenceScreen preferenceScreen = getPreferenceManager().createPreferenceScreen(getContext());
    Context context = getContext();
    // The rows before the first category, such as Try gesture and Unassigned.
    @Nullable AccessibilitySuitePreferenceCategory leading = null;
    // The folder of the category of commands being read, and the heading of its group.
    @Nullable PreferenceScreen folder = null;
    @Nullable AccessibilitySuitePreferenceCategory heading = null;
    // The folder that holds the command in use, which says in its summary which one it is.
    @Nullable PreferenceScreen inUseFolder = null;
    @Nullable CharSequence inUseText = null;
    ActionItem item;
    for (int order = 0; order < items.length; order++) {
      item = (ActionItem) items[order];
      switch (item.viewType) {
        case TYPE_TITLE -> {
          // A category of commands is a folder that opens onto its commands, with a heading for
          // each group of them.
          PreferenceScreen added = getPreferenceManager().createPreferenceScreen(context);
          added.setKey(FOLDER_KEY_PREFIX + order);
          added.setTitle(item.text);
          added.setIconSpaceReserved(false);
          added.setOrder(order);
          preferenceScreen.addPreference(added);
          folder = added;
          heading = null;
        }
        case TYPE_GROUP -> {
          AccessibilitySuitePreferenceCategory added =
              new AccessibilitySuitePreferenceCategory(context);
          added.setTitle(item.text);
          added.setIconSpaceReserved(false);
          added.setOrder(order);
          if (folder != null) {
            folder.addPreference(added);
          } else {
            preferenceScreen.addPreference(added);
          }
          heading = added;
        }
        case TYPE_ACTION_ITEM -> {
          AccessibilitySuiteRadioButtonPreference radioButtonPreference =
              new AccessibilitySuiteRadioButtonPreference(context);
          radioButtonPreference.setTitle(item.text);
          boolean checked = TextUtils.equals(item.value, initialValue);
          radioButtonPreference.setChecked(checked);
          radioButtonPreference.setOnPreferenceClickListener(onPreferenceClickListener);
          radioButtonPreference.setOrder(order);
          radioButtonPreference.setSingleLineTitle(false);
          PreferenceGroup group = heading != null ? heading : folder;
          if (group == null) {
            // The rows before the first category, such as "Tap to assign", go in a category without
            // a title above the folders.
            if (leading == null) {
              leading = new AccessibilitySuitePreferenceCategory(context);
              leading.setOrder(-1);
              preferenceScreen.addPreference(leading);
            }
            group = leading;
          }
          // No key: a row with a key keeps its state in the saved state of the activity, a few
          // hundred kilobytes for the whole list, and saves its check box under its command's name.
          group.addPreference(radioButtonPreference);
          if (checked) {
            inUseFolder = folder;
            inUseText = item.text;
          }
          radioButtonPreference.setRequestInitialAccessibilityFocus(checked);
        }
        default -> {}
      }
    }
    if (inUseFolder != null && inUseText != null) {
      // The folder with the command in use says which one it is, so the list of folders does too.
      inUseFolder.setSummary(context.getString(R.string.voice_profile_in_use, inUseText));
    }
    return preferenceScreen;
  }

  /**
   * Returns Try gesture, which opens the gesture trainer at the exercise of the gesture, or null
   * for a script's command setting and gestures the trainer has no exercise for.
   */
  @Nullable
  private Preference createTryGesture(Context context) {
    if (resultKey != null
        || gestureKey == null
        || FormFactorUtils.isAndroidWear()
        || FormFactorUtils.isAndroidTv()
        || TrainerExercises.INSTANCE.find(context, gestureKey) == null) {
      return null;
    }
    Preference preference = new AccessibilitySuitePreference(context);
    preference.setTitle(R.string.gesture_trainer_try_gesture);
    preference.setIconSpaceReserved(false);
    preference.setSingleLineTitle(false);
    // Before the commands, whose orders are their places in the list.
    preference.setOrder(-1);
    preference.setIntent(GestureTrainerActivity.intent(context, gestureKey));
    return preference;
  }
}
