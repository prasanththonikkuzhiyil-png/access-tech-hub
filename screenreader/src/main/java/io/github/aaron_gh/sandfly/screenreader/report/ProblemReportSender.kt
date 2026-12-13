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

import android.app.Activity
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import androidx.annotation.MainThread
import androidx.annotation.VisibleForTesting
import androidx.annotation.WorkerThread
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * Sends problem reports to the developer: builds the report as the text of an email, and opens the
 * reporter's own mail app with it, so that the report leaves the phone through their mail account
 * rather than through a server of ours. The report can be read in the mail app before it is sent.
 */
object ProblemReportSender {
  enum class Result {
    /** The mail app opened with the report in it. */
    OPENED,
    /** The device has no app that sends email. */
    NO_MAIL_APP,
    /** The report could not be built, such as when there was no memory for its log. */
    NOT_SENT,
  }

  private const val TAG = "ProblemReportSender"

  /** The address that reports go to: the developer's. */
  const val REPORT_ADDRESS = "accesstechhub@gmail.com"

  private const val LOG_LINES = 10_000

  /** The most lines and characters of the log of each of SandFly's other processes. */
  private const val OTHER_LOG_LINES = 3_000
  private const val MAX_OTHER_LOG = 100_000

  /**
   * The most lines and characters of the gesture log: this process's last lines with the gesture
   * tag, which the main log reaches back only a few seconds for at Debug level.
   */
  internal const val GESTURE_LOG_LINES = 2_000
  internal const val MAX_GESTURE_LOG = 60_000
  private const val GESTURE_TAG = "SandFlyGesture"
  private const val MAX_GESTURE_LINE = 1_000

  /**
   * The lowest priority of this process's log lines that a report holds: debug. Verbose lines come
   * many a second while SandFly reads, and would leave room for only the last second or two.
   */
  internal const val MAIN_LOG_PRIORITY = "*:D"

  /** The folder of the IDs of SandFly's other processes, by process name. */
  private const val PROCESS_IDS_DIR = "process-ids"
  private const val LOG_TIMEOUT_SECONDS = 5L

  // One thread at most, which ends when idle.
  private val executor = ThreadPoolExecutor(0, 1, 30, TimeUnit.SECONDS, LinkedBlockingQueue())
  private val mainHandler = Handler(Looper.getMainLooper())

  // One thread at most, which ends when idle. Not [executor], whose report can take a moment to
  // build and would delay a read that has to come before the report form's own output.
  private val snapshotExecutor =
    ThreadPoolExecutor(0, 1, 30, TimeUnit.SECONDS, LinkedBlockingQueue())
  private val logSnapshot =
    ReportLogSnapshot(
      submit = { task -> snapshotExecutor.submit(task) },
      elapsedMs = { SystemClock.elapsedRealtime() },
      postDelayed = { task, delayMs -> mainHandler.postDelayed(task, delayMs) },
      removeCallbacks = { task -> mainHandler.removeCallbacks(task) },
    )

  // Holds no activity, so it can stay in each activity's lifecycle.
  private val reportActivityObserver =
    object : DefaultLifecycleObserver {
      override fun onStart(owner: LifecycleOwner) {
        logSnapshot.activityStarted(System.identityHashCode(owner))
      }

      override fun onStop(owner: LifecycleOwner) {
        val activity = owner as? Activity ?: return
        if (activity.isChangingConfigurations) return
        val screenOn = activity.getSystemService(PowerManager::class.java)?.isInteractive != false
        logSnapshot.activityStopped(System.identityHashCode(owner), screenOn)
      }

      override fun onDestroy(owner: LifecycleOwner) {
        val activity = owner as? Activity ?: return
        if (!activity.isChangingConfigurations) logSnapshot.endVisit(System.identityHashCode(activity))
      }
    }

  /** True from [send] until the mail app opens or the report fails to be built. */
  @Volatile
  var isSending = false
    private set

