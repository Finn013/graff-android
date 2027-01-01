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
