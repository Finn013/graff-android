package ir.finni.graff;

import android.content.Context;
import android.os.Build;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;

/**
 * Item 53 (reduced): Material You. On Android 12+ the accent colour of the current built-in theme
 * (Blue, Day, Dark Blue, Night - themes with accent colours) is replaced by the system accent
 * colour from the wallpaper (android.R.color.system_accent1_*). Custom .attheme themes without
 * accents are left as they are. Idea from exteraGram's Monet themes (GPL-3), own code.
 */
public final class GraffMonet {

    private GraffMonet() {
    }

    public static boolean isSupported() {
        return Build.VERSION.SDK_INT >= 31;
    }

    public static boolean isEnabled() {
        return isSupported() && GraffConfig.getFlag(GraffConfig.KEY_MONET, false);
    }

    /** The system accent colour for a light or a dark theme. */
    public static int systemAccent(boolean dark) {
        if (!isSupported()) {
            return 0;
        }
        try {
            Context ctx = ApplicationLoader.applicationContext;
            return ctx.getColor(dark ? android.R.color.system_accent1_300 : android.R.color.system_accent1_600);
        } catch (Throwable e) {
            return 0;
        }
    }

    /**
     * Hook in Theme.refreshThemeColors: returns a copy of the theme's accent with the system colour,
     * or the accent itself when Material You is off or the theme has no accents.
     */
    public static Theme.ThemeAccent accent(Theme.ThemeInfo theme, Theme.ThemeAccent accent) {
        if (accent == null || theme == null || !isEnabled()) {
            return accent;
        }
        int color = systemAccent(theme.isDark());
        if (color == 0) {
            return accent;
        }
        Theme.ThemeAccent monet = new Theme.ThemeAccent(accent);
        monet.accentColor = color;
        monet.accentColor2 = 0;
        monet.myMessagesAccentColor = color;
        monet.myMessagesGradientAccentColor1 = 0;
        monet.myMessagesGradientAccentColor2 = 0;
        monet.myMessagesGradientAccentColor3 = 0;
        monet.myMessagesAnimated = false;
        return monet;
    }

    /** Settings toggle: recolours the app at once. */
    static void onChanged() {
        AndroidUtilities.runOnUIThread(Theme::refreshThemeColors);
    }
}
