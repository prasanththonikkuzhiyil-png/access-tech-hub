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

package io.github.aaron_gh.sandfly.screenreader.report

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.ActivityManager
import android.content.ContentValues
import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import androidx.preference.PreferenceManager
import io.github.aaron_gh.sandfly.screenreader.BuildConfig
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.SandFlyService
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiService
import io.github.aaron_gh.sandfly.screenreader.backup.SettingsBackup
import io.github.aaron_gh.sandfly.screenreader.pause.PauseController
import io.github.aaron_gh.sandfly.screenreader.scripting.Scripts
import io.github.aaron_gh.sandfly.screenreader.soundthemes.SoundThemes
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Checks the screen reader from base to advanced, records the detailed problem log while it does,
 * and saves one plain text report to the problem folder in Downloads.
 */
object ProblemTest {

  private const val FOLDER = "Access Tech Screen Reader"

  /** The release endpoint the update check reads, so that the test reaches the same server. */
  private const val UPDATE_URL =
    "https://api.github.com/repos/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest"

  /** Told when the test is over. */
  fun interface Listener {
    fun done(allPassed: Boolean, saved: Boolean, summary: String)
  }

  /** One thing the test looked at, with pass or fail and a one-line reason. */
  private data class Check(val name: String, val passed: Boolean, val reason: String)

  /** The speech engine in use, for the device section of the report. */
  private data class SpeechFacts(val engine: String, val voice: String, val languages: Int)

  private const val MB = 1024L * 1024L

  @JvmStatic
  fun run(context: Context, listener: Listener) {
    val app = context.applicationContext
    val marker = "Test start: " + stamp()
    // The detailed log is on for the window of the test, so the report shows what the reader did.
    ProblemLogFile.setDetailed(true)
    ProblemLogFile.record(marker)
    Thread {
      val checks = ArrayList<Check>()
      var speechFacts: SpeechFacts? = null
      // Each check stands alone: one that throws is reported as itself, and the rest still run.
      fun add(check: () -> Check) {
        try {
          checks.add(check())
        } catch (t: Throwable) {
          checks.add(Check("A check could not run", false, t.toString()))
        }
      }
      add { checkService(app) }
      add {
        val speech = checkSpeech(app)
        speechFacts = speech.second
        speech.first
      }
      add { checkSoundAndVibration(app) }
      add { checkStorage(app) }
      add { checkNetwork(app) }
      add { checkTheme(app) }
      add { checkScripts(app) }
      add { checkSettingsAndBackup(app) }
      add { checkBraille(app) }
      add { checkKeyboard(app) }
      var saved: Uri? = null
      try {
        // The report reads the log, so it is built before the detailed level goes off again.
        val report = buildReport(app, checks, marker, speechFacts)
        saved = ProblemLogFile.saveText(app, "problem-test-" + stamp() + ".txt", report)
      } finally {
        // Only the test's window: nothing leaves the detailed level on.
        ProblemLogFile.setDetailed(false)
      }
      val failed = checks.count { !it.passed }
      val summary =
        if (failed == 0) {
          app.getString(R.string.problem_test_all_passed)
        } else {
          app.getString(R.string.problem_test_some_failed, failed, checks.size)
        }
      Handler(Looper.getMainLooper()).post { listener.done(failed == 0, saved != null, summary) }
    }.start()
  }

  /**
   * Whether this app's accessibility service is turned on. Asked of the accessibility manager, not
   * of a Settings key: Android 14 and later refuse those keys to an app at our target SDK, which
   * would report a service that is running as off.
   */
  private fun serviceListed(context: Context): Boolean {
    return enabledServices(context).any { info ->
      info.packageName == context.packageName && info.name.contains("SandFlyService")
    }
  }

  /** The services the phone has turned on, as the accessibility manager reports them. */
  private fun enabledServices(context: Context): List<android.content.pm.ServiceInfo> {
    val manager =
      context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return emptyList()
    return manager
      .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
      .mapNotNull { it.resolveInfo?.serviceInfo }
  }

  /** Whether the service is enabled and running, in one line. */
  private fun serviceState(context: Context): String {
    val listed = serviceListed(context)
    val running = SandFlyService.getInstance() != null
    return when {
      !running -> if (listed) "enabled in Settings but not running" else "not enabled in Settings"
      !listed -> "running, and not listed by the accessibility manager"
      PauseController.isPaused() -> "enabled and running, paused"
      SandFlyService.isServiceActive() -> "enabled and running"
      else -> "enabled and running, not active"
    }
  }

