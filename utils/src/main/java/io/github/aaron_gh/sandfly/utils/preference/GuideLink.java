/*
 * Copyright 2026 SandFly contributors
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
package io.github.aaron_gh.sandfly.utils.preference;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import io.github.aaron_gh.sandfly.utils.R;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Opens the user guide at a section, for a module that does not depend on the app, such as the
 * braille display settings, whose dialogs send a user to the guide for troubleshooting.
 *
 * The app sets the opener, as it sets {@link SettingsHelp}'s provider. Where the guide is not
 * there, such as on a watch, the opener returns null and nothing opens.
 */
public final class GuideLink {

  /** Builds the intent that opens the guide, or the heading {@code section} of it, or null. */
  public interface Opener {
    @Nullable
    Intent intent(Context context, String section);
  }

  private static volatile @Nullable Opener opener;

  private GuideLink() {}

  /** Sets the opener. */
  public static void setOpener(@Nullable Opener newOpener) {
    opener = newOpener;
  }

  /** Opens the guide at {@code section}, and returns whether there was a guide to open. */
  public static boolean open(Context context, String section) {
    Opener current = opener;
    if (current == null) {
      return false;
    }
    Intent intent = current.intent(context, section);
    if (intent == null) {
      return false;
    }
    // A service, such as the braille keyboard, has no activity to start this one from.
    if (!(context instanceof Activity)) {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    context.startActivity(intent);
    return true;
  }

  /**
   * Opens the guide at {@code section}. Where there is no guide to open, says "Guide not
   * available", so that a Learn more button never does nothing.
   */
  public static void openOrSay(Context context, String section) {
    if (!open(context, section)) {
      Toast.makeText(context, R.string.guide_not_available, Toast.LENGTH_SHORT).show();
    }
  }
}
