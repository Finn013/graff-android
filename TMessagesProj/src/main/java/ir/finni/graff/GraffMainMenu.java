package ir.finni.graff;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.ItemOptions;

/**
 * Item 51 (reduced): the main menu. Telegram 13.5 has no side drawer any more: its items live in
 * the three-dots menu of the chat list (DialogsActivity.showItemOptions). Each item can be shown
 * or hidden here; "Graff settings" is added to the menu.
 */
public final class GraffMainMenu {

    public static final String THEME = "menu_show_theme";
    public static final String CONTACTS = "menu_show_contacts";
    public static final String CALLS = "menu_show_calls";
    public static final String NEW_GROUP = "menu_show_new_group";
    public static final String SAVED = "menu_show_saved";
    public static final String BOTS = "menu_show_bots";
    public static final String SETTINGS = "menu_show_settings";
    public static final String GRAFF = "menu_show_graff";

    private GraffMainMenu() {
    }

    static void register() {
        int s = GraffToolsSection.SECTION_MENU;
        GraffToolsSection.toggle(s, 350, GraffStrings.MENU_GRAFF, GRAFF, true, null, null);
        GraffToolsSection.toggle(s, 351, GraffStrings.MENU_THEME, THEME, true, null, null);
        GraffToolsSection.toggle(s, 352, GraffStrings.MENU_CONTACTS, CONTACTS, true, null, null);
        GraffToolsSection.toggle(s, 353, GraffStrings.MENU_CALLS, CALLS, true, null, null);
        GraffToolsSection.toggle(s, 354, GraffStrings.MENU_NEW_GROUP, NEW_GROUP, true, null, null);
        GraffToolsSection.toggle(s, 355, GraffStrings.MENU_SAVED, SAVED, true, null, null);
        GraffToolsSection.toggle(s, 356, GraffStrings.MENU_BOTS, BOTS, true, null, null);
        GraffToolsSection.toggle(s, 357, GraffStrings.MENU_SETTINGS, SETTINGS, true, GraffStrings.MENU_INFO, null);
    }

    /** Hook in DialogsActivity.showItemOptions: whether the item with this key is shown. */
    public static boolean show(String key) {
        return GraffConfig.getFlag(key, true);
    }

    /** Hook in DialogsActivity.showItemOptions: Graff's own items. */
    public static void addItems(BaseFragment fragment, ItemOptions io) {
        if (show(GRAFF)) {
            io.add(R.drawable.msg_settings_old, GraffStrings.MENU_GRAFF, () -> fragment.presentFragment(new GraffSettingsActivity()));
        }
    }
}
