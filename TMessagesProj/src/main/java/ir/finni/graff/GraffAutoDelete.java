package ir.finni.graff;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tlgen.TLMethod_messages_setDefaultHistoryTTL;

/**
 * Auto-delete after 2 or 7 days via Telegram's own timer: messages.setDefaultHistoryTTL sets the
 * auto-delete timer of every NEW chat (same as Privacy > Auto-Delete Messages, with 2/7-day presets).
 * The server deletes the messages of both sides; a per-chat timer is in the chat menu as usual.
 */
public final class GraffAutoDelete {

    /** Presets in minutes (UserConfig.globalTtl is in minutes): off, 2 days, 7 days. */
    public static final int[] PRESETS = {0, 2 * 24 * 60, 7 * 24 * 60};

    private GraffAutoDelete() {
    }

    public static int current(int account) {
        UserConfig.getInstance(account).loadGlobalTTl();
        return UserConfig.getInstance(account).getGlobalTTl();
    }

    public static void set(int account, int minutes) {
        TLMethod_messages_setDefaultHistoryTTL req = new TLMethod_messages_setDefaultHistoryTTL();
        req.period = minutes * 60;
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (error == null) {
                UserConfig.getInstance(account).setGlobalTtl(minutes);
                NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.didUpdateGlobalAutoDeleteTimer);
            }
        }));
        UserConfig.getInstance(account).setGlobalTtl(minutes);
    }
}
