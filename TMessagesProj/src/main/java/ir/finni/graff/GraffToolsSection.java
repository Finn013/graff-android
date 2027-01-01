package ir.finni.graff;

import android.view.View;

import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.UItem;

import java.util.ArrayList;

/**
 * The "Message tools" and "Forwarding" sections of the Graff settings (items 30-47).
 * Kept apart from GraffSettingsActivity: every feature registers its toggle or button here.
 */
public final class GraffToolsSection {

    public static final int SECTION_TOOLS = 0;
    public static final int SECTION_FORWARD = 1;
    public static final int SECTION_LIST = 2;
    public static final int SECTION_MENU = 3;
    public static final int SECTION_LOOK = 4;
    public static final int SECTION_ACCOUNTS = 5;
    public static final int SECTION_CHANNELS = 6;
    public static final int SECTION_OTHER = 7;
    private static final int SECTIONS = 8;

    /** A row of a section: an on/off flag or a button. Ids are 200..299. */
    public static final class Entry {
        final int section;
        final int id;
        final String title;
        final String key;
        final boolean def;
        final Utilities.Callback<BaseFragment> onClick;
        final Utilities.Callback0Return<String> value;
        Runnable after;

        Entry(int section, int id, String title, String key, boolean def, Utilities.Callback<BaseFragment> onClick, Utilities.Callback0Return<String> value) {
            this.section = section;
            this.id = id;
            this.title = title;
            this.key = key;
            this.def = def;
            this.onClick = onClick;
            this.value = value;
        }
    }

    private static final ArrayList<Entry> ENTRIES = new ArrayList<>();
    private static final ArrayList<String>[] INFO = new ArrayList[SECTIONS];

    static {
        for (int i = 0; i < SECTIONS; i++) {
            INFO[i] = new ArrayList<String>();
        }
    }

    static {
        toggle(SECTION_TOOLS, 200, GraffStrings.RECENT_CHATS_PANEL, GraffConfig.KEY_RECENT_CHATS, true, GraffStrings.RECENT_CHATS_INFO);
        toggle(SECTION_TOOLS, 201, GraffStrings.FAVORITES_FLAG, GraffConfig.KEY_FAVORITES, true, GraffStrings.FAVORITES_INFO);
        button(SECTION_TOOLS, 202, GraffStrings.FAVORITES, GraffFavorites::showList, () -> String.valueOf(GraffFavorites.count(org.telegram.messenger.UserConfig.selectedAccount)), null);
        toggle(SECTION_TOOLS, 203, GraffStrings.CHAT_NOTES_FLAG, GraffConfig.KEY_CHAT_NOTES, true, GraffStrings.CHAT_NOTES_INFO);
        toggle(SECTION_TOOLS, 204, GraffStrings.EXTRACT_FLAG, GraffConfig.KEY_EXTRACT, true, GraffStrings.EXTRACT_INFO);
        toggle(SECTION_TOOLS, 205, GraffStrings.IDS_FLAG, GraffConfig.KEY_IDS, true, GraffStrings.IDS_INFO);
        button(SECTION_TOOLS, 206, GraffStrings.FIND_BY_ID, GraffIdFinder::ask, null, GraffStrings.FIND_BY_ID_INFO);
        toggle(SECTION_TOOLS, 207, GraffStrings.INPUT_UNDO_FLAG, GraffConfig.KEY_INPUT_UNDO, true, null);
        toggle(SECTION_TOOLS, 208, GraffStrings.QUICK_REPLY_FLAG, GraffConfig.KEY_QUICK_REPLY, true, GraffStrings.INPUT_TOOLS_INFO);
        toggle(SECTION_TOOLS, 209, GraffStrings.REPEAT_FLAG, GraffConfig.KEY_REPEAT, true, null);
        toggle(SECTION_TOOLS, 210, GraffStrings.DETAILS_FLAG, GraffConfig.KEY_DETAILS, true, GraffStrings.REPEAT_INFO);
        toggle(SECTION_TOOLS, 211, GraffStrings.TRANSLATE_FLAG, GraffConfig.KEY_TRANSLATE, true, null);
        button(SECTION_TOOLS, 212, GraffStrings.TRANSLATE_TO, f -> GraffTranslator.chooseLanguage(f, GraffConfig.KEY_TRANSLATE_TO, "ru", GraffStrings.TRANSLATE_TO), () -> GraffTranslator.langName(GraffTranslator.incomingLang()), null);
        button(SECTION_TOOLS, 213, GraffStrings.TRANSLATE_OUT, f -> GraffTranslator.chooseLanguage(f, GraffConfig.KEY_TRANSLATE_OUT, "en", GraffStrings.TRANSLATE_OUT), () -> GraffTranslator.langName(GraffTranslator.outgoingLang()), GraffStrings.TRANSLATE_INFO);
        toggle(SECTION_TOOLS, 214, GraffStrings.REPLACER_FLAG, GraffConfig.KEY_REPLACER, false, null);
        button(SECTION_TOOLS, 215, GraffStrings.REPLACER_LIST, GraffTextReplacer::editList, () -> String.valueOf(GraffTextReplacer.count()), GraffStrings.REPLACER_INFO);
        toggle(SECTION_TOOLS, 216, GraffStrings.MASS_DELETE_FLAG, GraffConfig.KEY_MASS_DELETE, true, GraffStrings.MASS_DELETE_INFO);
        toggle(SECTION_TOOLS, 217, GraffStrings.SELECTION_TOOLS_FLAG, GraffConfig.KEY_SELECTION_TOOLS, true, GraffStrings.SELECTION_INFO);
        toggle(SECTION_TOOLS, 218, GraffStrings.MEMBERS_FILTER_FLAG, GraffConfig.KEY_MEMBER_FILTERS, true, GraffStrings.MEMBERS_INFO);
        toggle(SECTION_TOOLS, 219, GraffStrings.NO_VIBRATION, GraffConfig.KEY_NO_VIBRATION, false, null);
        toggle(SECTION_TOOLS, 220, GraffStrings.SKIP_UNDO, GraffConfig.KEY_SKIP_UNDO, false, GraffStrings.NO_VIBRATION_INFO);
        toggle(SECTION_FORWARD, 240, GraffStrings.FWD_NO_AUTHOR, GraffConfig.KEY_FWD_NO_AUTHOR, false, null);
        toggle(SECTION_FORWARD, 241, GraffStrings.FWD_NO_CAPTION, GraffConfig.KEY_FWD_NO_CAPTION, false, GraffStrings.FWD_SPECIAL_INFO);
        toggle(SECTION_FORWARD, 242, GraffStrings.FWD_MULTI_TAP, GraffConfig.KEY_FWD_MULTI_TAP, true, GraffStrings.FWD_MULTI_INFO);
        toggle(SECTION_FORWARD, 243, GraffStrings.FWD_COMMENT_AFTER, GraffConfig.KEY_FWD_COMMENT_AFTER, false, GraffStrings.FWD_COMMENT_AFTER_INFO);
        toggle(SECTION_FORWARD, 244, GraffStrings.STORY_REPOST_NO_QUOTE, GraffConfig.KEY_STORY_REPOST_NO_QUOTE, false, GraffStrings.STORY_REPOST_INFO);
        GraffUi.register();
        GraffSecurity.register();
    }