  /**
   * Whether our accessibility service is on. It is running that decides: Android does not run a
   * service that is turned off, and the manager's list has been seen to leave out a service that is
   * running, which reported a working reader as off. The list is still asked, and a service it does
   * not list says so.
   */
  private fun checkService(context: Context): Check {
    val running = SandFlyService.getInstance() != null
    return Check("Accessibility service", running, serviceState(context))
  }

  private fun checkSpeech(context: Context): Pair<Check, SpeechFacts?> {
    var engine: TextToSpeech? = null
    val started = CountDownLatch(1)
    val spoken = CountDownLatch(1)
    var startedOk = false
    var saidOk = false
    var error = ""
    try {
      engine =
        TextToSpeech(context) { status ->
          startedOk = status == TextToSpeech.SUCCESS
          started.countDown()
        }
      if (!started.await(8, TimeUnit.SECONDS)) {
        return (Check("Speech engine", false, "the engine did not start within 8 seconds")) to null
      }
      if (!startedOk) {
        return (Check("Speech engine", false, "the engine failed to start")) to null
      }
      val tts = engine ?: return (Check("Speech engine", false, "the engine could not be made")) to null
      val voice = tts.defaultVoice
      val languages = tts.availableLanguages?.size ?: 0
      tts.setOnUtteranceProgressListener(
        object : UtteranceProgressListener() {
          override fun onStart(utteranceId: String?) {}

          override fun onDone(utteranceId: String?) {
            saidOk = true
            spoken.countDown()
          }

          @Deprecated("Superseded by the version with an error code.")
          override fun onError(utteranceId: String?) {
            error = "the engine reported an error"
            spoken.countDown()
          }

          override fun onError(utteranceId: String?, errorCode: Int) {
            error = "the engine reported error $errorCode"
            spoken.countDown()
          }
        }
      )
      val queued =
        tts.speak("Access Tech Screen Reader test", TextToSpeech.QUEUE_FLUSH, null, "problem-test")
      if (queued != TextToSpeech.SUCCESS) {
        return (Check("Speech engine", false, "the engine refused the test phrase")) to null
      }
      if (!spoken.await(12, TimeUnit.SECONDS)) {
        return (Check("Speech engine", false, "the test phrase did not finish within 12 seconds")) to null
      }
      val facts = SpeechFacts(tts.defaultEngine ?: "unknown", voice?.name ?: "default", languages)
      val what = "engine ${facts.engine}, voice ${facts.voice}, ${facts.languages} languages"
      return Check("Speech engine", saidOk, if (saidOk) what else "$what, $error") to facts
    } catch (t: Throwable) {
      return (Check("Speech engine", false, t.toString())) to null
    } finally {
      try {
        engine?.shutdown()
      } catch (ignored: Throwable) {}
    }
  }

  private fun checkSoundAndVibration(context: Context): Check {
    var tonePlayed = false
    var problem = ""
    var tone: ToneGenerator? = null
    try {
      tone = ToneGenerator(AudioManager.STREAM_MUSIC, 40)
      tonePlayed = tone.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
    } catch (t: Throwable) {
      problem = "sound: " + t
    } finally {
      try {
        tone?.release()
      } catch (ignored: Throwable) {}
    }
    val vibrator =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
      } else {
        @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    val canVibrate = vibrator?.hasVibrator() == true
    if (canVibrate) {
      try {
        vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
      } catch (t: Throwable) {
        problem += (if (problem.isEmpty()) "" else "; ") + "vibration: " + t
      }
    }
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val ringer =
      when (audio?.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> "silent"
        AudioManager.RINGER_MODE_VIBRATE -> "vibrate"
        else -> "normal"
      }
    val volume = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: -1
    val reason =
      "sound " +
        (if (tonePlayed) "played" else "failed") +
        ", vibration " +
        (if (canVibrate) "asked for" else "not on this device") +
        ", ringer $ringer, media volume $volume, " +
        vibratorCapabilities(vibrator) +
        (if (problem.isEmpty()) "" else ", " + problem)
    return Check("Sound and vibration", tonePlayed, reason)
  }

