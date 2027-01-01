package ir.finni.graff;

import android.text.TextUtils;

/** File helpers of the Graff mod: names of saved files, download folder, access to the app folder. */
public final class GraffFiles {

    private GraffFiles() {
    }

    /**
     * Name for a file saved to Downloads/Music/Gallery on Android 10+ (MediaController.saveFile).
     * Upstream passes null there, so documents get the cache name ("5_1234567.pdf").
     * Returns the original document name when "keep original file name" is on, otherwise null (upstream behaviour).
     */
    public static String savedFileName(int type, String name) {
        if (!GraffConfig.isKeepOriginalFileName() || TextUtils.isEmpty(name)) {
            return null;
        }
        if (type == 0 || type == 1) {
            // gallery: only real file names with an extension, never a cache name
            if (name.indexOf('.') <= 0) {
                return null;
            }
        }
        return name.replace('/', '_').replace('\\', '_');
    }
}
