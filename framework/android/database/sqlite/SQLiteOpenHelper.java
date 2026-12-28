package android.database.sqlite;

import android.content.Context;
import android.database.DatabaseErrorHandler;

public abstract class SQLiteOpenHelper {
    private final Context context;
    private final String name;
    private final SQLiteDatabase.CursorFactory factory;
    private final int version;
    private final DatabaseErrorHandler errors;
    private SQLiteDatabase db;
    private boolean opening, ahead;

    public SQLiteOpenHelper(Context c, String name, SQLiteDatabase.CursorFactory f, int version) {
        this(c, name, f, version, null);
    }

    public SQLiteOpenHelper(Context c, String name, SQLiteDatabase.CursorFactory f, int version, DatabaseErrorHandler e) {
        if (version < 1) throw new IllegalArgumentException("Version must be >= 1, was " + version);
        context = c;
        this.name = name;
        factory = f;
        this.version = version;
        errors = e;
    }

    public String getDatabaseName() {
        return name;
    }

    public void setWriteAheadLoggingEnabled(boolean on) {
        ahead = on;
    }

    public SQLiteDatabase getWritableDatabase() {
        synchronized (this) {
            return open();
        }
    }

    public SQLiteDatabase getReadableDatabase() {
        synchronized (this) {
            return open();
        }
    }

    private SQLiteDatabase open() {
        if (db != null && db.isOpen()) return db;
        if (opening) throw new IllegalStateException("getDatabase called recursively");
        SQLiteDatabase d = null;
        opening = true;
        boolean ok = false;
        try {
            d = name == null ? SQLiteDatabase.create(factory) : context.openOrCreateDatabase(name, ahead ? Context.MODE_ENABLE_WRITE_AHEAD_LOGGING : 0, factory, errors);
            onConfigure(d);
            int was = d.getVersion();
            if (was != version) {
                d.beginTransaction();
                try {
                    if (was == 0) onCreate(d);
                    else if (was > version) onDowngrade(d, was, version);
                    else onUpgrade(d, was, version);
                    d.setVersion(version);
                    d.setTransactionSuccessful();
                } finally {
                    d.endTransaction();
                }
            }
            onOpen(d);
            ok = true;
            return db = d;
        } finally {
            opening = false;
            if (!ok && d != null) d.close();
        }
    }

    public synchronized void close() {
        if (opening) throw new IllegalStateException("Closed during initialization");
        if (db != null && db.isOpen()) db.close();
        db = null;
    }

    public void onConfigure(SQLiteDatabase d) {}
    public abstract void onCreate(SQLiteDatabase d);
    public abstract void onUpgrade(SQLiteDatabase d, int from, int to);

    public void onDowngrade(SQLiteDatabase d, int from, int to) {
        throw new SQLiteException("Can't downgrade database from version " + from + " to " + to);
    }

    public void onOpen(SQLiteDatabase d) {}
}
