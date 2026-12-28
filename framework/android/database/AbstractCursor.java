package android.database;

import android.content.ContentResolver;
import android.net.Uri;
import android.os.Bundle;

public abstract class AbstractCursor implements CrossProcessCursor {
    protected int mPos = -1;
    protected boolean mClosed;
    @Deprecated
    protected ContentResolver mContentResolver;
    private Uri uri;
    private final DataSetObservable data = new DataSetObservable();
    private final ContentObservable content = new ContentObservable();
    private ContentObserver self;
    private Bundle extras = Bundle.EMPTY;

    public abstract int getCount();
    public abstract String[] getColumnNames();
    public abstract String getString(int i);
    public abstract short getShort(int i);
    public abstract int getInt(int i);
    public abstract long getLong(int i);
    public abstract float getFloat(int i);
    public abstract double getDouble(int i);
    public abstract boolean isNull(int i);

    public int getType(int i) {
        return FIELD_TYPE_STRING;
    }

    public byte[] getBlob(int i) {
        throw new UnsupportedOperationException("getBlob is not supported");
    }

    public int getColumnCount() {
        return getColumnNames().length;
    }

    public void deactivate() {
        data.notifyInvalidated();
    }

    public boolean requery() {
        data.notifyChanged();
        return true;
    }

    public boolean isClosed() {
        return mClosed;
    }

    public void close() {
        mClosed = true;
        content.unregisterAll();
        if (self != null) mContentResolver.unregisterContentObserver(self);
        self = null;
    }

    public boolean onMove(int from, int to) {
        return true;
    }

    public void copyStringToBuffer(int i, CharArrayBuffer b) {
        String s = getString(i);
        if (s == null) s = "";
        if (b.data == null || b.data.length < s.length()) b.data = s.toCharArray();
        else s.getChars(0, s.length(), b.data, 0);
        b.sizeCopied = s.length();
    }

    public final int getPosition() {
        return mPos;
    }

    public final boolean moveToPosition(int i) {
        int n = getCount();
        if (i >= n) {
            mPos = n;
            return false;
        }
        if (i < 0) {
            mPos = -1;
            return false;
        }
        if (i == mPos) return true;
        boolean ok = onMove(mPos, i);
        mPos = ok ? i : -1;
        return ok;
    }

    public final boolean move(int d) {
        return moveToPosition(mPos + d);
    }

    public final boolean moveToFirst() {
        return moveToPosition(0);
    }

    public final boolean moveToLast() {
        return moveToPosition(getCount() - 1);
    }

    public final boolean moveToNext() {
        return moveToPosition(mPos + 1);
    }

    public final boolean moveToPrevious() {
        return moveToPosition(mPos - 1);
    }

    public final boolean isFirst() {
        return mPos == 0 && getCount() != 0;
    }

    public final boolean isLast() {
        return mPos == getCount() - 1 && getCount() != 0;
    }

    public final boolean isBeforeFirst() {
        return getCount() == 0 || mPos == -1;
    }

    public final boolean isAfterLast() {
        return getCount() == 0 || mPos == getCount();
    }

    public int getColumnIndex(String name) {
        // Someone may ask with the table before it.
        int dot = name.lastIndexOf('.');
        if (dot >= 0) name = name.substring(dot + 1);
        String[] l = getColumnNames();
        for (int i = 0; i < l.length; i++) if (l[i].equalsIgnoreCase(name)) return i;
        return -1;
    }

    public int getColumnIndexOrThrow(String name) {
        int i = getColumnIndex(name);
        if (i < 0) throw new IllegalArgumentException("column '" + name + "' does not exist");
        return i;
    }

    public String getColumnName(int i) {
        return getColumnNames()[i];
    }

    public void registerContentObserver(ContentObserver o) {
        content.registerObserver(o);
    }

    public void unregisterContentObserver(ContentObserver o) {
        if (!mClosed) content.unregisterObserver(o);
    }

    public void registerDataSetObserver(DataSetObserver o) {
        data.registerObserver(o);
    }

    public void unregisterDataSetObserver(DataSetObserver o) {
        data.unregisterObserver(o);
    }

    protected void onChange(boolean own) {
        content.dispatchChange(own, null);
    }

    public void setNotificationUri(ContentResolver r, Uri u) {
        uri = u;
        mContentResolver = r;
        if (self != null) r.unregisterContentObserver(self);
        self = new ContentObserver(null) {
            public boolean deliverSelfNotifications() {
                return false;
            }

            public void onChange(boolean own) {
                AbstractCursor.this.onChange(false);
            }
        };
        r.registerContentObserver(u, true, self);
    }

    public Uri getNotificationUri() {
        return uri;
    }

    public boolean getWantsAllOnMoveCalls() {
        return false;
    }

    public void setExtras(Bundle b) {
        extras = b == null ? Bundle.EMPTY : b;
    }

    public Bundle getExtras() {
        return extras;
    }

    public Bundle respond(Bundle b) {
        return Bundle.EMPTY;
    }

    protected void checkPosition() {
        if (mPos < 0 || mPos >= getCount()) throw new CursorIndexOutOfBoundsException(mPos, getCount());
    }
}
