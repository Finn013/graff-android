package ir.finni.graff;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

/**
 * Graff settings, stored in SharedPreferences "graff".
 * Every mod feature has its own flag here; the "Graff settings" screen toggles them.
 */
public final class GraffConfig {

    public static final String PREFS_NAME = "graff";

    // Ghost mode (ported from AyuGram4A, see GraffGhost). All off by default.
    private static final String KEY_GHOST_HIDE_READ = "ghost_hide_read";
    private static final String KEY_GHOST_HIDE_TYPING = "ghost_hide_typing";
    private static final String KEY_GHOST_HIDE_ONLINE = "ghost_hide_online";
    private static final String KEY_GHOST_HIDE_STORY_VIEWS = "ghost_hide_story_views";
    private static final String KEY_GHOST_ICON_MAIN = "ghost_icon_main";

    private static volatile boolean loaded;
    private static volatile boolean ghostHideRead;
    private static volatile boolean ghostHideTyping;
    private static volatile boolean ghostHideOnline;
    private static volatile boolean ghostHideStoryViews;
    private static volatile boolean ghostIconOnMain;

    private GraffConfig() {
    }

    public static SharedPreferences getPreferences() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Values are cached: the ghost filter reads them for every outgoing request. */
    private static void ensureLoaded() {
        if (loaded) {
            return;
        }
        synchronized (GraffConfig.class) {
            if (loaded) {
                return;
            }
            SharedPreferences prefs = getPreferences();
            ghostHideRead = prefs.getBoolean(KEY_GHOST_HIDE_READ, false);
            ghostHideTyping = prefs.getBoolean(KEY_GHOST_HIDE_TYPING, false);
            ghostHideOnline = prefs.getBoolean(KEY_GHOST_HIDE_ONLINE, false);
            ghostHideStoryViews = prefs.getBoolean(KEY_GHOST_HIDE_STORY_VIEWS, false);
            ghostIconOnMain = prefs.getBoolean(KEY_GHOST_ICON_MAIN, false);
            loaded = true;
        }
    }

    private static void putBoolean(String key, boolean value) {
        getPreferences().edit().putBoolean(key, value).apply();
    }

    // --- Ghost mode ---

    /** Do not send read receipts (messages stay read locally only). */
    public static boolean isGhostHideRead() {
        ensureLoaded();
        return ghostHideRead;
    }

    public static void setGhostHideRead(boolean value) {
        ensureLoaded();
        ghostHideRead = value;
        putBoolean(KEY_GHOST_HIDE_READ, value);
    }

    /** Do not send "typing..." / upload actions. */
    public static boolean isGhostHideTyping() {
        ensureLoaded();
        return ghostHideTyping;
    }

    public static void setGhostHideTyping(boolean value) {
        ensureLoaded();
        ghostHideTyping = value;
        putBoolean(KEY_GHOST_HIDE_TYPING, value);
    }

    /** Never report "online": every account.updateStatus is sent as offline. */
    public static boolean isGhostHideOnline() {
        ensureLoaded();
        return ghostHideOnline;
    }

    public static void setGhostHideOnline(boolean value) {
        ensureLoaded();
        ghostHideOnline = value;
        putBoolean(KEY_GHOST_HIDE_ONLINE, value);
    }

    /** Do not send story views. */
    public static boolean isGhostHideStoryViews() {
        ensureLoaded();
        return ghostHideStoryViews;
    }

    public static void setGhostHideStoryViews(boolean value) {
        ensureLoaded();
        ghostHideStoryViews = value;
        putBoolean(KEY_GHOST_HIDE_STORY_VIEWS, value);
    }

    /** Show the ghost button in the chat list action bar (see GraffGhostButton). */
    public static boolean isGhostIconOnMain() {
        ensureLoaded();
        return ghostIconOnMain;
    }

    public static void setGhostIconOnMain(boolean value) {
        ensureLoaded();
        ghostIconOnMain = value;
        putBoolean(KEY_GHOST_ICON_MAIN, value);
    }

