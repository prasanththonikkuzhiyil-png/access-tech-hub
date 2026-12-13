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

package io.github.aaron_gh.sandfly.screenreader.report

import android.content.Context
import android.text.format.DateUtils
import io.github.aaron_gh.sandfly.screenreader.R

/** When a draft was last changed, as the reporter sees it. */
object ReportTimes {
  /** When [millis] was, such as "5 minutes ago", or "just now" within a minute. */
  @JvmStatic
  fun timeAgo(context: Context, millis: Long): CharSequence {
    val now = System.currentTimeMillis()
    return if (now - millis < DateUtils.MINUTE_IN_MILLIS) context.getString(R.string.report_just_now)
    else DateUtils.getRelativeTimeSpanString(millis, now, DateUtils.MINUTE_IN_MILLIS)
  }
}
