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
package io.github.aaron_gh.sandfly.utils;

import android.app.Activity;
import android.content.res.Configuration;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;

/**
 * The colour of the icons in the system bars. The app draws edge to edge, so the status bar is the
 * colour of the screen under it: its icons have to be dark on a light screen and light on a dark
 * one, or the time, the signal, Wi-Fi and the battery are invisible.
 */
public final class WindowAppearance {

  private WindowAppearance() {}

  /**
   * Makes the status bar's icons follow the screen's background: dark icons when the phone is in
   * light mode, light icons when it is in dark mode. Call it as the screen is created, and again if
   * the screen changes the mode itself.
   */
  public static void applyStatusBarIconColor(Activity activity) {
    boolean darkMode =
        (activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
            == Configuration.UI_MODE_NIGHT_YES;
    Window window = activity.getWindow();
    // A window makes its decor view the first time it is asked for one, and until it has one it
    // cannot answer for the appearance of its bars: asking it earlier crashes. Asking for the view
    // here makes the window able to answer, and is safe at any time, including as the screen is
    // created and before it has shown anything.
    View decorView = window.getDecorView();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      WindowInsetsController controller = window.getInsetsController();
      if (controller != null) {
        controller.setSystemBarsAppearance(
            darkMode ? 0 : WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
        return;
      }
    }
    // Before Android 11, and on Android 11 and later until the view is attached to the window: the
    // older flag, which the platform applies when the view is attached.
    int flags = decorView.getSystemUiVisibility();
    decorView.setSystemUiVisibility(
        darkMode
            ? flags & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            : flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
  }
}
