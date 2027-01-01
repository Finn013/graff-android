/*
 * Graff: labels in the time line of a message bubble ("deleted" mark, colour of "edited").
 *
 * The deleted mark follows AyuGram for Android (deleted message mark in ChatMessageCell),
 * https://github.com/AyuGram/AyuGram4A, Copyright @Radolyn, 2026,
 * licensed under the GNU GPL v. 3 or later. Written for Graff.
 */

package ir.finni.graff.messages;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;

import ir.finni.graff.GraffConfig;

public final class GraffMessageLabels {

    private GraffMessageLabels() {
    }

    /** Called from ChatMessageCell.measureTime with the ready time text of a message. */
    public static CharSequence decorateTime(MessageObject messageObject, CharSequence time, boolean edited) {
        if (time == null || messageObject == null) {
            return time;
        }
        try {
            CharSequence result = time;
            if (edited) {
                int color = GraffConfig.getEditedColor();
                if (color != 0 && result.length() > 0) {
                    SpannableStringBuilder builder = new SpannableStringBuilder(result);
                    String word = LocaleController.getString(R.string.EditedMessage);
                    int index = TextUtils.isEmpty(word) ? -1 : TextUtils.indexOf(result, word);
                    if (index >= 0) {
                        builder.setSpan(new ForegroundColorSpan(color), index, index + word.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    } else {
                        builder.setSpan(new ForegroundColorSpan(color), 0, builder.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    result = builder;
                }
            }
            if (GraffDeletedMessages.isDeleted(messageObject)) {
                String label = GraffConfig.getDeletedLabel();
                if (!TextUtils.isEmpty(label)) {
                    SpannableStringBuilder builder = new SpannableStringBuilder(label);
                    int color = GraffConfig.getDeletedColor();
                    if (color != 0) {
                        builder.setSpan(new ForegroundColorSpan(color), 0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    if (result.length() > 0) {
                        builder.append(' ');
                        builder.append(result);
                    }
                    result = builder;
                }
            }
            return result;
        } catch (Throwable e) {
            FileLog.e(e);
            return time;
        }
    }
}
