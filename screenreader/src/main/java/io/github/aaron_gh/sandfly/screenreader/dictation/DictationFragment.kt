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

package io.github.aaron_gh.sandfly.screenreader.dictation

import android.content.Context
import android.content.SharedPreferences
import android.icu.text.ListFormatter
import android.os.Build
import android.os.Bundle
import android.text.InputType
import androidx.appcompat.app.AlertDialog
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiProvider
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.local.LocalModelManager
import io.github.aaron_gh.sandfly.screenreader.dictation.DictationSettings.Recognition
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment
import io.github.aaron_gh.sandfly.screenreader.translation.TranslationLanguages
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import java.util.Locale

/** Dictation settings: how speech is recognized, and the AI service that corrects dictation. */
class DictationFragment : SandFlyBaseFragment(R.xml.dictation_preferences) {
  private lateinit var prefs: SharedPreferences
  private var recognitionPref: Preference? = null
  private var aiServicePref: Preference? = null
  private var languagesPref: Preference? = null
  private var googleDownloadPref: Preference? = null

  public override fun getTitle(): CharSequence = getText(R.string.title_pref_dictation)

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    super.onCreatePreferences(savedInstanceState, rootKey)
    prefs = SharedPreferencesUtils.getSharedPreferences(requireContext())
    recognitionPref = onClick("pref_dictation_recognition_choice") { chooseRecognition() }
    aiServicePref = onClick("pref_dictation_ai_service_choice") { chooseAiService() }
    languagesPref = onClick("pref_dictation_languages_choice") { chooseLanguages() }
    setUpCorrectionPrompt()
    googleDownloadPref =
      onClick("pref_dictation_google_download") {
        GoogleSpeechLanguages.download(requireContext())
      }
  }

  /**
   * Shows the correction prompt, or the built-in one while the setting is empty, which the text
   * field starts with. Saving the built-in prompt unchanged, or nothing, keeps the built-in one.
   */
  private fun setUpCorrectionPrompt() {
    val preference =
      findPreference<EditTextPreference>(getString(R.string.pref_dictation_correction_prompt_key))
        ?: return
    preference.setSummaryProvider {
      (it as EditTextPreference).text?.takeIf { text -> text.isNotBlank() }
        ?: AiDictation.DEFAULT_INSTRUCTIONS
    }
    preference.setOnBindEditTextListener { edit ->
      edit.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
      if (edit.text.isNullOrBlank()) edit.setText(AiDictation.DEFAULT_INSTRUCTIONS)
    }
    preference.setOnPreferenceChangeListener { pref, value ->
      val text = (value as String).trim()
      if (text == AiDictation.DEFAULT_INSTRUCTIONS || text.isEmpty()) {
        (pref as EditTextPreference).text = ""
        false
      } else {
        true
      }
    }
  }

  override fun onStart() {
    super.onStart()
    refresh()
    GoogleSpeechLanguages.refresh(requireContext()) { if (isAdded) refresh() }
  }

  private fun refresh() {
    val context = requireContext()
    recognitionPref?.summary = recognitionSummary(context)
    googleDownloadPref?.title =
      getString(R.string.dictation_google_download, Locale.getDefault().displayLanguage)
    // Only with a Gemini API key, which Rambler needs.
    findPreference<Preference>(DictationSettings.PREF_RAMBLER_LIVE)?.isVisible =
      DictationSettings.ramblerKey(prefs).isNotEmpty()
    // Only Google speech recognition takes these.
    val google =
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        DictationSettings.googleInstalled(context)
    findPreference<Preference>(DictationSettings.PREF_PUNCTUATION)?.isVisible = google
    findPreference<Preference>(DictationSettings.PREF_BLOCK_OFFENSIVE)?.isVisible = google
    googleDownloadPref?.isVisible =
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        DictationSettings.googleInstalled(context) &&
        GoogleSpeechLanguages.hasPhoneLanguage() == false
    aiServicePref?.summary = aiServiceSummary(context)
    val languages = DictationSettings.languages(prefs)
    languagesPref?.summary =
      if (languages.isEmpty()) getString(R.string.translation_untranslated_none)
      else
        ListFormatter.getInstance()
          .format(DictationLanguages.sorted(languages).map { TranslationLanguages.name(it) })
  }

  private fun recognitionSummary(context: Context): String {
    val chosen = DictationSettings.recognition(prefs)
    val effective = DictationSettings.effectiveRecognition(context, prefs)
    return when {
      chosen == Recognition.AUTOMATIC ->
        getString(R.string.dictation_recognition_automatic_using, recognitionLabel(effective))
      chosen == effective -> recognitionLabel(chosen)
      chosen == Recognition.GOOGLE -> getString(R.string.dictation_google_unavailable)
      chosen == Recognition.RAMBLER -> getString(R.string.dictation_rambler_needs_key)
      else -> recognitionLabel(chosen)
    }
  }

  private fun recognitionLabel(recognition: Recognition): String =
    getString(
      when (recognition) {
        Recognition.AUTOMATIC -> R.string.dictation_recognition_automatic
        Recognition.GOOGLE -> R.string.dictation_recognition_google
        Recognition.RAMBLER -> R.string.dictation_recognition_rambler
        Recognition.ANDROID -> R.string.dictation_recognition_android
      }
    )

  private fun chooseRecognition() {
    val choices = Recognition.entries
    AlertDialog.Builder(requireContext())
      .setTitle(R.string.title_pref_dictation_recognition)
      .setSingleChoiceItems(
        choices.map { recognitionLabel(it) }.toTypedArray(),
        choices.indexOf(DictationSettings.recognition(prefs)),
      ) { dialog, which ->
        dialog.dismiss()
        DictationSettings.setRecognition(prefs, choices[which])
        refresh()
      }
      .setNegativeButton(R.string.on_device_ai_cancel, null)
      .show()
  }

  private fun chooseLanguages() {
    val languages = DictationLanguages.sorted()
    val chosen = DictationSettings.languages(prefs).toMutableSet()
    AlertDialog.Builder(requireContext())
      .setTitle(R.string.title_pref_dictation_languages)
      .setMultiChoiceItems(
        languages.map { TranslationLanguages.name(it) }.toTypedArray(),
        languages.map { it in chosen }.toBooleanArray(),
      ) { _, which, checked ->
        if (checked) chosen += languages[which] else chosen -= languages[which]
      }
      .setPositiveButton(R.string.gemini_api_key_save) { _, _ ->
        DictationSettings.setLanguages(prefs, chosen)
        refresh()
      }
      .setNegativeButton(R.string.on_device_ai_cancel, null)
      .show()
  }

  /** [DictationSettings.AI_SAME], the services that are set up, and on-device AI when installed. */
  private fun aiServiceChoices(context: Context): List<String> =
    buildList {
      add(DictationSettings.AI_SAME)
      AiProvider.entries
        .filter { it != AiProvider.NONE && it.isReady(prefs) }
        .forEach { add(it.id) }
      if (LocalModelManager.get(context).isReady()) add(DictationSettings.AI_DEVICE)
    }

  private fun aiServiceLabel(service: String): String =
    when (service) {
      DictationSettings.AI_SAME -> getString(R.string.dictation_ai_same)
      DictationSettings.AI_DEVICE -> getString(R.string.title_pref_on_device_ai)
      else -> AiProvider.of(service)?.let { getString(it.label) } ?: service
    }

  private fun aiServiceSummary(context: Context): String {
    val label = aiServiceLabel(DictationSettings.aiService(prefs))
    return if (DictationSettings.correctingService(context, prefs) == null) {
      getString(R.string.ai_provider_chosen_not_ready, label)
    } else {
      label
    }
  }

  private fun chooseAiService() {
    val context = requireContext()
    val choices = aiServiceChoices(context)
    AlertDialog.Builder(context)
      .setTitle(R.string.title_pref_dictation_ai_service)
      .setSingleChoiceItems(
        choices.map { aiServiceLabel(it) }.toTypedArray(),
        choices.indexOf(DictationSettings.aiService(prefs)),
      ) { dialog, which ->
        dialog.dismiss()
        DictationSettings.setAiService(prefs, choices[which])
        refresh()
      }
      .setNegativeButton(R.string.on_device_ai_cancel, null)
      .show()
  }

  private fun onClick(key: String, action: () -> Unit): Preference? =
    findPreference<Preference>(key)?.apply {
      setOnPreferenceClickListener {
        action()
        true
      }
    }
}
