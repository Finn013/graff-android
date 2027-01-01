package ir.finni.graff;

import android.view.View;
import android.widget.Toast;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * Ghost button in the action bar of the chat list (DialogsActivity).
 * Shown when "ghost icon on main screen" is on; a tap toggles all ghost flags at once.
 * Full opacity = ghost mode is on, dimmed = off.
 */
public final class GraffGhostButton {

    /** Menu item id; unlikely to clash with the ids DialogsActivity uses. */
    public static final int ITEM_ID = 0x6A7F0001;

    private static final ArrayList<WeakReference<ActionBarMenuItem>> items = new ArrayList<>();

    private GraffGhostButton() {
    }

    /** Called from DialogsActivity.createView right after the passcode item is added. */
    public static void attach(ActionBarMenu menu) {
        if (menu == null) {
            return;
        }
        ActionBarMenuItem item = menu.addItem(ITEM_ID, R.drawable.ghost);
        item.setContentDescription(GraffStrings.GHOST_BUTTON);
        item.setOnClickListener(v -> {
            boolean enable = !GraffConfig.isGhostModeActive();
            GraffConfig.setGhostModeAll(enable);
            Toast.makeText(v.getContext(), enable ? GraffStrings.GHOST_TOAST_ON : GraffStrings.GHOST_TOAST_OFF, Toast.LENGTH_SHORT).show();
            updateAll();
        });
        synchronized (items) {
            items.add(new WeakReference<>(item));
        }
        update(item);
    }

    /** Refreshes visibility and state of every attached ghost button. */
    public static void updateAll() {
        synchronized (items) {
            for (int i = items.size() - 1; i >= 0; i--) {
                ActionBarMenuItem item = items.get(i).get();
                if (item == null) {
                    items.remove(i);
                } else {
                    update(item);
                }
            }
        }
    }

    private static void update(ActionBarMenuItem item) {
        item.setVisibility(GraffConfig.isGhostIconOnMain() ? View.VISIBLE : View.GONE);
        item.setAlpha(GraffConfig.isGhostModeActive() ? 1.0f : 0.4f);
    }
}
