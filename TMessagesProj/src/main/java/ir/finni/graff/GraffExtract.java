package ir.finni.graff;

import android.app.Activity;
import android.text.TextUtils;
import android.util.Patterns;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Item 33: extract links, @usernames, e-mails, phone numbers and #hashtags from a message.
 * Only offered where copying is allowed (no "restrict saving content").
 */
public final class GraffExtract {

    public static final int OPTION_EXTRACT = 1951;

    private static final Pattern URL = Pattern.compile("(?i)\\b((?:https?://|www\\.|t\\.me/|tg://)[^\\s<>\"]+)");
    private static final Pattern USERNAME = Pattern.compile("(?<![\\w@/])@([A-Za-z][A-Za-z0-9_]{3,31})\\b");
    private static final Pattern PHONE = Pattern.compile("(?<![\\w+])(\\+?\\d[\\d ()\\-]{6,18}\\d)(?!\\w)");
    private static final Pattern HASHTAG = Pattern.compile("(?<![\\w#])([#$][\\p{L}\\p{N}_]{2,64})");

    private GraffExtract() {
    }

    private static String text(MessageObject message) {
        if (message.messageOwner != null && !TextUtils.isEmpty(message.messageOwner.message)) {
            return message.messageOwner.message;
        }
        CharSequence cs = message.caption != null ? message.caption : message.messageText;
        return cs == null ? "" : cs.toString();
    }

    public static ArrayList<String> extract(MessageObject message) {
        String text = text(message);
        LinkedHashSet<String> result = new LinkedHashSet<>();
        if (message.messageOwner != null && message.messageOwner.entities != null) {
            for (TLRPC.MessageEntity e : message.messageOwner.entities) {
                if (e instanceof TLRPC.TL_messageEntityTextUrl && !TextUtils.isEmpty(e.url)) {
                    result.add(e.url);
                }
            }
        }
        collect(URL, text, result, 1, true);
        Matcher m = Patterns.EMAIL_ADDRESS.matcher(text);
        while (m.find()) {
            result.add(m.group());
        }
        collect(USERNAME, text, result, 0, false);
        Matcher p = PHONE.matcher(text);
        while (p.find()) {
            String phone = p.group(1);
            int digits = phone.replaceAll("\\D", "").length();
            if (digits >= 7 && digits <= 15) {
                result.add(phone.trim());
            }
        }
        collect(HASHTAG, text, result, 1, false);
        return new ArrayList<>(result);
    }

    private static void collect(Pattern pattern, String text, LinkedHashSet<String> out, int group, boolean trimPunct) {
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            String s = m.group(group);
            if (trimPunct) {
                while (s.length() > 1 && ".,;:!?)]}\u00bb'".indexOf(s.charAt(s.length() - 1)) >= 0) {
                    s = s.substring(0, s.length() - 1);
                }
            }
            out.add(s);
        }
    }

    public static void addMenuOption(ChatActivity fragment, MessageObject message, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        if (!GraffConfig.getFlag(GraffConfig.KEY_EXTRACT, true) || !GraffMessageMenu.canCopy(fragment, message)) {
            return;
        }
        if (TextUtils.isEmpty(text(message)) && (message.messageOwner == null || message.messageOwner.entities == null || message.messageOwner.entities.isEmpty())) {
            return;
        }
        GraffMessageMenu.add(icons, items, options, OPTION_EXTRACT, R.drawable.msg_link, GraffStrings.EXTRACT);
    }

    public static void onOption(ChatActivity fragment, MessageObject message) {
        Activity activity = fragment.getParentActivity();
        if (activity == null || !GraffMessageMenu.canCopy(fragment, message)) {
            return;
        }
        ArrayList<String> found = extract(message);
        if (found.isEmpty()) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, GraffStrings.EXTRACT_NOTHING).show();
            return;
        }
        CharSequence[] names = found.toArray(new CharSequence[0]);
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.EXTRACT);
        builder.setItems(names, (dialog, which) -> {
            AndroidUtilities.addToClipboard(found.get(which));
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.copy, GraffStrings.COPIED).show();
        });
        builder.setPositiveButton(GraffStrings.COPY_ALL, (dialog, which) -> {
            AndroidUtilities.addToClipboard(TextUtils.join("\n", found));
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.copy, GraffStrings.COPIED).show();
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }
}
