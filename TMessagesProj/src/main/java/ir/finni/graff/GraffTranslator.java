package ir.finni.graff;

import android.app.Activity;
import android.text.TextUtils;
import android.widget.EditText;

import org.json.JSONArray;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;

/**
 * Item 38: translation through the public Google Translate endpoint, without Telegram Premium
 * (the approach of Nekogram / Nagram; this code is written for Graff).
 * The text goes to Google: the info text in the settings says so.
 */
public final class GraffTranslator {

    public static final int OPTION_TRANSLATE = 1957;

    public static final String[] LANG_CODES = {"ru", "en", "uk", "be", "kk", "uz", "de", "fr", "es", "it", "pt", "pl", "tr", "ar", "fa", "zh-CN", "ja", "ko", "hi"};
    public static final String[] LANG_NAMES = {"\u0420\u0443\u0441\u0441\u043a\u0438\u0439", "English", "\u0423\u043a\u0440\u0430\u0457\u043d\u0441\u044c\u043a\u0430", "\u0411\u0435\u043b\u0430\u0440\u0443\u0441\u043a\u0430\u044f", "\u049a\u0430\u0437\u0430\u049b\u0448\u0430", "O\u02bbzbekcha", "Deutsch", "Fran\u00e7ais", "Espa\u00f1ol", "Italiano", "Portugu\u00eas", "Polski", "T\u00fcrk\u00e7e", "\u0627\u0644\u0639\u0631\u0628\u064a\u0629", "\u0641\u0627\u0631\u0633\u06cc", "\u4e2d\u6587", "\u65e5\u672c\u8a9e", "\ud55c\uad6d\uc5b4", "\u0939\u093f\u0928\u094d\u0926\u0940"};

    private GraffTranslator() {
    }

    public static String langName(String code) {
        for (int i = 0; i < LANG_CODES.length; i++) {
            if (LANG_CODES[i].equals(code)) {
                return LANG_NAMES[i];
            }
        }
        return code;
    }

    public static String incomingLang() {
        return GraffConfig.getString(GraffConfig.KEY_TRANSLATE_TO, "ru");
    }

    public static String outgoingLang() {
        return GraffConfig.getString(GraffConfig.KEY_TRANSLATE_OUT, "en");
    }

    public static boolean isEnabled() {
        return GraffConfig.getFlag(GraffConfig.KEY_TRANSLATE, true);
    }

    /** Blocking: call it off the UI thread. Returns null on error. */
    public static String translate(String text, String to) {
        HttpURLConnection connection = null;
        try {
            StringBuilder out = new StringBuilder();
            // the endpoint takes about 5000 characters per request
            for (String part : split(text, 4500)) {
                String url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=" + URLEncoder.encode(to, "UTF-8")
                        + "&dt=t&ie=UTF-8&oe=UTF-8&q=" + URLEncoder.encode(part, "UTF-8");
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36");
                if (connection.getResponseCode() != 200) {
                    return null;
                }
                InputStream in = connection.getInputStream();
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) > 0) {
                    bytes.write(buffer, 0, n);
                }
                in.close();
                connection.disconnect();
                connection = null;
                JSONArray root = new JSONArray(bytes.toString("UTF-8"));
                JSONArray sentences = root.getJSONArray(0);
                for (int i = 0; i < sentences.length(); i++) {
                    JSONArray s = sentences.optJSONArray(i);
                    if (s != null && !s.isNull(0)) {
                        out.append(s.getString(0));
                    }
                }
            }
            return out.toString();
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static ArrayList<String> split(String text, int max) {
        ArrayList<String> parts = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(text.length(), start + max);
            if (end < text.length()) {
                int nl = text.lastIndexOf('\n', end);
                if (nl > start + max / 2) {
                    end = nl + 1;
                }
            }
            parts.add(text.substring(start, end));
            start = end;
        }
        return parts;
    }

    public static void translateAsync(String text, String to, Utilities.Callback<String> onDone) {
        Utilities.globalQueue.postRunnable(() -> {
            String result = translate(text, to);
            AndroidUtilities.runOnUIThread(() -> onDone.run(result));
        });
    }

    private static String text(MessageObject message) {
        if (message.messageOwner != null && !TextUtils.isEmpty(message.messageOwner.message)) {
            return message.messageOwner.message;
        }
        return null;
    }

    public static void addMenuOption(ChatActivity fragment, MessageObject message, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        if (!isEnabled() || TextUtils.isEmpty(text(message))) {
            return;
        }
        GraffMessageMenu.add(icons, items, options, OPTION_TRANSLATE, R.drawable.msg_translate, GraffStrings.TRANSLATE_GOOGLE);
    }

    /** Shows the translation of the message; "Copy" only where copying is allowed. */
    public static void translateMessage(ChatActivity fragment, MessageObject message) {
        String text = text(message);
        if (text == null) {
            return;
        }
        boolean canCopy = GraffMessageMenu.canCopy(fragment, message);
        AlertDialog progress = new AlertDialog(fragment.getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER);
        progress.showDelayed(300);
        translateAsync(text, incomingLang(), result -> {
            try {
                progress.dismiss();
            } catch (Exception ignore) {
            }
            Activity activity = fragment.getParentActivity();
            if (activity == null) {
                return;
            }
            if (result == null) {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, GraffStrings.TRANSLATE_ERROR).show();
                return;
            }
            AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
            builder.setTitle(GraffStrings.TRANSLATE_GOOGLE + " \u2192 " + langName(incomingLang()));
            builder.setMessage(result);
            if (canCopy) {
                builder.setPositiveButton(GraffStrings.COPY_ALL, (d, w) -> {
                    AndroidUtilities.addToClipboard(result);
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.copy, GraffStrings.COPIED).show();
                });
            }
            builder.setNegativeButton(GraffStrings.CLOSE, null);
            fragment.showDialog(builder.create());
        });
    }

    /** Translates the selection (or the whole text) of an input field into the "own text" language. */
    public static void translateInput(EditText editText) {
        CharSequence all = editText.getText();
        if (all == null || all.length() == 0) {
            return;
        }
        int start = editText.getSelectionStart();
        int end = editText.getSelectionEnd();
        if (start < 0 || end <= start) {
            start = 0;
            end = all.length();
        }
        final int s = start;
        final int e = end;
        String part = all.subSequence(s, e).toString();
        translateAsync(part, outgoingLang(), result -> {
            if (result == null) {
                android.widget.Toast.makeText(editText.getContext(), GraffStrings.TRANSLATE_ERROR, android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                if (editText.getText() != null && editText.getText().length() >= e) {
                    editText.getText().replace(s, e, result);
                }
            } catch (Exception ex) {
                FileLog.e(ex);
            }
        });
    }

    public static void chooseLanguage(BaseFragment fragment, String key, String def, String title) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(title);
        builder.setItems(LANG_NAMES, (d, which) -> GraffConfig.setString(key, LANG_CODES[which]));
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }
}
