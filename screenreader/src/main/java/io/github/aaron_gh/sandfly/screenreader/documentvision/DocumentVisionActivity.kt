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

package io.github.aaron_gh.sandfly.screenreader.documentvision

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.aaron_gh.sandfly.screenreader.mediavision.MediaKind
import io.github.aaron_gh.sandfly.screenreader.mediavision.MediaVision
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.actor.gemini.AiProvider
import io.github.aaron_gh.sandfly.screenreader.preference.SandFlyPreferencesActivity
import io.github.aaron_gh.sandfly.screenreader.translation.Translator
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils
import io.github.aaron_gh.sandfly.utils.preference.BasePreferencesActivity
import java.util.concurrent.Executors

/**
 * Document Vision: reads a document aloud, a page at a time.
 *
 * <p>Every document is read online, where the accuracy is: its words by Sarvam's Document AI Parse
 * or Gemini, and the charts, tables and pictures on a page by Gemini, so that what a page shows is
 * said as well as what it says. A format the service doesn't take is turned into a PDF on the phone
 * first. The phone's own reading of the text is kept for when there is no connection or the service
 * fails, and the screen always says which of the two produced what is being heard.
 *
 * <p>The page is a text view, so any screen reader reads it, and its words can be selected. Nothing
 * here needs this reader's own gestures.
 */
class DocumentVisionActivity : ComponentActivity() {
  private val main = Handler(Looper.getMainLooper())
  private val worker = Executors.newSingleThreadExecutor { Thread(it, "DocumentVision") }
  private val prefs by lazy { SharedPreferencesUtils.getSharedPreferences(this) }
  private lateinit var speech: DocumentSpeech

  private lateinit var heading: TextView
  private lateinit var status: TextView
  private lateinit var pageView: TextView
  private lateinit var pictureView: TextView
  private lateinit var scroller: ScrollView
  private lateinit var previousButton: Button
  private lateinit var playButton: Button
  private lateinit var nextButton: Button
  private lateinit var settingsButton: Button

  private var document: DocumentPages? = null
  private var visuals: PageAsk.Pages? = null
  private var index = 0
  private var playing = false
  private var shownText = ""
  private var shownPicture: String? = null
  private var describedPage = -1
  private var documentName = ""
  private var sourceName = ""
  /** A picture, video or recording being read, and the pages it has given so far. */
  private var media: MediaVision? = null
  private val mediaPages = mutableListOf<String>()

  /** What is being said now, and what is said after it. */
  private val speechQueue = ArrayDeque<String>()

  /** Whether a text is being said now, so that the next one can wait for it to end. */
  private var speaking = false

  /** Counts the documents opened, so that a document that was replaced shows nothing. */
  private var generation = 0

  private var translator: Translator? = null

