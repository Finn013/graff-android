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
}
