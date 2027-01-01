/*
 * Idea and effect set from Nagram (xyz.nextalone.nagram.helper.AudioEnhance),
 * Copyright (C) NextAlone and Nagram contributors, GPL-3.0: https://github.com/NextAlone/Nagram
 * Rewritten in Java for Graff.
 */
package ir.finni.graff;

import android.media.AudioRecord;
import android.media.audiofx.AcousticEchoCanceler;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.AutomaticGainControl;
import android.media.audiofx.NoiseSuppressor;
import android.util.SparseArray;

import org.telegram.messenger.FileLog;

/**
 * Noise suppression and voice enhancement for voice and round video messages: the phone's own
 * NoiseSuppressor, AcousticEchoCanceler and AutomaticGainControl on the recorder's audio session.
 * Hooked in AudioCapture (voice) and RoundVideoCodecRecorder (round video).
 */
public final class GraffVoice {

    private static final SparseArray<AudioEffect[]> effects = new SparseArray<>();

    private GraffVoice() {
    }

    public static boolean isAvailable() {
        try {
            return NoiseSuppressor.isAvailable() || AcousticEchoCanceler.isAvailable() || AutomaticGainControl.isAvailable();
        } catch (Throwable e) {
            return false;
        }
    }

    /** Call after the AudioRecord is initialized (before or right after startRecording). */
    public static void attach(AudioRecord record) {
        if (record == null || !GraffConfig.isVoiceEnhance()) {
            return;
        }
        try {
            int session = record.getAudioSessionId();
            detachSession(session);
            AudioEffect[] list = new AudioEffect[3];
            if (NoiseSuppressor.isAvailable()) {
                list[0] = NoiseSuppressor.create(session);
            }
            if (AcousticEchoCanceler.isAvailable()) {
                list[1] = AcousticEchoCanceler.create(session);
            }
            if (AutomaticGainControl.isAvailable()) {
                list[2] = AutomaticGainControl.create(session);
            }
            for (AudioEffect effect : list) {
                if (effect != null) {
                    try {
                        effect.setEnabled(true);
                    } catch (Throwable e) {
                        FileLog.e(e);
                    }
                }
            }
            synchronized (effects) {
                effects.put(session, list);
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** Call before the AudioRecord is released. */
    public static void detach(AudioRecord record) {
        if (record == null) {
            return;
        }
        try {
            detachSession(record.getAudioSessionId());
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    private static void detachSession(int session) {
        AudioEffect[] list;
        synchronized (effects) {
            list = effects.get(session);
            effects.remove(session);
        }
        if (list == null) {
            return;
        }
        for (AudioEffect effect : list) {
            if (effect != null) {
                try {
                    effect.release();
                } catch (Throwable e) {
                    FileLog.e(e);
                }
            }
        }
    }
}
