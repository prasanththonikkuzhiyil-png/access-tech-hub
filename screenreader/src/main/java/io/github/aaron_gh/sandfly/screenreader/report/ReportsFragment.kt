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

import android.os.Bundle
import android.widget.Toast
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreference
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreferenceCategory
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment

/**
 * Settings > Send feedback: a new report, which the mail app sends, and the drafts.
 */
class ReportsFragment : SandFlyBaseFragment() {
  private val store by lazy { ReportStore.get(requireContext()) }
  private val onChange: () -> Unit = { view?.post { if (isAdded) refresh() } }
  // The drafts on screen, so that a change to them updates the rows in place, which keeps the
  // screen reader's focus where it is.
  private var shownIds = emptyList<String>()
  private val rows = mutableMapOf<String, Preference>()

  override fun getTitle(): CharSequence = getText(R.string.title_pref_problem_report)

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    preferenceManager.setStorageDeviceProtected()
    ProblemReportFragment.moveOldForm(requireContext())
    build()
  }

  override fun onResume() {
    super.onResume()
    ProblemReportSender.reportScreenShown(requireActivity())
    store.addListener(onChange)
    refresh()
  }

  override fun onPause() {
    store.removeListener(onChange)
    super.onPause()
  }

  override fun onDestroy() {
    if (isRemoving) ProblemReportSender.reportListClosed()
    super.onDestroy()
  }

  /** Updates the rows in place, or builds the screen again if drafts came or went. */
  private fun refresh() {
    val drafts = store.drafts().filterNot { it.isEmpty }
    if (drafts.map { it.id } != shownIds) {
      build()
      return
    }
    for (draft in drafts) {
      rows[draft.id]?.apply {
        title = draft.title.ifBlank { getString(R.string.report_untitled) }
        summary = draftSummary(draft)
      }
    }
  }

  private fun draftSummary(draft: ReportDraft): String =
    getString(R.string.report_draft_summary, ReportTimes.timeAgo(requireContext(), draft.updatedAt))

  private fun build() {
    val context = requireContext()
    rows.clear()
    val screen = preferenceManager.createPreferenceScreen(context)
    screen.addPreference(
      link(getString(R.string.title_report_new), null, ProblemReportFragment::class.java.name) {
        putString(ProblemReportFragment.ARG_DRAFT_ID, store.newDraftId())
      }
    )

    screen.addPreference(
      AccessibilitySuitePreference(context).apply {
        key = "pref_test_for_problems"
        title = getString(R.string.title_pref_test_for_problems)
        summary = getString(R.string.summary_pref_test_for_problems)
        isIconSpaceReserved = false
        setOnPreferenceClickListener {
          startProblemTest(this)
          true
        }
      }
    )

    val drafts = category(R.string.title_report_drafts)
    screen.addPreference(drafts)
    val saved = store.drafts().filterNot { it.isEmpty }
    if (saved.isEmpty()) {
      drafts.addPreference(note(getString(R.string.report_drafts_empty)))
    }
    for (draft in saved) {
      val row =
        link(
          draft.title.ifBlank { getString(R.string.report_untitled) },
          draftSummary(draft),
          ProblemReportFragment::class.java.name,
        ) {
          putString(ProblemReportFragment.ARG_DRAFT_ID, draft.id)
        }
      rows[draft.id] = row
      drafts.addPreference(row)
    }
    shownIds = saved.map { it.id }
    preferenceScreen = screen
  }

  /** Checks the screen reader and saves one report, saying where it went and what failed. */
  private fun startProblemTest(row: Preference) {
    val context = context ?: return
    row.isEnabled = false
    row.summary = getString(R.string.summary_pref_test_for_problems_running)
    Toast.makeText(context, R.string.test_for_problems_started, Toast.LENGTH_SHORT).show()
    ProblemTest.run(context) { _, _, summary ->
      row.isEnabled = true
      row.summary = getString(R.string.summary_pref_test_for_problems)
      val where = getString(R.string.problem_test_saved, "Downloads/Access Tech Screen Reader")
      Toast.makeText(context, summary + " " + where, Toast.LENGTH_LONG).show()
    }
  }

  private fun category(title: Int): PreferenceCategory =
    AccessibilitySuitePreferenceCategory(requireContext()).apply {
      this.title = getString(title)
      isIconSpaceReserved = false
    }

  private fun note(text: String): Preference =
    AccessibilitySuitePreference(requireContext()).apply {
      title = text
      isSelectable = false
      isIconSpaceReserved = false
    }

  private fun link(
    title: String,
    summary: String?,
    fragment: String,
    arguments: Bundle.() -> Unit,
  ): Preference =
    AccessibilitySuitePreference(requireContext()).apply {
      this.title = title
      this.summary = summary
      this.fragment = fragment
      isPersistent = false
      isIconSpaceReserved = false
      isSingleLineTitle = false
      extras.arguments()
    }
}
