package ir.finni.graff;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.text.style.ClickableSpan;
import android.view.View;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;

import java.util.HashSet;

/**
 * Collapse long messages: a text message longer than ~1500 characters or 25 lines is shown cut
 * with a "Show in full" link. Hooked in MessageObject.generateLayout (cut) and ChatActivity.didPressUrl (expand).
 * Expanded messages stay expanded until the app is restarted.
 */
public final class GraffCollapse {

    private static final int MAX_CHARS = 1500;
    private static final int MAX_LINES = 25;
    private static final int CUT_CHARS = 700;
    private static final int CUT_LINES = 15;

    private static final HashSet<String> expanded = new HashSet<>();

    private GraffCollapse() {
    }

    private static String key(MessageObject messageObject) {
        return messageObject.currentAccount + "_" + messageObject.getDialogId() + "_" + messageObject.getId();
    }

    /** "Show in full" link at the end of a collapsed message. */
    public static class ExpandSpan extends ClickableSpan {
        @Override
        public void onClick(@NonNull View widget) {
        }

        @Override
        public void updateDrawState(@NonNull TextPaint ds) {
            ds.setColor(ds.linkColor);
            ds.setUnderlineText(false);
            ds.setTypeface(AndroidUtilities.bold());
        }
    }

    /** Returns the text cut for display, or the text itself. */
    public static CharSequence collapse(MessageObject messageObject, CharSequence text) {
        if (text == null || messageObject == null || !GraffConfig.isCollapseLongMessages()) {
            return text;
        }
        int length = text.length();
        if (length <= CUT_CHARS) {
            return text;
        }
        if (text instanceof Spanned && ((Spanned) text).getSpans(0, length, ExpandSpan.class).length > 0) {
            return text;
        }
        int lines = 1;
        int lineCut = -1;
        for (int i = 0; i < length; i++) {
            if (text.charAt(i) == '\n') {
                lines++;
                if (lines == CUT_LINES + 1) {
                    lineCut = i;
                }
            }
        }
        if (length <= MAX_CHARS && lines <= MAX_LINES) {
            return text;
        }
        synchronized (expanded) {
            if (expanded.contains(key(messageObject))) {
                return text;
            }
        }
        int cut = Math.min(CUT_CHARS, length);
        if (lineCut > 0 && lineCut < cut) {
            cut = lineCut;
        } else {
            for (int i = cut; i > cut - 200 && i > 0; i--) {
                char c = text.charAt(i);
                if (c == '\n' || c == ' ') {
                    cut = i;
                    break;
                }
            }
        }
        if (cut > 0 && cut < length && Character.isLowSurrogate(text.charAt(cut))) {
            cut--;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(text.subSequence(0, cut));
        sb.append("\u2026\n\n");
        int start = sb.length();
        sb.append(GraffStrings.SHOW_IN_FULL);
        sb.setSpan(new ExpandSpan(), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    /** Expands the message if the pressed link is "Show in full"; returns true if it was. */
    public static boolean onClick(CharacterStyle span, MessageObject messageObject) {
        if (!(span instanceof ExpandSpan) || messageObject == null) {
            return false;
        }
        synchronized (expanded) {
            expanded.add(key(messageObject));
        }
        messageObject.applyNewText();
        messageObject.updateTranslation(true);
        messageObject.forceUpdate = true;
        return true;
    }
}
