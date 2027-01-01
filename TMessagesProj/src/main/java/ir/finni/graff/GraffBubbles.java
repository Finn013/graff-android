package ir.finni.graff;

import androidx.core.graphics.ColorUtils;

/** Colored messages: own bubble colours for outgoing and incoming messages on top of the theme (MessageDrawable). */
public final class GraffBubbles {

    /** Palette (0 = theme colour). Muted tones so theme text stays readable on light and dark themes. */
    public static final int[] COLORS = {0, 0xFF3E7BD6, 0xFF2E9E6A, 0xFF8A5CC7, 0xFFD2693C, 0xFFC94A74, 0xFF3AA3A8, 0xFF6B7683};

    private static volatile int outColor = Integer.MIN_VALUE;
    private static volatile int inColor = Integer.MIN_VALUE;

    private GraffBubbles() {
    }

    private static void ensure() {
        if (outColor == Integer.MIN_VALUE) {
            outColor = GraffConfig.getBubbleOutColor();
            inColor = GraffConfig.getBubbleInColor();
        }
    }

    /** Called from the settings after a change. */
    public static void invalidate() {
        outColor = Integer.MIN_VALUE;
        inColor = Integer.MIN_VALUE;
    }

    public static boolean has(boolean out) {
        ensure();
        return (out ? outColor : inColor) != 0;
    }

    /** Bubble colour: the chosen one, a bit darker when the message is selected. */
    public static int color(boolean out, boolean selected) {
        ensure();
        int c = out ? outColor : inColor;
        return selected ? ColorUtils.blendARGB(c, 0xFF000000, 0.15f) : c;
    }
}
