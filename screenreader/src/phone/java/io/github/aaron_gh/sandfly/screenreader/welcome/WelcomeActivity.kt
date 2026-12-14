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
package io.github.aaron_gh.sandfly.screenreader.welcome

import android.animation.ValueAnimator
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.preference.SandFlyPreferencesActivity

/**
 * The welcome screen of a fresh install, and the screen the Help and feedback row opens: the logo,
 * the heading, four cards and a Start button.
 *
 * Start records that the screen is done and opens the settings home. Back leaves the app on a first
 * launch, where nothing is behind the screen, and returns to settings when the row opened it; the
 * screen then shows again on the next first launch.
 *
 * The screen is in the phone source set, with its layout and its resources: [Welcome] opens it only
 * where it is declared, so a watch and a TV have neither the screen nor the resources.
 */
class WelcomeActivity : AppCompatActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    WindowCompat.setDecorFitsSystemWindows(window, false)
    setContentView(R.layout.activity_welcome)

    // The navigation bar is transparent over this screen, so its icons have to follow the palette.
    // The window attribute for that is API 27, while the flag behind it is API 26 and this app runs
    // on 26, so WindowCompat sets the flag and the icons read correctly on every version the app
    // supports.
    val lightNavigationBarIcons =
      (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) !=
        Configuration.UI_MODE_NIGHT_YES
    WindowCompat.getInsetsController(window, window.decorView)
      .isAppearanceLightNavigationBars = lightNavigationBarIcons

    // The headline is a heading to a screen reader on Android 9 and later, where headings exist.
    ViewCompat.setAccessibilityHeading(findViewById<View>(R.id.welcome_headline), true)

    val root = findViewById<View>(R.id.welcome_root)
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
      val bars =
        insets.getInsets(
          WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
      view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
      insets
    }

    // One focus block for each card: its two texts become its description, and nothing inside it is
    // focused on its own. The description is set here rather than in the layout, so that a card
    // reads as one item on Android 8 and 9 too, where screenReaderFocusable does not exist.
    oneFocusBlock(
      R.id.welcome_card_voice,
      R.string.welcome_card_voice_title,
      R.string.welcome_card_voice_description,
    )
    oneFocusBlock(
      R.id.welcome_card_private,
      R.string.welcome_card_private_title,
      R.string.welcome_card_private_description,
    )
    oneFocusBlock(
      R.id.welcome_card_start,
      R.string.welcome_card_start_title,
      R.string.welcome_card_start_description,
    )
    oneFocusBlock(
      R.id.welcome_card_gestures,
      R.string.welcome_card_gestures_title,
      R.string.welcome_card_gestures_description,
    )

    findViewById<View>(R.id.welcome_start).setOnClickListener {
      Welcome.markDone(this)
      startActivity(Intent(this, SandFlyPreferencesActivity::class.java))
      finish()
    }

    if (ValueAnimator.areAnimatorsEnabled()) {
      root.alpha = 0f
      root.animate().alpha(1f).setDuration(FADE_MS).start()
    }
    focusHeadline()
  }

  /** Makes the card at [cardId] one item to a screen reader, described by its title and its text. */
  private fun oneFocusBlock(cardId: Int, titleId: Int, descriptionId: Int) {
    val card = findViewById<ViewGroup>(cardId)
    card.contentDescription = getString(titleId) + ". " + getString(descriptionId)
    ViewCompat.setScreenReaderFocusable(card, true)
    for (index in 0 until card.childCount) {
      card.getChildAt(index).importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
  }

  /** Moves the accessibility focus to the heading, which is where the screen starts reading. */
  private fun focusHeadline() {
    val headline = findViewById<View>(R.id.welcome_headline)
    headline.post {
      headline.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null)
      headline.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED)
    }
  }

  private companion object {
    /** How long the screen takes to fade in, where animations are not turned off. */
    const val FADE_MS = 200L
  }
}
