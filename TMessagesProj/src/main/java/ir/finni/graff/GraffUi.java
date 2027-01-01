package ir.finni.graff;

import android.view.View;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;

/**
 * Chat list and interface options (items 48-56). Settings rows are registered in GraffToolsSection
 * (ids 300-399); the hooks in upstream classes call the static checks below.
 */
public final class GraffUi {

    private GraffUi() {
    }

    static void register() {
        GraffMainMenu.register();
        GraffToolsSection.toggle(GraffToolsSection.SECTION_LIST, 300, GraffStrings.TABS_HIDE_ALL, GraffConfig.KEY_TABS_HIDE_ALL, false, null, GraffUi::refreshTabs);
        GraffToolsSection.toggle(GraffToolsSection.SECTION_LIST, 301, GraffStrings.TABS_BOTTOM, GraffConfig.KEY_TABS_BOTTOM, false, null, GraffUi::refreshTabs);
        GraffToolsSection.toggle(GraffToolsSection.SECTION_LIST, 302, GraffStrings.TABS_NO_COUNTERS, GraffConfig.KEY_TABS_NO_COUNTERS, false, GraffStrings.TABS_INFO, GraffUi::refreshTabs);
        GraffToolsSection.toggle(GraffToolsSection.SECTION_LIST, 303, GraffStrings.FAV_CHATS_FLAG, GraffConfig.KEY_FAV_CHATS, true, null, null);
        GraffToolsSection.button(GraffToolsSection.SECTION_LIST, 304, GraffStrings.FAV_CHATS, GraffFavoriteChats::show, () -> String.valueOf(GraffFavoriteChats.count(UserConfig.selectedAccount)), GraffStrings.FAV_CHATS_INFO);
        GraffToolsSection.toggle(GraffToolsSection.SECTION_LIST, 305, GraffStrings.MARK_ALL_READ_FLAG, GraffConfig.KEY_MARK_ALL_READ, true, GraffStrings.MARK_ALL_READ_INFO, null);
        GraffToolsSection.toggle(GraffToolsSection.SECTION_LIST, 306, GraffStrings.HIDE_STORIES, GraffConfig.KEY_HIDE_STORIES, false, null, null);
        GraffToolsSection.toggle(GraffToolsSection.SECTION_LIST, 307, GraffStrings.HIDE_NEWS_TAB, GraffConfig.KEY_HIDE_NEWS_TAB, false, null, () -> post(NotificationCenter.callTabsVisibleToggled));
        GraffToolsSection.toggle(GraffToolsSection.SECTION_LIST, 308, GraffStrings.HIDE_HINTS, GraffConfig.KEY_HIDE_HINTS, false, GraffStrings.HIDE_INFO, () -> post(NotificationCenter.newSuggestionsAvailable));
        GraffToolsSection.toggle(GraffToolsSection.SECTION_LIST, 309, GraffStrings.PREVIEW_MORE, GraffConfig.KEY_PREVIEW_MORE, true, GraffStrings.PREVIEW_INFO, null);
        if (GraffMonet.isSupported()) {
            GraffToolsSection.toggle(GraffToolsSection.SECTION_LOOK, 380, GraffStrings.MONET, GraffConfig.KEY_MONET, false, GraffStrings.MONET_INFO, GraffMonet::onChanged);
        } else {
            GraffToolsSection.button(GraffToolsSection.SECTION_LOOK, 380, GraffStrings.MONET, f -> org.telegram.ui.Components.BulletinFactory.of(f).createSimpleBulletin(org.telegram.messenger.R.raw.info, GraffStrings.MONET_OLD).show(), null, GraffStrings.MONET_INFO);
        }
        GraffToolsSection.button(GraffToolsSection.SECTION_LOOK, 381, GraffStrings.APP_ICON, f -> f.presentFragment(new org.telegram.ui.ThemeActivity(org.telegram.ui.ThemeActivity.THEME_TYPE_BASIC)), null, GraffStrings.APP_ICON_INFO);
        GraffToolsSection.button(GraffToolsSection.SECTION_LOOK, 382, GraffStrings.DIM_LEVEL, GraffDimOverlay::chooseLevel, GraffDimOverlay::levelName, null);
        GraffToolsSection.button(GraffToolsSection.SECTION_LOOK, 383, GraffStrings.DIM_TINT, GraffDimOverlay::chooseTint, GraffDimOverlay::tintName, GraffStrings.DIM_INFO);
    }

