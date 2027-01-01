package ir.finni.graff;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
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
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;
import org.telegram.ui.Dictation.SpeechSettingsActivity;
import org.telegram.ui.LanguageSelectActivity;

import java.util.ArrayList;

import ir.finni.graff.messages.GraffDeletedMessages;
import ir.finni.graff.messages.GraffMessagesDb;
import ir.finni.graff.messages.GraffMessageFilters;

/** "Graff settings": the mod menu. Opened from the Graff row in Settings. */
public class GraffSettingsActivity extends BaseFragment {

    private static final int ID_LANGUAGE = 1;
    private static final int ID_GHOST_READ = 10;
    private static final int ID_GHOST_TYPING = 11;
    private static final int ID_GHOST_ONLINE = 12;
    private static final int ID_GHOST_STORY_VIEWS = 13;
    private static final int ID_GHOST_ICON = 14;
    private static final int ID_DELETED_MODE = 20;
    private static final int ID_DELETED_LABEL = 21;
    private static final int ID_DELETED_COLOR = 22;
    private static final int ID_DELETED_CLEAR = 23;
    private static final int ID_EDIT_HISTORY = 30;
    private static final int ID_EDITED_COLOR = 31;
    private static final int ID_EDITS_CLEAR = 32;
    private static final int ID_FILTERS_ENABLED = 40;
    private static final int ID_FILTERS_LIST = 41;
    private static final int ID_HIDE_SPONSORED = 50;
    private static final int ID_HIDE_PROXY_SPONSOR = 51;
    private static final int ID_HIDE_TRENDING_STICKERS = 52;
    private static final int ID_BLOCK_SECRET_CHATS = 60;
    private static final int ID_NO_LINK_PREVIEW = 61;
    private static final int ID_LOCAL_TRANSCRIPTION = 70;
    private static final int ID_SPEECH_LANGUAGES = 71;
    private static final int ID_DOWNLOAD_BOOST = 72;
    private static final int ID_KEEP_ORIGINAL_FILE_NAME = 80;
    private static final int ID_DOWNLOAD_DIR = 81;
    private static final int ID_SAVE_STORIES = 82;
    private static final int ID_DOWNLOAD_MANAGER = 83;
    private static final int ID_OPEN_APP_FOLDER = 84;
    private static final int ID_CHAT_MEDIA_MENU = 90;
    private static final int ID_AUTO_DELETE = 91;
    private static final int ID_BUBBLE_OUT = 92;
    private static final int ID_BUBBLE_IN = 93;
    private static final int ID_COLLAPSE_LONG = 94;
    private static final int ID_PINCH_TEXT_SIZE = 95;
    private static final int ID_VOICE_ENHANCE = 100;
    private static final int ID_VOICE_RECORDER_SETTINGS = 101;
    private static final int ID_VOICE_CHANGER = 102;
    private static final String[] VOICE_CHANGER_NAMES = {GraffStrings.VOICE_CHANGER_OFF, GraffStrings.VOICE_CHANGER_LOW, GraffStrings.VOICE_CHANGER_HIGH, GraffStrings.VOICE_CHANGER_CHIPMUNK, GraffStrings.VOICE_CHANGER_GIANT};

    private static final int[] COLOR_VALUES = {0, 0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5, 0xFF8E24AA, 0xFF9E9E9E};
    private static final String[] COLOR_NAMES = {GraffStrings.COLOR_DEFAULT, GraffStrings.COLOR_RED, GraffStrings.COLOR_ORANGE, GraffStrings.COLOR_YELLOW, GraffStrings.COLOR_GREEN, GraffStrings.COLOR_BLUE, GraffStrings.COLOR_PURPLE, GraffStrings.COLOR_GRAY};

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

        items.add(UItem.asHeader(GraffStrings.ADS_HEADER));
        items.add(UItem.asCheck(ID_HIDE_SPONSORED, GraffStrings.HIDE_SPONSORED).setChecked(GraffConfig.isHideSponsored()));
        items.add(UItem.asCheck(ID_HIDE_PROXY_SPONSOR, GraffStrings.HIDE_PROXY_SPONSOR).setChecked(GraffConfig.isHideProxySponsor()));
        items.add(UItem.asCheck(ID_HIDE_TRENDING_STICKERS, GraffStrings.HIDE_TRENDING_STICKERS).setChecked(GraffConfig.isHideTrendingStickers()));
        items.add(UItem.asShadow(GraffStrings.ADS_INFO));

