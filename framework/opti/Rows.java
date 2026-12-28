package opti;

import android.database.AbstractCursor;
import android.database.CursorIndexOutOfBoundsException;

/** A cursor whose values are Long, Double, String, byte[] or null, and what each reads as. */
public abstract class Rows extends AbstractCursor {
    /** The value in a column of the current row. */
    protected abstract Object value(int column);

    private Object at(int i) {
        if (i < 0 || i >= getColumnCount()) throw new CursorIndexOutOfBoundsException("Requested column: " + i + ", # of columns: " + getColumnCount());
        checkPosition();
        return value(i);
    }

    private static Number number(Object o) {
        if (o instanceof Number) return (Number) o;
        if (o instanceof Boolean) return (Boolean) o ? 1 : 0;
        if (o == null || o instanceof byte[]) return 0;
        String s = o.toString().trim();
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            // As much of it as is a number.
            for (int n = s.length(); n > 0; n--) {
                try {
                    char last = s.charAt(n - 1);
                    if (last >= '0' && last <= '9' || last == '.') return Double.parseDouble(s.substring(0, n));
                } catch (NumberFormatException f) {}
            }
            return 0;
        }
    }

    public String getString(int i) {
        Object o = at(i);
        if (o instanceof byte[]) throw new android.database.sqlite.SQLiteException("unknown error (code 0): Unable to convert BLOB to string");
        return o == null ? null : o.toString();
    }

    public byte[] getBlob(int i) {
        Object o = at(i);
        return o == null || o instanceof byte[] ? (byte[]) o : opti.Native.encode(o.toString(), 0);
    }

    public short getShort(int i) {
        return (short) number(at(i)).longValue();
    }

    public int getInt(int i) {
        return (int) number(at(i)).longValue();
    }

    public long getLong(int i) {
        return number(at(i)).longValue();
    }

    public float getFloat(int i) {
        return number(at(i)).floatValue();
    }

    public double getDouble(int i) {
        return number(at(i)).doubleValue();
    }

    public boolean isNull(int i) {
        return at(i) == null;
    }

    public int getType(int i) {
        return type(at(i));
    }

    public static int type(Object o) {
        return o == null ? FIELD_TYPE_NULL : o instanceof byte[] ? FIELD_TYPE_BLOB : o instanceof Float || o instanceof Double ? FIELD_TYPE_FLOAT : o instanceof Number ? FIELD_TYPE_INTEGER : FIELD_TYPE_STRING;
    }
}
