package ir.finni.graff;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.DownloadController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SearchDownloadsContainer;
import org.telegram.ui.Components.SearchViewPager;
import org.telegram.ui.FilteredSearchView;

/**
 * "Download manager": active and finished downloads on one screen.
 * Reuses upstream's downloads list (the "Downloads" tab of the global search): tap an active file to pause or resume it,
 * drag to reorder the queue, tap a finished one to open it.
 */
public class GraffDownloadsActivity extends BaseFragment implements FilteredSearchView.UiCallback {

    private static final int MENU_CLEAR = 1;

    private SearchDownloadsContainer downloadsContainer;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(GraffStrings.DOWNLOAD_MANAGER);
        actionBar.createMenu().addItem(MENU_CLEAR, R.drawable.msg_clear_recent).setContentDescription(GraffStrings.DOWNLOADS_CLEAR);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_CLEAR) {
                    confirmClear();
                }
            }
        });

        FrameLayout contentView = new FrameLayout(context);
        contentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, getResourceProvider()));
        downloadsContainer = new SearchDownloadsContainer(this, currentAccount);
        downloadsContainer.setUiCallback(this);
        contentView.addView(downloadsContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView = contentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (downloadsContainer != null) {
            downloadsContainer.update(false);
        }
    }

    private void confirmClear() {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(GraffStrings.DOWNLOADS_CLEAR);
        builder.setMessage(GraffStrings.DOWNLOADS_CLEAR_CONFIRM);
        builder.setPositiveButton(GraffStrings.CLEAR, (dialog, which) -> {
            DownloadController.getInstance(currentAccount).clearRecentDownloadedFiles();
            if (downloadsContainer != null) {
                downloadsContainer.update(true);
            }
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        showDialog(builder.create());
    }

    // --- FilteredSearchView.UiCallback: no multi-select on this screen ---

    @Override
    public void goToMessage(MessageObject messageObject) {
        presentFragment(SearchViewPager.createFragmentFromMessage(currentAccount, messageObject));
    }

    @Override
    public boolean actionModeShowing() {
        return false;
    }

    @Override
    public void toggleItemSelection(MessageObject item, View view, int a) {
    }

    @Override
    public boolean isSelected(FilteredSearchView.MessageHashId messageHashId) {
        return false;
    }

    @Override
    public void showActionMode() {
    }

    @Override
    public int getFolderId() {
        return 0;
    }
}
