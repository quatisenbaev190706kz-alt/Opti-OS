package android.database.sqlite;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseErrorHandler;
import android.database.DatabaseUtils;
import android.database.DefaultDatabaseErrorHandler;
import android.database.SQLException;
import android.os.CancellationSignal;
import android.text.TextUtils;
import android.util.Log;
import android.util.Pair;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.locks.ReentrantLock;
import opti.Native;

public final class SQLiteDatabase extends SQLiteClosable {
    public static final int CONFLICT_NONE = 0, CONFLICT_ROLLBACK = 1, CONFLICT_ABORT = 2, CONFLICT_FAIL = 3, CONFLICT_IGNORE = 4, CONFLICT_REPLACE = 5;
    public static final int OPEN_READWRITE = 0, OPEN_READONLY = 1, NO_LOCALIZED_COLLATORS = 16, CREATE_IF_NECESSARY = 0x10000000, ENABLE_WRITE_AHEAD_LOGGING = 0x20000000;
    public static final int MAX_SQL_CACHE_SIZE = 100, SQLITE_MAX_LIKE_PATTERN_LENGTH = 50000;
    private static final String[] CONFLICTS = {"", " OR ROLLBACK ", " OR ABORT ", " OR FAIL ", " OR IGNORE ", " OR REPLACE "};

    public interface CursorFactory {
        Cursor newCursor(SQLiteDatabase d, SQLiteCursorDriver driver, String table, SQLiteQuery q);
    }

    @Deprecated
    public interface CustomFunction {
        void callback(String[] args);
    }

    private static final class Transaction {
        boolean marked, failed;
        SQLiteTransactionListener listener;
    }

    private long handle;
    private String path;
    private final CursorFactory factory;
    private final DatabaseErrorHandler errors;
    private boolean readOnly, ahead;
    private final ReentrantLock lock = new ReentrantLock();
    private final ArrayList<Transaction> open = new ArrayList<Transaction>();
    final ArrayList<SQLiteProgram> programs = new ArrayList<SQLiteProgram>();

    private SQLiteDatabase(String path, int flags, CursorFactory f, DatabaseErrorHandler e) {
        this.path = path;
        factory = f;
        errors = e == null ? new DefaultDatabaseErrorHandler() : e;
        readOnly = (flags & OPEN_READONLY) != 0;
        open((flags & CREATE_IF_NECESSARY) != 0);
    }

    private void open(boolean create) {
        try {
            handle = Native.sqlOpen(path, readOnly, create);
        } catch (SQLiteDatabaseCorruptException e) {
            errors.onCorruption(this);
            handle = Native.sqlOpen(path, readOnly, create);
        }
    }

    // --- opening ---

    public static SQLiteDatabase openDatabase(String path, CursorFactory f, int flags) {
        return openDatabase(path, f, flags, null);
    }

    public static SQLiteDatabase openDatabase(String path, CursorFactory f, int flags, DatabaseErrorHandler e) {
        return new SQLiteDatabase(path, flags, f, e);
    }

    public static SQLiteDatabase openOrCreateDatabase(File file, CursorFactory f) {
        return openOrCreateDatabase(file.getPath(), f);
    }

    public static SQLiteDatabase openOrCreateDatabase(String path, CursorFactory f) {
        return openDatabase(path, f, CREATE_IF_NECESSARY);
    }

    public static SQLiteDatabase openOrCreateDatabase(String path, CursorFactory f, DatabaseErrorHandler e) {
        return openDatabase(path, f, CREATE_IF_NECESSARY, e);
    }

    public static SQLiteDatabase create(CursorFactory f) {
        return openDatabase(":memory:", f, CREATE_IF_NECESSARY);
    }

    public static boolean deleteDatabase(File f) {
        boolean gone = f.delete();
        for (String s : new String[] {"-journal", "-shm", "-wal"}) gone |= new File(f.getPath() + s).delete();
        return gone;
    }

    public static int releaseMemory() {
        return 0;
    }

    long handle() {
        if (handle == 0) throw new IllegalStateException("attempt to re-open an already-closed object: " + this);
        return handle;
    }

    public boolean isOpen() {
        return handle != 0;
    }

