package android.content;

import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import java.io.FileNotFoundException;
import java.util.ArrayList;

public class ContentProviderClient {
    private final ContentProvider provider;

    ContentProviderClient(ContentProvider p) {
        provider = p;
    }

    public Cursor query(Uri u, String[] columns, String where, String[] args, String order) throws RemoteException {
        return provider.query(u, columns, where, args, order);
    }

    public Cursor query(Uri u, String[] columns, String where, String[] args, String order, CancellationSignal c) throws RemoteException {
        return provider.query(u, columns, where, args, order, c);
    }

    public String getType(Uri u) throws RemoteException {
        return provider.getType(u);
    }

    public String[] getStreamTypes(Uri u, String filter) throws RemoteException {
        return provider.getStreamTypes(u, filter);
    }

    public final Uri canonicalize(Uri u) throws RemoteException {
        return provider.canonicalize(u);
    }

    public final Uri uncanonicalize(Uri u) throws RemoteException {
        return provider.uncanonicalize(u);
    }

    public Uri insert(Uri u, ContentValues v) throws RemoteException {
        return provider.insert(u, v);
    }

    public int bulkInsert(Uri u, ContentValues[] l) throws RemoteException {
        return provider.bulkInsert(u, l);
    }

    public int delete(Uri u, String where, String[] args) throws RemoteException {
        return provider.delete(u, where, args);
    }

    public int update(Uri u, ContentValues v, String where, String[] args) throws RemoteException {
        return provider.update(u, v, where, args);
    }

    public ParcelFileDescriptor openFile(Uri u, String mode) throws RemoteException, FileNotFoundException {
        return provider.openFile(u, mode);
    }

    public ParcelFileDescriptor openFile(Uri u, String mode, CancellationSignal c) throws RemoteException, FileNotFoundException {
        return provider.openFile(u, mode, c);
    }

    public AssetFileDescriptor openAssetFile(Uri u, String mode) throws RemoteException, FileNotFoundException {
        return provider.openAssetFile(u, mode);
    }

    public AssetFileDescriptor openAssetFile(Uri u, String mode, CancellationSignal c) throws RemoteException, FileNotFoundException {
        return provider.openAssetFile(u, mode, c);
    }

    public final AssetFileDescriptor openTypedAssetFileDescriptor(Uri u, String type, Bundle options) throws RemoteException, FileNotFoundException {
        return provider.openTypedAssetFile(u, type, options);
    }

    public final AssetFileDescriptor openTypedAssetFileDescriptor(Uri u, String type, Bundle options, CancellationSignal c) throws RemoteException, FileNotFoundException {
        return provider.openTypedAssetFile(u, type, options, c);
    }

    public ContentProviderResult[] applyBatch(ArrayList<ContentProviderOperation> l) throws RemoteException, OperationApplicationException {
        return provider.applyBatch(l);
    }

    public Bundle call(String method, String arg, Bundle extras) throws RemoteException {
        return provider.call(method, arg, extras);
    }

    public ContentProvider getLocalContentProvider() {
        return provider;
    }

    public boolean release() {
        return true;
    }
}
