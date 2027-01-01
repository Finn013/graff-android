package ir.finni.graff;

import android.widget.Toast;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.Dictation.DictationAsr;

/**
 * On-device transcription of voice and round video messages without Premium.
 * Telegram 13.5.0 already transcribes on the device (tinyasr, org.telegram.ui.Dictation) when the
 * speech_to_text app config allows the speech features; without Premium it is always local.
 * Graff only lifts that gate (MessagesController.speechToTextAllowed) and explains when the server
 * gave no speech models (messages.getTranscriptionModels), because then nothing can transcribe.
 * Premium users keep their own choice (cloud by default) - nothing changes for them.
 */
public final class GraffTranscribe {

    private GraffTranscribe() {
    }

    /** The speech features are allowed for this user whatever the app config says. */
    public static boolean isForced() {
        return GraffConfig.isLocalTranscription();
    }

    /** Local transcription is on, but the server has given no speech models yet: the button is shown so a tap explains it. */
    public static boolean needsNoModelsHint(MessageObject messageObject) {
        if (messageObject == null || !GraffConfig.isLocalTranscription()) {
            return false;
        }
        if (!messageObject.isVoice() && !messageObject.isRoundVideo()) {
            return false;
        }
        int account = messageObject.currentAccount;
        if (!UserConfig.isValidAccount(account) || UserConfig.getInstance(account).isPremium()) {
            return false;
        }
        return !DictationAsr.isLocalTranscriptionAvailable(account);
    }

    /** Shows the "no speech models" toast; true if it was shown (the tap is handled). */
    public static boolean showNoModelsToast(MessageObject messageObject) {
        if (!needsNoModelsHint(messageObject)) {
            return false;
        }
        showNoModelsToast();
        return true;
    }

    public static void showNoModelsToast() {
        Toast.makeText(ApplicationLoader.applicationContext, GraffStrings.TRANSCRIBE_NO_MODELS, Toast.LENGTH_LONG).show();
    }

    /** True if the server has given speech models (asks for the list in the background when it is due). */
    public static boolean hasModels() {
        int account = UserConfig.selectedAccount;
        return UserConfig.isValidAccount(account) && DictationAsr.isLocalTranscriptionAvailable(account);
    }
}
