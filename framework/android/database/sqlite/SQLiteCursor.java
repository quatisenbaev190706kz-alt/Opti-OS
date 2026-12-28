package android.database.sqlite;

import opti.Native;

/** Holds a stretch of the rows and reads on when somebody leaves it. */
public class SQLiteCursor extends opti.Rows {
    private static final int MOST = 1000;

    private final SQLiteCursorDriver driver;
    private final SQLiteQuery query;
    private String[] names;
    /** Values, row after row; the first is row `from`. */
    private Object[] rows;
    private int from, count = -1;

    @Deprecated
    public SQLiteCursor(SQLiteDatabase d, SQLiteCursorDriver driver, String table, SQLiteQuery q) {
        this(driver, table, q);
    }

    public SQLiteCursor(SQLiteCursorDriver driver, String table, SQLiteQuery q) {
        this.driver = driver;
        query = q;
        names = Native.sqlColumns(q.handle);
        for (int i = 0; i < names.length; i++) {
            // Old SQLite called the columns of a join "table.column".
            int dot = names[i].lastIndexOf('.');
            if (dot > 0) names[i] = names[i].substring(dot + 1);
        }
    }

    public SQLiteDatabase getDatabase() {
        return query.db;
    }

    private void read(int at) {
        if (query.handle == 0) throw new IllegalStateException("attempt to re-open an already-closed object: " + query);
        SQLiteDatabase db = query.db;
        db.lock();
        try {
            query.ready();
            Object[] r = Native.sqlRows(query.handle, at, MOST, count < 0);
            Native.sqlReset(query.handle);
            // The last one is how many rows there are.
            if (count < 0) count = ((Long) r[r.length - 1]).intValue();
            rows = r;
            from = at;
        } catch (SQLiteException e) {
            if (query.handle != 0) Native.sqlReset(query.handle);
            db.failed(e);
        } finally {
            db.unlock();
        }
    }

    public int getCount() {
        if (count < 0) read(0);
        return count;
    }

    public boolean onMove(int old, int to) {
        int n = names.length;
        if (rows == null || to < from || (to - from + 1) * n > rows.length - 1) read(to < from ? Math.max(0, to - MOST + 100) : to);
        return true;
    }

    public String[] getColumnNames() {
        return names;
    }

    protected Object value(int i) {
        return rows[(mPos - from) * names.length + i];
    }

    public boolean requery() {
        if (isClosed()) return false;
        mPos = -1;
        count = -1;
        rows = null;
        driver.cursorRequeried(this);
        return super.requery();
    }

    public void deactivate() {
        super.deactivate();
        driver.cursorDeactivated();
    }

    public void setSelectionArguments(String[] args) {
        driver.setBindArguments(args);
    }

    public void close() {
        if (isClosed()) return;
        super.close();
        rows = null;
        query.close();
        driver.cursorClosed();
    }

}
