package ir.finni.graff;

import android.os.Bundle;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.MediaActivity;

/** Extra items of the chat "three dots" menu (ids 990..999; ChatActivity ids end below 100). */
public final class GraffChatMenu {

    /** Menu id of "All media of the chat". */
    public static final int ALL_MEDIA = 990;
    /** Item 30: strip of recently opened chats. */
    public static final int RECENT_CHATS = 991;
    /** Item 31: local favorite messages. */
    public static final int FAVORITES = 992;
    /** Item 32: private note to the chat. */
    public static final int CHAT_NOTE = 993;
    /** Item 40: delete all my messages in the chat. */
    public static final int MASS_DELETE = 994;
    /** Item 42: member filters of a supergroup (995 is the selection button). */
    public static final int MEMBERS = 996;
    /** Item 60: lock the chat with the Graff PIN. */
    public static final int CHAT_LOCK = 997;

    private GraffChatMenu() {
    }

    public static boolean showAllMedia(long dialogId) {
        return dialogId != 0 && GraffConfig.isChatMediaMenu();
    }

    /** Hook where ChatActivity fills its header menu. */
    public static void addItems(ChatActivity fragment, ActionBarMenuItem headerItem) {
        if (headerItem == null) {
            return;
        }
        long dialogId = fragment.getDialogId();
        if (showAllMedia(dialogId)) {
            headerItem.lazilyAddSubItem(ALL_MEDIA, R.drawable.msg_media, GraffStrings.ALL_MEDIA);
        }
        if (GraffConfig.isRecentChatsPanel() && fragment.getChatMode() == 0) {
            headerItem.lazilyAddSubItem(RECENT_CHATS, R.drawable.msg_recent, GraffStrings.RECENT_CHATS);
        }
        if (GraffConfig.getFlag(GraffConfig.KEY_FAVORITES, true) && fragment.getChatMode() == 0) {
            headerItem.lazilyAddSubItem(FAVORITES, R.drawable.msg_fave, GraffStrings.FAVORITES);
        }
        if (GraffConfig.getFlag(GraffConfig.KEY_CHAT_NOTES, true) && fragment.getChatMode() == 0 && dialogId != 0) {
            headerItem.lazilyAddSubItem(CHAT_NOTE, R.drawable.msg_edit, GraffStrings.CHAT_NOTE);
        }
        if (GraffMassDelete.canShow(fragment)) {
            headerItem.lazilyAddSubItem(MASS_DELETE, R.drawable.msg_delete, GraffStrings.MASS_DELETE);
        }
        if (GraffConfig.getFlag(GraffConfig.KEY_CHAT_LOCK_MENU, true) && fragment.getChatMode() == 0 && dialogId != 0) {
            headerItem.lazilyAddSubItem(CHAT_LOCK, R.drawable.msg_mini_lock2, GraffChatLock.menuTitle(fragment));
        }
        if (GraffMembers.canShow(fragment)) {
            headerItem.lazilyAddSubItem(MEMBERS, R.drawable.msg_groups, GraffStrings.MEMBERS_FILTER);
        }
    }

    /** Hook in the header menu click handler; true if the id was a Graff item. */
    public static boolean onItem(ChatActivity fragment, int id) {
        switch (id) {
            case ALL_MEDIA:
                openAllMedia(fragment, fragment.getDialogId());
                return true;
            case RECENT_CHATS:
                GraffRecentChats.show(fragment);
                return true;
            case FAVORITES:
                GraffFavorites.showList(fragment);
                return true;
            case CHAT_NOTE:
                GraffChatNotes.edit(fragment, fragment.getDialogId());
                return true;
            case MASS_DELETE:
                GraffMassDelete.confirm(fragment);
                return true;
            case CHAT_LOCK:
                GraffChatLock.toggle(fragment);
                return true;
            case MEMBERS:
                GraffMembers.show(fragment);
                return true;
            case GraffSelection.ACTION_ID:
                GraffSelection.show(fragment);
                return true;
        }
        return false;
    }

    /** Opens upstream's shared media page (photos, videos, files, links, music, voice, GIFs) of the dialog. */
    public static void openAllMedia(BaseFragment fragment, long dialogId) {
        Bundle args = new Bundle();
        args.putLong("dialog_id", dialogId);
        fragment.presentFragment(new MediaActivity(args, null));
    }
}
