package android.content;

import android.content.res.AssetFileDescriptor;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import opti.Parts;

/** Finds the provider of a URI. Only those of the app itself exist, and the settings. */
public abstract class ContentResolver {
    public static final String SCHEME_CONTENT = "content", SCHEME_ANDROID_RESOURCE = "android.resource", SCHEME_FILE = "file";
    public static final String CURSOR_ITEM_BASE_TYPE = "vnd.android.cursor.item", CURSOR_DIR_BASE_TYPE = "vnd.android.cursor.dir", ANY_CURSOR_ITEM_TYPE = "vnd.android.cursor.item/*";
    public static final String EXTRA_SIZE = "android.content.extra.SIZE", EXTRA_REFRESH_SUPPORTED = "android.content.extra.REFRESH_SUPPORTED";
    public static final String SYNC_EXTRAS_MANUAL = "force", SYNC_EXTRAS_EXPEDITED = "expedited", SYNC_EXTRAS_UPLOAD = "upload", SYNC_EXTRAS_INITIALIZE = "initialize", SYNC_EXTRAS_IGNORE_SETTINGS = "ignore_settings", SYNC_EXTRAS_IGNORE_BACKOFF = "ignore_backoff", SYNC_EXTRAS_DO_NOT_RETRY = "do_not_retry";
    public static final int SYNC_OBSERVER_TYPE_SETTINGS = 1, SYNC_OBSERVER_TYPE_PENDING = 2, SYNC_OBSERVER_TYPE_ACTIVE = 4;

    private static final class Watch {
        Uri uri;
        boolean below;
        ContentObserver observer;
    }

    private static final ArrayList<Watch> watches = new ArrayList<Watch>();
    private final Context context;

    public ContentResolver(Context c) {
        context = c;
    }

    private static ContentProvider provider(Uri u) {
        return SCHEME_CONTENT.equals(u.getScheme()) ? Parts.provider(u.getAuthority()) : null;
    }

    private static ContentProvider need(Uri u) {
        ContentProvider p = provider(u);
        if (p == null) throw new IllegalArgumentException("Unknown URL " + u);
        return p;
    }

    public final String getType(Uri u) {
        if (SCHEME_ANDROID_RESOURCE.equals(u.getScheme())) {
            String s = u.getLastPathSegment();
            return s == null ? null : android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(android.webkit.MimeTypeMap.getFileExtensionFromUrl(s));
        }
        ContentProvider p = provider(u);
        return p == null ? null : p.getType(u);
    }

    public String[] getStreamTypes(Uri u, String filter) {
        ContentProvider p = provider(u);
        return p == null ? null : p.getStreamTypes(u, filter);
    }

    public final Cursor query(Uri u, String[] columns, String where, String[] args, String order) {
        return query(u, columns, where, args, order, null);
    }

    public final Cursor query(Uri u, String[] columns, String where, String[] args, String order, CancellationSignal c) {
        ContentProvider p = provider(u);
        if (p == null) return null;
        Cursor r = p.query(u, columns, where, args, order, c);
        // Has it run before the caller goes on.
        if (r != null) r.getCount();
        return r;
    }

    public final Uri canonicalize(Uri u) {
        ContentProvider p = provider(u);
        return p == null ? null : p.canonicalize(u);
    }

    public final Uri uncanonicalize(Uri u) {
        ContentProvider p = provider(u);
        return p == null ? null : p.uncanonicalize(u);
    }

    public final Uri insert(Uri u, ContentValues v) {
        return need(u).insert(u, v);
    }

    public final int bulkInsert(Uri u, ContentValues[] l) {
        return need(u).bulkInsert(u, l);
    }

    public final int delete(Uri u, String where, String[] args) {
        return need(u).delete(u, where, args);
    }

    public final int update(Uri u, ContentValues v, String where, String[] args) {
        return need(u).update(u, v, where, args);
    }

