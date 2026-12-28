package android.database.sqlite;

import opti.Native;

public final class SQLiteStatement extends SQLiteProgram {
    SQLiteStatement(SQLiteDatabase d, String sql, Object[] args) {
        super(d, sql, args);
    }

    /** Runs it up to the first row, whose first value is the result. */
    private Object[] run() {
        db.lock();
        try {
            ready();
            Object r = null;
            boolean row = false;
            while (Native.sqlStep(handle)) {
                if (!row) r = Native.sqlValue(handle, 0);
                row = true;
                if (Native.sqlReadOnly(handle)) break;
            }
            Native.sqlReset(handle);
            return row ? new Object[] {r} : null;
        } catch (SQLiteException e) {
            if (handle != 0) Native.sqlReset(handle);
            db.failed(e);
            throw e;
        } finally {
            db.unlock();
        }
    }

    public void execute() {
        run();
    }

    public int executeUpdateDelete() {
        db.lock();
        try {
            run();
            return Native.sqlChanges(db.handle());
        } finally {
            db.unlock();
        }
    }

    public long executeInsert() {
        db.lock();
        try {
            run();
            return Native.sqlChanges(db.handle()) > 0 ? Native.sqlLastId(db.handle()) : -1;
        } finally {
            db.unlock();
        }
    }

    private Object simple() {
        Object[] r = run();
        if (r == null) throw new SQLiteDoneException("not an error");
        return r[0];
    }

    public long simpleQueryForLong() {
        Object o = simple();
        return o instanceof Number ? ((Number) o).longValue() : o == null ? 0 : Long.parseLong(o.toString());
    }

    public String simpleQueryForString() {
        Object o = simple();
        return o == null ? null : o.toString();
    }
}
