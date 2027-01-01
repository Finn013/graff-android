package ir.finni.graff;

import android.app.Activity;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tlgen.TLGen_Chat;
import org.telegram.tlgen.TLGen_User;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.URLSpanUserMention;

import java.util.ArrayList;

/** Item 34: copy ids of the sender, the chat and the message; mention the sender with any name. */
public final class GraffIds {

    public static final int OPTION_IDS = 1952;

    private GraffIds() {
    }

    /** Bot API form of a chat id: -100... for channels and supergroups, -id for basic groups. */
    public static String botApiId(TLGen_Chat chat) {
        return ChatObject.isChannel(chat) ? "-100" + chat.id : "-" + chat.id;
    }

    public static void addMenuOption(ChatActivity fragment, MessageObject message, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        if (!GraffConfig.getFlag(GraffConfig.KEY_IDS, true)) {
            return;
        }
        GraffMessageMenu.add(icons, items, options, OPTION_IDS, R.drawable.msg_mention, GraffStrings.IDS_AND_MENTION);
    }

    public static void onOption(ChatActivity fragment, MessageObject message) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        MessagesController controller = fragment.getMessagesController();
        ArrayList<CharSequence> names = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();

        long senderId = message.getSenderId();
        TLGen_User sender = senderId > 0 ? controller.getUser(senderId) : null;
        if (senderId > 0) {
            String id = String.valueOf(senderId);
            names.add(GraffStrings.ID_USER + id + (sender != null ? "  (" + UserObject.getUserName(sender) + ")" : ""));
            actions.add(() -> copy(fragment, id));
        } else if (senderId < 0) {
            TLGen_Chat senderChat = controller.getChat(-senderId);
            String id = senderChat != null ? botApiId(senderChat) : String.valueOf(senderId);
            names.add(GraffStrings.ID_SENDER_CHAT + id);
            actions.add(() -> copy(fragment, id));
        }
        long dialogId = message.getDialogId();
        if (DialogObject.isChatDialog(dialogId)) {
            TLGen_Chat chat = controller.getChat(-dialogId);
            String id = chat != null ? botApiId(chat) : String.valueOf(dialogId);
            names.add(GraffStrings.ID_CHAT + id);
            actions.add(() -> copy(fragment, id));
        } else if (DialogObject.isUserDialog(dialogId) && dialogId != senderId) {
            String id = String.valueOf(dialogId);
            names.add(GraffStrings.ID_CHAT + id);
            actions.add(() -> copy(fragment, id));
        }
        if (message.getId() > 0) {
            String id = String.valueOf(message.getId());
            names.add(GraffStrings.ID_MESSAGE + id);
            actions.add(() -> copy(fragment, id));
        }
        ChatActivityEnterView enterView = fragment.getChatActivityEnterView();
        if (sender != null && !UserObject.isDeleted(sender) && enterView != null && fragment.canSendMessage()) {
            names.add(GraffStrings.MENTION_BY_NAME);
            actions.add(() -> askMention(fragment, sender));
            names.add(GraffStrings.MENTION_BY_ID);
            actions.add(() -> insertMention(fragment, sender, String.valueOf(sender.id)));
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.IDS_AND_MENTION);
        builder.setItems(names.toArray(new CharSequence[0]), (dialog, which) -> actions.get(which).run());
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }

    private static void copy(ChatActivity fragment, String text) {
        AndroidUtilities.addToClipboard(text);
        BulletinFactory.of(fragment).createSimpleBulletin(R.raw.copy, GraffStrings.COPIED + ": " + text).show();
    }

    private static void askMention(ChatActivity fragment, TLGen_User user) {
        GraffDialogs.text(fragment, GraffStrings.MENTION_BY_NAME, UserObject.getFirstName(user, false), GraffStrings.MENTION_NAME_HINT, false, 0, GraffStrings.MENTION, name -> {
            String value = name.trim();
            insertMention(fragment, user, TextUtils.isEmpty(value) ? UserObject.getFirstName(user, false) : value);
        }, null, null);
    }

    /** Inserts a mention of the user with any visible text (a text mention, works without a username). */
    public static void insertMention(ChatActivity fragment, TLGen_User user, String visibleText) {
        ChatActivityEnterView enterView = fragment.getChatActivityEnterView();
        if (enterView == null || TextUtils.isEmpty(visibleText)) {
            return;
        }
        CharSequence text = enterView.getFieldText();
        SpannableStringBuilder sb = text != null ? new SpannableStringBuilder(text) : new SpannableStringBuilder();
        if (sb.length() > 0 && sb.charAt(sb.length() - 1) != ' ') {
            sb.append(' ');
        }
        Spannable spannable = new SpannableString(visibleText);
        spannable.setSpan(new URLSpanUserMention("" + user.id, 3), 0, spannable.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(spannable).append(' ');
        enterView.setFieldText(sb);
        AndroidUtilities.runOnUIThread(enterView::openKeyboard, 200);
    }
}
