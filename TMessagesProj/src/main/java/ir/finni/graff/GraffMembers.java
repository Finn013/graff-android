package ir.finni.graff;

import android.app.Activity;
import android.os.Bundle;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.TLGen_Chat;
import org.telegram.tlgen.TLGen_ChannelParticipantsFilter;
import org.telegram.tlgen.TLGen_ChannelParticipantsFilter_channelParticipantsAdmins;
import org.telegram.tlgen.TLGen_ChannelParticipantsFilter_channelParticipantsBots;
import org.telegram.tlgen.TLGen_ChannelParticipantsFilter_channelParticipantsRecent;
import org.telegram.tlgen.TLGen_User;
import org.telegram.tlgen.TLGen_channels_ChannelParticipants_channelParticipants;
import org.telegram.tlgen.TLMethod_channels_getParticipants;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.ProfileActivity;

import java.util.ArrayList;

/**
 * Item 42: member filters of a supergroup: admins, bots, recent, deleted accounts
 * (admins with the "ban users" right can remove all deleted accounts at once).
 * Basic groups and broadcast channels are not covered.
 */
public final class GraffMembers {

    private static final int FILTER_ADMINS = 0;
    private static final int FILTER_BOTS = 1;
    private static final int FILTER_RECENT = 2;
    private static final int FILTER_DELETED = 3;
    private static final int PAGE = 200;
    private static final int MAX_DELETED_SCAN = 2000;

    private GraffMembers() {
    }

    public static boolean canShow(ChatActivity fragment) {
        TLGen_Chat chat = fragment.getCurrentChat();
        return GraffConfig.getFlag(GraffConfig.KEY_MEMBER_FILTERS, true) && chat != null && ChatObject.isMegagroup(chat) && fragment.getChatMode() == 0;
    }

    public static void show(ChatActivity fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        CharSequence[] names = {GraffStrings.MEMBERS_ADMINS, GraffStrings.MEMBERS_BOTS, GraffStrings.MEMBERS_RECENT, GraffStrings.MEMBERS_DELETED};
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.MEMBERS_FILTER);
        builder.setItems(names, (d, which) -> load(fragment, which));
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }

    private static void load(ChatActivity fragment, int filter) {
        TLGen_Chat chat = fragment.getCurrentChat();
        if (chat == null) {
            return;
        }
        AlertDialog progress = new AlertDialog(fragment.getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER);
        progress.showDelayed(300);
        loadPage(fragment, chat, filter, 0, new ArrayList<>(), users -> {
            try {
                progress.dismiss();
            } catch (Exception ignore) {
            }
            showResult(fragment, chat, filter, users);
        });
    }

    private interface Done {
        void run(ArrayList<TLGen_User> users);
    }

    private static void loadPage(ChatActivity fragment, TLGen_Chat chat, int filter, int offset, ArrayList<TLGen_User> out, Done done) {
        int account = fragment.getCurrentAccount();
        MessagesController controller = MessagesController.getInstance(account);
        TLMethod_channels_getParticipants req = new TLMethod_channels_getParticipants();
        req.channel = controller.getInputChannel(chat.id);
        TLGen_ChannelParticipantsFilter f;
        if (filter == FILTER_ADMINS) {
            f = new TLGen_ChannelParticipantsFilter_channelParticipantsAdmins();
        } else if (filter == FILTER_BOTS) {
            f = new TLGen_ChannelParticipantsFilter_channelParticipantsBots();
        } else {
            f = new TLGen_ChannelParticipantsFilter_channelParticipantsRecent();
        }
        req.filter = f;
        req.offset = offset;
        req.limit = PAGE;
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!(response instanceof TLGen_channels_ChannelParticipants_channelParticipants)) {
                done.run(out);
                return;
            }
            TLGen_channels_ChannelParticipants_channelParticipants res = (TLGen_channels_ChannelParticipants_channelParticipants) response;
            controller.putUsers(res.users, false);
            controller.putChats(res.chats, false);
            for (TLRPC.ChannelParticipant p : res.participants) {
                long id = MessageObject.getPeerId(p.peer);
                if (id <= 0) {
                    continue;
                }
                TLGen_User user = controller.getUser(id);
                if (user == null) {
                    continue;
                }
                if (filter == FILTER_DELETED && !UserObject.isDeleted(user)) {
                    continue;
                }
                out.add(user);
            }
            int next = offset + res.participants.size();
            if (filter == FILTER_DELETED && res.participants.size() >= PAGE && next < MAX_DELETED_SCAN) {
                loadPage(fragment, chat, filter, next, out, done);
            } else {
                done.run(out);
            }
        }));
    }

    private static void showResult(ChatActivity fragment, TLGen_Chat chat, int filter, ArrayList<TLGen_User> users) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        if (users.isEmpty()) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, GraffStrings.MEMBERS_NONE).show();
            return;
        }
        CharSequence[] names = new CharSequence[users.size()];
        for (int i = 0; i < users.size(); i++) {
            TLGen_User u = users.get(i);
            String username = UserObject.getPublicUsername(u);
            names[i] = UserObject.getUserName(u) + (username != null ? "  @" + username : "") + (u.bot ? "  \ud83e\udd16" : "");
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.MEMBERS_FILTER + ": " + users.size());
        builder.setItems(names, (d, which) -> {
            Bundle args = new Bundle();
            args.putLong("user_id", users.get(which).id);
            fragment.presentFragment(new ProfileActivity(args));
        });
        if (filter == FILTER_DELETED && ChatObject.canBlockUsers(chat)) {
            builder.setPositiveButton(GraffStrings.MEMBERS_REMOVE_DELETED, (d, w) -> {
                for (TLGen_User u : users) {
                    fragment.getMessagesController().deleteParticipantFromChat(chat.id, u);
                }
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.ic_delete, GraffStrings.MEMBERS_REMOVED + users.size()).show();
            });
        }
        builder.setNegativeButton(GraffStrings.CLOSE, null);
        fragment.showDialog(builder.create());
    }
}
