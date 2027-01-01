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
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLObject;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;

/** A dialog with a list of chats (avatar + name): tap opens the chat, long tap runs {@code onLong}. */
public final class GraffPeerList {

    private GraffPeerList() {
    }

    public static Bundle chatArgs(long did) {
        Bundle args = new Bundle();
        if (DialogObject.isUserDialog(did)) {
            args.putLong("user_id", did);
        } else {
            args.putLong("chat_id", -did);
        }
        return args;
    }

    public static String title(TLObject peer) {
        return peer instanceof org.telegram.tlgen.TLGen_User ? UserObject.getUserName((org.telegram.tlgen.TLGen_User) peer) : DialogObject.getDialogTitle(peer);
    }

    /** Returns false if none of the chats is known to the client. */
    public static boolean show(BaseFragment fragment, String title, ArrayList<Long> dialogIds, Utilities.Callback<Long> onLong) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return false;
        }
        int account = fragment.getCurrentAccount();
        MessagesController controller = MessagesController.getInstance(account);
        ArrayList<TLObject> peers = new ArrayList<>();
        ArrayList<Long> ids = new ArrayList<>();
        for (long did : dialogIds) {
            TLObject peer = controller.getUserOrChat(did);
            if (peer != null) {
                peers.add(peer);
                ids.add(did);
            }
        }
        if (peers.isEmpty()) {
            return false;
        }
        ScrollView scrollView = new ScrollView(activity);
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(0, dp(4), 0, dp(4));
        scrollView.addView(column);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(title);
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
            name.setText(title(peer));
            row.addView(name, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL, 14, 0, 0, 0));

            row.setOnClickListener(v -> {
                dialog.dismiss();
                fragment.presentFragment(new ChatActivity(chatArgs(did)));
            });
            if (onLong != null) {
                row.setOnLongClickListener(v -> {
                    onLong.run(did);
                    column.removeView(row);
                    return true;
                });
            }
            column.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
        fragment.showDialog(dialog);
        return true;
    }
}
