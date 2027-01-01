package ir.finni.graff;

import android.os.Bundle;

import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.MediaActivity;

/** Extra items of the chat "three dots" menu. */
public final class GraffChatMenu {

    /** Menu id of "All media of the chat" (ChatActivity ids end below 100). */
    public static final int ALL_MEDIA = 990;

    private GraffChatMenu() {
    }

    public static boolean showAllMedia(long dialogId) {
        return dialogId != 0 && GraffConfig.isChatMediaMenu();
    }

    /** Opens upstream's shared media page (photos, videos, files, links, music, voice, GIFs) of the dialog. */
    public static void openAllMedia(BaseFragment fragment, long dialogId) {
        Bundle args = new Bundle();
        args.putLong("dialog_id", dialogId);
        fragment.presentFragment(new MediaActivity(args, null));
    }
}
