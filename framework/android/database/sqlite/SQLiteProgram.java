package android.database.sqlite;

import opti.Native;

/** A statement and the values for its question marks. */
public abstract class SQLiteProgram extends SQLiteClosable {
    final SQLiteDatabase db;
    final String sql;
    final Object[] args;
    /** The compiled statement, 0 until it is needed. */
    long handle;

    SQLiteProgram(SQLiteDatabase d, String sql, Object[] values) {
        db = d;
        this.sql = sql.trim();
        d.acquireReference();
        d.lock();
        try {
            handle = Native.sqlPrepare(d.handle(), this.sql);
            args = new Object[Native.sqlParameters(handle)];
        } finally {
            d.unlock();
        }
        d.programs.add(this);
        if (values == null) return;
        if (values.length > args.length) {
            int n = args.length;
            close();
            throw new IllegalArgumentException("Too many bind arguments.  " + values.length + " arguments were provided but the statement needs " + n + " arguments.");
        }
        System.arraycopy(values, 0, args, 0, values.length);
    }

    /** Has the values where the statement can find them. */
    final void ready() {
        if (handle == 0) throw new IllegalStateException("attempt to re-open an already-closed object: " + this);
        Native.sqlReset(handle);
        for (int i = 0; i < args.length; i++) {
            Object o = args[i];
            if (o instanceof Boolean) o = (Boolean) o ? 1L : 0L;
            else if (o instanceof Float) o = ((Float) o).doubleValue();
            else if (o instanceof Number && !(o instanceof Double)) o = ((Number) o).longValue();
            else if (o != null && !(o instanceof Number) && !(o instanceof byte[])) o = o.toString();
            Native.sqlBind(handle, i + 1, o);
        }
    }

    private void bind(int i, Object o) {
        if (i < 1 || i > args.length) throw new IllegalArgumentException("Cannot bind argument at index " + i + " because the index is out of range.  The statement has " + args.length + " parameters.");
        args[i - 1] = o;
    }

    public void bindNull(int i) {
        bind(i, null);
    }

    public void bindLong(int i, long v) {
        bind(i, v);
    }

    public void bindDouble(int i, double v) {
        bind(i, v);
    }

    public void bindString(int i, String s) {
        if (s == null) throw new IllegalArgumentException("the bind value at index " + i + " is null");
        bind(i, s);
    }

    public void bindBlob(int i, byte[] b) {
        if (b == null) throw new IllegalArgumentException("the bind value at index " + i + " is null");
        bind(i, b);
    }

    public void clearBindings() {
        java.util.Arrays.fill(args, null);
    }

    public void bindAllArgsAsStrings(String[] l) {
        if (l != null) for (int i = l.length; i > 0; i--) bindString(i, l[i - 1]);
    }

    @Deprecated
    public final int getUniqueId() {
        return -1;
    }

    protected void onAllReferencesReleased() {
        db.programs.remove(this);
        if (handle != 0) Native.sqlFinalize(handle);
        handle = 0;
        db.releaseReference();
    }

    public String toString() {
        return "SQLiteProgram: " + sql;
    }
}
