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

import android.content.Context
import android.util.Log
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import java.io.File
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowSystemClock
import org.robolectric.annotation.Config

/**
 * The problem log keeps its lines in memory and writes nothing to a file until it is asked for: not
 * while the screen reader is in use, only on a save, and once when the screen reader stops.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProblemLogFileTest {

  private val context: Context = RuntimeEnvironment.getApplication()

  /** The log level the app had before the test, which is the error level unless a developer sets it. */
  private var level = Log.ERROR

  @Before
  fun setUp() {
    level = LogUtils.getLogLevel()
    ProblemLogFile.install(context)
    ProblemLogFile.clear()
    recordFiles().forEach { it.delete() }
  }

  @After
  fun tearDown() {
    // The log level and the sink are fields of LogUtils, which every test in this process shares.
    LogUtils.setLogLevel(level)
    LogUtils.setErrorSink(null)
    ProblemLogFile.clear()
  }

  /** The files the record leaves in the app's own storage. */
  private fun recordFiles(): List<File> =
    context
      .createDeviceProtectedStorageContext()
      .filesDir
      .listFiles { file -> file.name.startsWith("problem-log") }
      .orEmpty()
      .toList()

  @Test
  fun aRecordIsKeptInMemoryAndNoFileIsWritten() {
    ProblemLogFile.record("Speech failed")

    val text = ProblemLogFile.allText(context)
    assertTrue("the line is kept: $text", text != null && text.contains("Speech failed"))
    assertEquals(emptyList<File>(), recordFiles())
  }

  @Test
  fun anErrorFromTheLogIsKeptTheSameWay() {
    LogUtils.e("SpeechController", "Speech %s failed", "utterance")

    val text = ProblemLogFile.allText(context) ?: ""
    assertTrue(text, text.contains("Error: SpeechController: Speech utterance failed"))
    assertEquals(emptyList<File>(), recordFiles())
  }

  @Test
  fun aWarningIsKeptWhenTheDeveloperLevelLetsItThrough() {
    // At the app's own level only errors reach the log, so a warning is tried at the level a
    // developer turns on.
    LogUtils.setLogLevel(Log.WARN)
    LogUtils.w("PassThroughTouch", "Cannot touch: %s", "reason")

    val text = ProblemLogFile.allText(context) ?: ""
    assertTrue(text, text.contains("Warning: PassThroughTouch: Cannot touch: reason"))
    assertEquals(emptyList<File>(), recordFiles())
  }

  @Test
  fun aRepeatIsCountedInsteadOfKeptAgain() {
    ProblemLogFile.record("Speech failed")
    ProblemLogFile.record("Speech failed")
    ProblemLogFile.record("Speech failed")
    ProblemLogFile.record("Service created")

    val text = ProblemLogFile.allText(context) ?: ""
    assertEquals(1, Regex("Speech failed").findAll(text).count())
    assertTrue(text, text.contains("and 2 more like it"))
  }

  @Test
  fun theOldestLinesGoWhenTheRingIsFull() {
    for (index in 0 until ProblemLogFile.MAX_LINES + 25) {
      ProblemLogFile.record("Line $index")
    }

    val text = ProblemLogFile.allText(context) ?: ""
    assertEquals(ProblemLogFile.MAX_LINES, text.lines().size)
    assertFalse(text, text.contains("Line 0"))
    assertTrue(text, text.contains("Line ${ProblemLogFile.MAX_LINES + 24}"))
  }

  @Test
  fun aDetailIsCutToTwoHundredCharacters() {
    ProblemLogFile.record("Speech failed", "x".repeat(1_000))

    val line = (ProblemLogFile.allText(context) ?: "").lines().first()
    // The time, the build and the kind come before the detail, which is cut to 200 characters.
    assertTrue(line, line.endsWith("Speech failed: " + "x".repeat(200)))
  }

  @Test
  fun aLineThatAgedOutIsNotSavedEvenWhenNothingElseWasRecorded() {
    ProblemLogFile.record("Speech failed")
    // Ten minutes and a minute pass with nothing recorded, and then he saves.
    ShadowSystemClock.advanceBy(Duration.ofMinutes(11))

    assertNull(ProblemLogFile.allText(context))
  }

  @Test
  fun theStopWriteKeepsTheLinesForTheNextRecord() {
    ProblemLogFile.record("Speech failed")
    ProblemLogFile.writeOnStop(context)
    assertEquals(1, recordFiles().size)

    // A new start: the lines kept are gone, and the ones left by the stop are shown after them.
    ProblemLogFile.clear()
    val text = ProblemLogFile.allText(context) ?: ""
    assertTrue(text, text.contains("Recorded before the screen reader was last stopped"))
    assertTrue(text, text.contains("Speech failed"))
  }

  @Test
  fun anEmptyRecordWritesNothing() {
    assertNull(ProblemLogFile.allText(context))
    ProblemLogFile.writeOnStop(context)
    assertEquals(emptyList<File>(), recordFiles())
  }
}
