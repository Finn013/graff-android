/*
 * Graff: keep messages that other people delete.
 *
 * Based on AyuGram for Android (com.radolyn.ayugram.controllers.AyuMessagesController,
 * controllers/messages/DeletedMessageService), https://github.com/AyuGram/AyuGram4A
 * Copyright @Radolyn, 2026. Licensed under the GNU GPL v. 3 or later.
 *
 * Graff keeps it simpler than AyuGram: a deleted message is not removed from Telegram's
 * local cache at all (it stays in the chat and gets a label), and a copy is saved to
 * graff.db. Messages deleted from this device go through MessagesController.deleteMessages
 * and are removed as usual: by the time the server update comes they are already gone.
 */

package ir.finni.graff.messages;

import android.text.TextUtils;

import androidx.collection.LongSparseArray;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

import ir.finni.graff.GraffConfig;

public final class GraffDeletedMessages {

    public static final int MODE_OFF = 0;
    public static final int MODE_ALL = 1;
    public static final int MODE_PRIVATE = 2;
    public static final int MODE_GROUPS = 3;

    /** account -> dialogId -> message ids kept as deleted. */
    private static final ConcurrentHashMap<Long, HashSet<Integer>>[] cache = newCacheArray();
    private static volatile boolean cacheLoaded;

    private GraffDeletedMessages() {
    }

    @SuppressWarnings("unchecked")
    private static ConcurrentHashMap<Long, HashSet<Integer>>[] newCacheArray() {
        ConcurrentHashMap<Long, HashSet<Integer>>[] array = new ConcurrentHashMap[UserConfig.MAX_ACCOUNT_COUNT];
        for (int i = 0; i < array.length; i++) {
            array[i] = new ConcurrentHashMap<>();
        }
        return array;
    }

    private static void ensureCache() {
        if (cacheLoaded) {
            return;
        }
        synchronized (GraffDeletedMessages.class) {
            if (cacheLoaded) {
                return;
            }
            for (long[] key : GraffMessagesDb.getInstance().getDeletedKeys()) {
                putCache((int) key[0], key[1], (int) key[2]);
            }
            cacheLoaded = true;
        }
    }

    private static void putCache(int account, long dialogId, int mid) {
        if (account < 0 || account >= cache.length) {
            return;
        }
        HashSet<Integer> set = cache[account].get(dialogId);
        if (set == null) {
            set = new HashSet<>();
            HashSet<Integer> prev = cache[account].putIfAbsent(dialogId, set);
            if (prev != null) {
                set = prev;
            }
        }
        synchronized (set) {
            set.add(mid);
        }
    }