  /**
   * Call when a report screen is shown in [activity]. Starts a visit to the report screens, with a
   * snapshot of the logcat text read off the main thread, if none is open. See [ReportLogSnapshot].
   */
  @MainThread
  fun reportScreenShown(activity: FragmentActivity) {
    activity.lifecycle.addObserver(reportActivityObserver)
    logSnapshot.screenShown(System.identityHashCode(activity), snapshotRead(activity))
  }

  /** Call when a report form is opened: reads a snapshot if the visit has none. */
  @MainThread
  fun reportFormOpened(activity: FragmentActivity) {
    logSnapshot.readIfMissing(snapshotRead(activity))
  }

  /**
   * Call when Include SandFly log changes. Turning it off drops the snapshot, and no later form of
   * the visit reads one.
   */
  @MainThread
  fun includeLogChanged(activity: FragmentActivity, include: Boolean) {
    if (include) logSnapshot.logTurnedOn(snapshotRead(activity)) else logSnapshot.logTurnedOff()
  }

  /** Call when the list of reports closes, which ends the visit. */
  @MainThread
  fun reportListClosed() {
    logSnapshot.endVisit()
  }

  /**
   * Builds the [report] as an email, with SandFly's log if [withLog], and opens the mail app with
   * it, addressed to [REPORT_ADDRESS]. Calls [done] on the main thread with the result. The logcat
   * text is the snapshot read when the report screens opened, or the log at the time of sending if
   * there is none or [inMultiWindow], where the reporter can reproduce a problem in the other pane.
   * The head sections are always read at the time of sending.
   */
  @MainThread
  fun send(
    context: Context,
    report: ProblemReport,
    withLog: Boolean,
    inMultiWindow: Boolean,
    done: (Result) -> Unit,
  ) {
    isSending = true
    val appContext = context.applicationContext
    if (!withLog || inMultiWindow) logSnapshot.discard()
    val snapshot = logSnapshot.current()
    executor.execute {
      val text =
        try {
          val withLogcat =
            if (withLog) report.copy(log = logWithCrash(appContext, logSnapshot.await(snapshot)))
            else report
          withLogcat.toText()
        } catch (e: Throwable) {
          // Building the log copies up to 100,000 characters several times, which can run out of
          // memory on a watch.
          LogUtils.e(TAG, "Report not built: %s", e)
          null
        }
      mainHandler.post {
        isSending = false
        if (text == null) {
          done(Result.NOT_SENT)
          return@post
        }
        val result = openMailApp(appContext, emailSubject(report), text)
        if (result == Result.OPENED) logSnapshot.clearSent(snapshot)
        done(result)
      }
    }
  }

