package io.github.aaron_gh.sandfly.screenreader.keyboard;

import static io.github.aaron_gh.sandfly.utils.preference.PreferencesActivity.FRAGMENT_NAME;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.VisibleForTesting;
import androidx.core.text.HtmlCompat;
import io.github.aaron_gh.sandfly.screenreader.preference.SandFlyPreferencesActivity;
import io.github.aaron_gh.sandfly.screenreader.R;
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyKeyboardShortcutPreferenceFragment;
import io.github.aaron_gh.sandfly.utils.preference.BasePreferencesActivity;
import io.github.aaron_gh.sandfly.utils.preference.GuideLink;

/** Activity shows notifications for user how to switch to Default keymap. */
// TODO: b/370662049 - Remove this activity after the new keymap is fully launched.
public class SandFlyKeymapChangesActivity extends BasePreferencesActivity {

  /** The guide's section on keymaps, which Learn more about keymaps opens. */
  @VisibleForTesting static final String KEYMAP_GUIDE_SECTION = "keyboards-keymaps";

  @Override
  public void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_sandfly_keymap_changes);
    SpannableStringBuilder content =
        new SpannableStringBuilder(
            HtmlCompat.fromHtml(
                getString(R.string.keycombo_keymap_changes_activity_content),
                HtmlCompat.FROM_HTML_MODE_LEGACY));
    content.append("\n");
    SpannableString learnMore =
        SpannableString.valueOf(
            getString(R.string.keycombo_keymap_changes_activity_content_learn_more));
    // The guide is in the app, so this reads without a connection.
    ClickableSpan guideSpan =
        new ClickableSpan() {
          @Override
          public void onClick(View view) {
            GuideLink.openOrSay(view.getContext(), KEYMAP_GUIDE_SECTION);
          }
        };
    learnMore.setSpan(guideSpan, 0, learnMore.length(), SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE);
    content.append(learnMore);
    TextView contentTextView = findViewById(R.id.content);
    contentTextView.setMovementMethod(LinkMovementMethod.getInstance());
    contentTextView.setText(content);

    Button openSettings = findViewById(R.id.open_settings);
    openSettings.setOnClickListener(
        v -> {
          Intent intent =
              new Intent(SandFlyKeymapChangesActivity.this, SandFlyPreferencesActivity.class);
          intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
          intent.putExtra(
              FRAGMENT_NAME, SandFlyKeyboardShortcutPreferenceFragment.class.getName());
          SandFlyKeymapChangesActivity.this.startActivity(intent);
        });
  }
}
