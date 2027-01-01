package ir.finni.graff;

import android.database.Cursor;
import android.database.MatrixCursor;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract.Document;
import android.provider.DocumentsContract.Root;
import android.provider.DocumentsProvider;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Shows Graff's own folder Android/data/&lt;package&gt; (downloads, cache) in the system "Files" app and in every
 * file picker, as a separate "Graff" location. Android 11+ hides Android/data from file managers; an app may
 * always share its own files this way. Read and write, no access to other apps.
 */
public class GraffDocumentsProvider extends DocumentsProvider {

    private static final String ROOT_ID = "graff";
    private static final String ROOT_DOC_ID = "root";

    private static final String[] DEFAULT_ROOT_PROJECTION = {
            Root.COLUMN_ROOT_ID, Root.COLUMN_FLAGS, Root.COLUMN_ICON, Root.COLUMN_TITLE,
            Root.COLUMN_SUMMARY, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_AVAILABLE_BYTES
    };
    private static final String[] DEFAULT_DOCUMENT_PROJECTION = {
            Document.COLUMN_DOCUMENT_ID, Document.COLUMN_MIME_TYPE, Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_LAST_MODIFIED, Document.COLUMN_FLAGS, Document.COLUMN_SIZE
    };

    public static String authority(android.content.Context context) {
        return context.getPackageName() + ".graff.documents";
    }

    public static String rootDocumentId() {
        return ROOT_DOC_ID;
    }

    private File baseDir() {
        File files = getContext().getExternalFilesDir(null);
        if (files != null && files.getParentFile() != null) {
            return files.getParentFile(); // Android/data/<package>
        }
        return getContext().getFilesDir();
    }

    private File fileFor(String documentId) throws FileNotFoundException {
        File base = baseDir();
        File file;
        if (ROOT_DOC_ID.equals(documentId)) {
            file = base;
        } else if (documentId.startsWith(ROOT_DOC_ID + "/")) {
            file = new File(base, documentId.substring(ROOT_DOC_ID.length() + 1));
        } else {
            throw new FileNotFoundException(documentId);
        }
        try {
            String basePath = base.getCanonicalPath();
            String path = file.getCanonicalPath();
            if (!path.equals(basePath) && !path.startsWith(basePath + File.separator)) {
                throw new FileNotFoundException(documentId);
            }
        } catch (IOException e) {
            throw new FileNotFoundException(documentId);
        }
        return file;
    }

    private String idFor(File file) {
        String basePath = baseDir().getAbsolutePath();
        String path = file.getAbsolutePath();
        if (path.equals(basePath)) {
            return ROOT_DOC_ID;
        }
        return ROOT_DOC_ID + "/" + path.substring(basePath.length() + 1);
    }