    /** Folder tabs: posts dialogFiltersUpdated so DialogsActivity rebuilds its tabs. */
    public static void refreshTabs() {
        post(NotificationCenter.dialogFiltersUpdated);
    }

    static void post(int id) {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) {
                NotificationCenter.getInstance(a).postNotificationName(id);
            }
        }
    }

    // --- Item 52: hide stories, the News tab, hints ---

    /** Hook in DialogsActivity.updateStoriesVisibility: no stories row in the chat list. */
    public static boolean hideStories() {
        return GraffConfig.getFlag(GraffConfig.KEY_HIDE_STORIES, false);
    }

    /** Hook in MessagesController.newsFeedAllowed: no News tab (Contacts stays in its place). */
    public static boolean hideNewsTab() {
        return GraffConfig.getFlag(GraffConfig.KEY_HIDE_NEWS_TAB, false);
    }

    /** Hook in DialogsActivity.updateDialogsHint: no suggestion banners above the chat list. */
    public static boolean hideHints() {
        return GraffConfig.getFlag(GraffConfig.KEY_HIDE_HINTS, false);
    }

    // --- Item 56: chat preview ---

    private static final String PREVIEW_ARG = "graff_chat_preview";

    /** Hook in DialogsActivity before the chat preview is created: marks its arguments. */
    public static void markPreview(android.os.Bundle args) {
        if (args != null) {
            args.putBoolean(PREVIEW_ARG, true);
        }
    }

    /** Hook in ChatActivity.onFragmentCreate: more messages are loaded at once in the preview. */
    public static int previewMessages(android.os.Bundle args, int count) {
        if (args == null || !args.getBoolean(PREVIEW_ARG, false) || !GraffConfig.getFlag(GraffConfig.KEY_PREVIEW_MORE, true)) {
            return count;
        }
        return Math.max(count, 50);
    }

    // --- Item 48: folder tabs ---

    /** Hide the "All chats" tab (only while there are other folders). */
    public static boolean hideAllChatsTab() {
        return GraffConfig.getFlag(GraffConfig.KEY_TABS_HIDE_ALL, false);
    }

    /** Folder tabs at the bottom of the chat list. */
    public static boolean tabsBottom() {
        return GraffConfig.getFlag(GraffConfig.KEY_TABS_BOTTOM, false);
    }

    /** No unread counters on the folder tabs. */
    public static boolean noTabCounters() {
        return GraffConfig.getFlag(GraffConfig.KEY_TABS_NO_COUNTERS, false);
    }

    /** Hook in DialogsActivity getTabCounter. */
    public static int tabCounter(int count) {
        return noTabCounters() ? 0 : count;
    }

    /** Translation of the tabs view when the tabs are at the bottom: right above the bottom inset. */
    public static float bottomTabsY(View tabs, int bottomInset) {
        if (!(tabs.getParent() instanceof View)) {
            return 0;
        }
        View parent = (View) tabs.getParent();
        return parent.getMeasuredHeight() - tabs.getTop() - tabs.getMeasuredHeight() - bottomInset;
    }

    /** Extra bottom padding of the chat list when the tabs are at the bottom. */
    public static int bottomTabsPadding(View tabs) {
        if (!tabsBottom() || tabs == null || tabs.getVisibility() != View.VISIBLE) {
            return 0;
        }
        return (int) (org.telegram.messenger.AndroidUtilities.dp(36 + 14) * tabs.getAlpha());
    }
}
