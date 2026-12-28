package android.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteProgram;
import android.database.sqlite.SQLiteStatement;
import android.text.TextUtils;
import java.io.PrintStream;
import java.util.Locale;

public class DatabaseUtils {
    public static final int STATEMENT_SELECT = 1, STATEMENT_UPDATE = 2, STATEMENT_ATTACH = 3, STATEMENT_BEGIN = 4, STATEMENT_COMMIT = 5, STATEMENT_ABORT = 6, STATEMENT_PRAGMA = 7, STATEMENT_DDL = 8, STATEMENT_UNPREPARED = 9, STATEMENT_OTHER = 99;

    /** Puts rows in with one statement. */
    @Deprecated
    public static class InsertHelper {
        private final SQLiteDatabase db;
        private final String table;
        private ContentValues row = new ContentValues();
        private String[] names;

        public InsertHelper(SQLiteDatabase d, String table) {
            db = d;
            this.table = table;
        }

        public int getColumnIndex(String name) {
            if (names == null) {
                Cursor c = db.query(table, null, "0", null, null, null, null);
                names = c.getColumnNames();
                c.close();
            }
            for (int i = 0; i < names.length; i++) if (names[i].equalsIgnoreCase(name)) return i + 1;
            throw new IllegalArgumentException("column '" + name + "' does not exist");
        }

        public void bind(int i, String v) {
            row.put(names[i - 1], v);
        }

        public void bind(int i, long v) {
            row.put(names[i - 1], v);
        }

        public void bind(int i, int v) {
            row.put(names[i - 1], v);
        }

        public void bind(int i, double v) {
            row.put(names[i - 1], v);
        }

        public void bind(int i, float v) {
            row.put(names[i - 1], v);
        }

        public void bind(int i, boolean v) {
            row.put(names[i - 1], v);
        }

        public void bind(int i, byte[] v) {
            row.put(names[i - 1], v);
        }

        public void bindNull(int i) {
            row.putNull(names[i - 1]);
        }

        public void prepareForInsert() {
            row = new ContentValues();
        }

        public void prepareForReplace() {
            row = new ContentValues();
        }

        public long execute() {
            return db.insert(table, null, row);
        }

        public long insert(ContentValues v) {
            return db.insert(table, null, v);
        }

        public long replace(ContentValues v) {
            return db.replace(table, null, v);
        }

        public void close() {}
    }

    public static void bindObjectToProgram(SQLiteProgram p, int i, Object o) {
        if (o == null) p.bindNull(i);
        else if (o instanceof Double || o instanceof Float) p.bindDouble(i, ((Number) o).doubleValue());
        else if (o instanceof Number) p.bindLong(i, ((Number) o).longValue());
        else if (o instanceof Boolean) p.bindLong(i, (Boolean) o ? 1 : 0);
        else if (o instanceof byte[]) p.bindBlob(i, (byte[]) o);
        else p.bindString(i, o.toString());
    }

    public static int getTypeOfObject(Object o) {
        return opti.Rows.type(o);
    }

    public static void appendEscapedSQLString(StringBuilder b, String s) {
        b.append('\'').append(s.replace("'", "''")).append('\'');
    }

    public static String sqlEscapeString(String s) {
        StringBuilder b = new StringBuilder();
        appendEscapedSQLString(b, s);
        return b.toString();
    }

    public static final void appendValueToSql(StringBuilder b, Object o) {
        if (o == null) b.append("NULL");
        else if (o instanceof Boolean) b.append((Boolean) o ? '1' : '0');
        else appendEscapedSQLString(b, o.toString());
    }

    public static String concatenateWhere(String a, String b) {
        return TextUtils.isEmpty(a) ? b : TextUtils.isEmpty(b) ? a : "(" + a + ") AND (" + b + ")";
    }

