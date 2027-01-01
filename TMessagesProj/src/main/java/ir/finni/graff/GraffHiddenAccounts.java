package ir.finni.graff;

import android.text.TextUtils;

import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tlgen.TLGen_User;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * Item 58: hidden accounts. A hidden account is left out of the account lists (account switcher,
 * profile, settings) while another account is open. It is opened from "Graff settings -> Hidden
 * accounts" or by a long tap on the current account in the account switcher, after the Graff PIN.
 * Stored by user id, only on this device. Notifications of a hidden account are not changed.
 */
public final class GraffHiddenAccounts {

    private static final String KEY = "hidden_accounts";
    private static volatile HashSet<Long> cache;

    private GraffHiddenAccounts() {
    }

    private static HashSet<Long> ids() {
        HashSet<Long> set = cache;
        if (set == null) {
            set = new HashSet<>();
            for (String s : GraffConfig.getString(KEY, "").split(",")) {
                try {
                    if (!s.isEmpty()) {
                        set.add(Long.parseLong(s));
                    }
                } catch (Exception ignore) {
                }
            }
            cache = set;
        }
        return set;
    }

    private static void save(HashSet<Long> set) {
        cache = set;
        GraffConfig.setString(KEY, TextUtils.join(",", set));
    }

    /** Hook in the account lists: true if account {@code a} must not be listed while {@code current} is open. */
    public static boolean hide(int a, int current) {
        if (a == current || !UserConfig.isValidAccount(a)) {
            return false;
        }
        HashSet<Long> set = ids();
        return !set.isEmpty() && set.contains(UserConfig.getInstance(a).getClientUserId());
    }

    public static int count() {
        int n = 0;
        HashSet<Long> set = ids();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.isValidAccount(a) && set.contains(UserConfig.getInstance(a).getClientUserId())) {
                n++;
            }
        }
        return n;
    }

    /** Hook in MainTabsActivity.openAccountSelector: long tap on the current account. */
    public static boolean onLongTap(BaseFragment fragment) {
        open(fragment);
        return true;
    }

    public static void open(BaseFragment fragment) {
        GraffLock.ask(fragment, GraffStrings.HIDDEN_ACCOUNTS, () -> showList(fragment));
    }

    private static String name(int a) {
        TLGen_User user = UserConfig.getInstance(a).getCurrentUser();
        String name = user != null ? UserObject.getUserName(user) : String.valueOf(UserConfig.getInstance(a).getClientUserId());
        return name;
    }

    private static void showList(BaseFragment fragment) {
        if (fragment.getParentActivity() == null) {
            return;
        }
        ArrayList<Integer> accounts = new ArrayList<>();
        ArrayList<CharSequence> titles = new ArrayList<>();
        HashSet<Long> set = ids();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!UserConfig.isValidAccount(a)) {
                continue;
            }
            accounts.add(a);
            boolean hidden = set.contains(UserConfig.getInstance(a).getClientUserId());
            String title = name(a) + (hidden ? "  \u2022 " + GraffStrings.HIDDEN_MARK : "");
            if (a == fragment.getCurrentAccount()) {
                title = "\u2713 " + title;
            }
            titles.add(title);
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider());
        builder.setTitle(GraffStrings.HIDDEN_ACCOUNTS);
        builder.setItems(titles.toArray(new CharSequence[0]), (d, which) -> accountActions(fragment, accounts.get(which)));
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }

    private static void accountActions(BaseFragment fragment, int account) {
        long uid = UserConfig.getInstance(account).getClientUserId();
        boolean hidden = ids().contains(uid);
        AlertDialog.Builder builder = new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider());
        builder.setTitle(name(account));
        builder.setItems(new CharSequence[]{GraffStrings.HIDDEN_OPEN, hidden ? GraffStrings.HIDDEN_SHOW : GraffStrings.HIDDEN_HIDE}, (d, which) -> {
            if (which == 0) {
                if (account != fragment.getCurrentAccount() && LaunchActivity.instance != null) {
                    LaunchActivity.instance.switchToAccount(account, true);
                }
            } else {
                HashSet<Long> set = new HashSet<>(ids());
                if (hidden) {
                    set.remove(uid);
                } else {
                    set.add(uid);
                }
                save(set);
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, hidden ? GraffStrings.HIDDEN_SHOWN : GraffStrings.HIDDEN_HIDDEN).show();
            }
        });
        builder.setNegativeButton(GraffStrings.CANCEL, null);
        fragment.showDialog(builder.create());
    }
}