        items.add(UItem.asHeader(GraffStrings.CHATS_HEADER));
        items.add(UItem.asCheck(ID_BLOCK_SECRET_CHATS, GraffStrings.BLOCK_SECRET_CHATS).setChecked(GraffConfig.isBlockSecretChats()));
        items.add(UItem.asCheck(ID_NO_LINK_PREVIEW, GraffStrings.NO_LINK_PREVIEW).setChecked(GraffConfig.isNoLinkPreviewByDefault()));
        items.add(UItem.asShadow(GraffStrings.CHATS_INFO));

        items.add(UItem.asHeader(GraffStrings.MEDIA_HEADER));
        items.add(UItem.asCheck(ID_LOCAL_TRANSCRIPTION, GraffStrings.LOCAL_TRANSCRIPTION).setChecked(GraffConfig.isLocalTranscription()));
        if (GraffConfig.isLocalTranscription()) {
            items.add(UItem.asButton(ID_SPEECH_LANGUAGES, GraffStrings.SPEECH_LANGUAGES));
        }
        items.add(UItem.asCheck(ID_DOWNLOAD_BOOST, GraffStrings.DOWNLOAD_BOOST).setChecked(GraffConfig.isDownloadBoost()));
        items.add(UItem.asShadow(GraffStrings.MEDIA_INFO));

        items.add(UItem.asHeader(GraffStrings.VOICE_HEADER));
        items.add(UItem.asCheck(ID_VOICE_ENHANCE, GraffStrings.VOICE_ENHANCE).setChecked(GraffConfig.isVoiceEnhance()));
        items.add(UItem.asButton(ID_VOICE_RECORDER_SETTINGS, GraffStrings.VOICE_RECORDER_SETTINGS));
        int voiceChanger = GraffConfig.getVoiceChanger();
        items.add(UItem.asButton(ID_VOICE_CHANGER, GraffStrings.VOICE_CHANGER, voiceChanger >= 0 && voiceChanger < VOICE_CHANGER_NAMES.length ? VOICE_CHANGER_NAMES[voiceChanger] : VOICE_CHANGER_NAMES[0]));
        items.add(UItem.asShadow(GraffStrings.VOICE_INFO + "\n\n" + GraffStrings.VOICE_CHANGER_INFO));

        items.add(UItem.asHeader(GraffStrings.FILES_HEADER));
        items.add(UItem.asButton(ID_DOWNLOAD_MANAGER, R.drawable.msg_download, GraffStrings.DOWNLOAD_MANAGER));
        items.add(UItem.asCheck(ID_KEEP_ORIGINAL_FILE_NAME, GraffStrings.KEEP_ORIGINAL_FILE_NAME).setChecked(GraffConfig.isKeepOriginalFileName()));
        items.add(UItem.asButton(ID_DOWNLOAD_DIR, GraffStrings.DOWNLOAD_DIR, downloadDirName()));
        items.add(UItem.asButton(ID_OPEN_APP_FOLDER, R.drawable.msg_folders, GraffStrings.OPEN_APP_FOLDER));
        items.add(UItem.asCheck(ID_SAVE_STORIES, GraffStrings.SAVE_STORIES).setChecked(GraffConfig.isSaveStories()));
        items.add(UItem.asShadow(GraffStrings.FILES_INFO + "\n\n" + GraffStrings.DOWNLOAD_DIR_INFO + "\n\n" + GraffStrings.OPEN_APP_FOLDER_INFO + "\n\n" + GraffStrings.SAVE_STORIES_INFO));

