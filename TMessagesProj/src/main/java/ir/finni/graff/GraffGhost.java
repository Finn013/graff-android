/*
 * Ghost mode for Graff.
 *
 * Ported from AyuGram for Android (AyuGram4A):
 *   https://github.com/AyuGram/AyuGram4A
 *   TMessagesProj/src/main/java/com/radolyn/ayugram/utils/network/AyuRequestFilter.java
 *   TMessagesProj/src/main/java/com/radolyn/ayugram/utils/network/AyuRequestUtils.java
 *   TMessagesProj/src/main/java/com/radolyn/ayugram/controllers/AyuGhostController.java
 *
 * Original notice:
 *   This is the source code of AyuGram for Android.
 *   We do not and cannot prevent the use of our code,
 *   but be respectful and credit the original author.
 *   Copyright @Radolyn, 2026
 *   Licensed under the GNU GPL v. 3 or later, with the additional terms
 *   in ADDITIONAL_TERMS.md at the root of the repository.
 *
 * Changes for Graff: only the ghost-mode part of the request filter is kept
 * (read receipts, typing, online status, story views); per-account settings,
 * exclusions, "mark read after action", scheduled messages, ads and the Room/
 * config framework are dropped; settings come from GraffConfig (SharedPreferences "graff").
 * This file is distributed under the GNU GPL v. 3 or later.
 */

package ir.finni.graff;

import org.telegram.messenger.Utilities;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.RequestDelegateTimestamp;
import org.telegram.tgnet.TLObject;
import org.telegram.tlgen.TLMethod_account_updateStatus;
import org.telegram.tlgen.TLMethod_channels_readHistory;
import org.telegram.tlgen.TLMethod_channels_readMessageContents;
import org.telegram.tlgen.TLMethod_feed_readFeed;
import org.telegram.tlgen.TLMethod_messages_getMessagesViews;
import org.telegram.tlgen.TLMethod_messages_markDialogUnread;
import org.telegram.tlgen.TLMethod_messages_readDiscussion;
import org.telegram.tlgen.TLMethod_messages_readEncryptedHistory;
import org.telegram.tlgen.TLMethod_messages_readHistory;
import org.telegram.tlgen.TLMethod_messages_readMessageContents;
import org.telegram.tlgen.TLMethod_messages_readSavedHistory;
import org.telegram.tlgen.TLMethod_messages_reportMusicListen;
import org.telegram.tlgen.TLMethod_messages_reportReadMetrics;
import org.telegram.tlgen.TLMethod_messages_setEncryptedTyping;
import org.telegram.tlgen.TLMethod_messages_setTyping;
import org.telegram.tlgen.TLMethod_stories_incrementStoryViews;
import org.telegram.tlgen.TLMethod_stories_readStories;

/**
 * Filters outgoing requests in ConnectionsManager.sendRequestInternal.
 * Messages, stories and typing are still marked locally as usual; only the
 * packets that tell other people about it are not sent.
 */
public final class GraffGhost {

    private GraffGhost() {
    }

    /**
     * Called for every outgoing request before it is serialized.
     * May change the request in place (online -> offline, views without increment).
     *
     * @return true if the request must NOT be sent; completion (if needed) is already scheduled.
     */
    public static boolean shouldDrop(int account, TLObject request, RequestDelegate onComplete, RequestDelegateTimestamp onCompleteTimestamp) {
        if (request == null) {
            return false;
        }

        // Typing / upload actions
        if (isSetTypingRequest(request)) {
            if (GraffConfig.isGhostHideTyping()) {
                complete(onComplete, onCompleteTimestamp);
                return true;
            }
            return false;
        }

        // Online status: send "offline" instead of "online"
        if (request instanceof TLMethod_account_updateStatus) {
            if (GraffConfig.isGhostHideOnline()) {
                ((TLMethod_account_updateStatus) request).offline = true;
            }
            return false;
        }

        // Read receipts
        if (isReadMessageRequest(request)) {
            if (!GraffConfig.isGhostHideRead()) {
                return false;
            }
            // callers of these wait for an answer (AyuGram: DROP_AND_COMPLETE)
            if (request instanceof TLMethod_channels_readMessageContents) {
                complete(onComplete, onCompleteTimestamp);
            }
            return true;
        }
        if (request instanceof TLMethod_messages_markDialogUnread) {
            // only "mark as read" (unread = false) tells the server we read the chat
            if (GraffConfig.isGhostHideRead() && !((TLMethod_messages_markDialogUnread) request).unread) {
                complete(onComplete, onCompleteTimestamp);
                return true;
            }
            return false;
        }
        if (isReadReportRequest(request)) {
            if (GraffConfig.isGhostHideRead()) {
                complete(onComplete, onCompleteTimestamp);
                return true;
            }
            return false;
        }
        if (request instanceof TLMethod_messages_getMessagesViews) {
            // channel post views: still load the counters, but do not count our view
            if (GraffConfig.isGhostHideRead()) {
                ((TLMethod_messages_getMessagesViews) request).increment = false;
            }
            return false;
        }

        // Story views
        if (isReadStoryRequest(request)) {
            return GraffConfig.isGhostHideStoryViews();
        }

        return false;
    }

    private static void complete(RequestDelegate onComplete, RequestDelegateTimestamp onCompleteTimestamp) {
        if (onComplete == null && onCompleteTimestamp == null) {
            return;
        }
        Utilities.stageQueue.postRunnable(() -> {
            if (onComplete != null) {
                onComplete.run(null, null);
            } else {
                onCompleteTimestamp.run(null, null, 0);
            }
        });
    }

    // From AyuRequestUtils (AyuGram4A)

    public static boolean isSetTypingRequest(TLObject object) {
        return object instanceof TLMethod_messages_setTyping ||
                object instanceof TLMethod_messages_setEncryptedTyping;
    }

    public static boolean isReadMessageRequest(TLObject object) {
        return object instanceof TLMethod_messages_readHistory ||
                object instanceof TLMethod_messages_readEncryptedHistory ||
                object instanceof TLMethod_messages_readDiscussion ||
                object instanceof TLMethod_messages_readMessageContents ||
                object instanceof TLMethod_messages_readSavedHistory ||
                object instanceof TLMethod_channels_readHistory ||
                object instanceof TLMethod_channels_readMessageContents;
    }

    public static boolean isReadReportRequest(TLObject object) {
        return object instanceof TLMethod_messages_reportReadMetrics ||
                object instanceof TLMethod_messages_reportMusicListen ||
                object instanceof TLMethod_feed_readFeed;
    }

    public static boolean isReadStoryRequest(TLObject object) {
        return object instanceof TLMethod_stories_readStories ||
                object instanceof TLMethod_stories_incrementStoryViews;
    }
}
