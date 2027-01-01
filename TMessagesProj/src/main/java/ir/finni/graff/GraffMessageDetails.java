package ir.finni.graff;

import android.app.Activity;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Item 37: "Repeat (+1)" and "Message details".
 * Repeat sends the same text again, or copies the media without the author - only where
 * the chat allows saving content. Idea from Nekogram (GPL-2), code written for Graff.
 */
public final class GraffMessageDetails {

    public static final int OPTION_REPEAT = 1955;
    public static final int OPTION_DETAILS = 1956;

    private GraffMessageDetails() {
    }

    public static void addMenuOptions(ChatActivity fragment, MessageObject message, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        if (GraffConfig.getFlag(GraffConfig.KEY_REPEAT, true) && message.getId() > 0 && message.messageOwner != null
                && message.messageOwner.action == null && !message.isSponsored()
                && fragment.getChatActivityEnterView() != null && fragment.canSendMessage() && fragment.getChatMode() == 0
                && fragment.getMessagesController().getSendPaidMessagesStars(fragment.getDialogId()) <= 0
                && GraffMessageMenu.canCopy(fragment, message)) {
            GraffMessageMenu.add(icons, items, options, OPTION_REPEAT, R.drawable.msg_retry, GraffStrings.REPEAT);
        }
        if (GraffConfig.getFlag(GraffConfig.KEY_DETAILS, true)) {
            GraffMessageMenu.add(icons, items, options, OPTION_DETAILS, R.drawable.msg_info, GraffStrings.DETAILS);
        }
    }

    public static void repeat(ChatActivity fragment, MessageObject message, MessageObject.GroupedMessages group) {
        if (!GraffMessageMenu.canCopy(fragment, message)) {
            return;
        }
        long dialogId = fragment.getDialogId();
        boolean textOnly = message.messageOwner.media == null || message.messageOwner.media instanceof TLRPC.TL_messageMediaEmpty
                || message.messageOwner.media instanceof TLRPC.TL_messageMediaWebPage;
        if (textOnly && group == null) {
            String text = message.messageOwner.message;
            if (TextUtils.isEmpty(text)) {
                return;
            }
            ArrayList<TLRPC.MessageEntity> entities = message.messageOwner.entities != null ? new ArrayList<>(message.messageOwner.entities) : null;
            boolean searchLinks = message.messageOwner.media instanceof TLRPC.TL_messageMediaWebPage;
            fragment.getSendMessagesHelper().sendMessage(SendMessagesHelper.SendMessageParams.of(text, dialogId, null, fragment.getThreadMessage(), null, searchLinks, entities, null, null, true, 0, 0, null, false));
        } else {
            ArrayList<MessageObject> list = new ArrayList<>();
            if (group != null) {
                list.addAll(group.messages);
            } else {
                list.add(message);
            }
            for (MessageObject m : list) {
                if (!GraffMessageMenu.canCopy(fragment, m)) {
                    return;
                }
            }
            fragment.getSendMessagesHelper().sendMessage(list, dialogId, true, false, true, 0, fragment.getThreadMessage(), -1, 0);
        }
    }

    private static String formatDate(int unixTime) {
        return new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.US).format(new Date(unixTime * 1000L));
    }

    public static String details(ChatActivity fragment, MessageObject message) {
        StringBuilder sb = new StringBuilder();
        TLRPC.Message m = message.messageOwner;
        line(sb, GraffStrings.ID_MESSAGE, String.valueOf(message.getId()));
        long dialogId = message.getDialogId();
        if (DialogObject.isChatDialog(dialogId)) {
            org.telegram.tlgen.TLGen_Chat chat = fragment.getMessagesController().getChat(-dialogId);
            line(sb, GraffStrings.ID_CHAT, chat != null ? GraffIds.botApiId(chat) : String.valueOf(dialogId));
        } else {
            line(sb, GraffStrings.ID_CHAT, String.valueOf(dialogId));
        }
        if (message.getSenderId() != 0) {
            line(sb, GraffStrings.ID_USER, String.valueOf(message.getSenderId()));
        }
        if (m != null) {
            if (m.date != 0) {
                line(sb, GraffStrings.DETAILS_DATE, formatDate(m.date));
            }
            if (m.edit_date != 0) {
                line(sb, GraffStrings.DETAILS_EDITED, formatDate(m.edit_date));
            }
            if (m.fwd_from != null) {
                String from = m.fwd_from.from_id != null ? String.valueOf(DialogObject.getPeerDialogId(m.fwd_from.from_id)) : (m.fwd_from.from_name != null ? m.fwd_from.from_name : "?");
                line(sb, GraffStrings.DETAILS_FORWARDED, from + (m.fwd_from.date != 0 ? ", " + formatDate(m.fwd_from.date) : ""));
            }
            if (m.grouped_id != 0) {
                line(sb, GraffStrings.DETAILS_ALBUM, String.valueOf(m.grouped_id));
            }
            if (m.views > 0) {
                line(sb, GraffStrings.DETAILS_VIEWS, String.valueOf(m.views));
            }
            if (m.forwards > 0) {
                line(sb, GraffStrings.DETAILS_FORWARDS, String.valueOf(m.forwards));
            }
            if (m.via_bot_id != 0) {
                line(sb, GraffStrings.DETAILS_VIA_BOT, String.valueOf(m.via_bot_id));
            }
            if (m.noforwards) {
                line(sb, GraffStrings.DETAILS_NOFORWARDS, GraffStrings.YES);
            }
            if (m.ttl_period != 0) {
                line(sb, GraffStrings.DETAILS_TTL, m.ttl_period + " s");
            }
        }
        TLRPC.Document document = message.getDocument();
        if (document != null) {
            line(sb, GraffStrings.DETAILS_DC, String.valueOf(document.dc_id));
            String name = message.getFileName();
            if (!TextUtils.isEmpty(name)) {
                line(sb, GraffStrings.DETAILS_FILE, name);
            }
            if (!TextUtils.isEmpty(document.mime_type)) {
                line(sb, GraffStrings.DETAILS_MIME, document.mime_type);
            }
            line(sb, GraffStrings.DETAILS_SIZE, AndroidUtilities.formatFileSize(document.size));
        } else if (m != null && m.media != null && m.media.photo != null) {
            line(sb, GraffStrings.DETAILS_DC, String.valueOf(m.media.photo.dc_id));
        }
        if (m != null && !TextUtils.isEmpty(m.message)) {
            line(sb, GraffStrings.DETAILS_LENGTH, String.valueOf(m.message.length()));
        }
        return sb.toString().trim();
    }

    private static void line(StringBuilder sb, String name, String value) {
        sb.append(name.trim().replaceAll(":$", "")).append(": ").append(value).append('\n');
    }

    public static void showDetails(ChatActivity fragment, MessageObject message) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        String text = details(fragment, message);
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.DETAILS);
        builder.setMessage(text);
        builder.setPositiveButton(GraffStrings.COPY_ALL, (d, w) -> {
            AndroidUtilities.addToClipboard(text);
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.copy, GraffStrings.COPIED).show();
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }
}
