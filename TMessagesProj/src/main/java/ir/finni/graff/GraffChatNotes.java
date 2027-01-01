package ir.finni.graff;

import android.text.TextUtils;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

/** Item 32: a private note to a chat, kept only on this device. */
public final class GraffChatNotes {

    private GraffChatNotes() {
    }

    private static String key(int account, long dialogId) {
        return "chat_note_" + account + "_" + dialogId;
    }

    public static String get(int account, long dialogId) {
        return GraffConfig.getString(key(account, dialogId), "");
    }

    public static boolean has(int account, long dialogId) {
        return !TextUtils.isEmpty(get(account, dialogId));
    }

    public static void edit(BaseFragment fragment, long dialogId) {
        int account = fragment.getCurrentAccount();
        String note = get(account, dialogId);
        GraffDialogs.text(fragment, GraffStrings.CHAT_NOTE, note, GraffStrings.CHAT_NOTE_HINT, true, 0, GraffStrings.SAVE, text -> {
            String value = text.trim();
            GraffConfig.setString(key(account, dialogId), value);
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, value.isEmpty() ? GraffStrings.CHAT_NOTE_DELETED : GraffStrings.CHAT_NOTE_SAVED).show();
        }, TextUtils.isEmpty(note) ? null : GraffStrings.DELETE, () -> {
            GraffConfig.setString(key(account, dialogId), "");
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, GraffStrings.CHAT_NOTE_DELETED).show();
        });
    }
}