    public ContentProviderResult[] applyBatch(String authority, ArrayList<ContentProviderOperation> l) throws RemoteException, OperationApplicationException {
        ContentProvider p = Parts.provider(authority);
        if (p == null) throw new IllegalArgumentException("Unknown authority " + authority);
        return p.applyBatch(l);
    }

    public final Bundle call(Uri u, String method, String arg, Bundle extras) {
        return need(u).call(method, arg, extras);
    }

    public final ContentProviderClient acquireContentProviderClient(Uri u) {
        ContentProvider p = provider(u);
        return p == null ? null : new ContentProviderClient(p);
    }

    public final ContentProviderClient acquireContentProviderClient(String authority) {
        ContentProvider p = Parts.provider(authority);
        return p == null ? null : new ContentProviderClient(p);
    }

    public final ContentProviderClient acquireUnstableContentProviderClient(Uri u) {
        return acquireContentProviderClient(u);
    }

    public final ContentProviderClient acquireUnstableContentProviderClient(String authority) {
        return acquireContentProviderClient(authority);
    }

    // --- files ---

    private int resource(Uri u) throws FileNotFoundException {
        List<String> l = u.getPathSegments();
        int id = 0;
        try {
            if (l.size() == 1) id = Integer.parseInt(l.get(0));
            else if (l.size() == 2) id = context.getResources().getIdentifier(l.get(1), l.get(0), u.getAuthority());
        } catch (NumberFormatException e) {}
        if (id == 0) throw new FileNotFoundException("No resource found for: " + u);
        return id;
    }

    public final InputStream openInputStream(Uri u) throws FileNotFoundException {
        if (SCHEME_ANDROID_RESOURCE.equals(u.getScheme())) try {
            return context.getResources().openRawResource(resource(u));
        } catch (Resources.NotFoundException e) {
            throw new FileNotFoundException("Resource does not exist: " + u);
        }
        if (SCHEME_FILE.equals(u.getScheme())) return new FileInputStream(u.getPath());
        AssetFileDescriptor f = openAssetFileDescriptor(u, "r");
        try {
            return f == null ? null : f.createInputStream();
        } catch (IOException e) {
            throw new FileNotFoundException("Unable to create stream");
        }
    }

    public final OutputStream openOutputStream(Uri u) throws FileNotFoundException {
        return openOutputStream(u, "w");
    }

    public final OutputStream openOutputStream(Uri u, String mode) throws FileNotFoundException {
        if (SCHEME_FILE.equals(u.getScheme())) return new FileOutputStream(u.getPath(), mode.contains("a"));
        AssetFileDescriptor f = openAssetFileDescriptor(u, mode);
        try {
            return f == null ? null : f.createOutputStream();
        } catch (IOException e) {
            throw new FileNotFoundException("Unable to create stream");
        }
    }

    public final ParcelFileDescriptor openFileDescriptor(Uri u, String mode) throws FileNotFoundException {
        AssetFileDescriptor f = openAssetFileDescriptor(u, mode);
        return f == null ? null : f.getParcelFileDescriptor();
    }

    public final ParcelFileDescriptor openFileDescriptor(Uri u, String mode, CancellationSignal c) throws FileNotFoundException {
        return openFileDescriptor(u, mode);
    }

    public final AssetFileDescriptor openAssetFileDescriptor(Uri u, String mode) throws FileNotFoundException {
        return openAssetFileDescriptor(u, mode, null);
    }

    public final AssetFileDescriptor openAssetFileDescriptor(Uri u, String mode, CancellationSignal c) throws FileNotFoundException {
        if (SCHEME_FILE.equals(u.getScheme())) return new AssetFileDescriptor(ParcelFileDescriptor.open(new File(u.getPath()), ParcelFileDescriptor.parseMode(mode)), 0, -1);
        if (SCHEME_ANDROID_RESOURCE.equals(u.getScheme())) return context.getResources().openRawResourceFd(resource(u));
        ContentProvider p = provider(u);
        if (p == null) throw new FileNotFoundException("No content provider: " + u);
        return "r".equals(mode) ? p.openTypedAssetFile(u, "*/*", null, c) : p.openAssetFile(u, mode, c);
    }

