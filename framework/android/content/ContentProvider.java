package android.content;

import android.content.pm.ProviderInfo;
import android.content.res.AssetFileDescriptor;
import android.content.res.Configuration;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;

public abstract class ContentProvider implements ComponentCallbacks2 {
    public interface PipeDataWriter<T> {
        void writeDataToPipe(ParcelFileDescriptor out, Uri u, String type, Bundle options, T args);
    }

    private Context context;
    private String read, write;

    public abstract boolean onCreate();
    public abstract Cursor query(Uri u, String[] columns, String where, String[] args, String order);
    public abstract String getType(Uri u);
    public abstract Uri insert(Uri u, ContentValues v);
    public abstract int delete(Uri u, String where, String[] args);
    public abstract int update(Uri u, ContentValues v, String where, String[] args);

    public void attachInfo(Context c, ProviderInfo i) {
        if (context != null) return;
        context = c;
        if (i != null) {
            read = i.readPermission;
            write = i.writePermission;
        }
        onCreate();
    }

    public final Context getContext() {
        return context;
    }

    public final String getCallingPackage() {
        return context == null ? null : context.getPackageName();
    }

    public Cursor query(Uri u, String[] columns, String where, String[] args, String order, CancellationSignal c) {
        return query(u, columns, where, args, order);
    }

    public Uri canonicalize(Uri u) {
        return null;
    }

    public Uri uncanonicalize(Uri u) {
        return u;
    }

    public int bulkInsert(Uri u, ContentValues[] l) {
        for (ContentValues v : l) insert(u, v);
        return l.length;
    }

    public ContentProviderResult[] applyBatch(ArrayList<ContentProviderOperation> l) throws OperationApplicationException {
        ContentProviderResult[] r = new ContentProviderResult[l.size()];
        for (int i = 0; i < r.length; i++) r[i] = l.get(i).apply(this, r, i);
        return r;
    }

    public Bundle call(String method, String arg, Bundle extras) {
        return null;
    }

    public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        throw new FileNotFoundException("No files supported by provider at " + u);
    }

    public ParcelFileDescriptor openFile(Uri u, String mode, CancellationSignal c) throws FileNotFoundException {
        return openFile(u, mode);
    }

    public AssetFileDescriptor openAssetFile(Uri u, String mode) throws FileNotFoundException {
        ParcelFileDescriptor f = openFile(u, mode);
        return f == null ? null : new AssetFileDescriptor(f, 0, -1);
    }

    public AssetFileDescriptor openAssetFile(Uri u, String mode, CancellationSignal c) throws FileNotFoundException {
        return openAssetFile(u, mode);
    }

    /** The file is in the column _data. */
    protected final ParcelFileDescriptor openFileHelper(Uri u, String mode) throws FileNotFoundException {
        Cursor c = query(u, new String[] {"_data"}, null, null, null);
        String path = null;
        if (c != null) {
            if (c.getCount() != 1) {
                int n = c.getCount();
                c.close();
                throw new FileNotFoundException(n == 0 ? "No entry for " + u : "Multiple items at " + u);
            }
            c.moveToFirst();
            int i = c.getColumnIndex("_data");
            path = i >= 0 ? c.getString(i) : null;
            c.close();
        }
        if (path == null) throw new FileNotFoundException("Column _data not found.");
        return ParcelFileDescriptor.open(new File(path), ParcelFileDescriptor.parseMode(mode));
    }

    public String[] getStreamTypes(Uri u, String filter) {
        return null;
    }

    public AssetFileDescriptor openTypedAssetFile(Uri u, String filter, Bundle options) throws FileNotFoundException {
        if ("*/*".equals(filter)) return openAssetFile(u, "r");
        String type = getType(u);
        if (type != null && ClipDescription.compareMimeTypes(type, filter)) return openAssetFile(u, "r");
        throw new FileNotFoundException("Can't open " + u + " as type " + filter);
    }

    public AssetFileDescriptor openTypedAssetFile(Uri u, String filter, Bundle options, CancellationSignal c) throws FileNotFoundException {
        return openTypedAssetFile(u, filter, options);
    }

    public <T> ParcelFileDescriptor openPipeHelper(final Uri u, final String type, final Bundle options, final T args, final PipeDataWriter<T> writer) throws FileNotFoundException {
        try {
            final ParcelFileDescriptor[] p = ParcelFileDescriptor.createPipe();
            new Thread("Pipe") {
                public void run() {
                    writer.writeDataToPipe(p[1], u, type, options, args);
                    try {
                        p[1].close();
                    } catch (IOException e) {}
                }
            }.start();
            return p[0];
        } catch (IOException e) {
            throw new FileNotFoundException("failure making pipe");
        }
    }

    protected boolean isTemporary() {
        return false;
    }

    public final String getReadPermission() {
        return read;
    }

    protected final void setReadPermission(String s) {
        read = s;
    }

    public final String getWritePermission() {
        return write;
    }

    protected final void setWritePermission(String s) {
        write = s;
    }

    public void onConfigurationChanged(Configuration c) {}
    public void onLowMemory() {}
    public void onTrimMemory(int level) {}
    public void shutdown() {}
    public void dump(FileDescriptor f, PrintWriter w, String[] args) {}
}
