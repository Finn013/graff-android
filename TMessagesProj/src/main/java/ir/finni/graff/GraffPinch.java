package ir.finni.graff;

import android.app.Activity;
import android.content.SharedPreferences;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;

import java.util.WeakHashMap;

/**
 * Pinch-to-zoom in a chat changes the message text size (the same setting as Settings > Chat settings > Text size).
 * Hooked at the start of the chat list's onInterceptTouchEvent and onTouchEvent in ChatActivity.
 */
public final class GraffPinch {

    private static final int MIN_SIZE = 12;
    private static final int MAX_SIZE = 30;

    private static final WeakHashMap<View, GraffPinch> instances = new WeakHashMap<>();

    private final RecyclerView listView;
    private final ScaleGestureDetector detector;
    private boolean scaling;
    private float accumulated = 1f;
    private MotionEvent lastEvent;

    private GraffPinch(RecyclerView listView) {
        this.listView = listView;
        detector = new ScaleGestureDetector(listView.getContext(), new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(ScaleGestureDetector d) {
                scaling = true;
                accumulated = 1f;
                listView.stopScroll();
                return true;
            }

            @Override
            public boolean onScale(ScaleGestureDetector d) {
                accumulated *= d.getScaleFactor();
                if (accumulated > 1.12f) {
                    accumulated = 1f;
                    step(+1);
                } else if (accumulated < 0.89f) {
                    accumulated = 1f;
                    step(-1);
                }
                return true;
            }
        });
    }

    /** Returns true if the event belongs to a pinch and must not reach the list. */
    public static boolean onTouchEvent(RecyclerView listView, MotionEvent e) {
        if (listView == null || e == null || !GraffConfig.isPinchTextSize()) {
            return false;
        }
        GraffPinch pinch = instances.get(listView);
        if (pinch == null) {
            pinch = new GraffPinch(listView);
            instances.put(listView, pinch);
        }
        return pinch.handle(e);
    }

    private boolean handle(MotionEvent e) {
        // the same event can reach both onInterceptTouchEvent and onTouchEvent: feed the detector once
        if (lastEvent == null || lastEvent.getEventTime() != e.getEventTime() || lastEvent.getActionMasked() != e.getActionMasked() || lastEvent.getPointerCount() != e.getPointerCount()) {
            if (lastEvent != null) {
                lastEvent.recycle();
            }
            lastEvent = MotionEvent.obtain(e);
            detector.onTouchEvent(e);
        }
        int action = e.getActionMasked();
        boolean consume = scaling || e.getPointerCount() >= 2;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            scaling = false;
        }
        return consume;
    }

    private void step(int delta) {
        int size = Math.max(MIN_SIZE, Math.min(MAX_SIZE, SharedConfig.fontSize + delta));
        if (size == SharedConfig.fontSize) {
            return;
        }
        SharedConfig.fontSize = size;
        SharedConfig.fontSizeIsDefault = false;
        SharedPreferences preferences = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Activity.MODE_PRIVATE);
        preferences.edit().putInt("fons_size", size).apply();
        Theme.createCommonMessageResources();
        for (int i = 0, n = listView.getChildCount(); i < n; i++) {
            View child = listView.getChildAt(i);
            if (child instanceof ChatMessageCell) {
                child.requestLayout();
                child.invalidate();
            } else if (child instanceof ViewGroup) {
                child.requestLayout();
            }
        }
        listView.requestLayout();
    }
}
