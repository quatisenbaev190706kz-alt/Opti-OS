package android.database;

/** The rows of several cursors, one after the other. */
public class MergeCursor extends AbstractCursor {
    private final Cursor[] all;
    private Cursor now;
    private final DataSetObserver observer = new DataSetObserver() {
        public void onChanged() {
            mPos = -1;
        }

        public void onInvalidated() {
            mPos = -1;
        }
    };

    public MergeCursor(Cursor[] l) {
        all = l;
        now = l[0];
        for (Cursor c : l) if (c != null) c.registerDataSetObserver(observer);
    }

    public int getCount() {
        int n = 0;
        for (Cursor c : all) if (c != null) n += c.getCount();
        return n;
    }

    public boolean onMove(int from, int to) {
        now = null;
        for (Cursor c : all) {
            if (c == null) continue;
            if (to < c.getCount()) {
                now = c;
                return c.moveToPosition(to);
            }
            to -= c.getCount();
        }
        return false;
    }

    public String getString(int i) {
        return now.getString(i);
    }

    public short getShort(int i) {
        return now.getShort(i);
    }

    public int getInt(int i) {
        return now.getInt(i);
    }

    public long getLong(int i) {
        return now.getLong(i);
    }

    public float getFloat(int i) {
        return now.getFloat(i);
    }

    public double getDouble(int i) {
        return now.getDouble(i);
    }

    public int getType(int i) {
        return now.getType(i);
    }

    public boolean isNull(int i) {
        return now.isNull(i);
    }

    public byte[] getBlob(int i) {
        return now.getBlob(i);
    }

    public String[] getColumnNames() {
        return now == null ? new String[0] : now.getColumnNames();
    }

    public void close() {
        for (Cursor c : all) if (c != null) c.close();
        super.close();
    }

    public void registerContentObserver(ContentObserver o) {
        for (Cursor c : all) if (c != null) c.registerContentObserver(o);
    }

    public void unregisterContentObserver(ContentObserver o) {
        for (Cursor c : all) if (c != null) c.unregisterContentObserver(o);
    }

    public void registerDataSetObserver(DataSetObserver o) {
        for (Cursor c : all) if (c != null) c.registerDataSetObserver(o);
    }

    public void unregisterDataSetObserver(DataSetObserver o) {
        for (Cursor c : all) if (c != null) c.unregisterDataSetObserver(o);
    }

    public boolean requery() {
        boolean ok = true;
        for (Cursor c : all) if (c != null) ok &= c.requery();
        return ok;
    }
}
