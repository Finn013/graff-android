package ir.finni.graff;

import android.app.Activity;

import org.telegram.messenger.MessagesController;
import org.telegram.tlgen.TLGen_Dialog;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;

/**
 * Item 50: "Read all chats" in the folder tab menu (long press on a tab) and in the main menu.
 * Marks every loaded chat of the account as read, in all folders and the archive; the tab menu
 * still has the upstream "Mark all as read" for the chats of that tab.
 */
public final class GraffMarkRead {

    private GraffMarkRead() {
    }

    public static boolean isEnabled() {
        return GraffConfig.getFlag(GraffConfig.KEY_MARK_ALL_READ, true);
    }

    /** The chats that have unread messages or an unread mark. */
    public static ArrayList<TLGen_Dialog> unreadDialogs(int account) {
        ArrayList<TLGen_Dialog> result = new ArrayList<>();
        ArrayList<TLGen_Dialog> all = MessagesController.getInstance(account).getAllDialogs();
        for (int i = 0; i < all.size(); i++) {
            TLGen_Dialog d = all.get(i);
            if (d != null && (d.unread_count > 0 || d.unread_mark || d.unread_mentions_count > 0 || d.unread_reactions_count > 0)) {
                result.add(d);
            }
        }
        return result;
    }

    /** Asks, then runs {@code markRead} with the unread chats (DialogsActivity.markDialogsAsRead). */
    public static void confirm(BaseFragment fragment, org.telegram.messenger.Utilities.Callback<ArrayList<TLGen_Dialog>> markRead) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        ArrayList<TLGen_Dialog> dialogs = unreadDialogs(fragment.getCurrentAccount());
        if (dialogs.isEmpty()) {
            org.telegram.ui.Components.BulletinFactory.of(fragment).createSimpleBulletin(org.telegram.messenger.R.raw.info, GraffStrings.MARK_ALL_READ_NONE).show();
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.MARK_ALL_READ);
        builder.setMessage(String.format(GraffStrings.MARK_ALL_READ_ASK, dialogs.size()));
        builder.setPositiveButton(GraffStrings.MARK_ALL_READ_OK, (d, w) -> markRead.run(dialogs));
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }
}
