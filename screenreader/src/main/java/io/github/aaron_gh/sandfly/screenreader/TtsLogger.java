/*
 * Copyright (C) 2024 Google Inc.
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

package io.github.aaron_gh.sandfly.screenreader;

import io.github.aaron_gh.sandfly.screenreader.actor.SpeechRateAndPitchActor;
import io.github.aaron_gh.sandfly.screenreader.report.ProblemLog;
import io.github.aaron_gh.sandfly.screenreader.report.ProblemLogFile;
import io.github.aaron_gh.sandfly.screenreader.analytics.SandFlyAnalytics;
import io.github.aaron_gh.sandfly.utils.output.FailoverTextToSpeech;
import io.github.aaron_gh.sandfly.utils.output.FailoverTextToSpeech.FailoverTtsListener;

/**
 * Logger handles the Text-to-Speech events for logging. In general, the result will pass through to
 * {@link SandFlyAnalytics} and then encapsulate and upload target analytics.
 */
public class TtsLogger implements FailoverTtsListener {

  public TtsLogger(
      SandFlyAnalytics analytics, SpeechRateAndPitchActor.RateState speechRateState) {}

  @Override
  public void onTtsInitialized(boolean wasSwitchingEngines, String enginePackageName) {
    ProblemLogFile.record(
        wasSwitchingEngines ? "Engine switched" : "Engine started", String.valueOf(enginePackageName));
  }

  @Override
  public void onEngineRestarted(String enginePackageName) {
    ProblemLogFile.record("Engine restarted", String.valueOf(enginePackageName));
  }

  @Override
  public void onUtteranceStarted(String utteranceId, long delay) {
    // Empty.
  }

  @Override
  public void onBeforeUtteranceRequested(
      String utteranceId, FailoverTextToSpeech.UtteranceInfoCombo utteranceInfoCombo) {
    // That something was said, never what was said: a record can be sent without screen text.
    ProblemLogFile.detail("Speech");
  }

  @Override
  public void onUtteranceRangeStarted(String utteranceId, int start, int end) {
    // Empty.
  }

  /** Utterances stopped to make way for newer speech, which are not failures. */
  private final java.util.Set<String> stopped = new java.util.HashSet<>();

  /** The code the engine gave for each utterance it reported as failed, by utterance. */
  private final java.util.Map<String, Integer> failed = new java.util.HashMap<>();

  @Override
  public void onUtteranceStopped(String utteranceId) {
    synchronized (stopped) {
      // Bounded, so that an id whose end never comes cannot grow this for ever.
      if (stopped.size() > 32) {
        stopped.clear();
      }
      stopped.add(String.valueOf(utteranceId));
    }
    // Speech interrupted to say something newer: normal, and recorded as what it is.
    ProblemLogFile.record("Speech stopped");
  }

  @Override
  public void onUtteranceFailed(String utteranceId, int errorCode) {
    synchronized (stopped) {
      // Bounded, as the set above is, so that an id whose end never comes cannot grow this.
      if (failed.size() > 32) {
        failed.clear();
      }
      failed.put(String.valueOf(utteranceId), errorCode);
    }
  }

  @Override
  public void onUtteranceCompleted(String utteranceId, boolean success) {
    if (!success) {
      boolean replaced;
      synchronized (stopped) {
        replaced = stopped.remove(String.valueOf(utteranceId));
      }
      if (replaced) {
        // Stopped before it finished because newer speech replaced it, which is normal.
        return;
      }
      Integer errorCode;
      synchronized (stopped) {
        errorCode = failed.remove(String.valueOf(utteranceId));
      }
      if (errorCode != null) {
        // What was to be said is left out: a report leaves the app, and the text can be a message.
        ProblemLog.record("Speech failed", "engine error " + errorCode);
        ProblemLogFile.record("Speech failed", "engine error " + errorCode);
      } else {
        // Nothing said it failed, so speech ended without reaching its end.
        ProblemLogFile.record("Speech stopped");
      }
    }
  }
}