  /**
   * What the vibrator reports about itself, so a problem report says which hardware the vibration
   * settings are working with rather than leaving it to be guessed.
   */
  private fun vibratorCapabilities(vibrator: Vibrator?): String {
    if (vibrator == null) {
      return "no vibrator"
    }
    val amplitude = "amplitude control ${vibrator.hasAmplitudeControl()}"
    // The id is public from Android 12, so a phone before that says so instead of showing a number.
    val id =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "vibrator ${vibrator.id}"
      else "vibrator id needs Android 12"
    val primitives =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        // The primitives Access Tech Screen Reader's patterns use, each with whether it plays here.
        listOf(
            "click" to VibrationEffect.Composition.PRIMITIVE_CLICK,
            "quick rise" to VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
            "slow rise" to VibrationEffect.Composition.PRIMITIVE_SLOW_RISE,
            "quick fall" to VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
            "tick" to VibrationEffect.Composition.PRIMITIVE_TICK,
          )
          .joinToString(", ") { (name, primitive) ->
            // arePrimitivesSupported answers one flag for each primitive it is given.
            "$name ${vibrator.arePrimitivesSupported(primitive)[0]}"
          }
      } else {
        "primitives need Android 11"
      }
    return "$amplitude, $id, $primitives"
  }

  private fun checkStorage(context: Context): Check {
    var ownOk = false
    var problem = ""
    try {
      val file = File(context.filesDir, "problem-test.tmp")
      file.writeText("test")
      ownOk = file.readText() == "test"
      file.delete()
    } catch (t: Throwable) {
      problem = "inside the app: " + t
    }
    var downloadsOk = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      var uri: Uri? = null
      try {
        val values =
          ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "problem-test.tmp.txt")
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(
              MediaStore.MediaColumns.RELATIVE_PATH,
              Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER,
            )
          }
        uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
          problem += (if (problem.isEmpty()) "" else "; ") + "Downloads: the system refused a file"
        } else {
          context.contentResolver.openOutputStream(uri)?.use { it.write("test".toByteArray()) }
          downloadsOk = true
        }
      } catch (t: Throwable) {
        problem += (if (problem.isEmpty()) "" else "; ") + "Downloads: " + t
      } finally {
        if (uri != null) {
          try {
            context.contentResolver.delete(uri, null, null)
          } catch (ignored: Throwable) {}
        }
      }
    } else {
      // Before Android 10 the app keeps its own copies, so only the app files are checked.
      downloadsOk = ownOk
    }
    val reason =
      if (ownOk && downloadsOk) {
        "wrote and removed a file inside the app and in Downloads/$FOLDER"
      } else {
        problem.ifEmpty { "could not write" }
      }
    return Check("Storage", ownOk && downloadsOk, reason)
  }

  private fun checkNetwork(context: Context): Check {
    val update = reachable(UPDATE_URL)
    val address =
      try {
        AiService.address(PreferenceManager.getDefaultSharedPreferences(context))
      } catch (t: Throwable) {
        ""
      }
    val ai =
      if (address.isBlank()) {
        "no AI service address is set"
      } else {
        reachable(address)
      }
    val reason =
      "update check " +
        (if (update == null) "reached its server" else "failed: $update") +
        ", AI service " +
        (if (address.isBlank()) ai else if (ai == null) "reached its server" else "failed: $ai")
    return Check("Network", update == null && (address.isBlank() || ai == null), reason)
  }

  /** Null when the server answered at all, otherwise why it did not. */
  private fun reachable(address: String): String? {
    var connection: HttpURLConnection? = null
    return try {
      val url = URL(if (address.startsWith("http")) address else "https://$address")
      connection =
        (url.openConnection() as HttpURLConnection).apply {
          connectTimeout = 6000
          readTimeout = 6000
          requestMethod = "GET"
          setRequestProperty("User-Agent", "AccessTechScreenReader")
          setRequestProperty("Accept", "application/json")
        }
      val code = connection.responseCode
      if (code > 0) null else "no answer"
    } catch (t: Throwable) {
      t.toString()
    } finally {
      try {
        connection?.disconnect()
      } catch (ignored: Throwable) {}
    }
  }

  private fun checkTheme(context: Context): Check {
    return try {
      val theme = SoundThemes.active(context, PreferenceManager.getDefaultSharedPreferences(context))
      Check("Sound theme", true, "loaded " + theme.id)
    } catch (t: Throwable) {
      Check("Sound theme", false, t.toString())
    }
  }

  private fun checkScripts(context: Context): Check {
    val loaded = Scripts.isLoaded()
    val running = SandFlyService.getInstance() != null
    val reason =
      when {
        loaded -> "the script engine is loaded"
        running -> "the service is running but no script engine is loaded"
        else -> "not checked: the accessibility service is not running"
      }
    return Check("Scripts", loaded, reason)
  }

  private fun checkSettingsAndBackup(context: Context): Check {
    return try {
      SettingsBackup.archiveContents(context)
      Check("Settings and backup", true, "the settings read and a backup was built")
    } catch (t: Throwable) {
      Check("Settings and backup", false, t.toString())
    }
  }

  private fun checkBraille(context: Context): Check {
    val keyboard = brailleKeyboardEnabled(context)
    val display =
      enabledServices(context).any {
        it.packageName == context.packageName && it.name.contains("Braille", ignoreCase = true)
      }
    val reason =
      "braille keyboard " +
        (if (keyboard) "on" else "off") +
        ", braille display service " +
        (if (display) "on" else "off") +
        if (!keyboard && !display) ". Neither is on, so there was nothing to test." else ""
    return Check("Braille", true, reason)
  }

  /** Whether the braille keyboard is one of the phone's enabled input methods. */
  private fun brailleKeyboardEnabled(context: Context): Boolean {
    val manager =
      context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        ?: return false
    return manager.enabledInputMethodList.any {
      it.packageName == "io.github.aaron_gh.sandfly.brailleime"
    }
  }

  private fun checkKeyboard(context: Context): Check {
    val hardware = context.resources.configuration.keyboard != Configuration.KEYBOARD_NOKEYS
    val reason =
      if (hardware) {
        "a hardware keyboard is connected; keys can be tried"
      } else {
        "no hardware keyboard is connected, so keys could not be tried"
      }
    return Check("Keyboard", true, reason)
  }

  private fun buildReport(
    context: Context,
    checks: List<Check>,
    marker: String,
    speech: SpeechFacts?,
  ): String {
    val text = StringBuilder()
    text.append("Access Tech Screen Reader problem test\n")
    text.append("Test finished: ").append(now()).append("\n")
    text.append(
      "No screen text is included: this report holds check results, events and item types only.\n\n"
    )
    text.append(deviceSection(context, speech))
    text.append("\nRESULTS\n")
    checks.forEach {
      text
        .append(if (it.passed) "PASS  " else "FAIL  ")
        .append(it.name)
        .append(": ")
        .append(it.reason)
        .append("\n")
    }
    val failed = checks.count { !it.passed }
    text.append("\n")
    if (failed == 0) {
      text.append("Everything passed.")
    } else {
      text.append(failed).append(" of ").append(checks.size).append(" checks failed.")
    }
    text.append("\n\n")
    val record = ProblemLogFile.allText(context) ?: ""
    text.append("DETAILED PROBLEM LOG, THIS TEST ONLY\n")
    val at = record.indexOf(marker)
    if (at >= 0) {
      text.append(record.substring(at))
    } else {
      text.append("Nothing was recorded during the test.\n")
    }
    text.append("\nPROBLEM LOG\n")
    text.append(record.ifEmpty { "Nothing has been recorded.\n" })
    text.append("\nLAST CRASH\n")
    text.append(CrashLog.read(context) ?: "No crash record.\n")
    return text.toString()
  }

  /** The phone and the reader, so that a report can be read on its own without asking him anything. */
  private fun deviceSection(context: Context, speech: SpeechFacts?): String {
    val text = StringBuilder()
    text.append("DEVICE\n")
    text.append("Phone: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
    text.append("Android: ").append(Build.VERSION.RELEASE)
    text.append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
    text.append("Firmware build: ").append(firmwareBuild()).append('\n')
    val activity = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    if (activity != null) {
      val memory = ActivityManager.MemoryInfo()
      activity.getMemoryInfo(memory)
      text.append("Memory: ").append(memory.totalMem / MB).append(" MB total, ")
      text.append(memory.availMem / MB).append(" MB free\n")
    }
    val metrics = context.resources.displayMetrics
    text.append("Screen: ").append(metrics.widthPixels).append('x').append(metrics.heightPixels)
    text.append(" pixels, ").append(metrics.densityDpi).append(" dpi, font scale ")
    text.append(context.resources.configuration.fontScale).append('\n')
    text.append("System language: ").append(Locale.getDefault().toLanguageTag()).append('\n')
    text.append("Speech: ")
    text.append(
      if (speech == null) {
        "not checked"
      } else {
        "${speech.engine}, voice ${speech.voice}, ${speech.languages} languages"
      }
    )
    text.append('\n')
    text.append("Accessibility service: ").append(serviceState(context)).append('\n')
    text.append("Reader: version ").append(versionName(context))
    text.append(", build ").append(BuildConfig.COMMIT_COUNT).append('\n')
    return text.toString()
  }

  /** The phone's own firmware build, when the phone reports one. */
  private fun firmwareBuild(): String {
    val display = Build.DISPLAY
    if (!display.isNullOrBlank()) return display
    val id = Build.ID
    return if (id.isNullOrBlank()) "not reported" else id
  }

  private fun versionName(context: Context): String {
    return try {
      @Suppress("DEPRECATION")
      context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
    } catch (t: Throwable) {
      "unknown"
    }
  }

  private fun stamp(): String =
    SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())

  private fun now(): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date())
}