    /** True if at least one ghost flag is on (for the ghost icon on the main screen). */
    public static boolean isGhostModeActive() {
        ensureLoaded();
        return ghostHideRead || ghostHideTyping || ghostHideOnline || ghostHideStoryViews;
    }

    /** Turns all four ghost flags on or off at once. */
    public static void setGhostModeAll(boolean value) {
        ensureLoaded();
        ghostHideRead = value;
        ghostHideTyping = value;
        ghostHideOnline = value;
        ghostHideStoryViews = value;
        getPreferences().edit()
                .putBoolean(KEY_GHOST_HIDE_READ, value)
                .putBoolean(KEY_GHOST_HIDE_TYPING, value)
                .putBoolean(KEY_GHOST_HIDE_ONLINE, value)
                .putBoolean(KEY_GHOST_HIDE_STORY_VIEWS, value)
                .apply();
    }
    // --- Deleted / edited messages, filters (see ir.finni.graff.messages) ---

    private static final String KEY_DELETED_MODE = "deleted_mode";
    private static final String KEY_DELETED_LABEL = "deleted_label";
    private static final String KEY_DELETED_COLOR = "deleted_color";
    private static final String KEY_EDIT_HISTORY = "edit_history";
    private static final String KEY_EDITED_COLOR = "edited_color";
    private static final String KEY_FILTERS_ENABLED = "filters_enabled";
    private static final String KEY_FILTERS_LIST = "filters_list";

    /** Default text of the deleted-message mark: "\u0443\u0434\u0430\u043b\u0435\u043d\u043e". */
    public static final String DEFAULT_DELETED_LABEL = "\u0443\u0434\u0430\u043b\u0435\u043d\u043e";

    /** 0 off, 1 all chats (default), 2 private chats and bots, 3 groups and channels (GraffDeletedMessages.MODE_*). */
    public static int getDeletedMode() {
        return getPreferences().getInt(KEY_DELETED_MODE, 1);
    }

    public static void setDeletedMode(int value) {
        getPreferences().edit().putInt(KEY_DELETED_MODE, value).apply();
    }

    public static String getDeletedLabel() {
        return getPreferences().getString(KEY_DELETED_LABEL, DEFAULT_DELETED_LABEL);
    }

    public static void setDeletedLabel(String value) {
        getPreferences().edit().putString(KEY_DELETED_LABEL, value).apply();
    }

    /** ARGB colour of the deleted mark, 0 = same colour as the time. */
    public static int getDeletedColor() {
        return getPreferences().getInt(KEY_DELETED_COLOR, 0);
    }

    public static void setDeletedColor(int value) {
        getPreferences().edit().putInt(KEY_DELETED_COLOR, value).apply();
    }

    /** Save old versions of edited messages (on by default). */
    public static boolean isEditHistoryEnabled() {
        return getPreferences().getBoolean(KEY_EDIT_HISTORY, true);
    }

    public static void setEditHistoryEnabled(boolean value) {
        putBoolean(KEY_EDIT_HISTORY, value);
    }

    /** ARGB colour of the "edited" mark, 0 = same colour as the time. */
    public static int getEditedColor() {
        return getPreferences().getInt(KEY_EDITED_COLOR, 0);
    }

    public static void setEditedColor(int value) {
        getPreferences().edit().putInt(KEY_EDITED_COLOR, value).apply();
    }

    /** Hide messages that match the filter list (off by default). */
    public static boolean isFiltersEnabled() {
        return getPreferences().getBoolean(KEY_FILTERS_ENABLED, false);
    }

    public static void setFiltersEnabled(boolean value) {
        putBoolean(KEY_FILTERS_ENABLED, value);
    }

    /** Filter list: one word/phrase per line, /pattern/ for a regular expression. */
    public static String getFiltersList() {
        return getPreferences().getString(KEY_FILTERS_LIST, "");
    }

