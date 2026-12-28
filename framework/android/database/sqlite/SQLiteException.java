package android.database.sqlite;

public class SQLiteException extends android.database.SQLException {
    public SQLiteException() {}

    public SQLiteException(String s) {
        super(s);
    }

    public SQLiteException(String s, Throwable cause) {
        super(s, cause);
    }
}