    public static String[] appendSelectionArgs(String[] a, String[] b) {
        if (a == null || a.length == 0) return b;
        String[] r = new String[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    public static String getCollationKey(String s) {
        return s.toLowerCase();
    }

    public static String getHexCollationKey(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : getCollationKey(s).toCharArray()) b.append(Integer.toHexString(0x10000 | c).substring(1));
        return b.toString();
    }

    // --- one value ---

    public static long longForQuery(SQLiteDatabase d, String sql, String[] args) {
        SQLiteStatement s = d.compileStatement(sql);
        try {
            return longForQuery(s, args);
        } finally {
            s.close();
        }
    }

    public static long longForQuery(SQLiteStatement s, String[] args) {
        s.bindAllArgsAsStrings(args);
        return s.simpleQueryForLong();
    }

    public static String stringForQuery(SQLiteDatabase d, String sql, String[] args) {
        SQLiteStatement s = d.compileStatement(sql);
        try {
            return stringForQuery(s, args);
        } finally {
            s.close();
        }
    }

    public static String stringForQuery(SQLiteStatement s, String[] args) {
        s.bindAllArgsAsStrings(args);
        return s.simpleQueryForString();
    }

    public static long queryNumEntries(SQLiteDatabase d, String table) {
        return queryNumEntries(d, table, null, null);
    }

    public static long queryNumEntries(SQLiteDatabase d, String table, String where) {
        return queryNumEntries(d, table, where, null);
    }

    public static long queryNumEntries(SQLiteDatabase d, String table, String where, String[] args) {
        return longForQuery(d, "select count(*) from " + table + (TextUtils.isEmpty(where) ? "" : " where " + where), args);
    }

    // --- from a cursor ---

    public static void cursorRowToContentValues(Cursor c, ContentValues v) {
        String[] l = c.getColumnNames();
        for (int i = 0; i < l.length; i++) {
            if (c.getType(i) == Cursor.FIELD_TYPE_BLOB) v.put(l[i], c.getBlob(i));
            else v.put(l[i], c.getString(i));
        }
    }

    public static void cursorStringToContentValues(Cursor c, String name, ContentValues v) {
        cursorStringToContentValues(c, name, v, name);
    }

    public static void cursorStringToContentValues(Cursor c, String name, ContentValues v, String key) {
        v.put(key, c.getString(c.getColumnIndexOrThrow(name)));
    }

    public static void cursorIntToContentValues(Cursor c, String name, ContentValues v) {
        cursorIntToContentValues(c, name, v, name);
    }

    public static void cursorIntToContentValues(Cursor c, String name, ContentValues v, String key) {
        int i = c.getColumnIndex(name);
        v.put(key, c.isNull(i) ? null : Integer.valueOf(c.getInt(i)));
    }

    public static void cursorLongToContentValues(Cursor c, String name, ContentValues v) {
        cursorLongToContentValues(c, name, v, name);
    }

    public static void cursorLongToContentValues(Cursor c, String name, ContentValues v, String key) {
        int i = c.getColumnIndex(name);
        v.put(key, c.isNull(i) ? null : Long.valueOf(c.getLong(i)));
    }

    public static void cursorDoubleToContentValues(Cursor c, String name, ContentValues v, String key) {
        int i = c.getColumnIndex(name);
        v.put(key, c.isNull(i) ? null : Double.valueOf(c.getDouble(i)));
    }

    // --- for reading ---

    public static void dumpCursor(Cursor c) {
        dumpCursor(c, System.out);
    }

    public static void dumpCursor(Cursor c, PrintStream out) {
        out.print(dumpCursorToString(c));
    }

    public static String dumpCursorToString(Cursor c) {
        StringBuilder b = new StringBuilder(">>>>> Dumping cursor " + c + "\n");
        if (c != null) {
            int at = c.getPosition();
            c.moveToPosition(-1);
            while (c.moveToNext()) b.append(dumpCurrentRowToString(c));
            c.moveToPosition(at);
        }
        return b.append("<<<<<\n").toString();
    }

    public static void dumpCurrentRow(Cursor c) {
        System.out.print(dumpCurrentRowToString(c));
    }

    public static String dumpCurrentRowToString(Cursor c) {
        StringBuilder b = new StringBuilder(c.getPosition() + " {\n");
        String[] l = c.getColumnNames();
        for (int i = 0; i < l.length; i++) b.append("   ").append(l[i]).append('=').append(c.getType(i) == Cursor.FIELD_TYPE_BLOB ? "<unprintable>" : c.getString(i)).append('\n');
        return b.append("}\n").toString();
    }

    public static int getSqlStatementType(String sql) {
        String s = sql.trim();
        if (s.length() < 3) return STATEMENT_OTHER;
        s = s.substring(0, 3).toUpperCase(Locale.ROOT);
        switch (s) {
            case "SEL":
                return STATEMENT_SELECT;
            case "INS":
            case "UPD":
            case "REP":
            case "DEL":
                return STATEMENT_UPDATE;
            case "ATT":
                return STATEMENT_ATTACH;
            case "COM":
            case "END":
                return STATEMENT_COMMIT;
            case "ROL":
                return STATEMENT_ABORT;
            case "BEG":
                return STATEMENT_BEGIN;
            case "PRA":
                return STATEMENT_PRAGMA;
            case "CRE":
            case "DRO":
            case "ALT":
                return STATEMENT_DDL;
            case "ANA":
            case "DET":
                return STATEMENT_UNPREPARED;
        }
        return STATEMENT_OTHER;
    }

    public static void createDbFromSqlStatements(Context c, String name, int version, String sql) {
        SQLiteDatabase d = c.openOrCreateDatabase(name, 0, null);
        for (String s : TextUtils.split(sql, ";\n")) if (!TextUtils.isEmpty(s)) d.execSQL(s);
        d.setVersion(version);
        d.close();
    }
}
