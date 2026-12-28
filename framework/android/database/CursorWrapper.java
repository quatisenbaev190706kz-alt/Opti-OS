package android.database;

import android.content.ContentResolver;
import android.net.Uri;
import android.os.Bundle;

public class CursorWrapper implements Cursor {
    protected final Cursor mCursor;

    public CursorWrapper(Cursor c) {
        mCursor = c;
    }

    public Cursor getWrappedCursor() {
        return mCursor;
    }

    public int getCount() {
        return mCursor.getCount();
    }

    public int getPosition() {
        return mCursor.getPosition();
    }

    public boolean move(int d) {
        return mCursor.move(d);
    }

    public boolean moveToPosition(int i) {
        return mCursor.moveToPosition(i);
    }

    public boolean moveToFirst() {
        return mCursor.moveToFirst();
    }

    public boolean moveToLast() {
        return mCursor.moveToLast();
    }

    public boolean moveToNext() {
        return mCursor.moveToNext();
    }

    public boolean moveToPrevious() {
        return mCursor.moveToPrevious();
    }

    public boolean isFirst() {
        return mCursor.isFirst();
    }

    public boolean isLast() {
        return mCursor.isLast();
    }

    public boolean isBeforeFirst() {
        return mCursor.isBeforeFirst();
    }

    public boolean isAfterLast() {
        return mCursor.isAfterLast();
    }

    public int getColumnIndex(String name) {
        return mCursor.getColumnIndex(name);
    }

    public int getColumnIndexOrThrow(String name) {
        return mCursor.getColumnIndexOrThrow(name);
    }

    public String getColumnName(int i) {
        return mCursor.getColumnName(i);
    }

    public String[] getColumnNames() {
        return mCursor.getColumnNames();
    }

    public int getColumnCount() {
        return mCursor.getColumnCount();
    }

    public byte[] getBlob(int i) {
        return mCursor.getBlob(i);
    }

    public String getString(int i) {
        return mCursor.getString(i);
    }

    public void copyStringToBuffer(int i, CharArrayBuffer b) {
        mCursor.copyStringToBuffer(i, b);
    }

    public short getShort(int i) {
        return mCursor.getShort(i);
    }

    public int getInt(int i) {
        return mCursor.getInt(i);
    }

    public long getLong(int i) {
        return mCursor.getLong(i);
    }

    public float getFloat(int i) {
        return mCursor.getFloat(i);
    }

    public double getDouble(int i) {
        return mCursor.getDouble(i);
    }

    public int getType(int i) {
        return mCursor.getType(i);
    }

    public boolean isNull(int i) {
        return mCursor.isNull(i);
    }

    public void deactivate() {
        mCursor.deactivate();
    }

    public boolean requery() {
        return mCursor.requery();
    }

    public void close() {
        mCursor.close();
    }

    public boolean isClosed() {
        return mCursor.isClosed();
    }

    public void registerContentObserver(ContentObserver o) {
        mCursor.registerContentObserver(o);
    }

    public void unregisterContentObserver(ContentObserver o) {
        mCursor.unregisterContentObserver(o);
    }

    public void registerDataSetObserver(DataSetObserver o) {
        mCursor.registerDataSetObserver(o);
    }

    public void unregisterDataSetObserver(DataSetObserver o) {
        mCursor.unregisterDataSetObserver(o);
    }

    public void setNotificationUri(ContentResolver r, Uri u) {
        mCursor.setNotificationUri(r, u);
    }

    public Uri getNotificationUri() {
        return mCursor.getNotificationUri();
    }

    public boolean getWantsAllOnMoveCalls() {
        return mCursor.getWantsAllOnMoveCalls();
    }

    public void setExtras(Bundle b) {
        mCursor.setExtras(b);
    }

    public Bundle getExtras() {
        return mCursor.getExtras();
    }

    public Bundle respond(Bundle b) {
        return mCursor.respond(b);
    }
}
