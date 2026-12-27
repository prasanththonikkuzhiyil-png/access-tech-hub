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

package io.github.aaron_gh.sandfly.screenreader.actor.gemini;

import android.content.Context;
import android.content.SharedPreferences;
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils;
import java.util.List;
import org.json.JSONObject;

/**
 * Sends Gemini requests to another AI service the user set up, for the {@link AiUse} of the
 * requests, or to Gemini itself when there is no service. The choice is read for each request, so
 * changing it needs no restart.
 */
public class AiRequestPerformer extends GeminiRestRequestPerformer {

  private final SharedPreferences prefs;
  private final AiServiceRequestPerformer aiService;
  private final AiUse use;

  /** For descriptions. */
  public AiRequestPerformer(Context context) {
    this(context, /* retryWhenBusy= */ true, AiUse.DESCRIPTIONS);
  }

  /**
   * @param retryWhenBusy whether transient busy responses are retried after a pause
   * @param use what the requests are for, which chooses the AI service they go to
   */
  public AiRequestPerformer(Context context, boolean retryWhenBusy, AiUse use) {
    super(context, retryWhenBusy);
    this.use = use;
    this.prefs = SharedPreferencesUtils.getSharedPreferences(context);
    this.aiService =
        new AiServiceRequestPerformer(
            context.getApplicationContext(), retryWhenBusy, /* queueOverride= */ null, use);
  }

  // The list of models is what every request comes through, the single address included, so this
  // is the one to override; overriding only the single address let requests go to Gemini.
  @Override
  public void performRequest(
      List<String> urls, String apiKey, JSONObject postData, GeminiRestResponseCallback callback) {
    if (AiService.isSetUp(prefs, use)) {
      aiService.performRequest(
          AiService.INSTANCE.address(prefs, use),
          AiService.INSTANCE.model(prefs, use),
          AiService.INSTANCE.apiKey(prefs, use),
          postData,
          loggingFailures(callback));
    } else {
      super.performRequest(urls, apiKey, postData, callback);
    }
  }

  @Override
  public void cancelExistingRequestIfNeeded() {
    aiService.cancel();
    super.cancelExistingRequestIfNeeded();
  }

  @Override
  public void cancelOnTimeout() {
    // An AI service may take up to 60 s on its first attempt; stop retries without dropping it.
    aiService.cancelRetries();
    super.cancelOnTimeout();
  }
}
