package ir.finni.graff;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;

/** Item 30: recently opened chats, shown as a strip of avatars from the chat menu. */
public final class GraffRecentChats {

    private static final int MAX = 15;

    private GraffRecentChats() {
    }

    private static String key(int account) {
        return "recent_chats_list_" + account;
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

    /** Hook in ChatActivity.onResume: moves the chat to the front of the list. */
    public static void onOpen(int account, long dialogId) {
        if (dialogId == 0 || DialogObject.isEncryptedDialog(dialogId) || !GraffConfig.isRecentChatsPanel()) {
            return;
        }
        ArrayList<Long> list = get(account);
        list.remove(Long.valueOf(dialogId));
        list.add(0, dialogId);
        while (list.size() > MAX) {
            list.remove(list.size() - 1);
        }
        GraffConfig.setString(key(account), TextUtils.join(",", list));
    }

    public static void show(ChatActivity fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        int account = fragment.getCurrentAccount();
        MessagesController controller = MessagesController.getInstance(account);
        ArrayList<TLObject> peers = new ArrayList<>();
        ArrayList<Long> ids = new ArrayList<>();
        for (long did : get(account)) {
            if (did == fragment.getDialogId()) {
                continue;
            }
            TLObject peer = controller.getUserOrChat(did);
            if (peer != null) {
                peers.add(peer);
                ids.add(did);
            }
        }
        if (peers.isEmpty()) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, GraffStrings.RECENT_CHATS_EMPTY).show();
            return;
        }
        HorizontalScrollView scrollView = new HorizontalScrollView(activity);
        scrollView.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(12), dp(8), dp(12), dp(4));
        scrollView.addView(row);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.RECENT_CHATS);
        builder.setView(scrollView);
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        AlertDialog dialog = builder.create();

        for (int i = 0; i < peers.size(); i++) {
            TLObject peer = peers.get(i);
            long did = ids.get(i);
            LinearLayout cell = new LinearLayout(activity);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector, fragment.getResourceProvider()), 2));

            BackupImageView imageView = new BackupImageView(activity);
            imageView.setRoundRadius(dp(27));
            AvatarDrawable avatarDrawable = new AvatarDrawable();
            avatarDrawable.setInfo(account, peer);
            imageView.setForUserOrChat(peer, avatarDrawable);
            cell.addView(imageView, LayoutHelper.createLinear(54, 54, Gravity.CENTER_HORIZONTAL, 0, 4, 0, 0));

            TextView name = new TextView(activity);
            name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            name.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, fragment.getResourceProvider()));
            name.setGravity(Gravity.CENTER_HORIZONTAL);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setText(peer instanceof org.telegram.tlgen.TLGen_User ? UserObject.getUserName((org.telegram.tlgen.TLGen_User) peer) : DialogObject.getDialogTitle(peer));
            cell.addView(name, LayoutHelper.createLinear(72, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 4, 0, 4));

            cell.setOnClickListener(v -> {
                dialog.dismiss();
                open(fragment, did);
            });
            row.addView(cell, LayoutHelper.createLinear(80, LayoutHelper.WRAP_CONTENT));
        }
        fragment.showDialog(dialog);
    }

    public static void open(ChatActivity fragment, long did) {
        Bundle args = new Bundle();
        if (DialogObject.isUserDialog(did)) {
            args.putLong("user_id", did);
        } else {
            args.putLong("chat_id", -did);
        }
        fragment.presentFragment(new ChatActivity(args), true);
    }
}
