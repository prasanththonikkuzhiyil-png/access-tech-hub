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

import android.app.Activity
import android.content.DialogInterface
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.StringRes
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.utils.material.A11yAlertDialogWrapper

/**
 * The window that offers a new build, and follows its download.
 *
 * The window used to close as soon as its button was chosen, leaving the download to a
 * notification. It now stays open: it shows the percentage and a status line until the download
 * ends, and its Cancel button stops the download. When the download ends the window says how it
 * ended, and offers Install for the file that is now on the device, until the install prompt opens.
 *
 * The percentage is said at each quarter, as the progress of an update has always been announced,
 * so that the download can be followed without reading the window.
 */
internal class UpdateDialog(private val activity: Activity, private val update: UpdateInfo) :
  DownloadWatch.Listener {
  private val progress =
    ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
      max = PERCENT_MAX
      isIndeterminate = true
      visibility = View.GONE
    }

  private val status =
    TextView(activity).apply {
      setTextAppearance(android.R.style.TextAppearance_Material_Body1)
      visibility = View.GONE
      val padding = dp(8)
      setPadding(0, padding, 0, padding)
    }

  private val watch = DownloadWatch()
  private lateinit var dialog: A11yAlertDialogWrapper
  private var positive: Button? = null
  private var negative: Button? = null

  /** Whether the new build is on the device already, so that the window offers Install. */
  private var ready = false

  /** Whether the window started the download, whose progress it shows until the download ends. */
  private var downloading = false

  /** Whether the window handed a downloaded file to the installer, which opens the prompt. */
  private var installing = false

  /** The quarter the window last said, so that the percentage is not said at every update. */
  private var saidQuarter = 0

  /** Shows the window, and keeps it open until the download ends or the install prompt opens. */
  fun show() {
    ready = Updater.hasDownloadedUpdate(activity, update.build)
    val column =
      LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        val padding = dp(24)
        setPadding(padding, 0, padding, 0)
        // The notes scroll in an area of their own, so that the title and the buttons keep their
        // place however long the notes are and however large the text.
        if (!update.move) {
          addView(notes())
          addView(hint())
        }
        addView(progress)
        addView(status)
      }
    val builder =
      A11yAlertDialogWrapper.materialDialogBuilder(activity)
        .setTitle(title())
        .setView(column)
        .setPositiveButton(buttonLabel()) { _, _ -> }
        .setNegativeButton(android.R.string.cancel) { _, _ -> }
        .setCancelable(true)
    if (update.move) builder.setMessage(message())
    dialog = builder.create()
    // A closed window has nothing left to show, and the download goes on without it.
    dialog.setOnDismissListener { watch.listener = null }
    dialog.show()
    watch.listener = this
    positive = dialog.getButton(DialogInterface.BUTTON_POSITIVE)
    negative = dialog.getButton(DialogInterface.BUTTON_NEGATIVE)
    // Choosing a button keeps the window open: the download's end closes it, not the tap.
    positive?.setOnClickListener { start() }
    negative?.setOnClickListener { if (downloading) cancelDownload() else close() }
  }

  /** Downloads the new build, or installs it when it is on the device already. */
  private fun start() {
    if (downloading || installing) return
    if (ready) {
      installing = true
      positive?.isEnabled = false
      Updater.install(
        activity,
        update.downloadUrl,
        update.apiDownloadUrl,
        update.size,
        update.build,
        watch,
      )
      return
    }
    downloading = true
    // The start is said by itself, so the first quarter said is 25%.
    saidQuarter = 0
    progress.isIndeterminate = true
    progress.visibility = View.VISIBLE
    say(activity.getString(R.string.update_downloading))
    // While the download runs, Cancel is the only button, and it stops the download.
    positive?.visibility = View.GONE
    Updater.install(
      activity,
      update.downloadUrl,
      update.apiDownloadUrl,
      update.size,
      update.build,
      watch,
    )
  }

  private fun cancelDownload() {
    watch.cancel()
    say(activity.getString(R.string.update_download_canceling))
    negative?.isEnabled = false
  }

  override fun onProgress(percent: Int, text: String) {
    if (!downloading) return
    progress.isIndeterminate = percent < 0
    if (percent >= 0) progress.progress = percent
    val line = text.ifEmpty { activity.getString(R.string.update_downloading) }
    status.visibility = View.VISIBLE
    status.text = line
    progress.contentDescription = line
    if (percent < 0) return
    val quarter = percent / SAID_QUARTER_PERCENT
    if (quarter > saidQuarter) {
      saidQuarter = quarter
      status.announceForAccessibility(line)
    }
  }

  override fun onEnded(result: DownloadWatch.Result, @StringRes message: Int?) {
    downloading = false
    installing = false
    if (result == DownloadWatch.Result.INSTALLING) {
      // The install prompt opens over the window, which has nothing left to show.
      close()
      return
    }
    negative?.isEnabled = true
    positive?.isEnabled = true
    if (result == DownloadWatch.Result.DOWNLOADED) {
      ready = true
      progress.isIndeterminate = false
      progress.progress = PERCENT_MAX
    } else {
      progress.visibility = View.GONE
    }
    message?.let { say(activity.getString(it)) }
    positive?.setText(buttonLabel())
    positive?.visibility = View.VISIBLE
  }

  /** Closes the window, unless it went with the screen that showed it. */
  private fun close() {
    try {
      if (dialog.isShowing) dialog.dismiss()
    } catch (e: RuntimeException) {
      LogUtils.w(TAG, "Cannot close the update window: %s", e)
    }
  }

  /** Shows [line] as the window's status, and says it. */
  private fun say(line: String) {
    status.visibility = View.VISIBLE
    status.text = line
    progress.contentDescription = line
    status.announceForAccessibility(line)
  }

  private fun buttonLabel(): Int =
    if (ready) R.string.update_dialog_install else R.string.update_dialog_download

  private fun title(): String =
    if (update.move) activity.getString(R.string.update_move_title)
    else activity.getString(R.string.update_dialog_title, update.build)

  private fun message(): String =
    if (update.move) activity.getString(R.string.update_move_dialog_message)
    else
      update.changes
        .joinToString("\n")
        .ifEmpty { activity.getString(R.string.update_notification_text, update.build) }

  /**
   * The notes, in a scroll area no taller than [NOTES_SCREEN_SHARE] of the screen. The dialog's
   * message held them before, and a long list of notes pushed the title above the top of the screen
   * and the buttons below the bottom, where the screen reader could not reach them.
   */
  private fun notes(): ScrollView {
    val text =
      TextView(activity).apply {
        setTextAppearance(android.R.style.TextAppearance_Material_Body1)
        this.text = message()
        val padding = dp(8)
        setPadding(0, padding, 0, padding)
        isFocusable = true
      }
    val screen = activity.resources.displayMetrics
    val width = (screen.widthPixels - dp(24) * 2).coerceAtLeast(1)
    text.measure(
      View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.AT_MOST),
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
    )
    val tallest = (screen.heightPixels * NOTES_SCREEN_SHARE).toInt()
    return ScrollView(activity).apply {
      isFocusable = true
      addView(text)
      layoutParams =
        LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT,
          minOf(text.measuredHeight, tallest),
        )
    }
  }

  /** Says that the update notification carries the same download, the way that needs no button. */
  private fun hint(): TextView =
    TextView(activity).apply {
      setTextAppearance(android.R.style.TextAppearance_Material_Body2)
      text = activity.getString(R.string.update_dialog_notification_hint)
      val padding = dp(8)
      setPadding(0, padding, 0, padding)
    }

  private fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density).toInt()

  companion object {
    private const val TAG = "UpdateDialog"

    /** How much of the screen the notes may take, leaving the title and the buttons their room. */
    private const val NOTES_SCREEN_SHARE = 0.55f
    private const val PERCENT_MAX = 100
    private const val SAID_QUARTER_PERCENT = 25
  }
}