    private static String mimeType(File file) {
        if (file.isDirectory()) {
            return Document.MIME_TYPE_DIR;
        }
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        if (dot >= 0) {
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substring(dot + 1).toLowerCase());
            if (mime != null) {
                return mime;
            }
        }
        return "application/octet-stream";
    }

    private void addRow(MatrixCursor cursor, File file) {
        int flags = 0;
        if (file.isDirectory()) {
            if (file.canWrite()) {
                flags |= Document.FLAG_DIR_SUPPORTS_CREATE;
            }
        } else if (file.canWrite()) {
            flags |= Document.FLAG_SUPPORTS_WRITE;
        }
        if (file.canWrite() && !baseDir().equals(file)) {
            flags |= Document.FLAG_SUPPORTS_DELETE | Document.FLAG_SUPPORTS_RENAME;
        }
        String mime = mimeType(file);
        if (mime.startsWith("image/")) {
            flags |= Document.FLAG_SUPPORTS_THUMBNAIL;
        }
        MatrixCursor.RowBuilder row = cursor.newRow();
        row.add(Document.COLUMN_DOCUMENT_ID, idFor(file));
        row.add(Document.COLUMN_MIME_TYPE, mime);
        row.add(Document.COLUMN_DISPLAY_NAME, baseDir().equals(file) ? GraffBrand.APP_NAME : file.getName());
        row.add(Document.COLUMN_LAST_MODIFIED, file.lastModified());
        row.add(Document.COLUMN_FLAGS, flags);
        row.add(Document.COLUMN_SIZE, file.isDirectory() ? null : file.length());
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor queryRoots(String[] projection) {
        MatrixCursor result = new MatrixCursor(projection != null ? projection : DEFAULT_ROOT_PROJECTION);
        File base = baseDir();
        MatrixCursor.RowBuilder row = result.newRow();
        row.add(Root.COLUMN_ROOT_ID, ROOT_ID);
        row.add(Root.COLUMN_FLAGS, Root.FLAG_SUPPORTS_CREATE | Root.FLAG_SUPPORTS_IS_CHILD | Root.FLAG_LOCAL_ONLY);
        row.add(Root.COLUMN_ICON, getContext().getApplicationInfo().icon);
        row.add(Root.COLUMN_TITLE, GraffBrand.APP_NAME);
        row.add(Root.COLUMN_SUMMARY, "Android/data/" + getContext().getPackageName());
        row.add(Root.COLUMN_DOCUMENT_ID, ROOT_DOC_ID);
        row.add(Root.COLUMN_AVAILABLE_BYTES, base.getFreeSpace());
        return result;
    }

    @Override
    public Cursor queryDocument(String documentId, String[] projection) throws FileNotFoundException {
        MatrixCursor result = new MatrixCursor(projection != null ? projection : DEFAULT_DOCUMENT_PROJECTION);
        addRow(result, fileFor(documentId));
        return result;
    }

    @Override
    public Cursor queryChildDocuments(String parentDocumentId, String[] projection, String sortOrder) throws FileNotFoundException {
        MatrixCursor result = new MatrixCursor(projection != null ? projection : DEFAULT_DOCUMENT_PROJECTION);
        File parent = fileFor(parentDocumentId);
        File[] children = parent.listFiles();
        if (children != null) {
            for (File child : children) {
                addRow(result, child);
            }
        }
        return result;
    }

    @Override
    public ParcelFileDescriptor openDocument(String documentId, String mode, CancellationSignal signal) throws FileNotFoundException {
        return ParcelFileDescriptor.open(fileFor(documentId), ParcelFileDescriptor.parseMode(mode));
    }

    @Override
    public android.content.res.AssetFileDescriptor openDocumentThumbnail(String documentId, android.graphics.Point sizeHint, CancellationSignal signal) throws FileNotFoundException {
        ParcelFileDescriptor pfd = ParcelFileDescriptor.open(fileFor(documentId), ParcelFileDescriptor.MODE_READ_ONLY);
        return new android.content.res.AssetFileDescriptor(pfd, 0, android.content.res.AssetFileDescriptor.UNKNOWN_LENGTH);
    }

    @Override
    public boolean isChildDocument(String parentDocumentId, String documentId) {
        return documentId.equals(parentDocumentId) || documentId.startsWith(parentDocumentId + "/");
    }

    @Override
    public String createDocument(String parentDocumentId, String mimeType, String displayName) throws FileNotFoundException {
        File parent = fileFor(parentDocumentId);
        String name = displayName.replace('/', '_');
        File file = new File(parent, name);
        for (int i = 1; file.exists() && i < 100; i++) {
            file = new File(parent, "(" + i + ") " + name);
        }
        try {
            boolean ok = Document.MIME_TYPE_DIR.equals(mimeType) ? file.mkdirs() : file.createNewFile();
            if (!ok) {
                throw new FileNotFoundException(displayName);
            }
        } catch (IOException e) {
            throw new FileNotFoundException(displayName);
        }
        return idFor(file);
    }

    @Override
    public String renameDocument(String documentId, String displayName) throws FileNotFoundException {
        File file = fileFor(documentId);
        File target = new File(file.getParentFile(), displayName.replace('/', '_'));
        if (!file.renameTo(target)) {
            throw new FileNotFoundException(displayName);
        }
        return idFor(target);
    }

    @Override
    public void deleteDocument(String documentId) throws FileNotFoundException {
        File file = fileFor(documentId);
        if (!deleteRecursive(file)) {
            throw new FileNotFoundException(documentId);
        }
    }

    private static boolean deleteRecursive(File file) {
        File[] children = file.isDirectory() ? file.listFiles() : null;
        if (children != null) {
            for (File child : children) {
                deleteRecursive(child);
            }
        }
        return file.delete();
    }

    @Override
    public String getDocumentType(String documentId) throws FileNotFoundException {
        return mimeType(fileFor(documentId));
    }
}
