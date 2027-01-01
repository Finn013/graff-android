package ir.finni.graff;

import org.telegram.messenger.MessagePreviewParams;

/**
 * Forwarding options (items 44-46).
 * Item 44: forward without the author and/or without captions by default - the same switches as
 * in Telegram's forward options (long tap on the forward panel), only pre-set. Messages the
 * source chat protects ("restrict saving content") cannot be forwarded at all, as in Telegram.
 */
public final class GraffForward {

    private GraffForward() {
    }

    public static boolean isNoAuthor() {
        return GraffConfig.getFlag(GraffConfig.KEY_FWD_NO_AUTHOR, false);
    }

    public static boolean isNoCaption() {
        return GraffConfig.getFlag(GraffConfig.KEY_FWD_NO_CAPTION, false);
    }

    /** Item 45: in the forward picker a tap selects chats (several at once), sending is by the button. */
    public static boolean isMultiByTap() {
        return GraffConfig.getFlag(GraffConfig.KEY_FWD_MULTI_TAP, true);
    }

    /** Item 46: when forwarding to chats picked in the list, the comment goes after the messages. */
    public static boolean isCommentAfter() {
        return GraffConfig.getFlag(GraffConfig.KEY_FWD_COMMENT_AFTER, false);
    }

    /**
     * Hook in ChatActivityEnterView.sendMessageInternal: true if the messages being forwarded should go
     * first and the typed comment after them (not for scheduled or paid messages).
     */
    public static boolean sendCommentAfter(boolean hasForwarding, CharSequence comment, int scheduleDate, boolean scheduleMode, long payStars) {
        return hasForwarding && isCommentAfter() && comment != null && comment.length() > 0
                && scheduleDate == 0 && !scheduleMode && payStars <= 0;
    }

    /** Hook in the MessagePreviewParams constructor. */
    public static void applyDefaults(MessagePreviewParams params) {
        if (params == null || params.noforwards || params.isSecret) {
            return;
        }
        if (isNoAuthor()) {
            params.hideForwardSendersName = true;
            // Telegram hides captions only in the "without author" mode
            if (isNoCaption()) {
                params.hideCaption = true;
            }
        }
    }
}
