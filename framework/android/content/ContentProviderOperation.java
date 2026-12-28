package android.content;

import android.database.Cursor;
import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import java.util.HashMap;
import java.util.Map;

public class ContentProviderOperation implements Parcelable {
    private static final int INSERT = 1, UPDATE = 2, DELETE = 3, ASSERT = 4;
    public static final Creator<ContentProviderOperation> CREATOR = new Creator<ContentProviderOperation>() {
        public ContentProviderOperation createFromParcel(Parcel p) {
            throw new UnsupportedOperationException();
        }

        public ContentProviderOperation[] newArray(int n) {
            return new ContentProviderOperation[n];
        }
    };

    private final Builder b;

    private ContentProviderOperation(Builder b) {
        this.b = b;
    }

    public static class Builder {
        private final int kind;
        private final Uri uri;
        private ContentValues values = new ContentValues();
        private String where;
        private String[] args;
        private Integer expected;
        private boolean yield;
        /** Values and arguments that are results of operations before this one. */
        private ContentValues back;
        private final HashMap<String, Integer> valueBack = new HashMap<String, Integer>();
        private final HashMap<Integer, Integer> argsBack = new HashMap<Integer, Integer>();

        private Builder(int kind, Uri u) {
            if (u == null) throw new IllegalArgumentException("uri must not be null");
            this.kind = kind;
            uri = u;
        }

        public ContentProviderOperation build() {
            if (kind == UPDATE && values.size() == 0 && valueBack.isEmpty() && back == null) throw new IllegalArgumentException("Empty values");
            return new ContentProviderOperation(this);
        }

        public Builder withValueBackReferences(ContentValues v) {
            back = v;
            return this;
        }

        public Builder withValueBackReference(String k, int i) {
            valueBack.put(k, i);
            return this;
        }

        public Builder withSelectionBackReference(int arg, int i) {
            argsBack.put(arg, i);
            return this;
        }

        public Builder withValues(ContentValues v) {
            values.putAll(v);
            return this;
        }

        public Builder withValue(String k, Object o) {
            if (o == null) values.putNull(k);
            else if (o instanceof Integer) values.put(k, (Integer) o);
            else if (o instanceof Long) values.put(k, (Long) o);
            else if (o instanceof Boolean) values.put(k, (Boolean) o);
            else if (o instanceof Double) values.put(k, (Double) o);
            else if (o instanceof Float) values.put(k, (Float) o);
            else if (o instanceof Short) values.put(k, (Short) o);
            else if (o instanceof Byte) values.put(k, (Byte) o);
            else if (o instanceof byte[]) values.put(k, (byte[]) o);
            else if (o instanceof String) values.put(k, (String) o);
            else throw new IllegalArgumentException("bad value type: " + o.getClass().getName());
            return this;
        }

        public Builder withSelection(String s, String[] args) {
            where = s;
            this.args = args == null ? null : args.clone();
            return this;
        }

        public Builder withExpectedCount(int n) {
            expected = n;
            return this;
        }

        public Builder withYieldAllowed(boolean on) {
            yield = on;
            return this;
        }
    }

    public static Builder newInsert(Uri u) {
        return new Builder(INSERT, u);
    }

    public static Builder newUpdate(Uri u) {
        return new Builder(UPDATE, u);
    }

    public static Builder newDelete(Uri u) {
        return new Builder(DELETE, u);
    }

    public static Builder newAssertQuery(Uri u) {
        return new Builder(ASSERT, u);
    }

    public Uri getUri() {
        return b.uri;
    }

    public boolean isYieldAllowed() {
        return b.yield;
    }

    public boolean isWriteOperation() {
        return b.kind != ASSERT;
    }

    public boolean isReadOperation() {
        return b.kind == ASSERT;
    }

    private static long result(ContentProviderResult[] done, int n, int i) {
        if (i >= n) throw new ArrayIndexOutOfBoundsException("asked for back ref " + i + " but there are only " + n + " back refs");
        return done[i].uri != null ? ContentUris.parseId(done[i].uri) : done[i].count;
    }

    public ContentValues resolveValueBackReferences(ContentProviderResult[] done, int n) {
        ContentValues v = new ContentValues(b.values);
        if (b.back != null) for (String k : b.back.keySet()) v.put(k, result(done, n, b.back.getAsInteger(k)));
        for (Map.Entry<String, Integer> e : b.valueBack.entrySet()) v.put(e.getKey(), result(done, n, e.getValue()));
        return v;
    }

    public String[] resolveSelectionArgsBackReferences(ContentProviderResult[] done, int n) {
        if (b.argsBack.isEmpty()) return b.args;
        int size = b.args == null ? 0 : b.args.length;
        for (int i : b.argsBack.keySet()) size = Math.max(size, i + 1);
        String[] l = new String[size];
        if (b.args != null) System.arraycopy(b.args, 0, l, 0, b.args.length);
        for (Map.Entry<Integer, Integer> e : b.argsBack.entrySet()) l[e.getKey()] = String.valueOf(result(done, n, e.getValue()));
        return l;
    }

    public ContentProviderResult apply(ContentProvider p, ContentProviderResult[] done, int before) throws OperationApplicationException {
        ContentValues v = resolveValueBackReferences(done, before);
        String[] args = resolveSelectionArgsBackReferences(done, before);
        if (b.kind == INSERT) {
            Uri u = p.insert(b.uri, v);
            if (u == null) throw new OperationApplicationException("insert failed");
            return new ContentProviderResult(u);
        }
        int n;
        if (b.kind == DELETE) n = p.delete(b.uri, b.where, args);
        else if (b.kind == UPDATE) n = p.update(b.uri, v, b.where, args);
        else {
            String[] names = v.keySet().toArray(new String[0]);
            Cursor c = p.query(b.uri, names, b.where, args, null);
            try {
                n = c.getCount();
                while (names.length > 0 && c.moveToNext()) for (int i = 0; i < names.length; i++) {
                    String is = c.getString(i), want = v.getAsString(names[i]);
                    if (is == null ? want != null : !is.equals(want)) throw new OperationApplicationException("Found value " + is + " when expected " + want + " for column " + names[i]);
                }
            } finally {
                c.close();
            }
        }
        if (b.expected != null && b.expected != n) throw new OperationApplicationException("wrong number of rows: " + n);
        return new ContentProviderResult(n);
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int flags) {}
}
