package ir.finni.graff;

import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.io.File;
import java.util.ArrayList;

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

    /**
     * Folder for downloaded media ("Telegram Images", "Telegram Documents"...), hooked in ImageLoader.createMediaPaths.
     * Returns the folder chosen in Graff settings if it can be written to, otherwise the upstream folder.
     */
    public static File downloadDir(File upstream) {
        String custom = GraffConfig.getDownloadDir();
        if (TextUtils.isEmpty(custom)) {
            return upstream;
        }
        File dir = new File(custom);
        if (isWritableDir(dir)) {
            return dir;
        }
        FileLog.d("graff: download dir " + custom + " is not writable, using " + upstream);
        return upstream;
    }

    /** Creates the folder if needed and checks that a file can be created in it. */
    public static boolean isWritableDir(File dir) {
        try {
            if (!(dir.exists() ? dir.isDirectory() : dir.mkdirs())) {
                return false;
            }
            File probe = new File(dir, ".graff_probe");
            if (probe.exists() || probe.createNewFile()) {
                probe.delete();
                return true;
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return false;
    }

    /** Upstream download folder on Android 11+: Android/data/<package>/files/Telegram. */
    public static File defaultDownloadDir() {
        File files = ApplicationLoader.applicationContext.getExternalFilesDir(null);
        return files == null ? null : new File(files, "Telegram");
    }

    /** Ready-made choices: Android/media/<package>/Graff (visible to file managers) and app folders on SD cards. */
    public static ArrayList<File> downloadDirChoices() {
        ArrayList<File> result = new ArrayList<>();
        try {
            File[] media = ApplicationLoader.applicationContext.getExternalMediaDirs();
            if (media != null) {
                for (File f : media) {
                    if (f != null) {
                        result.add(new File(f, "Graff"));
                    }
                }
            }
            File[] files = ApplicationLoader.applicationContext.getExternalFilesDirs(null);
            if (files != null) {
                for (int i = 1; i < files.length; i++) { // [0] is the default internal folder
                    if (files[i] != null) {
                        result.add(new File(files[i], "Telegram"));
                    }
                }
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return result;
    }

    /**
     * Opens Graff's folder Android/data/<package> (GraffDocumentsProvider) in the system Files app;
     * falls back to the system folder picker. Returns false if nothing could be opened.
     */
    public static boolean openAppFolder(android.app.Activity activity) {
        if (activity == null) {
            return false;
        }
        String authority = GraffDocumentsProvider.authority(activity);
        android.net.Uri rootUri = android.provider.DocumentsContract.buildRootUri(authority, "graff");
        android.net.Uri docUri = android.provider.DocumentsContract.buildDocumentUri(authority, GraffDocumentsProvider.rootDocumentId());
        int grant = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION | android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        try {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
            intent.setDataAndType(rootUri, "vnd.android.document/root");
            intent.addFlags(grant);
            activity.startActivity(intent);
            return true;
        } catch (Throwable ignore) {
        }
        try {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
            intent.setDataAndType(docUri, android.provider.DocumentsContract.Document.MIME_TYPE_DIR);
            intent.addFlags(grant);
            activity.startActivity(intent);
            return true;
        } catch (Throwable ignore) {
        }
        try {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                intent.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI, docUri);
            }
            activity.startActivity(intent);
            return true;
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return false;
    }
}
