package android.database;

import android.content.ContentResolver;
import android.net.Uri;
import android.os.Bundle;
import java.io.Closeable;

public interface Cursor extends Closeable {
    int FIELD_TYPE_NULL = 0, FIELD_TYPE_INTEGER = 1, FIELD_TYPE_FLOAT = 2, FIELD_TYPE_STRING = 3, FIELD_TYPE_BLOB = 4;

    int getCount();
    int getPosition();
    boolean move(int d);
    boolean moveToPosition(int i);
    boolean moveToFirst();
    boolean moveToLast();
    boolean moveToNext();
    boolean moveToPrevious();
    boolean isFirst();
    boolean isLast();
    boolean isBeforeFirst();
    boolean isAfterLast();
    int getColumnIndex(String name);
    int getColumnIndexOrThrow(String name) throws IllegalArgumentException;
    String getColumnName(int i);
    String[] getColumnNames();
    int getColumnCount();
    byte[] getBlob(int i);
    String getString(int i);
    void copyStringToBuffer(int i, CharArrayBuffer b);
    short getShort(int i);
    int getInt(int i);
    long getLong(int i);
    float getFloat(int i);
    double getDouble(int i);
    int getType(int i);
    boolean isNull(int i);
    @Deprecated
    void deactivate();
    @Deprecated
    boolean requery();
    void close();
    boolean isClosed();
    void registerContentObserver(ContentObserver o);
    void unregisterContentObserver(ContentObserver o);
    void registerDataSetObserver(DataSetObserver o);
    void unregisterDataSetObserver(DataSetObserver o);
    void setNotificationUri(ContentResolver r, Uri u);
    Uri getNotificationUri();
    boolean getWantsAllOnMoveCalls();
    void setExtras(Bundle b);
    Bundle getExtras();
    Bundle respond(Bundle b);
}
