package ir.finni.graff;

import android.app.Activity;
import android.os.Build;
import android.text.InputType;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * The Graff PIN (items 58-60): one local PIN that opens hidden accounts, the hidden chats and locked
 * chats. Kept only as a salted SHA-256 hash in the "graff" preferences. Fingerprint / face unlock
 * (BiometricPrompt, BIOMETRIC_WEAK) can be used instead of typing it.
 */
public final class GraffLock {

    private static final String KEY_HASH = "lock_pin_hash";
    private static final String KEY_SALT = "lock_pin_salt";
    public static final String KEY_BIOMETRIC = "lock_biometric";

    private GraffLock() {
    }

    /** elapsedRealtime of the last successful unlock (used by the chat auto-lock). */
    public static volatile long lastSuccess;

    private static Runnable wrap(Runnable onOk) {
        return () -> {
            lastSuccess = android.os.SystemClock.elapsedRealtime();
            onOk.run();
        };
    }

    public static boolean hasPin() {
        return !GraffConfig.getString(KEY_HASH, "").isEmpty();
    }

    private static String hash(String salt, String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest((salt + ":" + pin).getBytes("UTF-8"));
            return Utilities.bytesToHex(d);
        } catch (Exception e) {
            FileLog.e(e);
            return "";
        }
    }

    public static boolean check(String pin) {
        if (pin == null || !hasPin()) {
            return false;
        }
        return hash(GraffConfig.getString(KEY_SALT, ""), pin).equals(GraffConfig.getString(KEY_HASH, ""));
    }

    private static void setPin(String pin) {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        String salt = Utilities.bytesToHex(b);
        GraffConfig.setString(KEY_SALT, salt);
        GraffConfig.setString(KEY_HASH, hash(salt, pin));
    }

    private static final int PIN_INPUT = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD;

    /** Asks for the Graff PIN (or lets the user create it first) and runs {@code onOk} when it is right. */
    public static void ask(BaseFragment fragment, String title, Runnable onOkRaw) {
        if (fragment == null || fragment.getParentActivity() == null) {
            return;
        }
        Runnable onOk = wrap(onOkRaw);
        if (!hasPin()) {
            create(fragment, onOk);
            return;
        }
        if (GraffConfig.getFlag(KEY_BIOMETRIC, true) && biometric(fragment, title, onOk)) {
            return;
        }
        askPin(fragment, title, onOk);
    }

    private static void askPin(BaseFragment fragment, String title, Runnable onOk) {
        GraffDialogs.text(fragment, title, "", GraffStrings.LOCK_PIN_HINT, false, PIN_INPUT, GraffStrings.LOCK_OPEN, pin -> {
            if (check(pin.trim())) {
                onOk.run();
            } else {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, GraffStrings.LOCK_WRONG).show();
            }
        }, null, null);
    }

    /** Creates a new PIN: typed twice, at least 4 digits. */
    public static void create(BaseFragment fragment, Runnable onOk) {
        GraffDialogs.text(fragment, GraffStrings.LOCK_CREATE, "", GraffStrings.LOCK_CREATE_HINT, false, PIN_INPUT, GraffStrings.LOCK_NEXT, first -> {
            String pin = first.trim();
            if (pin.length() < 4) {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, GraffStrings.LOCK_SHORT).show();
                return;
            }
            GraffDialogs.text(fragment, GraffStrings.LOCK_REPEAT, "", GraffStrings.LOCK_PIN_HINT, false, PIN_INPUT, GraffStrings.SAVE, second -> {
                if (!pin.equals(second.trim())) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, GraffStrings.LOCK_MISMATCH).show();
                    return;
                }
                setPin(pin);
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, GraffStrings.LOCK_SAVED).show();
                if (onOk != null) {
                    onOk.run();
                }
            }, null, null);
        }, null, null);
    }

    /** Settings button: create or change the PIN (the old one is asked first). */
    public static void change(BaseFragment fragment) {
        if (!hasPin()) {
            create(fragment, null);
        } else {
            askPin(fragment, GraffStrings.LOCK_OLD, () -> create(fragment, null));
        }
    }

    public static String pinState() {
        return hasPin() ? GraffStrings.LOCK_SET : GraffStrings.LOCK_NOT_SET;
    }

    private static boolean biometric(BaseFragment fragment, String title, Runnable onOk) {
        Activity activity = fragment.getParentActivity();
        if (Build.VERSION.SDK_INT < 23 || !(activity instanceof FragmentActivity)) {
            return false;
        }
        try {
            if (BiometricManager.from(activity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) != BiometricManager.BIOMETRIC_SUCCESS) {
                return false;
            }
            BiometricPrompt prompt = new BiometricPrompt((FragmentActivity) activity, ContextCompat.getMainExecutor(activity), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    onOk.run();
                }

                @Override
                public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON || errorCode == BiometricPrompt.ERROR_USER_CANCELED
                            || errorCode == BiometricPrompt.ERROR_LOCKOUT || errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT) {
                        askPin(fragment, title, onOk);
                    }
                }
            });
            prompt.authenticate(new BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setNegativeButtonText(GraffStrings.LOCK_USE_PIN)
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                    .build());
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }
}