    public static void setFiltersList(String value) {
        getPreferences().edit().putString(KEY_FILTERS_LIST, value).apply();
    }

    // --- Ads and junk ---

    private static final String KEY_HIDE_SPONSORED = "hide_sponsored";

    /** Do not load or show sponsored messages (channels, bots, video, search). On by default. */
    public static boolean isHideSponsored() {
        return getPreferences().getBoolean(KEY_HIDE_SPONSORED, true);
    }

    public static void setHideSponsored(boolean value) {
        putBoolean(KEY_HIDE_SPONSORED, value);
    }

    private static final String KEY_HIDE_PROXY_SPONSOR = "hide_proxy_sponsor";

    /** Do not show the proxy sponsor / promo chat from help.getPromoData. On by default. */
    public static boolean isHideProxySponsor() {
        return getPreferences().getBoolean(KEY_HIDE_PROXY_SPONSOR, true);
    }

    public static void setHideProxySponsor(boolean value) {
        putBoolean(KEY_HIDE_PROXY_SPONSOR, value);
    }

    private static final String KEY_HIDE_TRENDING_STICKERS = "hide_trending_stickers";

    /** Do not load or show trending (featured) sticker sets. Off by default. */
    public static boolean isHideTrendingStickers() {
        return getPreferences().getBoolean(KEY_HIDE_TRENDING_STICKERS, false);
    }

    public static void setHideTrendingStickers(boolean value) {
        putBoolean(KEY_HIDE_TRENDING_STICKERS, value);
    }

    // --- Privacy and chats ---

    private static final String KEY_BLOCK_SECRET_CHATS = "block_secret_chats";

    /** Decline every incoming secret chat request. Off by default. */
    public static boolean isBlockSecretChats() {
        return getPreferences().getBoolean(KEY_BLOCK_SECRET_CHATS, false);
    }

    public static void setBlockSecretChats(boolean value) {
        putBoolean(KEY_BLOCK_SECRET_CHATS, value);
    }

    private static final String KEY_NO_LINK_PREVIEW = "no_link_preview_default";

    /** New messages are sent without a link preview (the preview search is off in the input field). Off by default. */
    public static boolean isNoLinkPreviewByDefault() {
        return getPreferences().getBoolean(KEY_NO_LINK_PREVIEW, false);
    }

    public static void setNoLinkPreviewByDefault(boolean value) {
        putBoolean(KEY_NO_LINK_PREVIEW, value);
    }

    // --- Media ---

    private static final String KEY_LOCAL_TRANSCRIPTION = "local_transcription";

    /** Transcribe voice and round video messages on the device without Premium (see GraffTranscribe). On by default. */
    public static boolean isLocalTranscription() {
        return getPreferences().getBoolean(KEY_LOCAL_TRANSCRIPTION, true);
    }

    public static void setLocalTranscription(boolean value) {
        putBoolean(KEY_LOCAL_TRANSCRIPTION, value);
    }

    // --- Files and downloads ---

    private static final String KEY_KEEP_ORIGINAL_FILE_NAME = "keep_original_file_name";

    /** Files saved to Downloads/Music keep the name they were sent with (not the cache name). On by default. */
    public static boolean isKeepOriginalFileName() {
        return getPreferences().getBoolean(KEY_KEEP_ORIGINAL_FILE_NAME, true);
    }

    public static void setKeepOriginalFileName(boolean value) {
        putBoolean(KEY_KEEP_ORIGINAL_FILE_NAME, value);
    }

    private static final String KEY_DOWNLOAD_DIR = "download_dir";

    /** Absolute path of the folder for downloaded media; empty = upstream folder. Applied after restart. */
    public static String getDownloadDir() {
        return getPreferences().getString(KEY_DOWNLOAD_DIR, "");
    }

    public static void setDownloadDir(String value) {
        getPreferences().edit().putString(KEY_DOWNLOAD_DIR, value == null ? "" : value).apply();
    }

