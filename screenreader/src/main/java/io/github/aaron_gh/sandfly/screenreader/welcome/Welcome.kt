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
package io.github.aaron_gh.sandfly.screenreader.welcome

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils

/**
 * The welcome screen of a fresh install: whether it is due, and how to open it.
 *
 * The screen itself is in the phone source set, because a watch and a TV have no room for it and no
 * use for the phone instructions. So this names it as a class name and checks that it resolves: the
 * watch and TV builds answer null and show nothing.
 */
object Welcome {
  /** The activity that shows the welcome screen, in the phone source set. */
  private const val ACTIVITY_CLASS =
    "io.github.aaron_gh.sandfly.screenreader.welcome.WelcomeActivity"

  /** The setting that records that the welcome screen is done, written when Start is pressed. */
  private const val DONE_KEY = "pref_welcome_screen_done"

  /** Whether the welcome screen is done, so that it is not shown again. */
  @JvmStatic
  fun isDone(context: Context): Boolean =
    SharedPreferencesUtils.getSharedPreferences(context).getBoolean(DONE_KEY, false)

  /** Records that the welcome screen is done. */
  @JvmStatic
  fun markDone(context: Context) {
    SharedPreferencesUtils.getSharedPreferences(context).edit().putBoolean(DONE_KEY, true).apply()
  }

  /** An intent that shows the welcome screen, or null where this build has no such screen. */
  @JvmStatic
  fun intent(context: Context): Intent? {
    val intent = Intent().setClassName(context.packageName, ACTIVITY_CLASS)
    return if (context.packageManager.resolveActivity(intent, 0) != null) intent else null
  }

  /**
   * Whether the first launch of the app has to show the welcome screen: this is a fresh install and
   * not an update, so that someone who already uses the app never sees it, and it is not done.
   */
  @JvmStatic
  fun isDue(context: Context): Boolean =
    !isDone(context) && isFreshInstall(context) && intent(context) != null

  /** Whether the app was installed and never updated since. */
  private fun isFreshInstall(context: Context): Boolean =
    try {
      val info = context.packageManager.getPackageInfo(context.packageName, 0)
      info.firstInstallTime == info.lastUpdateTime
    } catch (e: PackageManager.NameNotFoundException) {
      false
    }
}
