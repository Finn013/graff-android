package ir.finni.graff;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;

/**
 * Item 49 (reduced): local favorite chats. Chats are marked from the chat list selection menu
 * ("Favorite chat") and opened from the main menu (three dots) as a separate list. Stored only on
 * this device, per account; the order is the order they were added.
 */
public final class GraffFavoriteChats {

    /** Id of the item in the chat selection menu of DialogsActivity. */
    public static final int ACTION_ID = 990;

    private GraffFavoriteChats() {
    }

    public static boolean isEnabled() {
        return GraffConfig.getFlag(GraffConfig.KEY_FAV_CHATS, true);
    }

    private static String key(int account) {
        return "favorite_chats_" + account;
    }

    public static ArrayList<Long> get(int account) {
        ArrayList<Long> list = new ArrayList<>();
        String value = GraffConfig.getString(key(account), "");
        if (TextUtils.isEmpty(value)) {
            return list;
        }
        for (String s : value.split(",")) {
            try {
                list.add(Long.parseLong(s));
            } catch (Exception ignore) {
            }
        }
        return list;
    }

    private static void save(int account, ArrayList<Long> list) {
        GraffConfig.setString(key(account), TextUtils.join(",", list));
    }

    public static int count(int account) {
        return get(account).size();
    }

    /** Hook in DialogsActivity.createActionMode: an item of the "more" menu of the selection. */
    public static void addActionItem(ActionBarMenuItem otherItem) {
        if (otherItem == null || !isEnabled()) {
            return;
        }
        otherItem.addSubItem(ACTION_ID, R.drawable.msg_fave, GraffStrings.FAV_CHATS_TOGGLE);
    }

    /** Adds the selected chats to favorites, or removes them if all of them are favorites already. */
    public static void toggle(BaseFragment fragment, ArrayList<Long> selected) {
        if (selected == null || selected.isEmpty()) {
            return;
        }
        int account = fragment.getCurrentAccount();
        ArrayList<Long> list = get(account);
        boolean allIn = true;
        for (Long did : selected) {
            if (!list.contains(did)) {
                allIn = false;
                break;
            }
        }
        for (Long did : selected) {
            if (allIn) {
                list.remove(did);
            } else if (!list.contains(did)) {
                list.add(did);
            }
        }
        save(account, list);
        BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, allIn ? GraffStrings.FAV_CHATS_REMOVED : GraffStrings.FAV_CHATS_ADDED).show();
    }

    /** Hook in DialogsActivity.showItemOptions: "Favorite chats" in the main menu. */
    public static void addMenuItem(BaseFragment fragment, ItemOptions io) {
        if (!isEnabled()) {
            return;
        }
        io.add(R.drawable.msg_fave, GraffStrings.FAV_CHATS, () -> show(fragment));
    }

    public static void show(BaseFragment fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        int account = fragment.getCurrentAccount();
        MessagesController controller = MessagesController.getInstance(account);
        ArrayList<TLObject> peers = new ArrayList<>();
        ArrayList<Long> ids = new ArrayList<>();
        for (long did : get(account)) {
            TLObject peer = controller.getUserOrChat(did);
            if (peer != null) {
                peers.add(peer);
                ids.add(did);
            }
        }
        if (peers.isEmpty()) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, GraffStrings.FAV_CHATS_EMPTY).show();
            return;
        }
        ScrollView scrollView = new ScrollView(activity);
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(0, dp(4), 0, dp(4));
        scrollView.addView(column);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.FAV_CHATS);
        builder.setView(scrollView);
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        AlertDialog dialog = builder.create();

        for (int i = 0; i < peers.size(); i++) {
            TLObject peer = peers.get(i);
            long did = ids.get(i);
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(20), dp(6), dp(20), dp(6));
            row.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector, fragment.getResourceProvider()), 2));

            BackupImageView imageView = new BackupImageView(activity);
            imageView.setRoundRadius(dp(20));
            AvatarDrawable avatarDrawable = new AvatarDrawable();
            avatarDrawable.setInfo(account, peer);
            imageView.setForUserOrChat(peer, avatarDrawable);
            row.addView(imageView, LayoutHelper.createLinear(40, 40));

            TextView name = new TextView(activity);
            name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            name.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, fragment.getResourceProvider()));
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setText(peer instanceof org.telegram.tlgen.TLGen_User ? UserObject.getUserName((org.telegram.tlgen.TLGen_User) peer) : DialogObject.getDialogTitle(peer));
            row.addView(name, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL, 14, 0, 0, 0));

            row.setOnClickListener(v -> {
                dialog.dismiss();
                Bundle args = new Bundle();
                if (DialogObject.isUserDialog(did)) {
                    args.putLong("user_id", did);
                } else {
                    args.putLong("chat_id", -did);
                }
                fragment.presentFragment(new ChatActivity(args));
            });
            row.setOnLongClickListener(v -> {
                ArrayList<Long> list = get(account);
                list.remove(Long.valueOf(did));
                save(account, list);
                column.removeView(row);
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, GraffStrings.FAV_CHATS_REMOVED).show();
                return true;
            });
            column.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
        fragment.showDialog(dialog);
    }
}