  /**
   * Opens the mail app on an email to [REPORT_ADDRESS], with [subject] and [body]. The reporter
   * sends it from the mail app, so the report never leaves the phone without them seeing it.
   */
  @MainThread
  private fun openMailApp(context: Context, subject: String, body: String): Result {
    val intent =
      Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$REPORT_ADDRESS"))
        .putExtra(Intent.EXTRA_SUBJECT, subject)
        .putExtra(Intent.EXTRA_TEXT, body)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
      context.startActivity(intent)
      Result.OPENED
    } catch (e: ActivityNotFoundException) {
      LogUtils.w(TAG, "No mail app to send the report: %s", e)
      Result.NO_MAIL_APP
    } catch (e: RuntimeException) {
      LogUtils.w(TAG, "The mail app did not open: %s", e)
      Result.NOT_SENT
    }
  }

  /** The subject of the report's email: its type and its title. */
  @VisibleForTesting
  internal fun emailSubject(report: ProblemReport): String =
    "Access Tech Screen Reader report: ${report.type} - ${report.oneLineTitle}"

  /**
   * The log, after SandFly's last crash, last turn-off and main thread stalls if there were any,
   * which the log doesn't reach back to, how its last processes ended, the accessibility services
   * turned on, the last volume key and Enter key events, focus returns after Back, activations of
   * the focused item, macro Actions condition checks, speech that apps caused by themselves, audio
   * changes, typing from Gboard's popup, passthrough region changes, edge menu touches, short main
   * thread stalls, send button presses, screen-off speech, keys pressed in keyboard shortcut dialogs,
   * gesture trainer tries, moves through text with reading controls and the windows on the screen
   * when Report a problem was opened, then the last gesture lines, and then the ends of the logs of
   * SandFly's other processes, such as the one that runs on-device AI.
   */
  @WorkerThread
  private fun logWithCrash(context: Context, snapshot: LogcatSnapshot?): String? {
    val crash = CrashLog.read(context)
    val turnOff = TurnOffLog.read(context)
    val stalls = StallLog.read(context)
    val exits = ExitReasons.describe(context)
    val services = EnabledServices.describe(context)
    val battery = BatteryNotes.describe(context)
    val volumeKeys = VolumeKeyLog.read()
    val enterKeys = EnterKeyLog.read()
    val focusAfterBack = ReportNotes.focusAfterBack.read()
    val activation = ReportNotes.activation.read()
    val macroConditions = ReportNotes.macroConditions.read()
    val appSpeech = ReportNotes.appSpeech.read()
    val audio = ReportNotes.audio.read()
    val gboardPopup = ReportNotes.gboardPopup.read()
    val passthrough = ReportNotes.passthrough.read()
    val edgeMenu = ReportNotes.edgeMenu.read()
    val shortStalls = ReportNotes.shortStalls.read()
    val sendButton = ReportNotes.sendButton.read()
    val screenOff = ReportNotes.screenOff.read()
    val shortcutDialog = ReportNotes.shortcutDialog.read()
    val gestureTrainer = ReportNotes.gestureTrainer.read()
    val textMoves = ReportNotes.textMoves.read()
    val windows = ReportNotes.windows.read()
    val others = snapshot?.others ?: otherProcessLogs(context)
    val log = snapshot?.main ?: readLog(Process.myPid(), LOG_LINES, MAIN_LOG_PRIORITY)
    val gestures = snapshot?.gestures ?: readGestureLog(Process.myPid()).orEmpty()
    val sections =
      listOf(
        "Last crash" to crash,
        "Last turn-off" to turnOff,
        "Main thread stalls" to stalls,
        "Process exits" to exits,
        "Enabled accessibility services" to services,
        "Battery use" to battery,
        "Volume key log" to volumeKeys,
        "Enter key log" to enterKeys,
        "Focus after Back log" to focusAfterBack,
        "Activation log" to activation,
        "Macro Actions conditions log" to macroConditions,
        "App speech log" to appSpeech,
        "Audio log" to audio,
        "Gboard popup log" to gboardPopup,
        "Passthrough region log" to passthrough,
        "Edge menu log" to edgeMenu,
        "Short main thread stalls" to shortStalls,
        "Send button log" to sendButton,
        "Screen off log" to screenOff,
        "Keyboard shortcut dialog log" to shortcutDialog,
        "Gesture trainer log" to gestureTrainer,
        "Text navigation log" to textMoves,
        "Windows log" to windows,
      )
    if (sections.all { it.second == null } && others.isEmpty() && gestures.isEmpty()) {
      return log
    }
    val head =
      sections.joinToString("") { (title, text) -> if (text == null) "" else "$title:\n$text\n\n" } +
        (if (sections.all { it.second == null }) "" else "Log:\n")
    return joinLog(head, log.orEmpty(), gestures, others)
  }

  /**
   * [head], as much of the end of [log] as fits in [ProblemReport.MAX_LOG], the gesture lines
   * under their heading, and the other processes' logs.
   */
  @VisibleForTesting
  internal fun joinLog(head: String, log: String, gestures: String, others: String): String {
    val gestureSection = gestureSection(gestures)
    val room =
      (ProblemReport.MAX_LOG - head.length - gestureSection.length - others.length).coerceAtLeast(0)
    return head + log.takeLast(room) + gestureSection + others
  }

  private fun gestureSection(gestures: String): String =
    if (gestures.isEmpty()) "" else "\n\nGesture log:\n$gestures"


  /**
   * Reads the logcat text for a snapshot, null when [activity] is in multi-window mode. The read
   * gives null if logcat gives no main log, so that Send reads the log itself.
   */
  private fun snapshotRead(activity: FragmentActivity): Callable<LogcatSnapshot?>? {
    if (activity.isInMultiWindowMode) return null
    val context = activity.applicationContext
    return Callable<LogcatSnapshot?> {
      val main =
        readLog(Process.myPid(), LOG_LINES, MAIN_LOG_PRIORITY)?.takeIf { it.isNotBlank() }
          ?: return@Callable null
      val gestures = readGestureLog(Process.myPid()).orEmpty()
      val others = otherProcessLogs(context)
      val room =
        (ProblemReport.MAX_LOG - gestureSection(gestures).length - others.length)
          .coerceAtLeast(0)
      LogcatSnapshot(main.takeLast(room), others, gestures)
    }
  }

  /**
   * Remembers this process's ID under its name, so that a report includes its log even after it
   * has ended. Call it when one of SandFly's processes starts: the screen reader's, and others such
   * as on-device AI's.
   */
  @JvmStatic
  fun rememberProcess(context: Context, name: String) {
    try {
      val dir = File(context.noBackupFilesDir, PROCESS_IDS_DIR).apply { mkdirs() }
      File(dir, name).writeText(Process.myPid().toString())
    } catch (e: IOException) {
      LogUtils.w(TAG, "Cannot remember the process %s: %s", name, e)
    }
  }

  /** The ends of the logs of SandFly's processes other than this one, each under its name. */
  @WorkerThread
  private fun otherProcessLogs(context: Context): String {
    val pids = LinkedHashMap<Int, String>()
    // Processes that ran since, whose logs are still in the log buffer if they have ended.
    File(context.noBackupFilesDir, PROCESS_IDS_DIR).listFiles()?.forEach { file ->
      val text =
        try {
          file.readText()
        } catch (e: IOException) {
          LogUtils.w(TAG, "Cannot read the process ID %s: %s", file.name, e)
          return@forEach
        }
      text.trim().toIntOrNull()?.let { pids[it] = file.name }
    }
    try {
      context.getSystemService(ActivityManager::class.java)?.runningAppProcesses?.forEach {
        if (it.processName.startsWith(context.packageName)) pids[it.pid] = it.processName
      }
    } catch (e: RuntimeException) {
      LogUtils.w(TAG, "Cannot list SandFly's processes: %s", e)
    }
    pids.remove(Process.myPid())
    val logs = StringBuilder()
    for ((pid, name) in pids) {
      val log =
        readLog(pid, OTHER_LOG_LINES, MAIN_LOG_PRIORITY)?.takeIf { it.isNotBlank() } ?: continue
      logs.append("\n\nLog of ").append(name).append(":\n")
      logs.append(log.takeLast(MAX_OTHER_LOG))
    }
    return logs.toString()
  }

  /**
   * The last [lines] lines of the log of process [pid], or null if logcat cannot be run, with only
   * the lines of [priority] or higher, in logcat's filter format, if it isn't null.
   */
  @WorkerThread
  internal fun readLog(pid: Int, lines: Int, priority: String? = null): String? {
    val process =
      try {
        ProcessBuilder(
            "logcat",
            "-d",
            "-v",
            "threadtime",
            "-t",
            lines.toString(),
            "--pid",
            pid.toString(),
            *listOfNotNull(priority).toTypedArray(),
          )
          .redirectErrorStream(true)
          .start()
      } catch (e: IOException) {
        LogUtils.w(TAG, "Cannot run logcat: %s", e)
        return null
      }
    return try {
      val log = compact(process.inputStream.bufferedReader().use { it.readText() })
      process.waitFor(LOG_TIMEOUT_SECONDS, TimeUnit.SECONDS)
      if (log.length <= ProblemReport.MAX_LOG) log
      else log.takeLast(ProblemReport.MAX_LOG).substringAfter('\n')
    } catch (e: IOException) {
      LogUtils.w(TAG, "Cannot read the log: %s", e)
      null
    } catch (e: InterruptedException) {
      Thread.currentThread().interrupt()
      null
    } finally {
      process.destroy()
    }
  }

  /**
   * The last [GESTURE_LOG_LINES] lines of process [pid] with the gesture tag, at most
   * [MAX_GESTURE_LOG] characters, or null if logcat cannot be run.
   */
  @WorkerThread
  private fun readGestureLog(pid: Int): String? {
    // No -t: logcat counts those lines before it filters by tag, which would leave only the
    // gesture lines among the last lines of the whole log.
    val process =
      try {
        ProcessBuilder(
            "logcat",
            "-d",
            "-v",
            "threadtime",
            "--pid",
            pid.toString(),
            "-s",
            "$GESTURE_TAG:V",
          )
          .redirectErrorStream(true)
          .start()
      } catch (e: IOException) {
        LogUtils.w(TAG, "Cannot run logcat: %s", e)
        return null
      }
    return try {
      val log =
        process.inputStream.bufferedReader().use {
          lastLines(it, GESTURE_LOG_LINES, MAX_GESTURE_LOG)
        }
      process.waitFor(LOG_TIMEOUT_SECONDS, TimeUnit.SECONDS)
      log
    } catch (e: IOException) {
      LogUtils.w(TAG, "Cannot read the gesture log: %s", e)
      null
    } catch (e: InterruptedException) {
      Thread.currentThread().interrupt()
      null
    } finally {
      process.destroy()
    }
  }

  /**
   * The last [maxLines] lines of [reader], at most [maxChars] characters in all, without logcat's
   * buffer headings. Holds no more than that while it reads; longer lines are cut.
   */
  @VisibleForTesting
  internal fun lastLines(reader: BufferedReader, maxLines: Int, maxChars: Int): String {
    val lines = ArrayDeque<String>()
    var chars = 0
    while (true) {
      val line = reader.readLine() ?: break
      if (line.isEmpty() || line.startsWith(LOGCAT_HEADING)) continue
      val kept =
        if (line.length > MAX_GESTURE_LINE) line.substring(0, MAX_GESTURE_LINE) + "…" else line
      lines.addLast(kept)
      chars += kept.length + 1
      while (lines.isNotEmpty() && (lines.size > maxLines || chars - 1 > maxChars)) {
        chars -= lines.removeFirst().length + 1
      }
    }
    return lines.joinToString("\n")
  }

  private const val LOGCAT_HEADING = "--------- "

  /**
   * Leaves out the Debug lines that repeat each feedback part ("Actors: act()" logs what
   * "Pipeline: execute()" logged just before) and shortens the "Pipeline: execute()" lines, which
   * otherwise fill most of a report's log in a few seconds of moving around.
   */
  @VisibleForTesting
  internal fun compact(log: String): String {
    if (!log.contains(PIPELINE_MARKER) && !log.contains(ACTORS_MARKER)) return log
    return log
      .split('\n')
      .filterNot { it.contains(ACTORS_MARKER) }
      .joinToString("\n") {
        if (it.length > MAX_PIPELINE_LINE && it.contains(PIPELINE_MARKER)) {
          it.substring(0, MAX_PIPELINE_LINE) + "…"
        } else {
          it
        }
      }
  }

  private const val PIPELINE_MARKER = " Pipeline: execute() "
  private const val ACTORS_MARKER = " Actors: act() "
  private const val MAX_PIPELINE_LINE = 300
}