    private static final String KEY_SAVE_STORIES = "save_stories";

    /**
     * "Save to gallery" in the story menu without Premium. Only for stories that allow it
     * (public, no noforwards / protected content) - the same rule upstream uses for Premium. Off by default.
     */
    public static boolean isSaveStories() {
        return getPreferences().getBoolean(KEY_SAVE_STORIES, false);
    }

    public static void setSaveStories(boolean value) {
        putBoolean(KEY_SAVE_STORIES, value);
    }

    // --- Chat ---

    private static final String KEY_CHAT_MEDIA_MENU = "chat_media_menu";

    /** "All media of the chat" in the chat menu. On by default. */
    public static boolean isChatMediaMenu() {
        return getPreferences().getBoolean(KEY_CHAT_MEDIA_MENU, true);
    }

    public static void setChatMediaMenu(boolean value) {
        putBoolean(KEY_CHAT_MEDIA_MENU, value);
    }

    private static final String KEY_VOICE_ENHANCE = "voice_enhance";

    /** Phone noise suppression / echo cancelling / gain control while recording voice and round messages. Off by default. */
    public static boolean isVoiceEnhance() {
        return getPreferences().getBoolean(KEY_VOICE_ENHANCE, false);
    }

    public static void setVoiceEnhance(boolean value) {
        putBoolean(KEY_VOICE_ENHANCE, value);
    }

    private static final String KEY_VOICE_CHANGER = "voice_changer";

    /** Voice changer for voice messages, GraffVoiceChanger.OFF/LOW/HIGH/CHIPMUNK/GIANT. Off by default. */
    public static int getVoiceChanger() {
        return getPreferences().getInt(KEY_VOICE_CHANGER, 0);
    }

    public static void setVoiceChanger(int value) {
        getPreferences().edit().putInt(KEY_VOICE_CHANGER, value).apply();
    }

    private static final String KEY_BUBBLE_OUT_COLOR = "bubble_out_color";
    private static final String KEY_BUBBLE_IN_COLOR = "bubble_in_color";

    /** ARGB colour of outgoing bubbles, 0 = theme colour (default). */
    public static int getBubbleOutColor() {
        return getPreferences().getInt(KEY_BUBBLE_OUT_COLOR, 0);
    }

    public static void setBubbleOutColor(int value) {
        getPreferences().edit().putInt(KEY_BUBBLE_OUT_COLOR, value).apply();
    }

    /** ARGB colour of incoming bubbles, 0 = theme colour (default). */
    public static int getBubbleInColor() {
        return getPreferences().getInt(KEY_BUBBLE_IN_COLOR, 0);
    }

    public static void setBubbleInColor(int value) {
        getPreferences().edit().putInt(KEY_BUBBLE_IN_COLOR, value).apply();
    }

    private static final String KEY_COLLAPSE_LONG = "collapse_long_messages";

    /** Show long text messages cut with "Show in full". Off by default. */
    public static boolean isCollapseLongMessages() {
        return getPreferences().getBoolean(KEY_COLLAPSE_LONG, false);
    }

    public static void setCollapseLongMessages(boolean value) {
        putBoolean(KEY_COLLAPSE_LONG, value);
    }

    private static final String KEY_PINCH_TEXT_SIZE = "pinch_text_size";

    /** Pinch in a chat to change the message text size. Off by default. */
    public static boolean isPinchTextSize() {
        return getPreferences().getBoolean(KEY_PINCH_TEXT_SIZE, false);
    }

    public static void setPinchTextSize(boolean value) {
        putBoolean(KEY_PINCH_TEXT_SIZE, value);
    }

    private static final String KEY_DOWNLOAD_BOOST = "download_boost";

    /** Bigger parts (1 MiB) and more parallel requests (12) when downloading files. Off by default. */
    public static boolean isDownloadBoost() {
        return getPreferences().getBoolean(KEY_DOWNLOAD_BOOST, false);
    }

