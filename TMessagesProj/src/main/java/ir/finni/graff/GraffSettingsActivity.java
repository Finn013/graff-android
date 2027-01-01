package ir.finni.graff;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;
import org.telegram.ui.LanguageSelectActivity;

import java.util.ArrayList;

/** "Graff settings": the mod menu. Opened from the Graff row in Settings. */
public class GraffSettingsActivity extends BaseFragment {

    private static final int ID_LANGUAGE = 1;
    private static final int ID_GHOST_READ = 10;
    private static final int ID_GHOST_TYPING = 11;
    private static final int ID_GHOST_ONLINE = 12;
    private static final int ID_GHOST_STORY_VIEWS = 13;
    private static final int ID_GHOST_ICON = 14;

    private UniversalRecyclerView listView;
    private HeaderView headerView;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(GraffStrings.SETTINGS_TITLE);
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout contentView = new FrameLayout(context);

        headerView = new HeaderView(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.adapter.setApplyBackground(false);
        listView.setSectionsDrawBackground(true);
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        return fragmentView = contentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (headerView != null) {
            headerView.updateColors();
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asCustom(headerView));
        items.add(UItem.asButton(ID_LANGUAGE, R.drawable.msg2_language, GraffStrings.LANGUAGE, LocaleController.getCurrentLanguageName()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(GraffStrings.GHOST_HEADER));
        items.add(UItem.asCheck(ID_GHOST_READ, GraffStrings.GHOST_HIDE_READ).setChecked(GraffConfig.isGhostHideRead()));
        items.add(UItem.asCheck(ID_GHOST_TYPING, GraffStrings.GHOST_HIDE_TYPING).setChecked(GraffConfig.isGhostHideTyping()));
        items.add(UItem.asCheck(ID_GHOST_ONLINE, GraffStrings.GHOST_HIDE_ONLINE).setChecked(GraffConfig.isGhostHideOnline()));
        items.add(UItem.asCheck(ID_GHOST_STORY_VIEWS, GraffStrings.GHOST_HIDE_STORY_VIEWS).setChecked(GraffConfig.isGhostHideStoryViews()));
        items.add(UItem.asCheck(ID_GHOST_ICON, GraffStrings.GHOST_ICON_MAIN).setChecked(GraffConfig.isGhostIconOnMain()));
        items.add(UItem.asShadow(GraffStrings.GHOST_INFO));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_LANGUAGE) {
            presentFragment(new LanguageSelectActivity());
            return;
        }
        boolean value;
        switch (item.id) {
            case ID_GHOST_READ:
                value = !GraffConfig.isGhostHideRead();
                GraffConfig.setGhostHideRead(value);
                break;
            case ID_GHOST_TYPING:
                value = !GraffConfig.isGhostHideTyping();
                GraffConfig.setGhostHideTyping(value);
                break;
            case ID_GHOST_ONLINE:
                value = !GraffConfig.isGhostHideOnline();
                GraffConfig.setGhostHideOnline(value);
                break;
            case ID_GHOST_STORY_VIEWS:
                value = !GraffConfig.isGhostHideStoryViews();
                GraffConfig.setGhostHideStoryViews(value);
                break;
            case ID_GHOST_ICON:
                value = !GraffConfig.isGhostIconOnMain();
                GraffConfig.setGhostIconOnMain(value);
                break;
            default:
                return;
        }
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(value);
        }
        GraffGhostButton.updateAll();
        listView.adapter.update(true);
    }

    /** Same day/night switch as the one in Telegram's Theme settings. */
    private void switchDayNight(View anchor) {
        SharedPreferences preferences = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
        String dayThemeName = preferences.getString("lastDayTheme", "Blue");
        if (Theme.getTheme(dayThemeName) == null || Theme.getTheme(dayThemeName).isDark()) {
            dayThemeName = "Blue";
        }
        String nightThemeName = preferences.getString("lastDarkTheme", "Dark Blue");
        if (Theme.getTheme(nightThemeName) == null || !Theme.getTheme(nightThemeName).isDark()) {
            nightThemeName = "Dark Blue";
        }
        Theme.ThemeInfo themeInfo = Theme.getActiveTheme();
        if (dayThemeName.equals(nightThemeName)) {
            if (themeInfo.isDark() || dayThemeName.equals("Dark Blue") || dayThemeName.equals("Night")) {
                dayThemeName = "Blue";
            } else {
                nightThemeName = "Dark Blue";
            }
        }
        boolean toDark;
        if (toDark = dayThemeName.equals(themeInfo.getKey())) {
            themeInfo = Theme.getTheme(nightThemeName);
        } else {
            themeInfo = Theme.getTheme(dayThemeName);
        }
        int[] pos = new int[2];
        anchor.getLocationInWindow(pos);
        pos[0] += anchor.getMeasuredWidth() / 2;
        pos[1] += anchor.getMeasuredHeight() / 2;
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, themeInfo, false, pos, -1, toDark, anchor);
        Theme.turnOffAutoNight(this);
        AndroidUtilities.runOnUIThread(() -> {
            if (headerView != null) {
                headerView.updateColors();
            }
        }, 400);
    }

    /** Top block: raccoon icon, "Graff", "Modified by Nott", day/night button. */
    private class HeaderView extends LinearLayout {

        private final TextView titleView;
        private final TextView subtitleView;
        private final ImageView themeButton;
        private int lastTitleColor;

        HeaderView(Context context) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(16), dp(14), dp(8), dp(14));

            addView(new RaccoonView(context), LayoutHelper.createLinear(64, 64));

            LinearLayout texts = new LinearLayout(context);
            texts.setOrientation(VERTICAL);
            titleView = new TextView(context);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
            titleView.setTypeface(AndroidUtilities.bold());
            titleView.setSingleLine(true);
            titleView.setEllipsize(TextUtils.TruncateAt.END);
            titleView.setText(GraffStrings.HEADER_TITLE);
            texts.addView(titleView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            subtitleView = new TextView(context);
            subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            subtitleView.setSingleLine(true);
            subtitleView.setEllipsize(TextUtils.TruncateAt.END);
            subtitleView.setText(GraffStrings.HEADER_SUBTITLE);
            texts.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));
            addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 14, 0, 8, 0));

            themeButton = new ImageView(context);
            themeButton.setScaleType(ImageView.ScaleType.CENTER);
            themeButton.setContentDescription(GraffStrings.THEME_BUTTON);
            themeButton.setOnClickListener(v -> switchDayNight(v));
            addView(themeButton, LayoutHelper.createLinear(48, 48));

            updateColors();
        }

        void updateColors() {
            int titleColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, getResourceProvider());
            lastTitleColor = titleColor;
            titleView.setTextColor(titleColor);
            subtitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, getResourceProvider()));
            themeButton.setImageResource(Theme.isCurrentThemeDark() ? R.drawable.menu_day_mode_24 : R.drawable.menu_night_mode_24);
            themeButton.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon, getResourceProvider()), PorterDuff.Mode.SRC_IN));
            themeButton.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector, getResourceProvider()), 1));
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            if (lastTitleColor != Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, getResourceProvider())) {
                updateColors();
            }
            super.dispatchDraw(canvas);
        }
    }

    /** Graff launcher icon (graff_fg over graff_bg) in a circle with a green ring; a "G" if the icons are missing. */
    private static class RaccoonView extends View {

        private static final int RING_COLOR = 0xFF4CAF50;

        private Bitmap bg;
        private Bitmap fg;
        private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint letterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF rect = new RectF();

        RaccoonView(Context context) {
            super(context);
            bg = loadMipmap(context, "graff_bg");
            fg = loadMipmap(context, "graff_fg");
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(dp(2.5f));
            ringPaint.setColor(RING_COLOR);
            fillPaint.setColor(RING_COLOR);
            letterPaint.setColor(0xFFFFFFFF);
            letterPaint.setTextAlign(Paint.Align.CENTER);
            letterPaint.setTypeface(AndroidUtilities.bold());
        }

        private static Bitmap loadMipmap(Context context, String name) {
            try {
                Resources res = context.getResources();
                String[] packages = {context.getPackageName(), "org.telegram.messenger", "org.telegram.messenger.web"};
                for (String pkg : packages) {
                    int id = res.getIdentifier(name, "mipmap", pkg);
                    if (id != 0) {
                        Bitmap bitmap = BitmapFactory.decodeResource(res, id);
                        if (bitmap != null) {
                            return bitmap;
                        }
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
            return null;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float size = Math.min(w, h);
            float cx = w / 2f;
            float cy = h / 2f;
            float ring = ringPaint.getStrokeWidth();
            float radius = size / 2f - ring / 2f;
            float inner = radius - ring / 2f;

            if (fg != null) {
                canvas.save();
                clip.rewind();
                clip.addCircle(cx, cy, inner, Path.Direction.CW);
                canvas.clipPath(clip);
                // adaptive icon layers are 108dp with a 72dp visible area: scale by 1.5
                float half = inner * 1.5f;
                rect.set(cx - half, cy - half, cx + half, cy + half);
                if (bg != null) {
                    canvas.drawBitmap(bg, null, rect, bitmapPaint);
                } else {
                    canvas.drawCircle(cx, cy, inner, fillPaint);
                }
                canvas.drawBitmap(fg, null, rect, bitmapPaint);
                canvas.restore();
            } else {
                canvas.drawCircle(cx, cy, inner, fillPaint);
                letterPaint.setTextSize(inner * 1.1f);
                float baseline = cy - (letterPaint.descent() + letterPaint.ascent()) / 2f;
                canvas.drawText("G", cx, baseline, letterPaint);
            }
            canvas.drawCircle(cx, cy, radius, ringPaint);
        }
    }
}
