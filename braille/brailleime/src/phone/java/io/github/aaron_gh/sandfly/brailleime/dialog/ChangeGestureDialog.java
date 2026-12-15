package io.github.aaron_gh.sandfly.brailleime.dialog;

import android.app.Dialog;
import android.content.Context;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;
import io.github.aaron_gh.sandfly.brailleime.R;
import io.github.aaron_gh.sandfly.utils.material.A11yAlertDialogWrapper;
import io.github.aaron_gh.sandfly.utils.preference.GuideLink;

/** A dialog to change the gesture. */
public class ChangeGestureDialog extends CommonDialog {
  /** The guide's section on changing the braille keyboard gestures, which the link opens. */
  private static final String GESTURES_GUIDE_SECTION = "braille-keyboard-gestures";

  /** A callback to notify its client. */
  public interface ButtonClickListener {
    void onContinue();

    void onNeverShown();
  }

  private Dialog dialog;
  private final Context context;
  private final ButtonClickListener callback;

  public ChangeGestureDialog(Context context, ButtonClickListener callback) {
    this.context = context;
    this.callback = callback;
  }

  @Override
  protected Dialog makeDialog() {
    A11yAlertDialogWrapper.Builder builder = A11yAlertDialogWrapper.materialDialogBuilder(context);
    View view =
        LayoutInflater.from(context)
            .inflate(R.layout.braille_common_dialog_with_checkbox, /* root= */ null);
    CheckBox dontShowAgainCheckBox = view.findViewById(R.id.check_box);
    dontShowAgainCheckBox.setText(R.string.change_gestures_dialog_dont_show_checkbox);
    TextView messageTextView = view.findViewById(R.id.text_view);
    SpannableString spannableMessageString =
        SpannableString.valueOf(context.getString(R.string.change_gestures_dialog_message));
    String subString = context.getString(R.string.change_gestures_dialog_message_link);
    int linkStart = spannableMessageString.toString().indexOf(subString);
    if (linkStart != -1) {
      spannableMessageString.setSpan(
          new ClickableSpan() {
            @Override
            public void onClick(View widget) {
              GuideLink.openOrSay(context, GESTURES_GUIDE_SECTION);
            }
          },
          linkStart,
          linkStart + subString.length(),
          Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    messageTextView.setText(spannableMessageString);
    messageTextView.setMovementMethod(LinkMovementMethod.getInstance());
    builder =
        builder
            .setTitle(R.string.change_gestures_dialog_message_title)
            .setView(view)
            .setPositiveButton(
                R.string.change_gestures_dialog_positive_button,
                (dialog, which) -> {
                  dismiss();
                  callback.onContinue();
                  if (dontShowAgainCheckBox.isChecked()) {
                    callback.onNeverShown();
                  }
                })
            .setNegativeButton(android.R.string.cancel, (dialog, which) -> dismiss());
    dialog = builder.create().getDialog();
    dialog.setCanceledOnTouchOutside(false);
    return dialog;
  }
}
