package ir.finni.graff;

import android.app.Activity;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterView;

import java.util.ArrayList;
import java.util.Collections;

/**
 * Item 41: tools for the selected messages (a "Graff" button in the selection bar):
 * save to Saved Messages, add to Graff favorites, unpin several at once, merge the texts into the input field.
 * Saving and merging are offered only for messages the chat allows to copy.
 */
public final class GraffSelection {

    /** Id of the Graff button in the selection action bar (same click handler as the chat menu). */
    public static final int ACTION_ID = 995;

    private GraffSelection() {
    }

    public static boolean isEnabled() {
        return GraffConfig.getFlag(GraffConfig.KEY_SELECTION_TOOLS, true);
    }

    /** Hook after ChatActivity builds its selection action bar. */
    public static void addActionModeItem(ChatActivity fragment, ActionBarMenu actionMode, ArrayList<View> actionModeViews) {
        if (!isEnabled() || actionMode == null || fragment.getCurrentEncryptedChat() != null) {
            return;
        }
        actionModeViews.add(actionMode.addItemWithWidth(ACTION_ID, R.drawable.ic_ab_other, AndroidUtilities.dp(48), GraffStrings.SELECTION_TOOLS));
    }

    private static ArrayList<MessageObject> sorted(ChatActivity fragment) {
        ArrayList<MessageObject> list = fragment.graffGetSelectedMessages();
        Collections.sort(list, (a, b) -> Integer.compare(a.getId(), b.getId()));
        return list;
    }

    public static void show(ChatActivity fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        ArrayList<MessageObject> selected = sorted(fragment);
        if (selected.isEmpty()) {
            return;
        }
        boolean allCopy = true;
        int pinned = 0;
        int withText = 0;
        for (MessageObject m : selected) {
            if (!GraffMessageMenu.canCopy(fragment, m)) {
                allCopy = false;
            }
            if (m.messageOwner != null && m.messageOwner.pinned) {
                pinned++;
            }
            if (m.messageOwner != null && !TextUtils.isEmpty(m.messageOwner.message)) {
                withText++;
            }
        }
        ArrayList<CharSequence> names = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();
        long selfId = UserConfig.getInstance(fragment.getCurrentAccount()).getClientUserId();
        if (allCopy && fragment.getDialogId() != selfId) {
            names.add(GraffStrings.SELECTION_SAVE);
            actions.add(() -> {
                fragment.getSendMessagesHelper().sendMessage(selected, selfId, false, false, true, 0, 0);
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.forward, GraffStrings.SELECTION_SAVED).show();
                fragment.clearSelectionMode();
            });
        }
        if (GraffConfig.getFlag(GraffConfig.KEY_FAVORITES, true)) {
            names.add(GraffStrings.SELECTION_FAVORITES);
            actions.add(() -> {
                int added = 0;
                for (MessageObject m : selected) {
                    if (m.getId() > 0 && !GraffFavorites.isFavorite(fragment.getCurrentAccount(), m)) {
                        GraffFavorites.toggle(fragment.getCurrentAccount(), m);
                        added++;
                    }
                }
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, GraffStrings.SELECTION_FAVORITES_DONE + added).show();
                fragment.clearSelectionMode();
            });
        }
        if (pinned > 0) {
            names.add(GraffStrings.SELECTION_UNPIN + " (" + pinned + ")");
            actions.add(() -> {
                int count = 0;
                for (MessageObject m : selected) {
                    if (m.messageOwner != null && m.messageOwner.pinned) {
                        fragment.getMessagesController().pinMessage(fragment.getCurrentChat(), fragment.getCurrentUser(), m.getId(), true, false, false);
                        count++;
                    }
                }
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, GraffStrings.SELECTION_UNPINNED + count).show();
                fragment.clearSelectionMode();
            });
        }
        ChatActivityEnterView enterView = fragment.getChatActivityEnterView();
        if (allCopy && withText > 0 && enterView != null && fragment.canSendMessage()) {
            names.add(GraffStrings.SELECTION_MERGE);
            actions.add(() -> {
                CharSequence current = enterView.getFieldText();
                SpannableStringBuilder sb = current != null ? new SpannableStringBuilder(current) : new SpannableStringBuilder();
                for (MessageObject m : selected) {
                    String t = m.messageOwner != null ? m.messageOwner.message : null;
                    if (!TextUtils.isEmpty(t)) {
                        if (sb.length() > 0) {
                            sb.append('\n');
                        }
                        sb.append(t);
                    }
                }
                fragment.clearSelectionMode();
                enterView.setFieldText(sb);
                AndroidUtilities.runOnUIThread(enterView::openKeyboard, 200);
            });
        }
        if (names.isEmpty()) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, GraffStrings.SELECTION_NOTHING).show();
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.SELECTION_TOOLS + " (" + selected.size() + ")");
        builder.setItems(names.toArray(new CharSequence[0]), (d, which) -> actions.get(which).run());
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }
}
