/*
 * Graff: edit history of messages.
 *
 * Based on AyuGram for Android (com.radolyn.ayugram.controllers.messages.EditedMessageService,
 * ui/AyuMessageHistory), https://github.com/AyuGram/AyuGram4A
 * Copyright @Radolyn, 2026. Licensed under the GNU GPL v. 3 or later.
 *
 * Before an updateEditMessage is written to Telegram's cache, the old text is read from
 * messages_v2 and saved to graff.db. The history is shown from the message long-tap menu.
 */

package ir.finni.graff.messages;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StrikethroughSpan;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.collection.LongSparseArray;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.Locale;

import ir.finni.graff.GraffConfig;
import ir.finni.graff.GraffStrings;

public final class GraffEditedMessages {

    /** Long-tap menu option id (ChatActivity.OPTION_* values end far below). */
    public static final int OPTION_EDIT_HISTORY = 1901;

    private GraffEditedMessages() {
    }

    /**
     * Called from MessagesController.processUpdateArray right before the edited messages are put
     * to the storage queue, so this read of the old text runs first.
     */
    public static void onMessagesEdited(int account, LongSparseArray<ArrayList<MessageObject>> editingMessages) {
        if (editingMessages == null || editingMessages.size() == 0 || !GraffConfig.isEditHistoryEnabled()) {
            return;
        }
        final ArrayList<long[]> keys = new ArrayList<>();
        final ArrayList<String> newTexts = new ArrayList<>();
        for (int b = 0, size = editingMessages.size(); b < size; b++) {
            long dialogId = editingMessages.keyAt(b);
            ArrayList<MessageObject> objects = editingMessages.valueAt(b);
            if (objects == null) {
                continue;
            }
            for (MessageObject object : objects) {
                if (object == null || object.messageOwner == null || object.scheduled || object.getId() <= 0) {
                    continue;
                }
                keys.add(new long[]{dialogId, object.getId()});
                newTexts.add(object.messageOwner.message);
            }
        }
        if (keys.isEmpty()) {
            return;
        }
        MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            int now = ConnectionsManager.getInstance(account).getCurrentTime();
            for (int i = 0; i < keys.size(); i++) {
                long dialogId = keys.get(i)[0];
                int mid = (int) keys.get(i)[1];
                SQLiteCursor cursor = null;
                try {
                    cursor = storage.getDatabase().queryFinalized(String.format(Locale.US, "SELECT data FROM messages_v2 WHERE uid = %d AND mid = %d", dialogId, mid));
                    if (cursor.next()) {
                        NativeByteBuffer data = cursor.byteBufferValue(0);
                        if (data != null) {
                            TLRPC.Message old = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                            data.reuse();
                            if (old != null && !(old instanceof TLRPC.TL_messageService)) {
                                String oldText = old.message == null ? "" : old.message;
                                String newText = newTexts.get(i) == null ? "" : newTexts.get(i);
                                if (!oldText.equals(newText)) {
                                    int date = old.edit_date != 0 ? old.edit_date : old.date;
                                    GraffMessagesDb.getInstance().insertEdit(account, dialogId, mid, date, now, oldText);
                                }
                            }
                        }
                    }
                } catch (Throwable e) {
                    FileLog.e(e);
                } finally {
                    if (cursor != null) {
                        cursor.dispose();
                    }
                }
            }
        });
    }

    /** Adds "Edit history" to the long-tap menu when old versions are saved. */
    public static void addMenuOption(MessageObject message, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        try {
            if (message == null || message.messageOwner == null || message.scheduled || message.getId() <= 0) {
                return;
            }
            if ((message.messageOwner.flags & TLRPC.MESSAGE_FLAG_EDITED) == 0 && !GraffDeletedMessages.isDeleted(message)) {
                return;
            }
            if (!GraffMessagesDb.getInstance().hasEdits(message.currentAccount, message.getDialogId(), message.getId())) {
                return;
            }
            int index = options.indexOf(1); // before "Delete" (ChatActivity.OPTION_DELETE)
            if (index < 0) {
                index = options.size();
            }
            items.add(index, GraffStrings.EDIT_HISTORY_MENU);
            options.add(index, OPTION_EDIT_HISTORY);
            icons.add(index, R.drawable.msg_recent);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** The list of versions: each with its time, changes against the previous one highlighted. */
    public static void showHistory(BaseFragment fragment, MessageObject message) {
        Activity activity = fragment == null ? null : fragment.getParentActivity();
        if (activity == null || message == null || message.messageOwner == null) {
            return;
        }
        ArrayList<String[]> edits = GraffMessagesDb.getInstance().getEdits(message.currentAccount, message.getDialogId(), message.getId());
        Theme.ResourcesProvider resourcesProvider = fragment.getResourceProvider();

        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(24), dp(4), dp(24), dp(8));

        int textColor = Theme.getColor(Theme.key_dialogTextBlack, resourcesProvider);
        int grayColor = Theme.getColor(Theme.key_dialogTextGray2, resourcesProvider);
        if (edits.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(GraffStrings.EDIT_HISTORY_EMPTY);
            empty.setTextColor(grayColor);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            list.addView(empty);
        }
        String previous = null;
        int count = edits.size();
        for (int i = 0; i <= count; i++) {
            String dateText;
            String text;
            if (i < count) {
                long date = 0;
                try {
                    date = Long.parseLong(edits.get(i)[0]);
                } catch (Exception ignore) {
                }
                dateText = LocaleController.formatDateAudio(date, false);
                text = edits.get(i)[1];
            } else {
                if (count == 0) {
                    break;
                }
                dateText = GraffStrings.EDIT_HISTORY_NOW;
                text = message.messageOwner.message;
            }
            if (text == null) {
                text = "";
            }
            TextView dateView = new TextView(activity);
            dateView.setText(dateText);
            dateView.setTextColor(grayColor);
            dateView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            list.addView(dateView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, i == 0 ? 0 : 14, 0, 2));

            TextView textView = new TextView(activity);
            textView.setTextColor(textColor);
            textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            textView.setTextIsSelectable(true);
            textView.setText(text.isEmpty() ? GraffStrings.EDIT_HISTORY_NO_TEXT : diff(previous, text));
            list.addView(textView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            previous = text;
        }

        ScrollView scrollView = new ScrollView(activity);
        scrollView.addView(list);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, resourcesProvider);
        builder.setTitle(GraffStrings.EDIT_HISTORY_MENU);
        builder.setView(scrollView);
        builder.setPositiveButton(LocaleController.getString(R.string.Close), null);
        fragment.showDialog(builder.create());
    }

    /**
     * Marks what changed against the previous version: a word-level LCS diff, removed words
     * struck out in red, added words on a green background.
     */
    static CharSequence diff(String previous, String current) {
        if (previous == null || previous.equals(current) || previous.length() + current.length() > 20000) {
            return current;
        }
        try {
            String[] a = tokenize(previous);
            String[] b = tokenize(current);
            int n = a.length;
            int m = b.length;
            if ((long) n * m > 4_000_000L) {
                return current;
            }
            int[][] lcs = new int[n + 1][m + 1];
            for (int i = n - 1; i >= 0; i--) {
                for (int j = m - 1; j >= 0; j--) {
                    lcs[i][j] = a[i].equals(b[j]) ? lcs[i + 1][j + 1] + 1 : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
                }
            }
            SpannableStringBuilder out = new SpannableStringBuilder();
            int i = 0;
            int j = 0;
            while (i < n || j < m) {
                if (i < n && j < m && a[i].equals(b[j])) {
                    out.append(b[j]);
                    i++;
                    j++;
                } else if (j < m && (i >= n || lcs[i][j + 1] >= lcs[i + 1][j])) {
                    int start = out.length();
                    out.append(b[j]);
                    out.setSpan(new BackgroundColorSpan(0x3343A047), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    j++;
                } else {
                    int start = out.length();
                    out.append(a[i]);
                    out.setSpan(new StrikethroughSpan(), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new ForegroundColorSpan(0xFFE53935), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i++;
                }
            }
            return out;
        } catch (Throwable e) {
            FileLog.e(e);
            return current;
        }
    }

    /** Words with their trailing whitespace, so joining the tokens gives the text back. */
    private static String[] tokenize(String text) {
        ArrayList<String> tokens = new ArrayList<>();
        int start = 0;
        int length = text.length();
        int i = 0;
        while (i < length) {
            while (i < length && !Character.isWhitespace(text.charAt(i))) {
                i++;
            }
            while (i < length && Character.isWhitespace(text.charAt(i))) {
                i++;
            }
            tokens.add(text.substring(start, i));
            start = i;
        }
        return tokens.toArray(new String[0]);
    }
}
