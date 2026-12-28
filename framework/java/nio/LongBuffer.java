package java.nio;

public class LongBuffer extends Buffer implements Comparable<LongBuffer> {
    /** Either an array or bytes that it looks at. */
    private final long[] v;
    private final int off;
    private final ByteBuffer bytes;
    private final boolean readOnly;

    LongBuffer(long[] v, int off, ByteBuffer bytes, int n, boolean readOnly) {
        super(n);
        this.v = v;
        this.off = off;
        this.bytes = bytes;
        this.readOnly = readOnly;
    }

    public static LongBuffer allocate(int n) {
        return new LongBuffer(new long[n], 0, null, n, false);
    }

    public static LongBuffer wrap(long[] v) {
        return new LongBuffer(v, 0, null, v.length, false);
    }

    public static LongBuffer wrap(long[] v, int off, int n) {
        range(v.length, off, n);
        LongBuffer b = wrap(v);
        b.position = off;
        b.limit = off + n;
        return b;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public boolean isDirect() {
        return bytes != null && bytes.direct;
    }

    public final boolean hasArray() {
        return v != null && !readOnly;
    }

    public final long[] array() {
        if (!hasArray()) throw new UnsupportedOperationException();
        return v;
    }

    public final int arrayOffset() {
        if (!hasArray()) throw new UnsupportedOperationException();
        return off;
    }

    public ByteOrder order() {
        return bytes == null ? ByteOrder.nativeOrder() : bytes.order();
    }

    public LongBuffer slice() {
        return new LongBuffer(v, off + position, bytes, remaining(), readOnly);
    }

    private LongBuffer copy(boolean readOnly) {
        LongBuffer b = new LongBuffer(v, off, bytes, capacity, readOnly);
        b.position = position;
        b.limit = limit;
        b.mark = mark;
        return b;
    }

    public LongBuffer duplicate() {
        return copy(readOnly);
    }

    public LongBuffer asReadOnlyBuffer() {
        return copy(true);
    }

    private long read(int i) {
        return bytes == null ? v[off + i] : bytes.getLong((off + i) * 8);
    }

    private void write(int i, long x) {
        if (bytes == null) v[off + i] = x;
        else bytes.putLong((off + i) * 8, x);
    }

    public long get() {
        return read(next(1));
    }

    public long get(int i) {
        return read(at(i, 1));
    }

    public LongBuffer put(long x) {
        write(room(1), x);
        return this;
    }

    public LongBuffer put(int i, long x) {
        if (readOnly) throw new ReadOnlyBufferException();
        write(at(i, 1), x);
        return this;
    }

    public LongBuffer get(long[] to, int at, int n) {
        range(to.length, at, n);
        int p = next(n);
        if (v != null) System.arraycopy(v, off + p, to, at, n);
        else for (int i = 0; i < n; i++) to[at + i] = read(p + i);
        return this;
    }

    public LongBuffer get(long[] to) {
        return get(to, 0, to.length);
    }

    public LongBuffer put(long[] from, int at, int n) {
        range(from.length, at, n);
        int p = room(n);
        if (v != null) System.arraycopy(from, at, v, off + p, n);
        else for (int i = 0; i < n; i++) write(p + i, from[at + i]);
        return this;
    }

    public final LongBuffer put(long[] from) {
        return put(from, 0, from.length);
    }

    public LongBuffer put(LongBuffer b) {
        if (b == this) throw new IllegalArgumentException("source buffer is this buffer");
        int n = b.remaining(), p = room(n);
        for (int i = 0; i < n; i++) write(p + i, b.get());
        return this;
    }

    public LongBuffer compact() {
        if (readOnly) throw new ReadOnlyBufferException();
        int n = remaining();
        for (int i = 0; i < n; i++) write(i, read(position + i));
        position = n;
        limit = capacity;
        mark = -1;
        return this;
    }

    public int compareTo(LongBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            long a = get(position + i), b = o.get(o.position + i);
            if (a != b) return a < b ? -1 : a > b ? 1 : 0;
        }
        return remaining() - o.remaining();
    }

    public boolean equals(Object o) {
        return o instanceof LongBuffer && compareTo((LongBuffer) o) == 0;
    }

    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
}
