package ir.finni.graff;

import android.text.TextUtils;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Item 59: hidden chats. Chats are hidden locally from the chat list selection menu ("Hide chat
 * (Graff)") and left out of every chat list built by MessagesController.sortDialogs (main list,
 * archive, folders, forward list). They are opened from "Hidden chats" (main menu or Graff settings)
 * after the Graff PIN. Only on this device, per account; the server is not told anything.
 */
public final class GraffHiddenChats {

    /** Id of the item in the chat selection menu of DialogsActivity (990 is favorite chats). */
    public static final int ACTION_ID = 991;

    private static final HashMap<Integer, HashSet<Long>> CACHE = new HashMap<>();

    private GraffHiddenChats() {
    }

    private static String key(int account) {
        return "hidden_chats_" + account;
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
        MessagesController.getInstance(account).sortDialogs(null);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload);
    }

    /** Hook in MessagesController.sortDialogs: the dialog is left out of the chat lists. */
    public static boolean isHidden(int account, long dialogId) {
        HashSet<Long> set = ids(account);
        return !set.isEmpty() && set.contains(dialogId);
    }

    public static int count(int account) {
        return ids(account).size();
    }

    public static boolean menuEnabled() {
        return GraffConfig.getFlag(GraffConfig.KEY_HIDDEN_CHATS_MENU, true);
    }

    /** Hook in DialogsActivity.createActionMode. */
    public static void addActionItem(ActionBarMenuItem otherItem) {
        if (otherItem != null) {
            otherItem.addSubItem(ACTION_ID, R.drawable.msg_archive_hide, GraffStrings.HIDDEN_CHATS_TOGGLE);
        }
    }

    /** Hides the selected chats (Graff PIN is created first if there is none). */
    public static void hide(BaseFragment fragment, ArrayList<Long> selected) {
        if (selected == null || selected.isEmpty()) {
            return;
        }
        ArrayList<Long> copy = new ArrayList<>(selected);
        int account = fragment.getCurrentAccount();
        Runnable apply = () -> {
            HashSet<Long> set = new HashSet<>(ids(account));
            set.addAll(copy);
            save(account, set);
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, GraffStrings.HIDDEN_CHATS_DONE).show();
        };
        if (GraffLock.hasPin()) {
            apply.run();
        } else {
            GraffLock.create(fragment, apply);
        }
    }

    /** Hook in DialogsActivity.showItemOptions (main menu). */
    public static void addMenuItem(BaseFragment fragment, ItemOptions io) {
        if (menuEnabled()) {
            io.add(R.drawable.msg_archive_hide, GraffStrings.HIDDEN_CHATS, () -> open(fragment));
        }
    }

    public static void open(BaseFragment fragment) {
        GraffLock.ask(fragment, GraffStrings.HIDDEN_CHATS, () -> {
            int account = fragment.getCurrentAccount();
            boolean shown = GraffPeerList.show(fragment, GraffStrings.HIDDEN_CHATS, new ArrayList<>(ids(account)), did -> {
                HashSet<Long> set = new HashSet<>(ids(account));
                set.remove(did);
                save(account, set);
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, GraffStrings.HIDDEN_CHATS_UNHIDDEN).show();
            });
            if (!shown) {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, GraffStrings.HIDDEN_CHATS_EMPTY).show();
            }
        });
    }
}
