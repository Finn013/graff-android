package ir.finni.graff;

import android.text.SpannableStringBuilder;
import android.text.TextUtils;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;

/**
 * Item 39: automatic text replacement when sending: a list of "what => with what" pairs,
 * one per line. Plain text, case-sensitive; formatting around the replaced words is kept.
 * Idea from Nagram (GPL-3) "text replacer"; code written for Graff.
 */
public final class GraffTextReplacer {

    private static String cachedSource;
    private static ArrayList<String[]> cachedRules = new ArrayList<>();

    private GraffTextReplacer() {
    }

    public static boolean isEnabled() {
        return GraffConfig.getFlag(GraffConfig.KEY_REPLACER, false);
    }

    public static String getList() {
        return GraffConfig.getString(GraffConfig.KEY_REPLACER_LIST, "");
    }

    private static synchronized ArrayList<String[]> rules() {
        String source = getList();
        if (source.equals(cachedSource)) {
            return cachedRules;
        }
        ArrayList<String[]> rules = new ArrayList<>();
        for (String line : source.split("\n")) {
            int idx = line.indexOf("=>");
            int len = 2;
            if (idx < 0) {
                idx = line.indexOf('\u2192');
                len = 1;
            }
            if (idx <= 0) {
                continue;
            }
            String from = line.substring(0, idx).trim();
            String to = line.substring(idx + len).trim().replace("\\n", "\n");
            if (!from.isEmpty()) {
                rules.add(new String[]{from, to});
            }
        }
        cachedSource = source;
        cachedRules = rules;
        return rules;
    }

    public static int count() {
        return rules().size();
    }

    /** Hook at the start of ChatActivityEnterView.processSendingText. */
    public static CharSequence apply(CharSequence text) {
        if (text == null || text.length() == 0 || !isEnabled()) {
            return text;
        }
        ArrayList<String[]> rules = rules();
        if (rules.isEmpty()) {
            return text;
        }
        SpannableStringBuilder sb = null;
        for (String[] rule : rules) {
            String current = sb != null ? sb.toString() : text.toString();
            int idx = current.indexOf(rule[0]);
            if (idx < 0) {
                continue;
            }
            if (sb == null) {
                sb = new SpannableStringBuilder(text);
            }
            while (idx >= 0) {
                sb.replace(idx, idx + rule[0].length(), rule[1]);
                idx = sb.toString().indexOf(rule[0], idx + rule[1].length());
            }
        }
        return sb != null ? sb : text;
    }

    public static void editList(BaseFragment fragment) {
        GraffDialogs.text(fragment, GraffStrings.REPLACER_LIST, getList(), GraffStrings.REPLACER_HINT, true, 0, GraffStrings.SAVE, text -> {
            GraffConfig.setString(GraffConfig.KEY_REPLACER_LIST, text);
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, GraffStrings.REPLACER_SAVED + count()).show();
        }, null, null);
    }
}