        items.add(UItem.asHeader(GraffStrings.CHAT_HEADER));
        items.add(UItem.asCheck(ID_CHAT_MEDIA_MENU, GraffStrings.CHAT_MEDIA_MENU).setChecked(GraffConfig.isChatMediaMenu()));
        items.add(UItem.asButton(ID_AUTO_DELETE, GraffStrings.AUTO_DELETE, autoDeleteName(GraffAutoDelete.current(currentAccount))));
        items.add(UItem.asCheck(ID_COLLAPSE_LONG, GraffStrings.COLLAPSE_LONG).setChecked(GraffConfig.isCollapseLongMessages()));
        items.add(UItem.asCheck(ID_PINCH_TEXT_SIZE, GraffStrings.PINCH_TEXT_SIZE).setChecked(GraffConfig.isPinchTextSize()));
        items.add(UItem.asButton(ID_BUBBLE_OUT, GraffStrings.BUBBLE_OUT_COLOR, bubbleColorName(GraffConfig.getBubbleOutColor())));
        items.add(UItem.asButton(ID_BUBBLE_IN, GraffStrings.BUBBLE_IN_COLOR, bubbleColorName(GraffConfig.getBubbleInColor())));
        items.add(UItem.asShadow(chatInfo()));

        GraffToolsSection.fill(this, items);