    public final String getPath() {
        return path;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public void reopenReadWrite() {
        if (!readOnly) return;
        Native.sqlClose(handle);
        readOnly = false;
        open(false);
    }

    protected void onAllReferencesReleased() {
        if (handle != 0) Native.sqlClose(handle);
        handle = 0;
    }

    // --- one at a time; a transaction keeps others out until its end ---

    void lock() {
        lock.lock();
    }

    void unlock() {
        lock.unlock();
    }

    /** What to do about an error of SQLite: a broken file is reported before anything else. */
    void failed(SQLiteException e) {
        if (e instanceof SQLiteDatabaseCorruptException) errors.onCorruption(this);
        throw e;
    }

    @Deprecated
    public void setLockingEnabled(boolean on) {}

    @Deprecated
    public boolean isDbLockedByOtherThreads() {
        return false;
    }

    public boolean isDbLockedByCurrentThread() {
        return lock.isHeldByCurrentThread();
    }

    private void begin(String how, SQLiteTransactionListener l) {
        lock();
        boolean ok = false;
        try {
            if (open.isEmpty()) exec("BEGIN " + how, null);
            Transaction t = new Transaction();
            t.listener = l;
            open.add(t);
            ok = true;
            if (l != null) l.onBegin();
        } finally {
            if (!ok) unlock();
        }
    }

    public void beginTransaction() {
        begin("EXCLUSIVE", null);
    }

    public void beginTransactionNonExclusive() {
        begin("IMMEDIATE", null);
    }

    public void beginTransactionWithListener(SQLiteTransactionListener l) {
        begin("EXCLUSIVE", l);
    }

    public void beginTransactionWithListenerNonExclusive(SQLiteTransactionListener l) {
        begin("IMMEDIATE", l);
    }

    private Transaction top() {
        if (open.isEmpty() || !lock.isHeldByCurrentThread()) throw new IllegalStateException("Cannot perform this operation because there is no current transaction.");
        return open.get(open.size() - 1);
    }

    public void setTransactionSuccessful() {
        if (top().marked) throw new IllegalStateException("Cannot perform this operation because the transaction has already been marked successful.  The only thing you can do now is call endTransaction().");
        top().marked = true;
    }

    public void endTransaction() {
        Transaction t = top();
        boolean good = t.marked && !t.failed;
        try {
            if (t.listener != null) {
                try {
                    if (good) t.listener.onCommit();
                    else t.listener.onRollback();
                } catch (RuntimeException e) {
                    good = false;
                    throw e;
                }
            }
        } finally {
            open.remove(open.size() - 1);
            try {
                if (!open.isEmpty()) open.get(open.size() - 1).failed |= !good;
                else if (isOpen()) exec(good ? "COMMIT" : "ROLLBACK", null);
            } finally {
                unlock();
            }
        }
    }

    public boolean inTransaction() {
        return !open.isEmpty() && lock.isHeldByCurrentThread();
    }

    private boolean yield(boolean good, long ms) {
        if (!lock.hasQueuedThreads()) return false;
        SQLiteTransactionListener l = top().listener;
        if (good) setTransactionSuccessful();
        endTransaction();
        if (ms > 0) android.os.SystemClock.sleep(ms);
        else Thread.yield();
        begin("EXCLUSIVE", l);
        return true;
    }

    @Deprecated
    public boolean yieldIfContended() {
        return yield(true, 0);
    }

    public boolean yieldIfContendedSafely() {
        return yield(true, 0);
    }

    public boolean yieldIfContendedSafely(long ms) {
        return yield(true, ms);
    }

    // --- statements ---

    private int exec(String sql, Object[] args) {
        SQLiteStatement s = new SQLiteStatement(this, sql, args);
        try {
            return s.executeUpdateDelete();
        } finally {
            s.close();
        }
    }

    public void execSQL(String sql) throws SQLException {
        execSQL(sql, null);
    }

    public void execSQL(String sql, Object[] args) throws SQLException {
        acquireReference();
        try {
            exec(sql, args);
        } finally {
            releaseReference();
        }
    }

    public SQLiteStatement compileStatement(String sql) throws SQLException {
        return new SQLiteStatement(this, sql, null);
    }

    public void validateSql(String sql, CancellationSignal c) {
        compileStatement(sql).close();
    }

    // --- queries ---

    private final class Driver implements SQLiteCursorDriver {
        private final String sql, table;
        private SQLiteQuery query;

        Driver(String sql, String table) {
            this.sql = sql;
            this.table = table;
        }

        public Cursor query(CursorFactory f, String[] args) {
            query = new SQLiteQuery(SQLiteDatabase.this, sql, args);
            if (args != null) for (int i = 0; i < args.length; i++) {
                if (args[i] != null) continue;
                query.close();
                throw new IllegalArgumentException("the bind value at index " + (i + 1) + " is null");
            }
            boolean ok = false;
            try {
                Cursor c = f == null ? new SQLiteCursor(this, table, query) : f.newCursor(SQLiteDatabase.this, this, table, query);
                ok = true;
                return c;
            } finally {
                if (!ok) query.close();
            }
        }

        public void setBindArguments(String[] args) {
            query.bindAllArgsAsStrings(args);
        }

        public void cursorDeactivated() {}
        public void cursorRequeried(Cursor c) {}
        public void cursorClosed() {}
    }

    public Cursor rawQueryWithFactory(CursorFactory f, String sql, String[] args, String table) {
        return new Driver(sql, table).query(f != null ? f : factory, args);
    }

    public Cursor rawQueryWithFactory(CursorFactory f, String sql, String[] args, String table, CancellationSignal c) {
        if (c != null) c.throwIfCanceled();
        return rawQueryWithFactory(f, sql, args, table);
    }

    public Cursor rawQuery(String sql, String[] args) {
        return rawQueryWithFactory(null, sql, args, null);
    }

    public Cursor rawQuery(String sql, String[] args, CancellationSignal c) {
        return rawQueryWithFactory(null, sql, args, null, c);
    }

    public Cursor queryWithFactory(CursorFactory f, boolean distinct, String table, String[] columns, String where, String[] args, String group, String having, String order, String limit) {
        return rawQueryWithFactory(f, SQLiteQueryBuilder.buildQueryString(distinct, table, columns, where, group, having, order, limit), args, table);
    }

    public Cursor queryWithFactory(CursorFactory f, boolean distinct, String table, String[] columns, String where, String[] args, String group, String having, String order, String limit, CancellationSignal c) {
        if (c != null) c.throwIfCanceled();
        return queryWithFactory(f, distinct, table, columns, where, args, group, having, order, limit);
    }

    public Cursor query(boolean distinct, String table, String[] columns, String where, String[] args, String group, String having, String order, String limit) {
        return queryWithFactory(null, distinct, table, columns, where, args, group, having, order, limit);
    }

    public Cursor query(boolean distinct, String table, String[] columns, String where, String[] args, String group, String having, String order, String limit, CancellationSignal c) {
        return queryWithFactory(null, distinct, table, columns, where, args, group, having, order, limit, c);
    }

    public Cursor query(String table, String[] columns, String where, String[] args, String group, String having, String order) {
        return query(false, table, columns, where, args, group, having, order, null);
    }

    public Cursor query(String table, String[] columns, String where, String[] args, String group, String having, String order, String limit) {
        return query(false, table, columns, where, args, group, having, order, limit);
    }

    // --- changes ---

    public long insertWithOnConflict(String table, String nullColumn, ContentValues v, int conflict) {
        StringBuilder names = new StringBuilder(), marks = new StringBuilder();
        int n = v == null ? 0 : v.size();
        Object[] args = new Object[n];
        int i = 0;
        if (n > 0) for (String k : v.keySet()) {
            names.append(i > 0 ? "," : "").append(k);
            marks.append(i > 0 ? ",?" : "?");
            args[i++] = v.get(k);
        }
        else {
            names.append(nullColumn);
            marks.append("NULL");
        }
        SQLiteStatement s = new SQLiteStatement(this, "INSERT" + CONFLICTS[conflict] + " INTO " + table + '(' + names + ") VALUES (" + marks + ')', args);
        try {
            return s.executeInsert();
        } finally {
            s.close();
        }
    }

    public long insertOrThrow(String table, String nullColumn, ContentValues v) throws SQLException {
        return insertWithOnConflict(table, nullColumn, v, CONFLICT_NONE);
    }

    public long insert(String table, String nullColumn, ContentValues v) {
        try {
            return insertWithOnConflict(table, nullColumn, v, CONFLICT_NONE);
        } catch (SQLException e) {
            Log.e("SQLiteDatabase", "Error inserting " + v, e);
            return -1;
        }
    }

    public long replaceOrThrow(String table, String nullColumn, ContentValues v) throws SQLException {
        return insertWithOnConflict(table, nullColumn, v, CONFLICT_REPLACE);
    }

    public long replace(String table, String nullColumn, ContentValues v) {
        try {
            return insertWithOnConflict(table, nullColumn, v, CONFLICT_REPLACE);
        } catch (SQLException e) {
            Log.e("SQLiteDatabase", "Error inserting " + v, e);
            return -1;
        }
    }

    public int delete(String table, String where, String[] args) {
        return exec("DELETE FROM " + table + (TextUtils.isEmpty(where) ? "" : " WHERE " + where), args);
    }

    public int update(String table, ContentValues v, String where, String[] args) {
        return updateWithOnConflict(table, v, where, args, CONFLICT_NONE);
    }

    public int updateWithOnConflict(String table, ContentValues v, String where, String[] args, int conflict) {
        if (v == null || v.size() == 0) throw new IllegalArgumentException("Empty values");
        StringBuilder b = new StringBuilder("UPDATE ").append(CONFLICTS[conflict]).append(table).append(" SET ");
        Object[] all = new Object[v.size() + (args == null ? 0 : args.length)];
        int i = 0;
        for (String k : v.keySet()) {
            b.append(i > 0 ? "," : "").append(k).append("=?");
            all[i++] = v.get(k);
        }
        if (args != null) System.arraycopy(args, 0, all, i, args.length);
        if (!TextUtils.isEmpty(where)) b.append(" WHERE ").append(where);
        return exec(b.toString(), all);
    }

    @Deprecated
    public void markTableSyncable(String table, String deleted) {}

    @Deprecated
    public void markTableSyncable(String table, String key, String update) {}

    // --- settings ---

    public int getVersion() {
        return (int) DatabaseUtils.longForQuery(this, "PRAGMA user_version;", null);
    }

    public void setVersion(int v) {
        execSQL("PRAGMA user_version = " + v);
    }

    public boolean needUpgrade(int v) {
        return v > getVersion();
    }

    public long getPageSize() {
        return DatabaseUtils.longForQuery(this, "PRAGMA page_size;", null);
    }

    public void setPageSize(long n) {
        execSQL("PRAGMA page_size = " + n);
    }

    public long getMaximumSize() {
        return DatabaseUtils.longForQuery(this, "PRAGMA max_page_count;", null) * getPageSize();
    }

    public long setMaximumSize(long n) {
        long page = getPageSize(), pages = (n + page - 1) / page;
        return DatabaseUtils.longForQuery(this, "PRAGMA max_page_count = " + pages, null) * page;
    }

    public void setForeignKeyConstraintsEnabled(boolean on) {
        if (inTransaction()) throw new IllegalStateException("Foreign key constraints may not be changed while in a transaction");
        execSQL("PRAGMA foreign_keys = " + (on ? 1 : 0));
    }

    /** There is one connection for all; it only remembers that this was asked for. */
    public boolean enableWriteAheadLogging() {
        if (readOnly || path.equals(":memory:")) return false;
        return ahead = true;
    }

    public void disableWriteAheadLogging() {
        ahead = false;
    }

    public boolean isWriteAheadLoggingEnabled() {
        return ahead;
    }

    public void setLocale(Locale l) {}
    public void setMaxSqlCacheSize(int n) {}

    public List<Pair<String, String>> getAttachedDbs() {
        return Collections.singletonList(new Pair<String, String>("main", path));
    }

    public boolean isDatabaseIntegrityOk() {
        return "ok".equalsIgnoreCase(DatabaseUtils.stringForQuery(this, "PRAGMA integrity_check(1);", null));
    }

    public static String findEditTable(String tables) {
        if (TextUtils.isEmpty(tables)) throw new IllegalStateException("Invalid tables");
        int space = tables.indexOf(' '), comma = tables.indexOf(',');
        int end = space > 0 && (space < comma || comma < 0) ? space : comma > 0 ? comma : tables.length();
        return tables.substring(0, end);
    }

    public String toString() {
        return "SQLiteDatabase: " + path;
    }
}