  private val picker =
    registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri == null) {
        finish()
      } else {
        open(uri)
      }
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    speech = DocumentSpeech(this) { onSpeechFinished() }
    setContentView(build())
    if (savedInstanceState == null) handleIntent(intent)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIntent(intent)
  }

  override fun onDestroy() {
    super.onDestroy()
    media?.stop()
    media = null
    generation++
    speech.shutdown()
    val pages = document
    val reader = visuals
    document = null
    visuals = null
    try {
      if (pages != null || reader != null) {
        worker.execute {
          pages?.close()
          reader?.close()
        }
      }
      worker.shutdown()
    } catch (e: Exception) {
      // The worker was already stopped, and the document with it.
    }
  }

  /** Opens the document another app sent, or asks for one when the screen was opened by itself. */
  private fun handleIntent(intent: Intent?) {
    val uri = sent(intent)
    if (uri == null) {
      // Media Vision asks for a picture, a video or a recording; Document Vision for a document.
      picker.launch(if (intent?.getBooleanExtra(EXTRA_MEDIA, false) == true) MEDIA_TYPES else DOCUMENT_TYPES)
    } else {
      open(uri)
    }
  }

  /** The document another app sent to this screen, if any. */
  @Suppress("DEPRECATION")
  private fun sent(intent: Intent?): Uri? =
    when (intent?.action) {
      Intent.ACTION_VIEW -> intent.data
      Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
      else -> null
    }

  /**
   * Opens [uri]: its text and pictures are read online, and a format the service doesn't take is
   * turned into a PDF on the phone first.
   */
  private fun open(uri: Uri) {
    closeDocument()
    val type = contentResolver.getType(uri).orEmpty()
    val name = displayName(uri)
    val mediaKind = MediaKind.kindOf(type, name)
    if (mediaKind != null) {
      startMedia(uri, mediaKind, MediaKind.typeFor(mediaKind, type, name), name)
      return
    }
    documentName = displayName(uri)
    heading.text = documentName
    status.setText(R.string.document_vision_reading)
    pageView.text = ""
    pictureView.visibility = View.GONE
    shownText = ""
    shownPicture = null
    describedPage = -1
    playing = false
    speechQueue.clear()
    updateControls()
    val opened = ++generation
    worker.execute {
      val bytes = read(uri)
      if (bytes == null) {
        failOnMain(opened, getString(R.string.document_vision_unreadable))
        return@execute
      }
      val kind = DocumentText.kindOf(type, documentName)
      val localPages = kind?.let { pagesOf(it, bytes) }
      when (DocumentRoute.routeFor(kind, type, documentName)) {
        DocumentRoute.Route.CONVERTED -> {
          // The service doesn't take this format: its text is laid out as a PDF and sent.
          val pages = localPages
          if (pages.isNullOrEmpty()) {
            failOnMain(opened, getString(R.string.document_vision_no_text))
            return@execute
          }
          val made = DocumentPdf.of(pages.joinToString("\n\n"), documentName)
          if (made == null) {
            showLocalOnMain(opened, pages)
            return@execute
          }
          recognize(opened, made, "application/pdf", localPages = null, pdf = made)
        }
        DocumentRoute.Route.WORD ->
          recognize(
            opened,
            bytes,
            DocumentRoute.typeFor(type, documentName),
            localPages,
            pdf = localPages?.let { DocumentPdf.of(it.joinToString("\n\n"), documentName) },
          )
        DocumentRoute.Route.DIRECT ->
          recognize(
            opened,
            bytes,
            DocumentRoute.typeFor(type, documentName),
            null,
            pdf = if (isPdf(type, documentName)) bytes else null,
          )
      }
    }
  }

  /** The pages of [bytes] that the phone reads itself, or null when it reads none. */
  private fun pagesOf(kind: DocumentText.Kind, bytes: ByteArray): List<String>? =
    try {
      DocumentText.pages(kind, bytes).takeIf { it.isNotEmpty() }
    } catch (e: Exception) {
      null
    }

  /**
   * Sends [bytes] to the online reader, which asks the services set up on this phone in turn. When
   * none of them can read it and the phone has the text, the phone's own reading is shown.
   */
  private fun recognize(
    opened: Int,
    bytes: ByteArray,
    mimeType: String,
    localPages: List<String>?,
    pdf: ByteArray?,
  ) {
    DocumentRecognition.recognize(this, bytes, mimeType, documentName, pdf) { result ->
      if (opened != generation) return@recognize
      val pages = result.pages
      if (pages != null) {
        showOnline(opened, pages, result.provider, pdf)
        return@recognize
      }
      if (localPages != null && result.failure != DocumentRecognition.Failure.TOO_LARGE) {
        // No service could read it: the phone's own reading is the last resort.
        showLocalOnMain(opened, localPages)
        return@recognize
      }
      showFailure(opened, result)
    }
  }

  /** Shows pages the online reader gave, and starts describing what each page shows. */
  private fun showOnline(opened: Int, pages: List<String>, provider: Any?, pdf: ByteArray?) {
    if (opened != generation) return
    sourceName = DocumentProviders.name(this, provider as? AiProvider)
    document = ReadyPages(pages)
    startVisuals(opened, pdf)
    index = 0
    showPage(0, speakIt = false)
    announce(pageLine())
  }

  /** Shows pages the phone read itself, which is the fallback when the service can't be asked. */
  private fun showLocalOnMain(opened: Int, pages: List<String>) {
    main.post {
      if (opened != generation) return@post
      sourceName = getString(R.string.document_vision_read_on_phone)
      document = ReadyPages(pages)
      visuals = null
      index = 0
      showPage(0, speakIt = false)
      announce(pageLine())
    }
  }

  /** Starts describing what each page shows, from the PDF the services were given. */
  private fun startVisuals(opened: Int, pdf: ByteArray?) {
    if (pdf == null || DocumentProviders.candidates(prefs).isEmpty()) {
      visuals = null
      return
    }
    worker.execute {
      val pages =
        try {
          PageAsk.Pages(this, pdf)
        } catch (e: Exception) {
          null
        }
      main.post {
        if (opened != generation) {
          pages?.close()
          return@post
        }
        visuals = pages
        describePage()
      }
    }
  }

  /** Asks what the page shown holds, when the page hasn't been asked about yet. */
  private fun describePage() {
    val reader = visuals ?: return
    if (describedPage == index) return
    val wanted = index
    val opened = generation
    val candidates = DocumentProviders.candidates(prefs)
    worker.execute {
      val jpeg =
        try {
          reader.jpeg(wanted)
        } catch (e: Exception) {
          null
        }
      var description: String? = null
      if (jpeg != null) {
        for (provider in candidates) {
          val answer = PageAsk.ask(this, prefs, provider, jpeg, PageAsk.DESCRIBE)
          if (answer != null && !answer.trim().equals("NONE", ignoreCase = true)) {
            description = answer.trim()
            break
          }
        }
      }
      main.post {
        if (opened != generation || index != wanted) return@post
        describedPage = wanted
        shownPicture = description
        showPicture(description)
        // Said after the page's words when the page is being read now.
        if (playing && description != null && speechQueue.isEmpty()) {
          speechQueue.add(getString(R.string.document_vision_picture_spoken, description))
        }
      }
    }
  }

  /** Shows the description of what the page holds, under the page's words. */
  private fun showPicture(description: String?) {
    if (description.isNullOrBlank()) {
      pictureView.visibility = View.GONE
      pictureView.text = ""
      return
    }
    pictureView.text = getString(R.string.document_vision_picture, description)
    pictureView.visibility = View.VISIBLE
  }

  /** Shows the page at [position], reading its text first when it hasn't been read. */
  private fun showPage(position: Int, speakIt: Boolean) {
    val pages = document ?: return
    if (pages.count == 0) return
    index = position.coerceIn(0, pages.count - 1)
    updateControls()
    if (describedPage != index) {
      shownPicture = null
      showPicture(null)
    }
    val read = pages.cached(index)
    if (read != null) {
      display(read)
      describePage()
      if (speakIt) startSpeakingPage()
      return
    }
    status.text = getString(R.string.document_vision_reading_page, index + 1, pages.count)
    pageView.setText(R.string.document_vision_wait)
    val opened = generation
    val wanted = index
    worker.execute {
      val text =
        try {
          pages.text(wanted)
        } catch (e: Exception) {
          null
        }
      main.post {
        if (opened != generation || index != wanted) return@post
        display(text ?: getString(R.string.document_vision_page_empty))
        describePage()
        if (speakIt) startSpeakingPage()
      }
    }
  }

  /** Puts [text] on the page and says which page it is and what read it. */
  private fun display(text: String) {
    shownText = text
    pageView.text = text
    scroller.scrollTo(0, 0)
    status.text = pageLine()
  }

  /**
   * Reads a picture, a video or a recording: the pages come one at a time and are read aloud as they
   * arrive, so a long recording can be heard while the rest is still being transcribed.
   */
  private fun startMedia(uri: Uri, kind: MediaKind.Kind, mimeType: String, name: String) {
    closeDocument()
    media?.stop()
    mediaPages.clear()
    documentName = name
    heading.text = name
    pageView.text = ""
    pictureView.visibility = View.GONE
    shownText = ""
    shownPicture = null
    index = 0
    playing = true
    updateControls()
    status.setText(R.string.media_vision_reading)
    document = ReadyPages(mediaPages.toList())
    val reader =
      MediaVision(
        this,
        SharedPreferencesUtils.getSharedPreferences(this),
        uri,
        kind,
        mimeType,
        object : MediaVision.Listener {
          override fun onStatus(text: String) {
            if (isFinishing || isDestroyed) return
            // Shown always, and said only when nothing is being read, so that it isn't said over it.
            status.text = text
            if (!speaking) status.announceForAccessibility(text)
          }

          override fun onPage(text: String, continues: Boolean) {
            if (isFinishing || isDestroyed) return
            mediaPages.add(text)
            sourceName = ""
            document = ReadyPages(mediaPages.toList())
            index = mediaPages.size - 1
            showPage(index, speakIt = false)
            if (playing && shownText.isNotEmpty()) {
              // Said after whatever is being said, so a part that arrives mid-sentence waits its
              // turn instead of cutting the part before it off.
              speechQueue.add(shownText)
              if (!speaking) speakNext()
            }
          }

          override fun onFinished(sourceName: String) {
            if (isFinishing || isDestroyed) return
            this@DocumentVisionActivity.sourceName = sourceName
            document = ReadyPages(mediaPages.toList())
            val line =
              if (mediaPages.isEmpty()) getString(R.string.media_vision_empty) else pageLine()
            status.text = line
            if (!speaking) status.announceForAccessibility(line)
          }

          override fun onFailed(text: String) {
            if (isFinishing || isDestroyed) return
            media?.stop()
            if (mediaPages.isEmpty()) {
              // Nothing was read at all, so the reason is the page, with the way to the settings.
              fail(text)
            } else {
              // A part in the middle of a transcript: named where it is, with the reason said.
              announce(text)
            }
          }
        },
      )
    media = reader
    reader.start()
  }

  /** The line above the page: its number, and what read it. */
  private fun pageLine(): String =
    if (sourceName.isEmpty()) {
      getString(R.string.document_vision_page, index + 1, count())
    } else {
      getString(R.string.document_vision_page_by, index + 1, count(), sourceName)
    }

  /** Goes [step] pages forward or back, carrying on reading aloud when it was. */
  private fun go(step: Int) {
    val pages = document ?: return
    val target = index + step
    if (target < 0 || target >= pages.count) return
    val reading = playing
    if (!reading) {
      speaking = false
      speechQueue.clear()
      speech.stop()
    }
    showPage(target, speakIt = reading)
  }

  /** Reads the page aloud, or stops reading it. */
  private fun togglePlay() {
    if (playing) {
      playing = false
      speaking = false
      speechQueue.clear()
      speech.stop()
      updateControls()
      return
    }
    if (document == null) return
    if (shownText.isEmpty()) {
      playing = true
      updateControls()
      showPage(index, speakIt = true)
      return
    }
    startSpeakingPage()
  }

  /** Queues the page's words, then what the page shows, and starts saying them. */
  private fun startSpeakingPage() {
    playing = true
    updateControls()
    speechQueue.clear()
    speechQueue.add(shownText)
    shownPicture?.let { speechQueue.add(getString(R.string.document_vision_picture_spoken, it)) }
    speakNext()
  }

  private fun speakNext() {
    val next = speechQueue.removeFirstOrNull()
    if (next == null) {
      speaking = false
      onPageSpoken()
      return
    }
    speech.start(prefs)
    speech.speak(next)
    speaking = true
  }

  /** Called when a text was said to its end. */
  private fun onSpeechFinished() {
    speaking = false
    if (!playing) return
    speakNext()
  }

  /** The page was read to its end: the next page is read while Play is on. */
  private fun onPageSpoken() {
    val pages = document ?: return
    if (index < pages.count - 1) {
      showPage(index + 1, speakIt = true)
    } else {
      playing = false
      updateControls()
    }
  }

  /** Shows More: Translate, Copy, Share and Settings. */
  private fun showMore() {
    val labels =
      listOf(
        R.string.document_vision_translate,
        R.string.document_vision_copy,
        R.string.document_vision_share,
        R.string.document_vision_settings,
      )
    val titles = labels.map { getString(it) }.toTypedArray()
    val dialog =
      AlertDialog.Builder(this)
        .setTitle(R.string.document_vision_more)
        .setItems(titles) { _, which ->
          when (which) {
            0 -> translatePage()
            1 -> copyPage()
            2 -> sharePage()
            else -> openSettings()
          }
        }
        .create()
    dialog.show()
  }

  /** Translates the page shown into the language Translation settings name. */
  private fun translatePage() {
    val text = shownText
    if (text.isEmpty()) return
    status.setText(R.string.document_vision_translating)
    var current = translator
    if (current == null) {
      current = Translator(this)
      translator = current
    }
    current.translate(text) { result -> onTranslated(result) }
  }

  private fun onTranslated(result: Translator.Result) {
    when (result) {
      is Translator.Result.Done -> {
        shownText = result.translation.text
        pageView.text = shownText
        scroller.scrollTo(0, 0)
        status.text = getString(R.string.document_vision_page_translated, index + 1, count())
        if (playing) {
          speechQueue.clear()
          speech.speak(shownText)
        }
      }
      is Translator.Result.Downloading -> status.setText(R.string.document_vision_translating)
      is Translator.Result.Failed -> announce(getString(R.string.document_vision_translate_failed))
    }
  }

  /** Copies the page shown, which is the translation once it was translated. */
  private fun copyPage() {
    if (shownText.isEmpty()) return
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return
    val text =
      if (shownPicture.isNullOrBlank()) {
        shownText
      } else {
        shownText + "\n\n" + getString(R.string.document_vision_picture, shownPicture)
      }
    clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.title_document_vision), text))
    announce(getString(R.string.document_vision_copied))
  }

  /** Shares the page shown as text, with the document's name as the subject. */
  private fun sharePage() {
    if (shownText.isEmpty()) return
    val send =
      Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, documentName)
        .putExtra(Intent.EXTRA_TEXT, shownText)
    startActivity(Intent.createChooser(send, getString(R.string.document_vision_share)))
  }

  /** Opens Document Vision's settings: its own voice, speed and volume. */
  private fun openSettings() {
    val intent =
      Intent(this, SandFlyPreferencesActivity::class.java)
        .putExtra(
          BasePreferencesActivity.FRAGMENT_NAME,
          DocumentVisionSettingsFragment::class.java.name,
        )
        .putExtra(BasePreferencesActivity.FRAGMENT_ARGS, Bundle())
    startActivity(intent)
  }

  private fun failOnMain(opened: Int, message: String) {
    main.post {
      if (opened == generation) fail(message)
    }
  }

  /** Says what could not be done, and offers the settings where the reason is set. */
  private fun fail(message: String) {
    closeDocument()
    shownText = ""
    shownPicture = null
    showPicture(null)
    pageView.text = message
    announce(message)
    settingsButton.visibility = View.VISIBLE
    updateControls()
  }

  /** Says why the service could not read the document, naming the service. */
  private fun showFailure(opened: Int, result: DocumentRecognition.Result) {
    if (opened != generation) return
    val service = result.provider?.let { getString(it.label) }.orEmpty()
    val message =
      when (result.failure) {
        DocumentRecognition.Failure.NO_SERVICE -> getString(R.string.document_vision_no_service)
        DocumentRecognition.Failure.NO_CONNECTION ->
          getString(R.string.document_vision_no_connection)
        DocumentRecognition.Failure.QUOTA -> getString(R.string.document_vision_quota, service)
        DocumentRecognition.Failure.API_KEY -> getString(R.string.document_vision_key, service)
        DocumentRecognition.Failure.TOO_LARGE -> getString(R.string.document_vision_too_large)
        else -> getString(R.string.document_vision_failed, service)
      }
    fail(message)
  }

  /** Says [text] to whatever screen reader is on, as it is shown in the line above the page. */
  private fun announce(text: CharSequence) {
    status.text = text
    status.announceForAccessibility(text)
  }

  private fun updateControls() {
    val pages = document
    previousButton.isEnabled = pages != null && index > 0
    nextButton.isEnabled = pages != null && index < (pages.count - 1)
    playButton.setText(if (playing) R.string.document_vision_pause else R.string.document_vision_play)
  }

  private fun count(): Int = document?.count ?: 0

  private fun closeDocument() {
    val pages = document
    val reader = visuals
    document = null
    visuals = null
    describedPage = -1
    if (pages != null || reader != null) {
      worker.execute {
        pages?.close()
        reader?.close()
      }
    }
  }

  /** The file's own name, or its last path part when the provider doesn't name it. */
  private fun displayName(uri: Uri): String {
    try {
      contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        cursor ->
        if (cursor.moveToFirst()) {
          val name = cursor.getString(0)
          if (!TextUtils.isEmpty(name)) return name
        }
      }
    } catch (e: Exception) {
      // A provider that won't answer: the last part of the address is used instead.
    }
    return uri.lastPathSegment ?: getString(R.string.title_document_vision)
  }

  /** The document's bytes, or null when it can't be read. */
  private fun read(uri: Uri): ByteArray? =
    try {
      contentResolver.openInputStream(uri)?.use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (out.size() < DocumentRecognition.MAX_BYTES) {
          val read = input.read(buffer)
          if (read <= 0) break
          out.write(buffer, 0, read)
        }
        out.toByteArray()
      }
    } catch (e: Exception) {
      null
    }

  private fun isPdf(type: String, name: String): Boolean =
    type == "application/pdf" || name.lowercase().endsWith(".pdf")

  /** The screen: the document's name, the page's number, the page, what it shows, and the controls. */
  private fun build(): View {
    val root = LinearLayout(this)
    root.orientation = LinearLayout.VERTICAL
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
      val bars =
        insets.getInsets(
          WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
      view.setPadding(bars.left + dp(12), bars.top + dp(8), bars.right + dp(12), bars.bottom + dp(8))
      insets
    }
    val bar = LinearLayout(this)
    bar.orientation = LinearLayout.HORIZONTAL
    bar.gravity = Gravity.CENTER_VERTICAL
    heading = TextView(this)
    heading.textSize = 20f
    heading.maxLines = 2
    heading.ellipsize = TextUtils.TruncateAt.END
    ViewCompat.setAccessibilityHeading(heading, true)
    heading.isFocusable = true
    heading.isFocusableInTouchMode = true
    bar.addView(heading, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    bar.addView(button(R.string.document_vision_more) { showMore() })
    root.addView(bar)
    status = TextView(this)
    status.setPadding(dp(4), dp(4), dp(4), dp(4))
    root.addView(status)
    pageView = TextView(this)
    pageView.textSize = 18f
    pageView.setTextIsSelectable(true)
    pageView.setPadding(dp(4), dp(4), dp(4), dp(4))
    pictureView = TextView(this)
    pictureView.textSize = 16f
    pictureView.setPadding(dp(4), dp(12), dp(4), dp(4))
    pictureView.visibility = View.GONE
    val column = LinearLayout(this)
    column.orientation = LinearLayout.VERTICAL
    column.addView(pageView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    column.addView(pictureView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    scroller = ScrollView(this)
    scroller.addView(column, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    root.addView(scroller, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    val controls = LinearLayout(this)
    controls.orientation = LinearLayout.HORIZONTAL
    previousButton = button(R.string.document_vision_previous) { go(-1) }
    playButton = button(R.string.document_vision_play) { togglePlay() }
    nextButton = button(R.string.document_vision_next) { go(1) }
    controls.addView(previousButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    controls.addView(playButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    controls.addView(nextButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    root.addView(controls)
    settingsButton = button(R.string.document_vision_settings) { openSettings() }
    settingsButton.visibility = View.GONE
    root.addView(settingsButton)
    return root
  }

  /** A full-width button of the screen, tall enough for a finger and not cut off by a large font. */
  private fun button(@StringRes title: Int, onClick: () -> Unit): Button =
    Button(this).apply {
      setText(title)
      isAllCaps = false
      minHeight = dp(48)
      isSingleLine = false
      maxLines = 2
      gravity = Gravity.CENTER
      setOnClickListener { onClick() }
    }

  private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

  companion object {
    /** Set when the screen is opened to read a picture, a video or a recording, not a document. */
    const val EXTRA_MEDIA = "io.github.aaron_gh.sandfly.screenreader.documentvision.MEDIA"

    /** The pictures, videos and recordings Media Vision asks for. */
    val MEDIA_TYPES = arrayOf("image/*", "video/*", "audio/*")

    /** The documents this screen asks for, and the types another app can send to it. */
    val DOCUMENT_TYPES =
      arrayOf(
        "application/pdf",
        "text/plain",
        "text/html",
        "application/rtf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "application/vnd.oasis.opendocument.text",
        "application/epub+zip",
        "image/*",
      )
  }
}