    private GraffToolsSection() {
    }

    private static void toggle(int section, int id, String title, String key, boolean def, String info) {
        toggle(section, id, title, key, def, info, null);
    }

    /** A toggle that runs {@code after} once its value changed (to refresh the screens it affects). */
    static void toggle(int section, int id, String title, String key, boolean def, String info, Runnable after) {
        Entry e = new Entry(section, id, title, key, def, null, null);
        e.after = after;
        ENTRIES.add(e);
        if (info != null) {
            INFO[section].add(info);
        }
    }

    static void button(int section, int id, String title, Utilities.Callback<BaseFragment> onClick, Utilities.Callback0Return<String> value, String info) {
        ENTRIES.add(new Entry(section, id, title, null, false, onClick, value));
        if (info != null) {
            INFO[section].add(info);
        }
    }

    public static void fill(BaseFragment fragment, ArrayList<UItem> items) {
        fillSection(items, SECTION_TOOLS, GraffStrings.TOOLS_HEADER);
        fillSection(items, SECTION_FORWARD, GraffStrings.FORWARD_HEADER);
        fillSection(items, SECTION_LIST, GraffStrings.UI_LIST_HEADER);
        fillSection(items, SECTION_MENU, GraffStrings.UI_MENU_HEADER);
        fillSection(items, SECTION_LOOK, GraffStrings.UI_LOOK_HEADER);
        fillSection(items, SECTION_ACCOUNTS, GraffStrings.ACCOUNTS_HEADER);
        fillSection(items, SECTION_CHANNELS, GraffStrings.CHANNELS_HEADER);
        fillSection(items, SECTION_OTHER, GraffStrings.OTHER_HEADER);
    }

    private static void fillSection(ArrayList<UItem> items, int section, String header) {
        boolean any = false;
        for (Entry e : ENTRIES) {
            if (e.section != section) {
                continue;
            }
            if (!any) {
                items.add(UItem.asHeader(header));
                any = true;
            }
            if (e.key != null) {
                items.add(UItem.asCheck(e.id, e.title).setChecked(GraffConfig.getFlag(e.key, e.def)));
            } else if (e.value != null) {
                items.add(UItem.asButton(e.id, e.title, e.value.run()));
            } else {
                items.add(UItem.asButton(e.id, e.title));
            }
        }
        if (any) {
            items.add(UItem.asShadow(INFO[section].isEmpty() ? null : android.text.TextUtils.join("\n\n", INFO[section])));
        }
    }

    /** Returns true if the click was one of the tools rows. */
    public static boolean onClick(BaseFragment fragment, UItem item, View view) {
        for (Entry e : ENTRIES) {
            if (e.id != item.id) {
                continue;
            }
            if (e.key != null) {
                boolean value = !GraffConfig.getFlag(e.key, e.def);
                GraffConfig.setFlag(e.key, value);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(value);
                }
                if (e.after != null) {
                    e.after.run();
                }
            } else if (e.onClick != null) {
                e.onClick.run(fragment);
            }
            return true;
        }
        return false;
    }
}
