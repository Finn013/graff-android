package ir.finni.graff;

import android.text.SpannableStringBuilder;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterView;

import java.util.ArrayList;

/**
 * Item 36: "Quick reply" (reply from a small dialog without leaving the place in the chat)
 * and "Merge into the input field" (appends the text of the message to the field, so several
 * messages can be combined and sent as one).
 */
public final class GraffQuickReply {

    public static final int OPTION_QUICK_REPLY = 1953;
    public static final int OPTION_MERGE = 1954;

    private GraffQuickReply() {
    }

    private static boolean canSend(ChatActivity fragment) {
        return fragment.getChatActivityEnterView() != null && fragment.canSendMessage()
                && fragment.getChatMode() == 0
                && fragment.getMessagesController().getSendPaidMessagesStars(fragment.getDialogId()) <= 0;
    }

    public static void addMenuOption(ChatActivity fragment, MessageObject message, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        if (!GraffConfig.getFlag(GraffConfig.KEY_QUICK_REPLY, true) || message.getId() <= 0 || !canSend(fragment)) {
            return;
        }
        GraffMessageMenu.add(icons, items, options, OPTION_QUICK_REPLY, R.drawable.msg_discussion, GraffStrings.QUICK_REPLY);
        String text = message.messageOwner != null ? message.messageOwner.message : null;
        if (!TextUtils.isEmpty(text) && GraffMessageMenu.canCopy(fragment, message)) {
            GraffMessageMenu.add(icons, items, options, OPTION_MERGE, R.drawable.msg_copy, GraffStrings.MERGE_TO_INPUT);
        }
    }

    public static void quickReply(ChatActivity fragment, MessageObject message) {
        GraffDialogs.text(fragment, GraffStrings.QUICK_REPLY, "", GraffStrings.QUICK_REPLY_HINT, true, 0, GraffStrings.SEND, text -> {
            String value = text.trim();
            if (value.isEmpty()) {
                return;
            }
            SendMessagesHelper.SendMessageParams params = SendMessagesHelper.SendMessageParams.of(value, fragment.getDialogId(), message, fragment.getThreadMessage(), null, true, null, null, null, true, 0, 0, null, false);
            fragment.getSendMessagesHelper().sendMessage(params);
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.forward, GraffStrings.QUICK_REPLY_SENT).show();
        }, null, null);
    }

    public static void merge(ChatActivity fragment, MessageObject message) {
        ChatActivityEnterView enterView = fragment.getChatActivityEnterView();
        String text = message.messageOwner != null ? message.messageOwner.message : null;
        if (enterView == null || TextUtils.isEmpty(text) || !GraffMessageMenu.canCopy(fragment, message)) {
            return;
        }
        CharSequence current = enterView.getFieldText();
        SpannableStringBuilder sb = current != null ? new SpannableStringBuilder(current) : new SpannableStringBuilder();
        if (sb.length() > 0) {
            sb.append('\n');
        }
        sb.append(text);
        enterView.setFieldText(sb);
        AndroidUtilities.runOnUIThread(enterView::openKeyboard, 200);
    }
}
