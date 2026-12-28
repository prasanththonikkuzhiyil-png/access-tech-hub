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

package io.github.aaron_gh.sandfly.screenreader.update

import androidx.annotation.StringRes
import java.util.concurrent.atomic.AtomicBoolean

/**
 * An update window's hold on the download it started: it hears what the download is doing, and it
 * can stop it.
 *
 * The download runs on the updater's own thread, so every call to the [Listener] is made on the
 * main thread. A window that closes stops listening, and the download goes on with the progress
 * notification as it always did.
 */
class DownloadWatch {
  private val cancelled = AtomicBoolean(false)

  @Volatile internal var listener: Listener? = null

  /** Stops the download. What arrived stays, so the next download continues where this one stopped. */
  fun cancel() {
    cancelled.set(true)
  }

  internal fun isCancelled(): Boolean = cancelled.get()

  internal fun reportProgress(percent: Int, text: String) {
    listener?.onProgress(percent, text)
  }

  internal fun reportEnd(result: Result, @StringRes message: Int?) {
    listener?.onEnded(result, message)
  }

  /** What the update window shows as the download runs. */
  interface Listener {
    /** The download's percentage, or -1 while it is unknown, and the line that goes with it. */
    fun onProgress(percent: Int, text: String)

    /** The download is over: [message] says how it ended, and [result] says what comes next. */
    fun onEnded(result: Result, @StringRes message: Int?)
  }

  /** How a download that a window followed ended, and what the window does then. */
  enum class Result {
    /** The APK is downloaded. The window says so and offers Install. */
    DOWNLOADED,
    /** The download failed, and another try may work. */
    FAILED,
    /** The user stopped the download. */
    CANCELED,
    /** Android opened the setting that lets the app install apps, so the download waits. */
    NEEDS_PERMISSION,
    /** Another download is already running. */
    BUSY,
    /** The install prompt is about to open, so the window closes. */
    INSTALLING,
  }
}
