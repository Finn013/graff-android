package ir.finni.graff;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;

/**
 * Graff items of the message long-press menu (ChatActivity.fillMessageMenu / processSelectedOption).
 * Option ids 1950..1999 (1901 is the edit history).
 */
public final class GraffMessageMenu {

    private GraffMessageMenu() {
    }

    /** Hook at the end of ChatActivity.fillMessageMenu. */
    public static void addOptions(ChatActivity fragment, MessageObject message, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        if (fragment == null || message == null) {
            return;
        }
        try {
            GraffFavorites.addMenuOption(fragment, message, icons, items, options);
            GraffExtract.addMenuOption(fragment, message, icons, items, options);
            GraffIds.addMenuOption(fragment, message, icons, items, options);
            GraffQuickReply.addMenuOption(fragment, message, icons, items, options);
            GraffMessageDetails.addMenuOptions(fragment, message, icons, items, options);
            GraffTranslator.addMenuOption(fragment, message, icons, items, options);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** Hook in ChatActivity.processSelectedOption for options it does not know. */
    public static boolean onOption(ChatActivity fragment, int option, MessageObject message, MessageObject.GroupedMessages group) {
        if (fragment == null || message == null || option < 1950 || option > 1999) {
            return false;
        }
        try {
            switch (option) {
                case GraffFavorites.OPTION_FAVORITE:
                    GraffFavorites.onOption(fragment, message);
                    return true;
                case GraffExtract.OPTION_EXTRACT:
                    GraffExtract.onOption(fragment, message);
                    return true;
                case GraffIds.OPTION_IDS:
                    GraffIds.onOption(fragment, message);
                    return true;
                case GraffQuickReply.OPTION_QUICK_REPLY:
                    GraffQuickReply.quickReply(fragment, message);
                    return true;
                case GraffQuickReply.OPTION_MERGE:
                    GraffQuickReply.merge(fragment, message);
                    return true;
                case GraffMessageDetails.OPTION_REPEAT:
                    GraffMessageDetails.repeat(fragment, message, group);
                    return true;
                case GraffMessageDetails.OPTION_DETAILS:
                    GraffMessageDetails.showDetails(fragment, message);
                    return true;
                case GraffTranslator.OPTION_TRANSLATE:
                    GraffTranslator.translateMessage(fragment, message);
                    return true;
                default:
                    return false;
            }
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
    }

    static void add(ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options, int option, int icon, CharSequence text) {
        items.add(text);
        options.add(option);
        icons.add(icon);
    }

    /** Copying the text of the message is allowed (no "restrict saving content" on the chat or message). */
    public static boolean canCopy(ChatActivity fragment, MessageObject message) {
        return !fragment.isPeerNoForwards()
                && !(message.messageOwner != null && message.messageOwner.noforwards)
                && !message.isRoundOnce() && !message.isVoiceOnce();
    }
}
