package android.database.sqlite;

public final class SQLiteQuery extends SQLiteProgram {
    SQLiteQuery(SQLiteDatabase d, String sql, String[] args) {
        super(d, sql, args);
    }

    public String toString() {
        return "SQLiteQuery: " + sql;
    }
}
