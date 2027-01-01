package ir.finni.graff;

import android.app.Activity;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.util.WeakHashMap;

/**
 * Item 43: "No vibration" and "No 5-second Undo when deleting".
 * Vibration: Telegram's helpers (AndroidUtilities.vibrate*, bot web view vibration) are silenced, and
 * haptic feedback is turned off on the views of the main window (most calls respect the view setting).
 * A few calls that ignore the view setting may still vibrate. Idea from Nagram (GPL-3); code written for Graff.
 */
public final class GraffNoVibration {

    private static final WeakHashMap<Activity, Boolean> INSTALLED = new WeakHashMap<>();
    private static long lastWalk;
    private static boolean walkPosted;

    private GraffNoVibration() {
    }

    public static boolean isOn() {
        return GraffConfig.getFlag(GraffConfig.KEY_NO_VIBRATION, false);
    }

    public static boolean isSkipUndo() {
        return GraffConfig.getFlag(GraffConfig.KEY_SKIP_UNDO, false);
    }

    /** Hook at the end of UndoView.showWithAction: clear/delete is applied at once, without "Undo". */
    public static boolean skipUndo(int action) {
        if (!isSkipUndo()) {
            return false;
        }
        // UndoView.ACTION_CLEAR, ACTION_DELETE, ACTION_CLEAR_FEW, ACTION_DELETE_FEW, ACTION_CLEAR_DATES
        return action == 0 || action == 1 || action == 26 || action == 27 || action == 81;
    }

    /** Hook in LaunchActivity.onResume. */
    public static void install(Activity activity) {
        if (activity == null || activity.getWindow() == null || INSTALLED.containsKey(activity)) {
            return;
        }
        INSTALLED.put(activity, Boolean.TRUE);
        View decor = activity.getWindow().getDecorView();
        decor.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (!isOn() || walkPosted) {
                    return;
                }
                long delay = Math.max(0, 400 - (SystemClock.elapsedRealtime() - lastWalk));
                walkPosted = true;
                decor.postDelayed(() -> {
                    walkPosted = false;
                    lastWalk = SystemClock.elapsedRealtime();
                    if (isOn()) {
                        disable(decor);
                    }
                }, delay);
            }
        });
    }

    private static void disable(View view) {
        if (view.isHapticFeedbackEnabled()) {
            view.setHapticFeedbackEnabled(false);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0, n = group.getChildCount(); i < n; i++) {
                disable(group.getChildAt(i));
            }
        }
    }
}
