package ir.finni.graff;

import android.os.Bundle;
import android.text.InputType;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.Vector;
import org.telegram.tlgen.TLGen_Chat;
import org.telegram.tlgen.TLGen_InputChannel_inputChannel;
import org.telegram.tlgen.TLGen_InputUser_inputUser;
import org.telegram.tlgen.TLGen_User;
import org.telegram.tlgen.TLGen_messages_Chats;
import org.telegram.tlgen.TLMethod_channels_getChannels;
import org.telegram.tlgen.TLMethod_users_getUsers;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.ProfileActivity;

import java.util.ArrayList;

/**
 * Item 35: find a user, channel or group by its numeric id.
 * Looks in the local cache first, then asks the server with an empty access hash
 * (works for users and public channels the server lets this account see).
 */
public final class GraffIdFinder {

    private GraffIdFinder() {
    }

    public static void ask(BaseFragment fragment) {
        GraffDialogs.text(fragment, GraffStrings.FIND_BY_ID, "", GraffStrings.FIND_BY_ID_HINT, false,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED, GraffStrings.FIND, text -> find(fragment, text.trim()), null, null);
    }

    public static void find(BaseFragment fragment, String text) {
        long value;
        try {
            value = Long.parseLong(text.replace(" ", ""));
        } catch (Exception e) {
            notFound(fragment);
            return;
        }
        if (value == 0) {
            notFound(fragment);
            return;
        }
        int account = fragment.getCurrentAccount();
        MessagesController controller = MessagesController.getInstance(account);
        if (value > 0) {
            TLGen_User user = controller.getUser(value);
            if (user != null) {
                openUser(fragment, value);
                return;
            }
            TLGen_Chat chat = controller.getChat(value);
            if (chat != null) {
                openChat(fragment, value);
                return;
            }
            requestUser(fragment, value);
            return;
        }
        String s = String.valueOf(value);
        long chatId = s.startsWith("-100") && s.length() > 4 ? Long.parseLong(s.substring(4)) : -value;
        if (controller.getChat(chatId) != null) {
            openChat(fragment, chatId);
        } else if (controller.getChat(-value) != null) {
            openChat(fragment, -value);
        } else {
            requestChannel(fragment, chatId);
        }
    }

    private static void requestUser(BaseFragment fragment, long userId) {
        int account = fragment.getCurrentAccount();
        TLMethod_users_getUsers req = new TLMethod_users_getUsers();
        TLGen_InputUser_inputUser inputUser = new TLGen_InputUser_inputUser();
        inputUser.user_id = userId;
        inputUser.access_hash = 0;
        req.id.add(inputUser);
        ConnectionsManager.getInstance(account).sendRequest(req, (res, err) -> AndroidUtilities.runOnUIThread(() -> {
            ArrayList<TLGen_User> users = new ArrayList<>();
            if (res instanceof Vector) {
                for (Object o : ((Vector) res).objects) {
                    if (o instanceof TLGen_User && ((TLGen_User) o).id == userId) {
                        users.add((TLGen_User) o);
                    }
                }
            }
            if (users.isEmpty()) {
                requestChannel(fragment, userId);
                return;
            }
            MessagesController.getInstance(account).putUsers(users, false);
            openUser(fragment, userId);
        }));
    }

    private static void requestChannel(BaseFragment fragment, long channelId) {
        int account = fragment.getCurrentAccount();
        TLMethod_channels_getChannels req = new TLMethod_channels_getChannels();
        TLGen_InputChannel_inputChannel inputChannel = new TLGen_InputChannel_inputChannel();
        inputChannel.channel_id = channelId;
        inputChannel.access_hash = 0;
        req.id.add(inputChannel);
        ConnectionsManager.getInstance(account).sendRequest(req, (res, err) -> AndroidUtilities.runOnUIThread(() -> {
            if (res instanceof TLGen_messages_Chats) {
                ArrayList<TLGen_Chat> chats = ((TLGen_messages_Chats) res).chats;
                for (TLGen_Chat chat : chats) {
                    if (chat.id == channelId && !chat.min) {
                        MessagesController.getInstance(account).putChats(chats, false);
                        openChat(fragment, channelId);
                        return;
                    }
                }
            }
            notFound(fragment);
        }));
    }

    private static void notFound(BaseFragment fragment) {
        BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, GraffStrings.FIND_NOT_FOUND).show();
    }

    private static void openUser(BaseFragment fragment, long userId) {
        Bundle args = new Bundle();
        args.putLong("user_id", userId);
        fragment.presentFragment(new ProfileActivity(args));
    }

    private static void openChat(BaseFragment fragment, long chatId) {
        Bundle args = new Bundle();
        args.putLong("chat_id", chatId);
        fragment.presentFragment(new ProfileActivity(args));
    }
}