    public final AssetFileDescriptor openTypedAssetFileDescriptor(Uri u, String type, Bundle options) throws FileNotFoundException {
        return openTypedAssetFileDescriptor(u, type, options, null);
    }

    public final AssetFileDescriptor openTypedAssetFileDescriptor(Uri u, String type, Bundle options, CancellationSignal c) throws FileNotFoundException {
        ContentProvider p = provider(u);
        if (p == null) throw new FileNotFoundException("No content provider: " + u);
        return p.openTypedAssetFile(u, type, options, c);
    }

    // --- changes ---

    public final void registerContentObserver(Uri u, boolean below, ContentObserver o) {
        Watch w = new Watch();
        w.uri = u;
        w.below = below;
        w.observer = o;
        synchronized (watches) {
            watches.add(w);
        }
    }

    public final void unregisterContentObserver(ContentObserver o) {
        synchronized (watches) {
            for (int i = watches.size() - 1; i >= 0; i--) if (watches.get(i).observer == o) watches.remove(i);
        }
    }

    public void notifyChange(Uri u, ContentObserver by) {
        notifyChange(u, by, true);
    }

    public void notifyChange(Uri u, ContentObserver by, boolean sync) {
        Watch[] l;
        synchronized (watches) {
            l = watches.toArray(new Watch[0]);
        }
        String s = u.toString();
        for (Watch w : l) {
            String t = w.uri.toString();
            // Below what is watched, or above it.
            boolean hit = s.equals(t) || w.below && s.startsWith(t.endsWith("/") ? t : t + "/") || t.startsWith(s.endsWith("/") ? s : s + "/");
            if (hit && (w.observer != by || by.deliverSelfNotifications())) w.observer.dispatchChange(w.observer == by, u);
        }
    }

    public void takePersistableUriPermission(Uri u, int flags) {}
    public void releasePersistableUriPermission(Uri u, int flags) {}

    public List<UriPermission> getPersistedUriPermissions() {
        return new ArrayList<UriPermission>();
    }

    public List<UriPermission> getOutgoingPersistedUriPermissions() {
        return new ArrayList<UriPermission>();
    }

    // --- there are no accounts to synchronise ---

    @Deprecated
    public void startSync(Uri u, Bundle extras) {}
    @Deprecated
    public void cancelSync(Uri u) {}
    public static void requestSync(android.accounts.Account a, String authority, Bundle extras) {}
    public static void cancelSync(android.accounts.Account a, String authority) {}

    public static boolean getSyncAutomatically(android.accounts.Account a, String authority) {
        return false;
    }

    public static void setSyncAutomatically(android.accounts.Account a, String authority, boolean on) {}
    public static void addPeriodicSync(android.accounts.Account a, String authority, Bundle extras, long s) {}
    public static void removePeriodicSync(android.accounts.Account a, String authority, Bundle extras) {}

    public static int getIsSyncable(android.accounts.Account a, String authority) {
        return 0;
    }

    public static void setIsSyncable(android.accounts.Account a, String authority, int on) {}

    public static boolean getMasterSyncAutomatically() {
        return false;
    }

    public static void setMasterSyncAutomatically(boolean on) {}

    public static boolean isSyncActive(android.accounts.Account a, String authority) {
        return false;
    }

    public static boolean isSyncPending(android.accounts.Account a, String authority) {
        return false;
    }

    public static Object addStatusChangeListener(int mask, SyncStatusObserver o) {
        return new Object();
    }

    public static void removeStatusChangeListener(Object o) {}

    public static void validateSyncExtrasBundle(Bundle b) {}
}
