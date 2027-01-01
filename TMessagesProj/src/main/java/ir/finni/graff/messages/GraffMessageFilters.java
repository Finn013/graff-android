/*
 * Graff: hide messages by words or regular expressions.
 *
 * Based on AyuGram for Android (com.radolyn.ayugram.controllers.AyuFilterController,
 * utils/filters/AyuFilterUtils and the hidden row in ChatActivity's adapter),
 * https://github.com/AyuGram/AyuGram4A
 * Copyright @Radolyn, 2026. Licensed under the GNU GPL v. 3 or later.
 * Simplified for Graff: one global list kept in GraffConfig, no per-chat filters.
 */

package ir.finni.graff.messages;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

import ir.finni.graff.GraffConfig;

public final class GraffMessageFilters {

    /** RecyclerView view type of a hidden message row in ChatActivity (as in AyuGram). */
    public static final int VIEW_TYPE_HIDDEN = -1000;

    private static volatile ArrayList<Pattern> patterns;
    private static volatile String lastError;
    private static volatile boolean enabled;
    private static volatile boolean loaded;
    private static final Map<MessageObject, Boolean> resultCache = new WeakHashMap<>();

    private GraffMessageFilters() {
    }

    /** Re-reads the settings; call after the list or the switch changed. */
    public static void invalidate() {
        synchronized (GraffMessageFilters.class) {
            loaded = false;
            ensureLoaded();
        }
        synchronized (resultCache) {
            resultCache.clear();
        }
    }

    private static void ensureLoaded() {
        if (loaded) {
            return;
        }
        synchronized (GraffMessageFilters.class) {
            if (loaded) {
                return;
            }
            enabled = GraffConfig.isFiltersEnabled();
            ArrayList<Pattern> list = new ArrayList<>();
            String error = null;
            String text = GraffConfig.getFiltersList();
            if (text != null) {
                for (String raw : text.split("\n")) {
                    String line = raw.trim();
                    if (line.isEmpty()) {
                        continue;
                    }
                    try {
                        if (line.length() > 2 && line.startsWith("/") && line.endsWith("/")) {
                            list.add(Pattern.compile(line.substring(1, line.length() - 1), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
                        } else {
                            list.add(Pattern.compile(Pattern.quote(line), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
                        }
                    } catch (Exception e) {
                        if (error == null) {
                            error = line;
                        }
                    }
                }
            }
            patterns = list;
            lastError = error;
            loaded = true;
        }
    }

    /** Number of non-empty lines in the list. */
    public static int getCount() {
        ensureLoaded();
        String text = GraffConfig.getFiltersList();
        int count = 0;
        if (text != null) {
            for (String line : text.split("\n")) {
                if (!line.trim().isEmpty()) {
                    count++;
                }
            }
        }
        return count;
    }

    /** The first line that is not a valid regular expression, or null. */
    public static String getLastError() {
        ensureLoaded();
        return lastError;
    }

    /** True if the message row should be hidden in the chat. */
    public static boolean isHidden(MessageObject message, MessageObject.GroupedMessages group) {
        ensureLoaded();
        if (!enabled || message == null) {
            return false;
        }
        ArrayList<Pattern> list = patterns;
        if (list == null || list.isEmpty()) {
            return false;
        }
        if (group != null && group.messages != null && !group.messages.isEmpty()) {
            for (int i = 0, n = group.messages.size(); i < n; i++) {
                if (matches(group.messages.get(i), list)) {
                    return true;
                }
            }
            return false;
        }
        return matches(message, list);
    }

    private static boolean matches(MessageObject message, ArrayList<Pattern> list) {
        if (message == null || message.isDateObject || message.messageOwner == null || message.isOut()
                || message.messageOwner instanceof TLRPC.TL_messageService || message.getId() == 0) {
            return false;
        }
        String text = message.messageOwner.message;
        if (TextUtils.isEmpty(text)) {
            return false;
        }
        synchronized (resultCache) {
            Boolean cached = resultCache.get(message);
            if (cached != null) {
                return cached;
            }
        }
        boolean result = false;
        try {
            for (int i = 0, n = list.size(); i < n; i++) {
                if (list.get(i).matcher(text).find()) {
                    result = true;
                    break;
                }
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        synchronized (resultCache) {
            resultCache.put(message, result);
        }
        return result;
    }

    /** An empty 1px row for a hidden message (1px so the list still sees the position). */
    public static View createHiddenView(Context context) {
        View view = new View(context);
        view.setMinimumHeight(1);
        return view;
    }
}
