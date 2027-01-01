package ir.finni.graff;

import android.os.SystemClock;

import java.nio.ByteBuffer;

/**
 * Voice changer for voice messages: pitch shift without changing the speed.
 * Classic two-tap delay-line pitch shifter with a triangular cross-fade, in Java on 16-bit mono PCM.
 * Hooked in AudioCapture.readOnce (voice messages only), before the chunk is encoded.
 */
public final class GraffVoiceChanger {

    public static final int OFF = 0;
    public static final int LOW = 1;
    public static final int HIGH = 2;
    public static final int CHIPMUNK = 3;
    public static final int GIANT = 4;

    private static final float[] RATIOS = {1f, 0.8f, 1.3f, 1.7f, 0.65f};

    private static final int N = 2400; // 50 ms at 48 kHz
    private static final float[] buffer = new float[N];
    private static int writeIndex;
    private static float delay;
    private static long lastCallMs;

    private GraffVoiceChanger() {
    }

    public static float ratio(int mode) {
        return mode >= 0 && mode < RATIOS.length ? RATIOS[mode] : 1f;
    }

    /** Changes the samples of the chunk [0, byteCount) in place. */
    public static void process(ByteBuffer chunk, int byteCount) {
        int mode = GraffConfig.getVoiceChanger();
        if (mode == OFF || chunk == null) {
            return;
        }
        float ratio = ratio(mode);
        synchronized (buffer) {
            long now = SystemClock.elapsedRealtime();
            if (now - lastCallMs > 1000) { // a new recording
                java.util.Arrays.fill(buffer, 0f);
                writeIndex = 0;
                delay = 0;
            }
            lastCallMs = now;
            float step = 1f - ratio;
            float half = N / 2f;
            for (int offset = 0; offset + 1 < byteCount; offset += 2) {
                buffer[writeIndex] = chunk.getShort(offset);
                float out = 0;
                for (int tap = 0; tap < 2; tap++) {
                    float d = delay + tap * half;
                    if (d >= N) {
                        d -= N;
                    }
                    float weight = 1f - Math.abs(2f * d / N - 1f);
                    float pos = writeIndex - d;
                    if (pos < 0) {
                        pos += N;
                    }
                    int i0 = (int) pos;
                    int i1 = i0 + 1 >= N ? 0 : i0 + 1;
                    float frac = pos - i0;
                    out += weight * (buffer[i0 % N] * (1f - frac) + buffer[i1] * frac);
                }
                delay += step;
                if (delay >= N) {
                    delay -= N;
                } else if (delay < 0) {
                    delay += N;
                }
                writeIndex = writeIndex + 1 >= N ? 0 : writeIndex + 1;
                int sample = Math.round(out);
                if (sample > Short.MAX_VALUE) {
                    sample = Short.MAX_VALUE;
                } else if (sample < Short.MIN_VALUE) {
                    sample = Short.MIN_VALUE;
                }
                chunk.putShort(offset, (short) sample);
            }
        }
    }
}
