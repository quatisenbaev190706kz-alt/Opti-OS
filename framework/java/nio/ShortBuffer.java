package java.nio;

public class ShortBuffer extends Buffer implements Comparable<ShortBuffer> {
    /** Either an array or bytes that it looks at. */
    private final short[] v;
    private final int off;
    private final ByteBuffer bytes;
    private final boolean readOnly;

    ShortBuffer(short[] v, int off, ByteBuffer bytes, int n, boolean readOnly) {
        super(n);
        this.v = v;
        this.off = off;
        this.bytes = bytes;
        this.readOnly = readOnly;
    }

    public static ShortBuffer allocate(int n) {
        return new ShortBuffer(new short[n], 0, null, n, false);
    }

    public static ShortBuffer wrap(short[] v) {
        return new ShortBuffer(v, 0, null, v.length, false);
    }

    public static ShortBuffer wrap(short[] v, int off, int n) {
        range(v.length, off, n);
        ShortBuffer b = wrap(v);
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

    public final short[] array() {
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

    public ShortBuffer slice() {
        return new ShortBuffer(v, off + position, bytes, remaining(), readOnly);
    }

    private ShortBuffer copy(boolean readOnly) {
        ShortBuffer b = new ShortBuffer(v, off, bytes, capacity, readOnly);
        b.position = position;
        b.limit = limit;
        b.mark = mark;
        return b;
    }

    public ShortBuffer duplicate() {
        return copy(readOnly);
    }

    public ShortBuffer asReadOnlyBuffer() {
        return copy(true);
    }

    private short read(int i) {
        return bytes == null ? v[off + i] : bytes.getShort((off + i) * 2);
    }

    private void write(int i, short x) {
        if (bytes == null) v[off + i] = x;
        else bytes.putShort((off + i) * 2, x);
    }

    public short get() {
        return read(next(1));
    }

    public short get(int i) {
        return read(at(i, 1));
    }

    public ShortBuffer put(short x) {
        write(room(1), x);
        return this;
    }

    public ShortBuffer put(int i, short x) {
        if (readOnly) throw new ReadOnlyBufferException();
        write(at(i, 1), x);
        return this;
    }

    public ShortBuffer get(short[] to, int at, int n) {
        range(to.length, at, n);
        int p = next(n);
        if (v != null) System.arraycopy(v, off + p, to, at, n);
        else for (int i = 0; i < n; i++) to[at + i] = read(p + i);
        return this;
    }

    public ShortBuffer get(short[] to) {
        return get(to, 0, to.length);
    }

    public ShortBuffer put(short[] from, int at, int n) {
        range(from.length, at, n);
        int p = room(n);
        if (v != null) System.arraycopy(from, at, v, off + p, n);
        else for (int i = 0; i < n; i++) write(p + i, from[at + i]);
        return this;
    }

    public final ShortBuffer put(short[] from) {
        return put(from, 0, from.length);
    }

    public ShortBuffer put(ShortBuffer b) {
        if (b == this) throw new IllegalArgumentException("source buffer is this buffer");
        int n = b.remaining(), p = room(n);
        for (int i = 0; i < n; i++) write(p + i, b.get());
        return this;
    }

    public ShortBuffer compact() {
        if (readOnly) throw new ReadOnlyBufferException();
        int n = remaining();
        for (int i = 0; i < n; i++) write(i, read(position + i));
        position = n;
        limit = capacity;
        mark = -1;
        return this;
    }

    public int compareTo(ShortBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            short a = get(position + i), b = o.get(o.position + i);
            if (a != b) return a < b ? -1 : a > b ? 1 : 0;
        }
        return remaining() - o.remaining();
    }

    public boolean equals(Object o) {
        return o instanceof ShortBuffer && compareTo((ShortBuffer) o) == 0;
    }

    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
}
