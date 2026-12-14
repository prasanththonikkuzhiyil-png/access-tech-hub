/*
 * Copyright 2026 Backtalk contributors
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

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import androidx.annotation.NonNull;
import io.github.aaron_gh.sandfly.screenreader.R;

/**
 * Opens the ways of reaching the app's makers, without ever putting an address, a number or a link
 * on screen: a phone with no app for one of them says so in words instead.
 */
final class HelpLinks {

  private HelpLinks() {}

  /** Starts {@code intent} with whichever app can, and says so when none can. */
  static void start(@NonNull Context context, @NonNull Intent intent) {
    try {
      context.startActivity(intent);
    } catch (ActivityNotFoundException e) {
      Toast.makeText(context, R.string.help_link_unavailable, Toast.LENGTH_LONG).show();
    }
  }
}
