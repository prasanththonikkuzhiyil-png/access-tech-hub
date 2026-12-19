/*
 * Copyright (C) 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package io.github.aaron_gh.sandfly.material.preference;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import androidx.core.view.ViewCompat;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceViewHolder;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The class is used to inherit the {@link PreferenceCategory} for the phone platform, so that the
 * title of a category is a heading: a screen reader can move from one section of a settings screen
 * to the next, as it can on the watch, whose Compose category is a heading.
 */
public class AccessibilitySuitePreferenceCategory extends PreferenceCategory {

  public AccessibilitySuitePreferenceCategory(Context context) {
    super(context);
  }

  public AccessibilitySuitePreferenceCategory(Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
  }

  @Override
  public void onBindViewHolder(PreferenceViewHolder holder) {
    super.onBindViewHolder(holder);
    // The title of a category is a heading, so that a screen reader can move from one section of a
    // settings screen to the next, as it can on the watch, whose Compose category is a heading.
    // Headings exist from Android 9; before that this does nothing.
    View title = holder.findViewById(android.R.id.title);
    if (title != null) {
      ViewCompat.setAccessibilityHeading(title, true);
    }
  }
}