        items.add(UItem.asHeader(GraffStrings.DELETED_HEADER));
        items.add(UItem.asButton(ID_DELETED_MODE, GraffStrings.DELETED_MODE, deletedModeName(GraffConfig.getDeletedMode())));
        items.add(UItem.asButton(ID_DELETED_LABEL, GraffStrings.DELETED_LABEL, GraffConfig.getDeletedLabel()));
        items.add(UItem.asButton(ID_DELETED_COLOR, GraffStrings.DELETED_COLOR, colorName(GraffConfig.getDeletedColor())));
        items.add(UItem.asButton(ID_DELETED_CLEAR, GraffStrings.DELETED_CLEAR).red());
        items.add(UItem.asShadow(GraffStrings.DELETED_INFO));
        items.add(UItem.asHeader(GraffStrings.EDITED_HEADER));
        items.add(UItem.asCheck(ID_EDIT_HISTORY, GraffStrings.EDIT_HISTORY).setChecked(GraffConfig.isEditHistoryEnabled()));
        items.add(UItem.asButton(ID_EDITED_COLOR, GraffStrings.EDITED_COLOR, colorName(GraffConfig.getEditedColor())));
        items.add(UItem.asButton(ID_EDITS_CLEAR, GraffStrings.EDITS_CLEAR).red());
        items.add(UItem.asShadow(GraffStrings.EDITED_INFO));
        items.add(UItem.asHeader(GraffStrings.FILTERS_HEADER));
        items.add(UItem.asCheck(ID_FILTERS_ENABLED, GraffStrings.FILTERS_ENABLED).setChecked(GraffConfig.isFiltersEnabled()));
        items.add(UItem.asButton(ID_FILTERS_LIST, GraffStrings.FILTERS_LIST, GraffMessageFilters.getCount() + GraffStrings.COUNT_SUFFIX));
        items.add(UItem.asShadow(GraffStrings.FILTERS_INFO));
    }

    private static String deletedModeName(int mode) {
        switch (mode) {
            case GraffDeletedMessages.MODE_ALL:
                return GraffStrings.DELETED_MODE_ALL;
            case GraffDeletedMessages.MODE_PRIVATE:
                return GraffStrings.DELETED_MODE_PRIVATE;
            case GraffDeletedMessages.MODE_GROUPS:
                return GraffStrings.DELETED_MODE_GROUPS;
            default:
                return GraffStrings.DELETED_MODE_OFF;
        }
    }

    private static String colorName(int color) {
        for (int i = 0; i < COLOR_VALUES.length; i++) {
            if (COLOR_VALUES[i] == color) {
                return COLOR_NAMES[i];
            }
        }
        return String.format("#%06X", color & 0xFFFFFF);
    }

    private void refreshList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void showDeletedModeDialog() {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] names = {GraffStrings.DELETED_MODE_OFF, GraffStrings.DELETED_MODE_ALL, GraffStrings.DELETED_MODE_PRIVATE, GraffStrings.DELETED_MODE_GROUPS};
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(GraffStrings.DELETED_MODE);
        builder.setItems(names, (dialog, which) -> {
            GraffConfig.setDeletedMode(which);
            refreshList();
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        showDialog(builder.create());
    }

    private interface ColorCallback {
        void onColor(int color);
    }

    private void showColorDialog(String title, ColorCallback callback) {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] names = new CharSequence[COLOR_NAMES.length];
        for (int i = 0; i < COLOR_NAMES.length; i++) {
            if (COLOR_VALUES[i] == 0) {
                names[i] = COLOR_NAMES[i];
            } else {
                android.text.SpannableStringBuilder builder = new android.text.SpannableStringBuilder("\u25cf  " + COLOR_NAMES[i]);
                builder.setSpan(new android.text.style.ForegroundColorSpan(COLOR_VALUES[i]), 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                names[i] = builder;
            }
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(title);
        builder.setItems(names, (dialog, which) -> {
            callback.onColor(COLOR_VALUES[which]);
            refreshList();
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        showDialog(builder.create());
    }

    private interface TextCallback {
        void onText(String text);
    }

    private void showTextDialog(String title, String value, String hint, boolean multiLine, TextCallback callback) {
        Activity activity = getParentActivity();
        if (activity == null) {
            return;
        }
        EditText editText = new EditText(activity);
        editText.setText(value);
        editText.setHint(hint);
        editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        editText.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, getResourceProvider()));
        editText.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText, getResourceProvider()));
        if (multiLine) {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            editText.setMinLines(3);
            editText.setMaxLines(10);
            editText.setGravity(Gravity.TOP | Gravity.LEFT);
        } else {
            editText.setSingleLine(true);
        }
        if (value != null) {
            editText.setSelection(value.length());
        }
        FrameLayout container = new FrameLayout(activity);
        container.addView(editText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 22, 4, 22, 0));
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, getResourceProvider());
        builder.setTitle(title);
        builder.setView(container);
        builder.setPositiveButton(GraffStrings.SAVE, (dialog, which) -> {
            callback.onText(editText.getText().toString());
            refreshList();
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        showDialog(builder.create());
    }

    private void showConfirmDialog(String title, String message, Runnable onConfirm) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(title);
        builder.setMessage(message);
        builder.setPositiveButton(GraffStrings.CLEAR, (dialog, which) -> onConfirm.run());
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        AlertDialog alertDialog = builder.create();
        showDialog(alertDialog);
        View button = alertDialog.getButton(DialogInterface.BUTTON_POSITIVE);
        if (button instanceof TextView) {
            ((TextView) button).setTextColor(Theme.getColor(Theme.key_text_RedBold, getResourceProvider()));
        }
    }

    /** Returns true if the click was one of the message settings. */
    private boolean onMessagesClick(UItem item, View view) {
        switch (item.id) {
            case ID_DELETED_MODE:
                showDeletedModeDialog();
                return true;
            case ID_DELETED_LABEL:
                showTextDialog(GraffStrings.DELETED_LABEL, GraffConfig.getDeletedLabel(), GraffStrings.DELETED_LABEL_HINT, false, text -> GraffConfig.setDeletedLabel(text.trim()));
                return true;
            case ID_DELETED_COLOR:
                showColorDialog(GraffStrings.DELETED_COLOR, GraffConfig::setDeletedColor);
                return true;
            case ID_DELETED_CLEAR:
                showConfirmDialog(GraffStrings.DELETED_CLEAR, GraffStrings.DELETED_CLEAR_CONFIRM, () -> {
                    Utilities.globalQueue.postRunnable(() -> {
                        GraffDeletedMessages.clearAll();
                        AndroidUtilities.runOnUIThread(() -> BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, GraffStrings.DELETED_CLEARED).show());
                    });
                });
                return true;
            case ID_EDIT_HISTORY: {
                boolean value = !GraffConfig.isEditHistoryEnabled();
                GraffConfig.setEditHistoryEnabled(value);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(value);
                }
                refreshList();
                return true;
            }
            case ID_EDITED_COLOR:
                showColorDialog(GraffStrings.EDITED_COLOR, GraffConfig::setEditedColor);
                return true;
            case ID_EDITS_CLEAR:
                showConfirmDialog(GraffStrings.EDITS_CLEAR, GraffStrings.EDITS_CLEAR_CONFIRM, () -> {
                    Utilities.globalQueue.postRunnable(() -> {
                        GraffMessagesDb.getInstance().clearEdits();
                        AndroidUtilities.runOnUIThread(() -> BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, GraffStrings.EDITS_CLEARED).show());
                    });
                });
                return true;
            case ID_FILTERS_ENABLED: {
                boolean value = !GraffConfig.isFiltersEnabled();
                GraffConfig.setFiltersEnabled(value);
                GraffMessageFilters.invalidate();
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(value);
                }
                refreshList();
                return true;
            }
            case ID_FILTERS_LIST:
                showTextDialog(GraffStrings.FILTERS_LIST, GraffConfig.getFiltersList(), GraffStrings.FILTERS_LIST_HINT, true, text -> {
                    GraffConfig.setFiltersList(text);
                    GraffMessageFilters.invalidate();
                    String error = GraffMessageFilters.getLastError();
                    if (error != null) {
                        BulletinFactory.of(this).createSimpleBulletin(R.raw.error, GraffStrings.FILTERS_BAD_REGEX + error).show();
                    }
                });
                return true;
        }
        return false;
    }

    /** Flips a simple on/off setting and updates its cell. */
    private void toggle(View view, boolean value, Utilities.Callback<Boolean> setter) {
        setter.run(value);
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(value);
        }
        refreshList();
    }

    /** Returns true if the click was one of the feature toggles (ads, chats, media). */
    private boolean onFeatureClick(UItem item, View view) {
        switch (item.id) {
            case ID_HIDE_SPONSORED:
                toggle(view, !GraffConfig.isHideSponsored(), GraffConfig::setHideSponsored);
                return true;
            case ID_BLOCK_SECRET_CHATS:
                toggle(view, !GraffConfig.isBlockSecretChats(), GraffConfig::setBlockSecretChats);
                return true;
            case ID_NO_LINK_PREVIEW:
                toggle(view, !GraffConfig.isNoLinkPreviewByDefault(), GraffConfig::setNoLinkPreviewByDefault);
                return true;
            case ID_LOCAL_TRANSCRIPTION: {
                boolean value = !GraffConfig.isLocalTranscription();
                toggle(view, value, GraffConfig::setLocalTranscription);
                if (value) {
                    GraffTranscribe.hasModels(); // asks the server for the model list if it is due
                }
                return true;
            }
            case ID_DOWNLOAD_BOOST:
                toggle(view, !GraffConfig.isDownloadBoost(), GraffConfig::setDownloadBoost);
                return true;
            case ID_SPEECH_LANGUAGES:
                if (GraffTranscribe.hasModels()) {
                    presentFragment(new SpeechSettingsActivity());
                } else {
                    GraffTranscribe.showNoModelsToast();
                }
                return true;
            case ID_HIDE_TRENDING_STICKERS: {
                boolean value = !GraffConfig.isHideTrendingStickers();
                toggle(view, value, GraffConfig::setHideTrendingStickers);
                for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                    if (UserConfig.getInstance(a).isClientActivated()) {
                        if (!value) {
                            MediaDataController.getInstance(a).loadFeaturedStickers(false, false);
                        }
                        NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.featuredStickersDidLoad);
                    }
                }
                return true;
            }
            case ID_HIDE_PROXY_SPONSOR:
                toggle(view, !GraffConfig.isHideProxySponsor(), GraffConfig::setHideProxySponsor);
                for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                    if (UserConfig.getInstance(a).isClientActivated()) {
                        MessagesController.getInstance(a).checkPromoInfo(true);
                    }
                }
                return true;
        }
        return false;
    }

    private static String downloadDirName() {
        String dir = GraffConfig.getDownloadDir();
        if (TextUtils.isEmpty(dir)) {
            return GraffStrings.DOWNLOAD_DIR_DEFAULT;
        }
        int idx = dir.indexOf("/Android/");
        return idx > 0 ? dir.substring(idx + 1) : dir;
    }

    private void setDownloadDir(String path) {
        if (!TextUtils.isEmpty(path) && !GraffFiles.isWritableDir(new java.io.File(path))) {
            BulletinFactory.of(this).createSimpleBulletin(R.raw.error, GraffStrings.DOWNLOAD_DIR_BAD).show();
            return;
        }
        GraffConfig.setDownloadDir(path);
        refreshList();
        BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, GraffStrings.RESTART_NEEDED).show();
    }

    private void showDownloadDirDialog() {
        if (getParentActivity() == null) {
            return;
        }
        ArrayList<java.io.File> choices = GraffFiles.downloadDirChoices();
        ArrayList<String> paths = new ArrayList<>();
        ArrayList<CharSequence> names = new ArrayList<>();
        paths.add("");
        names.add(GraffStrings.DOWNLOAD_DIR_DEFAULT);
        for (java.io.File f : choices) {
            String p = f.getAbsolutePath();
            paths.add(p);
            boolean sd = !p.startsWith("/storage/emulated/");
            String shortPath = p.contains("/Android/") ? p.substring(p.indexOf("/Android/") + 1) : p;
            names.add((p.contains("/Android/media/") && !sd ? GraffStrings.DOWNLOAD_DIR_MEDIA : GraffStrings.DOWNLOAD_DIR_SD) + "\n" + shortPath);
        }
        paths.add(null);
        names.add(GraffStrings.DOWNLOAD_DIR_CUSTOM);
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(GraffStrings.DOWNLOAD_DIR);
        builder.setItems(names.toArray(new CharSequence[0]), (dialog, which) -> {
            String path = paths.get(which);
            if (path == null) {
                String current = GraffConfig.getDownloadDir();
                showTextDialog(GraffStrings.DOWNLOAD_DIR, TextUtils.isEmpty(current) ? "" : current, GraffStrings.DOWNLOAD_DIR_HINT, false, text -> setDownloadDir(text.trim()));
            } else {
                setDownloadDir(path);
            }
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        showDialog(builder.create());
    }

    private static String chatInfo() {
        return GraffStrings.CHAT_INFO_MEDIA + "\n\n" + GraffStrings.AUTO_DELETE_INFO + "\n\n" + GraffStrings.COLLAPSE_INFO + "\n\n" + GraffStrings.PINCH_INFO + "\n\n" + GraffStrings.BUBBLE_INFO;
    }

    private static String bubbleColorName(int color) {
        for (int i = 0; i < GraffBubbles.COLORS.length; i++) {
            if (GraffBubbles.COLORS[i] == color) {
                return GraffStrings.BUBBLE_COLOR_NAMES[i];
            }
        }
        return String.format("#%06X", color & 0xFFFFFF);
    }

    private void showBubbleColorDialog(String title, Utilities.Callback<Integer> setter) {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] names = new CharSequence[GraffBubbles.COLORS.length];
        for (int i = 0; i < names.length; i++) {
            if (GraffBubbles.COLORS[i] == 0) {
                names[i] = GraffStrings.BUBBLE_COLOR_NAMES[i];
            } else {
                android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder("\u25cf  " + GraffStrings.BUBBLE_COLOR_NAMES[i]);
                sb.setSpan(new android.text.style.ForegroundColorSpan(GraffBubbles.COLORS[i]), 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                names[i] = sb;
            }
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(title);
        builder.setItems(names, (dialog, which) -> {
            setter.run(GraffBubbles.COLORS[which]);
            GraffBubbles.invalidate();
            refreshList();
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        showDialog(builder.create());
    }

    private static String autoDeleteName(int minutes) {
        if (minutes == 0) {
            return GraffStrings.AUTO_DELETE_OFF;
        } else if (minutes == GraffAutoDelete.PRESETS[1]) {
            return GraffStrings.AUTO_DELETE_2D;
        } else if (minutes == GraffAutoDelete.PRESETS[2]) {
            return GraffStrings.AUTO_DELETE_7D;
        }
        return GraffStrings.AUTO_DELETE_OTHER + Math.max(1, minutes / (24 * 60)) + GraffStrings.AUTO_DELETE_DAYS;
    }

    /** Returns true if the click was in the "Chat" section. */
    private boolean onChatClick(UItem item, View view) {
        switch (item.id) {
            case ID_VOICE_ENHANCE: {
                boolean value = !GraffConfig.isVoiceEnhance();
                if (value && !GraffVoice.isAvailable()) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.error, GraffStrings.VOICE_NOT_AVAILABLE).show();
                    return true;
                }
                toggle(view, value, GraffConfig::setVoiceEnhance);
                return true;
            }
            case ID_VOICE_CHANGER:
                if (getParentActivity() != null) {
                    AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
                    builder.setTitle(GraffStrings.VOICE_CHANGER);
                    builder.setItems(VOICE_CHANGER_NAMES, (dialog, which) -> {
                        GraffConfig.setVoiceChanger(which);
                        refreshList();
                    });
                    builder.setNegativeButton(GraffStrings.CANCEL, null);
                    showDialog(builder.create());
                }
                return true;
            case ID_VOICE_RECORDER_SETTINGS:
                presentFragment(new org.telegram.ui.AudioRecorderSettingsActivity());
                return true;
            case ID_AUTO_DELETE:
                if (getParentActivity() != null) {
                    CharSequence[] names = {GraffStrings.AUTO_DELETE_OFF, GraffStrings.AUTO_DELETE_2D, GraffStrings.AUTO_DELETE_7D};
                    AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
                    builder.setTitle(GraffStrings.AUTO_DELETE);
                    builder.setItems(names, (dialog, which) -> {
                        GraffAutoDelete.set(currentAccount, GraffAutoDelete.PRESETS[which]);
                        refreshList();
                    });
                    builder.setNegativeButton(GraffStrings.CANCEL, null);
                    showDialog(builder.create());
                }
                return true;
            case ID_COLLAPSE_LONG:
                toggle(view, !GraffConfig.isCollapseLongMessages(), GraffConfig::setCollapseLongMessages);
                return true;
            case ID_PINCH_TEXT_SIZE:
                toggle(view, !GraffConfig.isPinchTextSize(), GraffConfig::setPinchTextSize);
                return true;
            case ID_BUBBLE_OUT:
                showBubbleColorDialog(GraffStrings.BUBBLE_OUT_COLOR, GraffConfig::setBubbleOutColor);
                return true;
            case ID_BUBBLE_IN:
                showBubbleColorDialog(GraffStrings.BUBBLE_IN_COLOR, GraffConfig::setBubbleInColor);
                return true;
            case ID_CHAT_MEDIA_MENU:
                toggle(view, !GraffConfig.isChatMediaMenu(), GraffConfig::setChatMediaMenu);
                return true;
        }
        return false;
    }

    /** Returns true if the click was in the "Files and downloads" section. */
    private boolean onFilesClick(UItem item, View view) {
        switch (item.id) {
            case ID_KEEP_ORIGINAL_FILE_NAME:
                toggle(view, !GraffConfig.isKeepOriginalFileName(), GraffConfig::setKeepOriginalFileName);
                return true;
            case ID_DOWNLOAD_DIR:
                showDownloadDirDialog();
                return true;
            case ID_OPEN_APP_FOLDER:
                if (!GraffFiles.openAppFolder(getParentActivity())) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.error, GraffStrings.OPEN_APP_FOLDER_FAIL).show();
                }
                return true;
            case ID_DOWNLOAD_MANAGER:
                presentFragment(new GraffDownloadsActivity());
                return true;
            case ID_SAVE_STORIES:
                toggle(view, !GraffConfig.isSaveStories(), GraffConfig::setSaveStories);
                return true;
        }
        return false;
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_LANGUAGE) {
            presentFragment(new LanguageSelectActivity());
            return;
        }
        if (onMessagesClick(item, view) || onFeatureClick(item, view) || onFilesClick(item, view) || onChatClick(item, view) || GraffToolsSection.onClick(this, item, view)) {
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

    /** Rebuilds the rows (after a value chosen in a dialog of another class changed). */
    public void graffRefresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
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