    public static void setDownloadBoost(boolean value) {
        putBoolean(KEY_DOWNLOAD_BOOST, value);
    }

    // --- Message tools and forwarding (items 30-47, see GraffToolsSection) ---

    /** Generic boolean flag of the tools sections (key, default). */
    public static boolean getFlag(String key, boolean def) {
        return getPreferences().getBoolean(key, def);
    }

    public static void setFlag(String key, boolean value) {
        putBoolean(key, value);
    }

    public static String getString(String key, String def) {
        return getPreferences().getString(key, def);
    }

    public static void setString(String key, String value) {
        getPreferences().edit().putString(key, value == null ? "" : value).apply();
    }

    public static final String KEY_RECENT_CHATS = "recent_chats_panel";
    public static final String KEY_FAVORITES = "favorite_messages_enabled";
    public static final String KEY_CHAT_NOTES = "chat_notes_enabled";
    public static final String KEY_EXTRACT = "extract_enabled";
    public static final String KEY_IDS = "ids_enabled";
    public static final String KEY_INPUT_UNDO = "input_undo_enabled";
    public static final String KEY_QUICK_REPLY = "quick_reply_enabled";
    public static final String KEY_REPEAT = "repeat_enabled";
    public static final String KEY_DETAILS = "details_enabled";
    public static final String KEY_TRANSLATE = "translate_google_enabled";
    public static final String KEY_TRANSLATE_TO = "translate_to";
    public static final String KEY_TRANSLATE_OUT = "translate_out";
    public static final String KEY_REPLACER = "text_replacer_enabled";
    public static final String KEY_REPLACER_LIST = "text_replacer_list";
    public static final String KEY_MASS_DELETE = "mass_delete_enabled";
    public static final String KEY_SELECTION_TOOLS = "selection_tools_enabled";
    public static final String KEY_MEMBER_FILTERS = "member_filters_enabled";
    public static final String KEY_NO_VIBRATION = "no_vibration";
    public static final String KEY_SKIP_UNDO = "skip_undo_delete";
    public static final String KEY_FWD_NO_AUTHOR = "forward_no_author";
    public static final String KEY_FWD_NO_CAPTION = "forward_no_caption";
    public static final String KEY_FWD_MULTI_TAP = "forward_multi_tap";
    public static final String KEY_FWD_COMMENT_AFTER = "forward_comment_after";
    public static final String KEY_STORY_REPOST_NO_QUOTE = "story_repost_no_quote";

    // --- Chat list and interface (items 48-56, see GraffUi / GraffToolsSection) ---
    public static final String KEY_TABS_HIDE_ALL = "tabs_hide_all_chats";
    public static final String KEY_TABS_BOTTOM = "tabs_bottom";
    public static final String KEY_TABS_NO_COUNTERS = "tabs_no_counters";
    public static final String KEY_FAV_CHATS = "favorite_chats_enabled";
    public static final String KEY_MARK_ALL_READ = "mark_all_read_enabled";
    public static final String KEY_HIDE_STORIES = "hide_stories_in_list";
    public static final String KEY_HIDE_NEWS_TAB = "hide_news_tab";
    public static final String KEY_HIDE_HINTS = "hide_chat_list_hints";
    public static final String KEY_MONET = "material_you";
    public static final String KEY_DIM_LEVEL = "dim_overlay_level";
    public static final String KEY_DIM_TINT = "dim_overlay_tint";
    public static final String KEY_PREVIEW_MORE = "chat_preview_more_messages";

    // --- Accounts, channels, other (items 57-71, see GraffSecurity / GraffToolsSection) ---
    public static final String KEY_HIDDEN_CHATS_MENU = "hidden_chats_menu";
    public static final String KEY_CHAT_LOCK_MENU = "chat_lock_menu";

    /** "Recent chats" in the chat menu: a strip of recently opened chats (on by default). */
    public static boolean isRecentChatsPanel() {
        return getFlag(KEY_RECENT_CHATS, true);
    }
}
