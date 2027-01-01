package ir.finni.graff;

import android.app.Activity;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

/**
 * Item 55: brightness / colour filter. A view that does not take touches is laid over the whole
 * app window (Graff's own screens only, not the system UI and not other apps): a dark layer to dim
 * below the minimum screen brightness and optionally a warm (night light) tint.
 */
public final class GraffDimOverlay {

    private static final String TAG = "graff_dim_overlay";
    /** Dim levels in percent of black. */
    private static final int[] LEVELS = {0, 10, 20, 30, 40, 50, 60, 70};
    /** Tints: none, warm, red, green, blue. */
    private static final int[] TINTS = {0, 0xFFFF9800, 0xFFFF0000, 0xFF4CAF50, 0xFF2196F3};

    private GraffDimOverlay() {
    }

    public static int level() {
        try {
            return Integer.parseInt(GraffConfig.getString(GraffConfig.KEY_DIM_LEVEL, "0"));
        } catch (Exception e) {
            return 0;
        }
    }

    public static int tint() {
        try {
            return Integer.parseInt(GraffConfig.getString(GraffConfig.KEY_DIM_TINT, "0"));
        } catch (Exception e) {
            return 0;
        }
    }

    /** The overlay colour: black at the dim level, blended with 18% of the tint. */
    static int color() {
        int dim = Math.max(0, Math.min(80, level()));
        int t = tint();
        int tintColor = t > 0 && t < TINTS.length ? TINTS[t] : 0;
        if (dim == 0 && tintColor == 0) {
            return 0;
        }
        float a = dim / 100f;
        int r = 0, g = 0, b = 0;
        float alpha = a;
        if (tintColor != 0) {
            float ta = 0.18f;
            // colour of (black at a) composed with (tint at ta): premultiplied mix
            float outA = ta + a * (1 - ta);
            r = (int) (Color.red(tintColor) * ta / outA);
            g = (int) (Color.green(tintColor) * ta / outA);
            b = (int) (Color.blue(tintColor) * ta / outA);
            alpha = outA;
        }
        return Color.argb((int) (alpha * 255), r, g, b);
    }

    /** Hook in LaunchActivity.onResume: adds, updates or removes the overlay. */
    public static void apply(Activity activity) {
        if (activity == null || activity.getWindow() == null) {
            return;
        }
        View decor = activity.getWindow().getDecorView();
        if (!(decor instanceof ViewGroup)) {
            return;
        }
        ViewGroup group = (ViewGroup) decor;
        View overlay = group.findViewWithTag(TAG);
        int color = color();
        if (color == 0) {
            if (overlay != null) {
                group.removeView(overlay);
            }
            return;
        }
        if (overlay == null) {
            overlay = new View(activity);
            overlay.setTag(TAG);
            overlay.setClickable(false);
            overlay.setFocusable(false);
            overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            group.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        overlay.setBackgroundColor(color);
        overlay.bringToFront();
    }

    public static String levelName() {
        int l = level();
        return l == 0 ? GraffStrings.DIM_OFF : l + "%";
    }

    public static String tintName() {
        int t = tint();
        String[] names = GraffStrings.DIM_TINTS.split("\\|");
        return t >= 0 && t < names.length ? names[t] : names[0];
    }

    static void chooseLevel(BaseFragment fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        CharSequence[] items = new CharSequence[LEVELS.length];
        for (int i = 0; i < LEVELS.length; i++) {
            items[i] = LEVELS[i] == 0 ? GraffStrings.DIM_OFF : LEVELS[i] + "%";
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.DIM_LEVEL);
        builder.setItems(items, (d, which) -> {
            GraffConfig.setString(GraffConfig.KEY_DIM_LEVEL, String.valueOf(LEVELS[which]));
            apply(activity);
            refresh(fragment);
        });
        fragment.showDialog(builder.create());
    }

    static void chooseTint(BaseFragment fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        String[] names = GraffStrings.DIM_TINTS.split("\\|");
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(GraffStrings.DIM_TINT);
        builder.setItems(names, (d, which) -> {
            GraffConfig.setString(GraffConfig.KEY_DIM_TINT, String.valueOf(which));
            apply(activity);
            refresh(fragment);
        });
        fragment.showDialog(builder.create());
    }

    private static void refresh(BaseFragment fragment) {
        if (fragment instanceof GraffSettingsActivity) {
            ((GraffSettingsActivity) fragment).graffRefresh();
        }
    }
}