    /** True if this message was deleted by someone else and Graff kept it. */
    public static boolean isDeleted(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null || messageObject.scheduled || messageObject.getId() <= 0) {
            return false;
        }
        int account = messageObject.currentAccount;
        if (account < 0 || account >= cache.length) {
            return false;
        }
        ensureCache();
        HashSet<Integer> set = cache[account].get(messageObject.getDialogId());
        if (set == null) {
            return false;
        }
        synchronized (set) {
            return set.contains(messageObject.getId());
        }
    }

    /**
     * Called from MessagesController.processUpdateArray with the server's updateDeleteMessages /
     * updateDeleteChannelMessages, before the deletion is applied. Key 0 holds ids of private chats
     * and basic groups, other keys are -channelId. Runs first on the storage queue: ids kept here are
     * removed from the lists, so the deletion that upstream posts after it skips them.
     */
    public static void onServerDelete(int account, LongSparseArray<ArrayList<Integer>> deleted) {
        final int mode = GraffConfig.getDeletedMode();
        if (deleted == null || deleted.size() == 0 || mode == MODE_OFF) {
            return;
        }
        final int size = deleted.size();
        final long[] keys = new long[size];
        final ArrayList<ArrayList<Integer>> lists = new ArrayList<>(size);
        for (int a = 0; a < size; a++) {
            keys[a] = deleted.keyAt(a);
            lists.add(deleted.valueAt(a));
        }
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
            try {
                keepMessages(account, mode, keys, lists);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        });
    }

    private static void keepMessages(int account, int mode, long[] keys, ArrayList<ArrayList<Integer>> lists) throws Exception {
        MessagesStorage storage = MessagesStorage.getInstance(account);
        long clientUserId = UserConfig.getInstance(account).getClientUserId();
        int now = ConnectionsManager.getInstance(account).getCurrentTime();
        HashMap<Long, ArrayList<TLRPC.Message>> kept = new HashMap<>();
        ensureCache();
        for (int a = 0; a < keys.length; a++) {
            long key = keys[a];
            ArrayList<Integer> ids = lists.get(a);
            if (ids == null || ids.isEmpty()) {
                continue;
            }
            if (key != 0 && mode == MODE_PRIVATE) {
                continue; // channels and supergroups
            }
            String where = key != 0 ? "uid = " + key : "is_channel = 0";
            ArrayList<Integer> keptIds = new ArrayList<>();
            SQLiteCursor cursor = storage.getDatabase().queryFinalized(String.format(Locale.US, "SELECT uid, mid, data FROM messages_v2 WHERE mid IN(%s) AND %s", TextUtils.join(",", ids), where));
            try {
                while (cursor.next()) {
                    long uid = cursor.longValue(0);
                    int mid = cursor.intValue(1);
                    if (uid == clientUserId) {
                        continue; // Saved Messages: only I can delete there
                    }
                    boolean isGroupOrChannel = key != 0 || uid < 0;
                    if (mode == MODE_PRIVATE && isGroupOrChannel || mode == MODE_GROUPS && !isGroupOrChannel) {
                        continue;
                    }
                    NativeByteBuffer data = cursor.byteBufferValue(2);
                    if (data == null) {
                        continue;
                    }
                    TLRPC.Message message = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                    data.reuse();
                    if (message == null || message instanceof TLRPC.TL_messageService || message instanceof TLRPC.TL_messageEmpty) {
                        continue;
                    }
                    message.dialog_id = uid;
                    byte[] bytes = null;
                    try {
                        SerializedData serialized = new SerializedData(message.getObjectSize());
                        message.serializeToStream(serialized);
                        bytes = serialized.toByteArray();
                        serialized.cleanup();
                    } catch (Throwable e) {
                        FileLog.e(e);
                    }
                    GraffMessagesDb.getInstance().insertDeleted(account, uid, mid, message.date, now, MessageObject.getFromChatId(message), message.message, bytes);
                    putCache(account, uid, mid);
                    keptIds.add(mid);
                    ArrayList<TLRPC.Message> list = kept.get(uid);
                    if (list == null) {
                        kept.put(uid, list = new ArrayList<>());
                    }
                    list.add(message);
                }
            } finally {
                cursor.dispose();
            }
            if (!keptIds.isEmpty()) {
                ids.removeAll(keptIds);
            }
        }
        if (kept.isEmpty()) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            // redraw open chats so the label shows at once
            for (HashMap.Entry<Long, ArrayList<TLRPC.Message>> entry : kept.entrySet()) {
                ArrayList<MessageObject> objects = new ArrayList<>();
                for (TLRPC.Message message : entry.getValue()) {
                    try {
                        objects.add(new MessageObject(account, message, true, false));
                    } catch (Throwable e) {
                        FileLog.e(e);
                    }
                }
                if (!objects.isEmpty()) {
                    NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.replaceMessagesObjects, entry.getKey(), objects);
                }
            }
        });
    }

    public static int getSavedCount() {
        return GraffMessagesDb.getInstance().getDeletedCount();
    }

    /**
     * "Clear deleted messages database": forgets the saved copies and removes the kept
     * messages from the chats, as Telegram would have done.
     */
    public static void clearAll() {
        ArrayList<long[]> keys = GraffMessagesDb.getInstance().getDeletedKeys();
        GraffMessagesDb.getInstance().clearDeleted();
        synchronized (GraffDeletedMessages.class) {
            for (ConcurrentHashMap<Long, HashSet<Integer>> map : cache) {
                map.clear();
            }
            cacheLoaded = true;
        }
        HashMap<Integer, HashMap<Long, ArrayList<Integer>>> byAccount = new HashMap<>();
        for (long[] key : keys) {
            int account = (int) key[0];
            if (account < 0 || account >= UserConfig.MAX_ACCOUNT_COUNT || !UserConfig.isValidAccount(account)) {
                continue;
            }
            HashMap<Long, ArrayList<Integer>> byDialog = byAccount.get(account);
            if (byDialog == null) {
                byAccount.put(account, byDialog = new HashMap<>());
            }
            ArrayList<Integer> ids = byDialog.get(key[1]);
            if (ids == null) {
                byDialog.put(key[1], ids = new ArrayList<>());
            }
            ids.add((int) key[2]);
        }
        for (HashMap.Entry<Integer, HashMap<Long, ArrayList<Integer>>> accountEntry : byAccount.entrySet()) {
            int account = accountEntry.getKey();
            MessagesStorage storage = MessagesStorage.getInstance(account);
            for (HashMap.Entry<Long, ArrayList<Integer>> entry : accountEntry.getValue().entrySet()) {
                long dialogId = entry.getKey();
                ArrayList<Integer> ids = entry.getValue();
                boolean channel = dialogId < 0 && org.telegram.messenger.ChatObject.isChannel(org.telegram.messenger.MessagesController.getInstance(account).getChat(-dialogId));
                long channelId = channel ? -dialogId : 0;
                storage.getStorageQueue().postRunnable(() -> {
                    ArrayList<Long> dialogIds = storage.markMessagesAsDeleted(dialogId, ids, false, true, 0, 0);
                    storage.updateDialogsWithDeletedMessages(dialogId, channelId, ids, dialogIds);
                    AndroidUtilities.runOnUIThread(() -> NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.messagesDeleted, ids, channelId, false));
                });
            }
        }
    }
}
