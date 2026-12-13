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
import io.github.aaron_gh.sandfly.screenreader.utils.FileReplace
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils
import java.io.File
import java.io.IOException
import java.util.UUID
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** A report being written, kept until it goes to the mail app or is deleted. */
data class ReportDraft(
  val id: String = UUID.randomUUID().toString(),
  val type: String = ProblemReport.DEFAULT_TYPE,
  val area: String? = null,
  val title: String = "",
  val app: String = "",
  val description: String = "",
  val steps: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
) {
  val isEmpty: Boolean
    get() = title.isBlank() && app.isBlank() && description.isBlank() && steps.isBlank()
}

/**
 * Keeps drafts in a file in device-protected storage, so that a draft can be written before the
 * phone is first unlocked. A report that is sent is kept by the reporter's mail app, not here.
 */
class ReportStore private constructor(private val file: File) {
  private var drafts = mutableListOf<ReportDraft>()
  private val listeners = mutableListOf<() -> Unit>()

  init {
    load()
  }

  /** An ID for a new draft, which is saved once something is typed in it. */
  fun newDraftId(): String = UUID.randomUUID().toString()

  @Synchronized fun drafts(): List<ReportDraft> = drafts.sortedByDescending { it.updatedAt }

  @Synchronized fun draft(id: String): ReportDraft? = drafts.firstOrNull { it.id == id }

  fun putDraft(draft: ReportDraft) = change {
    drafts.removeAll { it.id == draft.id }
    drafts += draft.copy(updatedAt = System.currentTimeMillis())
  }

  fun deleteDraft(id: String) = change { drafts.removeAll { it.id == id } }

  /** Calls [listener] on the thread that changed the store, after each change. */
  @Synchronized fun addListener(listener: () -> Unit) {
    listeners += listener
  }

  @Synchronized fun removeListener(listener: () -> Unit) {
    listeners -= listener
  }

  private fun change(block: () -> Unit) {
    val toCall: List<() -> Unit>
    synchronized(this) {
      block()
      save()
      toCall = listeners.toList()
    }
    toCall.forEach { it() }
  }

  private fun load() {
    if (!file.exists()) return
    try {
      val root = JSONObject(file.readText())
      drafts = parseDrafts(root.optJSONArray("drafts")).toMutableList()
    } catch (e: IOException) {
      LogUtils.e(TAG, "Cannot read the reports: %s", e)
    } catch (e: JSONException) {
      LogUtils.e(TAG, "Cannot read the reports: %s", e)
    }
  }

  private fun save() {
    val root = JSONObject().put("drafts", draftsJson(drafts))
    val temporary = File(file.parentFile, "${file.name}.tmp")
    try {
      temporary.writeText(root.toString())
      if (!FileReplace.replace(temporary, file)) throw IOException("Cannot replace ${file.name}")
    } catch (e: IOException) {
      LogUtils.e(TAG, "Cannot save the reports: %s", e)
    }
  }

  companion object {
    private const val TAG = "ReportStore"
    private const val FILE_NAME = "problem_reports.json"

    @Volatile private var instance: ReportStore? = null

    @JvmStatic
    fun get(context: Context): ReportStore =
      instance
        ?: synchronized(this) {
          instance
            ?: ReportStore(
                File(context.applicationContext.createDeviceProtectedStorageContext().filesDir, FILE_NAME)
              )
              .also { instance = it }
        }

    private fun draftsJson(drafts: List<ReportDraft>) =
      JSONArray(
        drafts.map {
          JSONObject()
            .put("id", it.id)
            .put("type", it.type)
            .put("area", it.area ?: JSONObject.NULL)
            .put("title", it.title)
            .put("app", it.app)
            .put("description", it.description)
            .put("steps", it.steps)
            .put("updatedAt", it.updatedAt)
        }
      )

    private fun parseDrafts(array: JSONArray?): List<ReportDraft> =
      objects(array).map {
        ReportDraft(
          id = it.getString("id"),
          type = it.optString("type", ProblemReport.DEFAULT_TYPE),
          area = if (it.isNull("area")) null else it.optString("area"),
          title = it.optString("title"),
          app = it.optString("app"),
          description = it.optString("description"),
          steps = it.optString("steps"),
          updatedAt = it.optLong("updatedAt"),
        )
      }

    private fun objects(array: JSONArray?): List<JSONObject> =
      if (array == null) emptyList()
      else (0 until array.length()).mapNotNull { array.optJSONObject(it) }
  }
}
