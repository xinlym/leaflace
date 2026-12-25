package leaflace;

import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.os.ParcelFileDescriptor;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Locale;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import static leaflace.Words.Key.*;

/** Only transient content grants from the system document picker. */
final class Documents {
    private static Intent picker(String action, String type) {
        return new Intent(action).setType(type).addCategory(Intent.CATEGORY_OPENABLE)
                .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                .putExtra(DocumentsContract.EXTRA_INITIAL_URI, DocumentsContract.buildDocumentUri(
                        "com.android.providers.downloads.documents", "downloads"));
    }

    static Intent images() {
        return picker(Intent.ACTION_OPEN_DOCUMENT, "image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
    }

    private static String id(Uri uri) throws Core.Failure {
        if (uri == null || !ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            throw new Core.Failure(INVALID);
        }
        // Ignore query parameters, fragments and alternate escape spellings.
        return uri.getAuthority() + uri.getPath();
    }

    static List<Core.Source> read(ContentResolver resolver, Intent result) throws Core.Failure {
        ClipData clip = result.getClipData();
        int count = clip == null ? 1 : clip.getItemCount();
        if (count > Core.MAX_SIDE) throw new Core.Failure(LIMIT);
        List<Core.Source> files = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Uri uri = clip == null ? result.getData() : clip.getItemAt(i).getUri();
            String key = id(uri);
            String[] columns = {OpenableColumns.DISPLAY_NAME};
            try (Cursor cursor = resolver.query(uri, columns, null, null, null)) {
                if (cursor == null || !cursor.moveToFirst()) throw new Core.Failure(READ_ERROR);
                String name = cursor.getString(cursor.getColumnIndexOrThrow(columns[0]));
                if (name == null) throw new Core.Failure(INVALID);
                files.add(new Core.Source() {
                    public String id() { return key; }
                    public String name() { return name; }
                    public InputStream open() throws IOException {
                        InputStream input = resolver.openInputStream(uri);
                        if (input == null) throw new IOException();
                        return input;
                    }
                });
            }
        }
        return Core.check(files);
    }

    static Intent archive() {
        return picker(Intent.ACTION_CREATE_DOCUMENT, "application/zip")
                .putExtra(Intent.EXTRA_TITLE, "LeafLace.zip");
    }

    static boolean accepts(String name, String key, long bytes, List<String> sources) {
        return name != null && name.toLowerCase(Locale.ROOT).endsWith(".zip")
                && bytes == 0 && !sources.contains(key);
    }

    static void save(ContentResolver resolver, Uri uri, List<Core.Source> pages) throws IOException {
        String key = id(uri);
        List<String> sources = new ArrayList<>(pages.size());
        for (Core.Source page : pages) sources.add(page.id());
        String name;
        String[] columns = {OpenableColumns.DISPLAY_NAME};
        try (Cursor cursor = resolver.query(uri, columns, null, null, null)) {
            if (cursor == null || !cursor.moveToFirst()) throw new Core.Failure(WRITE_ERROR);
            name = cursor.getString(cursor.getColumnIndexOrThrow(columns[0]));
        }
        // ACTION_CREATE_DOCUMENT requests a new file. Use non-truncating mode and
        // check the opened descriptor itself before writing or cleaning up.
        boolean created = false;
        try (ParcelFileDescriptor fd = resolver.openFileDescriptor(uri, "rw")) {
            if (fd == null) throw new Core.Failure(WRITE_ERROR);
            if (!accepts(name, key, fd.getStatSize(), sources)) throw new Core.Failure(EXISTS);
            created = true;
            try (OutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(fd)) {
                Core.write(pages, out);
            }
        } catch (IOException | RuntimeException failure) {
            if (created) {
                try { DocumentsContract.deleteDocument(resolver, uri); }
                catch (IOException | RuntimeException ignored) { /* Provider may deny deletion. */ }
            }
            throw failure;
        }
    }
}
