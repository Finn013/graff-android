package ir.finni.graff;

import android.app.Activity;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/** Small dialog helpers of the message tools. */
public final class GraffDialogs {

    private GraffDialogs() {
    }

    /**
     * A dialog with one text field. {@code neutral} (may be null) is a third button, such as "Delete".
     */
    public static void text(BaseFragment fragment, String title, String value, String hint, boolean multiLine, int inputType,
                            String positive, Utilities.Callback<String> onPositive, String neutral, Runnable onNeutral) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        EditText editText = new EditText(activity);
        editText.setText(value);
        editText.setHint(hint);
        editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        editText.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, fragment.getResourceProvider()));
        editText.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText, fragment.getResourceProvider()));
        if (multiLine) {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            editText.setMinLines(3);
            editText.setMaxLines(12);
            editText.setGravity(Gravity.TOP | Gravity.LEFT);
        } else {
            editText.setSingleLine(true);
            if (inputType != 0) {
                editText.setInputType(inputType);
            }
        }
        if (value != null) {
            editText.setSelection(value.length());
        }
        FrameLayout container = new FrameLayout(activity);
        container.addView(editText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 22, 4, 22, 0));
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(title);
        builder.setView(container);
        builder.setPositiveButton(positive, (dialog, which) -> onPositive.run(editText.getText().toString()));
        if (neutral != null && onNeutral != null) {
            builder.setNeutralButton(neutral, (dialog, which) -> onNeutral.run());
        }
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
        AndroidUtilities.runOnUIThread(() -> {
            editText.requestFocus();
            AndroidUtilities.showKeyboard(editText);
        }, 200);
    }
}
