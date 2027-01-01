package ir.finni.graff;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLObject;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;

/**
 * Item 31: local list of favorite messages (kept only on this device, per account).
 * Favorite stickers are upstream's own (long tap on a sticker - "Add to Favorites").
 */
public final class GraffFavorites {

    public static final int OPTION_FAVORITE = 1950;

    private static final int MAX = 500;

    private GraffFavorites() {
    }

    public static final class Item {
        public long dialogId;
        public int messageId;
        public int date;
        public String text;
    }

    private static String key(int account) {
        return "favorite_messages_" + account;
    }

    public static ArrayList<Item> load(int account) {
        ArrayList<Item> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(GraffConfig.getString(key(account), "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                Item item = new Item();
                item.dialogId = o.optLong("d");
                item.messageId = o.optInt("m");
                item.date = o.optInt("t");
                item.text = o.optString("x", "");
                list.add(item);
            }
        } catch (Exception ignore) {
        }
        return list;
    }

    private static void save(int account, ArrayList<Item> list) {
        JSONArray array = new JSONArray();
        try {
            for (Item item : list) {
                JSONObject o = new JSONObject();
                o.put("d", item.dialogId);
                o.put("m", item.messageId);
                o.put("t", item.date);
                o.put("x", item.text);
                array.put(o);
            }
        } catch (Exception ignore) {
        }
        GraffConfig.setString(key(account), array.toString());
    }

    private static int indexOf(ArrayList<Item> list, long dialogId, int messageId) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).dialogId == dialogId && list.get(i).messageId == messageId) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isFavorite(int account, MessageObject message) {
        return indexOf(load(account), message.getDialogId(), message.getId()) >= 0;
    }

    public static int count(int account) {
        return load(account).size();
    }

    /** Adds the message or removes it if it is already a favorite; returns true if it was added. */
    public static boolean toggle(int account, MessageObject message) {
        ArrayList<Item> list = load(account);
        int index = indexOf(list, message.getDialogId(), message.getId());
        if (index >= 0) {
            list.remove(index);
            save(account, list);
            return false;
        }
        Item item = new Item();
        item.dialogId = message.getDialogId();
        item.messageId = message.getId();
        item.date = message.messageOwner != null ? message.messageOwner.date : 0;
        CharSequence text = message.caption != null ? message.caption : message.messageText;
        String s = text == null ? "" : text.toString().replace('\n', ' ');
        item.text = s.length() > 120 ? s.substring(0, 120) + "\u2026" : s;
        list.add(0, item);
        while (list.size() > MAX) {
            list.remove(list.size() - 1);
        }
        save(account, list);
        return true;
    }

    public static void addMenuOption(ChatActivity fragment, MessageObject message, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        if (!GraffConfig.getFlag(GraffConfig.KEY_FAVORITES, true) || message.getId() <= 0 || fragment.getChatMode() == ChatActivity.MODE_SCHEDULED) {
            return;
        }
        boolean fav = isFavorite(fragment.getCurrentAccount(), message);
        GraffMessageMenu.add(icons, items, options, OPTION_FAVORITE, R.drawable.msg_fave, fav ? GraffStrings.FAVORITE_REMOVE : GraffStrings.FAVORITE_ADD);
    }

    public static void onOption(ChatActivity fragment, MessageObject message) {
        boolean added = toggle(fragment.getCurrentAccount(), message);
        BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, added ? GraffStrings.FAVORITE_ADDED : GraffStrings.FAVORITE_REMOVED).show();
    }

    private static String dialogName(int account, long dialogId) {
        TLObject peer = MessagesController.getInstance(account).getUserOrChat(dialogId);
        if (peer instanceof org.telegram.tlgen.TLGen_User) {
            return org.telegram.messenger.UserObject.getUserName((org.telegram.tlgen.TLGen_User) peer);
        }
        String title = peer != null ? DialogObject.getDialogTitle(peer) : null;
        return TextUtils.isEmpty(title) ? String.valueOf(dialogId) : title;
    }

    /** The list of favorites: tap - open the message, then "Remove" in the same dialog. */
    public static void showList(BaseFragment fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        int account = fragment.getCurrentAccount();
        ArrayList<Item> list = load(account);
        if (list.isEmpty()) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, GraffStrings.FAVORITES_EMPTY).show();
            return;
        }
        CharSequence[] names = new CharSequence[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Item item = list.get(i);
            String date = item.date != 0 ? LocaleController.formatDateChat(item.date) : "";
            names[i] = dialogName(account, item.dialogId) + (date.isEmpty() ? "" : " \u00b7 " + date) + "\n" + (TextUtils.isEmpty(item.text) ? GraffStrings.FAVORITE_MEDIA : item.text);
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.FAVORITES);
        builder.setItems(names, (dialog, which) -> showItem(fragment, list.get(which)));
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }

    private static void showItem(BaseFragment fragment, Item item) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        int account = fragment.getCurrentAccount();
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(dialogName(account, item.dialogId));
        builder.setMessage(TextUtils.isEmpty(item.text) ? GraffStrings.FAVORITE_MEDIA : item.text);
        builder.setPositiveButton(GraffStrings.OPEN, (d, w) -> open(fragment, item));
        builder.setNeutralButton(GraffStrings.FAVORITE_REMOVE, (d, w) -> {
            ArrayList<Item> list = load(account);
            int index = indexOf(list, item.dialogId, item.messageId);
            if (index >= 0) {
                list.remove(index);
                save(account, list);
            }
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }

    private static void open(BaseFragment fragment, Item item) {
        Bundle args = new Bundle();
        if (DialogObject.isUserDialog(item.dialogId)) {
            args.putLong("user_id", item.dialogId);
        } else {
            args.putLong("chat_id", -item.dialogId);
        }
        args.putInt("message_id", item.messageId);
        fragment.presentFragment(new ChatActivity(args));
    }
}
