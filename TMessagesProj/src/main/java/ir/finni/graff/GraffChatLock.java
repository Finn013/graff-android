package ir.finni.graff;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

import java.util.HashMap;
import java.util.HashSet;

/**
 * Item 60: lock a single chat with the Graff PIN or fingerprint. A locked chat opens behind a cover
 * that asks for the PIN; it is asked again every time the chat is opened, and again when the app
 * comes back from the background while the chat is open (auto-lock). Only on this device, per account.
 */
public final class GraffChatLock {

    private static final HashMap<Integer, HashSet<Long>> CACHE = new HashMap<>();
    private static final String COVER_TAG = "graff_chat_lock";

    private GraffChatLock() {
    }

    private static String key(int account) {
        return "locked_chats_" + account;
    }

    private static HashSet<Long> ids(int account) {
        synchronized (CACHE) {
            HashSet<Long> set = CACHE.get(account);
            if (set == null) {
                set = new HashSet<>();
                for (String s : GraffConfig.getString(key(account), "").split(",")) {
                    try {
                        if (!s.isEmpty()) {
                            set.add(Long.parseLong(s));
                        }
                    } catch (Exception ignore) {
                    }
                }
                CACHE.put(account, set);
            }
            return set;
        }
    }

    private static void save(int account, HashSet<Long> set) {
        synchronized (CACHE) {
            CACHE.put(account, set);
        }
        GraffConfig.setString(key(account), TextUtils.join(",", set));
    }

    public static boolean isLocked(int account, long dialogId) {
        return dialogId != 0 && ids(account).contains(dialogId);
    }

    public static int count(int account) {
        return ids(account).size();
    }

    /** Menu text for the chat three-dots menu. */
    public static String menuTitle(ChatActivity fragment) {
        return isLocked(fragment.getCurrentAccount(), fragment.getDialogId()) ? GraffStrings.CHAT_LOCK_OFF : GraffStrings.CHAT_LOCK_ON;
    }

    /** Chat menu: lock the chat (creates the PIN first if needed) or remove the lock (asks the PIN). */
    public static void toggle(ChatActivity fragment) {
        int account = fragment.getCurrentAccount();
        long did = fragment.getDialogId();
        if (isLocked(account, did)) {
            GraffLock.ask(fragment, GraffStrings.CHAT_LOCK_OFF, () -> {
                HashSet<Long> set = new HashSet<>(ids(account));
                set.remove(did);
                save(account, set);
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, GraffStrings.CHAT_LOCK_REMOVED).show();
            });
        } else {
            Runnable apply = () -> {
                HashSet<Long> set = new HashSet<>(ids(account));
                set.add(did);
                save(account, set);
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, GraffStrings.CHAT_LOCK_ADDED).show();
            };
            if (GraffLock.hasPin()) {
                apply.run();
            } else {
                GraffLock.create(fragment, apply);
            }
        }
    }

    /** Hook at the end of ChatActivity.createView: covers a locked chat until the PIN is entered. */
    public static void attach(ChatActivity fragment, View fragmentView) {
        if (!(fragmentView instanceof ViewGroup) || !isLocked(fragment.getCurrentAccount(), fragment.getDialogId())) {
            return;
        }
        ViewGroup parent = (ViewGroup) fragmentView;
        if (parent.findViewWithTag(COVER_TAG) != null) {
            return;
        }
        FrameLayout cover = new FrameLayout(parent.getContext());
        cover.setTag(COVER_TAG);
        cover.setClickable(true);
        cover.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, fragment.getResourceProvider()));
        LinearLayout column = new LinearLayout(parent.getContext());
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView icon = new ImageView(parent.getContext());
        icon.setImageResource(R.drawable.msg_mini_lock2);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setColorFilter(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, fragment.getResourceProvider()));
        column.addView(icon, LayoutHelper.createLinear(48, 48));
        TextView text = new TextView(parent.getContext());
        text.setText(GraffStrings.CHAT_LOCK_COVER);
        text.setGravity(Gravity.CENTER);
        text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        text.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, fragment.getResourceProvider()));
        column.addView(text, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 24, 12, 24, 0));
        cover.addView(column, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        cover.setElevation(dp(64));
        parent.addView(cover, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        cover.setOnClickListener(v -> unlock(fragment, cover));
        if (!fragment.isInPreviewMode()) {
            AndroidUtilities.runOnUIThread(() -> {
                if (cover.getParent() != null && !fragment.isInPreviewMode()) {
                    unlock(fragment, cover);
                }
            }, 350);
        }
    }

    private static void unlock(ChatActivity fragment, View cover) {
        GraffLock.ask(fragment, GraffStrings.CHAT_LOCK_TITLE, () -> {
            if (cover.getParent() instanceof ViewGroup) {
                ((ViewGroup) cover.getParent()).removeView(cover);
            }
        });
    }

    private static final java.util.WeakHashMap<ChatActivity, Long> PAUSED = new java.util.WeakHashMap<>();

    /** Hook in ChatActivity.onPause: remembers when the app went to the background with the chat open. */
    public static void onPause(ChatActivity fragment) {
        if (org.telegram.messenger.ApplicationLoader.mainInterfacePaused && isLocked(fragment.getCurrentAccount(), fragment.getDialogId())) {
            PAUSED.put(fragment, android.os.SystemClock.elapsedRealtime());
        }
    }

    /** Hook in ChatActivity.onResume: locks the chat again after 10 s in the background (auto-lock). */
    public static void onResume(ChatActivity fragment, View fragmentView) {
        Long pausedAt = PAUSED.remove(fragment);
        if (pausedAt == null) {
            return;
        }
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - pausedAt > 10_000 && now - GraffLock.lastSuccess > 3_000) {
            attach(fragment, fragmentView);
        }
    }
}
