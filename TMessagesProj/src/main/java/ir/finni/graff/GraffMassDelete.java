package ir.finni.graff;

import android.app.Activity;
import android.content.DialogInterface;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.TLGen_InputPeer;
import org.telegram.tlgen.TLGen_InputPeer_inputPeerSelf;
import org.telegram.tlgen.TLGen_MessagesFilter_inputMessagesFilterEmpty;
import org.telegram.tlgen.TLGen_messages_Messages;
import org.telegram.tlgen.TLMethod_messages_search;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;

/**
 * Item 40: delete all my own messages in the chat (messages.search from me, then delete in chunks).
 * In private chats the messages are deleted for both sides. Idea from Nagram (GPL-3); code written for Graff.
 */
public final class GraffMassDelete {

    private static final int PAGE = 100;
    private static final int MAX_PAGES = 100;

    private GraffMassDelete() {
    }

    public static boolean canShow(ChatActivity fragment) {
        long dialogId = fragment.getDialogId();
        return GraffConfig.getFlag(GraffConfig.KEY_MASS_DELETE, true) && dialogId != 0
                && !DialogObject.isEncryptedDialog(dialogId) && fragment.getChatMode() == 0;
    }

    public static void confirm(ChatActivity fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.MASS_DELETE);
        builder.setMessage(DialogObject.isUserDialog(fragment.getDialogId()) ? GraffStrings.MASS_DELETE_CONFIRM_PRIVATE : GraffStrings.MASS_DELETE_CONFIRM);
        builder.setPositiveButton(GraffStrings.DELETE, (d, w) -> start(fragment));
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        AlertDialog dialog = builder.create();
        fragment.showDialog(dialog);
        android.view.View button = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
        if (button instanceof TextView) {
            ((TextView) button).setTextColor(Theme.getColor(Theme.key_text_RedBold, fragment.getResourceProvider()));
        }
    }

    private static void start(ChatActivity fragment) {
        int account = fragment.getCurrentAccount();
        long dialogId = fragment.getDialogId();
        TLGen_InputPeer peer = MessagesController.getInstance(account).getInputPeer(dialogId);
        if (peer == null) {
            return;
        }
        AlertDialog progress = new AlertDialog(fragment.getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER);
        progress.setCanCancel(false);
        progress.show();
        loadPage(account, dialogId, peer, 0, 0, new ArrayList<>(), ids -> {
            try {
                progress.dismiss();
            } catch (Exception ignore) {
            }
            if (ids.isEmpty()) {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, GraffStrings.MASS_DELETE_NONE).show();
                return;
            }
            for (int i = 0; i < ids.size(); i += PAGE) {
                ArrayList<Integer> chunk = new ArrayList<>(ids.subList(i, Math.min(ids.size(), i + PAGE)));
                MessagesController.getInstance(account).deleteMessages(chunk, null, null, dialogId, 0, true, 0);
            }
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.ic_delete, GraffStrings.MASS_DELETE_DONE + ids.size()).show();
        });
    }

    private interface Done {
        void run(ArrayList<Integer> ids);
    }

    private static void loadPage(int account, long dialogId, TLGen_InputPeer peer, int offsetId, int page, ArrayList<Integer> ids, Done done) {
        TLMethod_messages_search req = new TLMethod_messages_search();
        req.peer = peer;
        req.q = "";
        req.from_id = new TLGen_InputPeer_inputPeerSelf();
        req.flags |= 1;
        req.filter = new TLGen_MessagesFilter_inputMessagesFilterEmpty();
        req.limit = PAGE;
        req.offset_id = offsetId;
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!(response instanceof TLGen_messages_Messages)) {
                done.run(ids);
                return;
            }
            TLGen_messages_Messages res = (TLGen_messages_Messages) response;
            int minId = Integer.MAX_VALUE;
            int added = 0;
            for (TLRPC.Message m : res.messages) {
                if (m == null || m.id <= 0) {
                    continue;
                }
                minId = Math.min(minId, m.id);
                // safety: only messages sent by this account
                if (m.out && !ids.contains(m.id)) {
                    ids.add(m.id);
                    added++;
                }
            }
            if (res.messages.size() < PAGE || minId == Integer.MAX_VALUE || page + 1 >= MAX_PAGES || (added == 0 && minId >= offsetId && offsetId != 0)) {
                done.run(ids);
            } else {
                loadPage(account, dialogId, peer, minId, page + 1, ids, done);
            }
        }));
    }
}
