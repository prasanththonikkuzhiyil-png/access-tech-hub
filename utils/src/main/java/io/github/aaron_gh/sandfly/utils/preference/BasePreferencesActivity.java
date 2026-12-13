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

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import io.github.aaron_gh.sandfly.utils.FeatureSupport;
import io.github.aaron_gh.sandfly.utils.R;
import io.github.aaron_gh.sandfly.utils.WindowAppearance;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Preference activity used. This base class is separate from PreferencesActivity to allow partner
 * code (for open-source) to inherit from AppCompatActivity.
 */
public abstract class BasePreferencesActivity extends AppCompatActivity {

  // This variable are used as arguments of Intent to identify the fragment which should be created.
  public static final String FRAGMENT_NAME = "FragmentName";
  public static final String FRAGMENT_ARGS = "FragmentArgs";

  private static final int DEFAULT_CONTAINER_ID = android.R.id.content;

  /** The title as it is drawn, which may name the lines it is drawn on. */
  private @Nullable CharSequence drawnTitle;

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    WindowAppearance.applyStatusBarIconColor(this);
    if (SettingsHelp.getProvider() == null) {
      return;
    }
    addMenuProvider(new HelpMenu());
    // The action follows the screen shown.
    getSupportFragmentManager()
        .registerFragmentLifecycleCallbacks(
            new FragmentManager.FragmentLifecycleCallbacks() {
              @Override
              public void onFragmentResumed(
                  @NonNull FragmentManager manager, @NonNull Fragment fragment) {
                invalidateOptionsMenu();
              }
            },
            /* recursive= */ false);
  }

  /**
   * The Help action of the screen shown, as a question mark, on the screens that have help. It is
   * read as the name of the screen and Help, so that the two are one phrase, and it says neither
   * "button" nor "icon", which a screen reader adds for itself.
   */
  private final class HelpMenu implements MenuProvider {
    @Override
    public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
      SettingsHelp.Provider provider = SettingsHelp.getProvider();
      if (provider == null || helpIntent(provider) == null) {
        return;
      }
      MenuItem item =
          menu.add(
              Menu.NONE,
              R.id.settings_help,
              Menu.NONE,
              provider.title(BasePreferencesActivity.this));
      item.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
      Drawable icon = provider.helpIcon(BasePreferencesActivity.this);
      if (icon != null) {
        item.setIcon(tintedForAppBar(icon));
      }
      item.setContentDescription(helpName(provider));
    }

    @Override
    public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
      if (menuItem.getItemId() != R.id.settings_help) {
        return false;
      }
      SettingsHelp.Provider provider = SettingsHelp.getProvider();
      Intent intent = provider == null ? null : helpIntent(provider);
      if (intent != null) {
        try {
          startActivity(intent);
        } catch (ActivityNotFoundException e) {
          // Nothing to open.
        }
      }
      return true;
    }

    private @Nullable Intent helpIntent(SettingsHelp.Provider provider) {
      Fragment screen = getSupportFragmentManager().findFragmentById(getContainerId());
      return provider.helpIntent(BasePreferencesActivity.this, screen);
    }
  }

  /** The name of the Help action: the screen's name and Help, as one phrase. */
  private CharSequence helpName(SettingsHelp.Provider provider) {
    CharSequence screen = getTitle();
    return screen == null
        ? provider.title(this)
        : getString(R.string.help_for_screen, screen);
  }

  /** [icon], in the colour of the app bar's own icons, so that it matches them. */
  private Drawable tintedForAppBar(Drawable icon) {
    TypedValue color = new TypedValue();
    if (!getTheme().resolveAttribute(androidx.appcompat.R.attr.colorControlNormal, color, true)) {
      return icon;
    }
    Drawable tinted = icon.mutate();
    tinted.setTint(color.data);
    return tinted;
  }

  /**
   * If action-bar back key button is pressed, end this sub-activity when there is no fragment in
   * the stack. Otherwise, it will go to last fragment.
   */
  @Override
  public void onBackPressed() {
    // Closes the activity if there is no fragment inside the stack. Otherwise the activity will has
    // a blank screen since there is no any fragment. onBackPressed() in Activity.java only handles
    // popBackStackImmediate(). This will close activity to avoid a blank screen.
    if (getSupportFragmentManager().getBackStackEntryCount() == 0) {
      finishAfterTransition();
    } else {
      super.onBackPressed();
    }
  }

  @Override
  protected void onPostCreate(@Nullable Bundle savedInstanceState) {
    super.onPostCreate(savedInstanceState);
    readActionBarFirst();
    // The bar exists now, so a title set before it did can be drawn on its lines.
    if (drawnTitle != null) {
      setTitle(drawnTitle);
    }
  }

  /**
   * Sets the app bar's title. The title may name the lines it is drawn on, with a line break: the
   * bar draws it that way, and a screen reader reads one phrase, without the break. A title with no
   * break is drawn and read as it always was.
   */
  @Override
  public void setTitle(@Nullable CharSequence title) {
    drawnTitle = title;
    if (title == null) {
      super.setTitle(null);
      return;
    }
    String spoken = title.toString().replace('\n', ' ');
    // The window's title, which a screen reader announces for the window, has no break in it.
    super.setTitle(spoken);
    showTitleWithItsLines(title, spoken);
  }

  /**
   * Draws the title in the app bar, on as many lines as it names, and lets it grow past one line
   * rather than being cut off at the end. The bar is as tall as its title needs, so the content
   * below it moves down and nothing is hidden.
   */
  private void showTitleWithItsLines(CharSequence drawn, CharSequence spoken) {
    Toolbar toolbar = findViewById(androidx.appcompat.R.id.action_bar);
    if (toolbar == null) {
      return;
    }
    TextView titleView = findTitleView(toolbar, spoken);
    if (titleView == null) {
      return;
    }
    titleView.setSingleLine(false);
    titleView.setMaxLines(Integer.MAX_VALUE);
    titleView.setEllipsize(null);
    titleView.setText(drawn);
    // The name is one phrase, however many lines it is drawn on.
    titleView.setContentDescription(spoken);
  }

  /** The app bar's title view: the bar's own title text, not its subtitle or its logo. */
  private static @Nullable TextView findTitleView(Toolbar toolbar, CharSequence title) {
    for (int i = 0; i < toolbar.getChildCount(); i++) {
      View child = toolbar.getChildAt(i);
      if (child instanceof TextView && TextUtils.equals(((TextView) child).getText(), title)) {
        return (TextView) child;
      }
    }
    return null;
  }

  /**
   * Keeps the action bar, with Navigate up and the screen's title, first in the reading order.
   * Android 15 and later draw the screen edge to edge, so the content starts at the top of the
   * screen, under the action bar, rather than below it. Both then start at the same place, and
   * Android puts the taller content first, so the action bar came last. Android only passes on the
   * order between views it gives to accessibility services, so both containers are given, though
   * they have nothing to focus themselves.
   */
  private void readActionBarFirst() {
    View actionBar = findViewById(androidx.appcompat.R.id.action_bar_container);
    View content = findViewById(android.R.id.content);
    if (actionBar == null || content == null) {
      return;
    }
    actionBar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    content.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    actionBar.setAccessibilityTraversalBefore(android.R.id.content);
  }

  /**
   * Prepares action bar
   *
   * @param icon Icon shows on action bar.
   */
  protected void prepareActionBar(@Nullable Drawable icon) {
    ActionBar actionBar = getSupportActionBar();
    if (FeatureSupport.isWatch(getApplicationContext())) {
      if (actionBar != null) {
        actionBar.hide();
      }
      return;
    }

    if (actionBar != null) {
      if (icon != null) {
        actionBar.setIcon(icon);
      }
      actionBar.setDisplayHomeAsUpEnabled(true);
    }

    if (FeatureSupport.isTv(getApplicationContext())) {
      hideBackButton();
    }
  }

  /** Hides the back button (or home) inside the action bar */
  private void hideBackButton() {
    ActionBar actionBar = getSupportActionBar();
    if (actionBar != null) {
      actionBar.setDisplayHomeAsUpEnabled(false);
    }
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    if (item.getItemId() == android.R.id.home) {
      onBackPressed();
      return true;
    }
    return super.onOptionsItemSelected(item);
  }

  /**
   * Gets Identifier of the container whose fragment(s) at the activity should use.
   *
   * @return The fragments container in the activity.
   */
  protected int getContainerId() {
    return DEFAULT_CONTAINER_ID;
  }

  /** Return {@code true} if the ancestor already handles fragment transaction. */
  protected boolean isDefaultFragmentTransactionHandled() {
    return false;
  }
}
