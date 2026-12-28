package java.nio;

public class IntBuffer extends Buffer implements Comparable<IntBuffer> {
    /** Either an array or bytes that it looks at. */
    private final int[] v;
    private final int off;
    private final ByteBuffer bytes;
    private final boolean readOnly;

    IntBuffer(int[] v, int off, ByteBuffer bytes, int n, boolean readOnly) {
        super(n);
        this.v = v;
        this.off = off;
        this.bytes = bytes;
        this.readOnly = readOnly;
    }

    public static IntBuffer allocate(int n) {
        return new IntBuffer(new int[n], 0, null, n, false);
    }

    public static IntBuffer wrap(int[] v) {
        return new IntBuffer(v, 0, null, v.length, false);
    }

    public static IntBuffer wrap(int[] v, int off, int n) {
        range(v.length, off, n);
        IntBuffer b = wrap(v);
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

    public final int[] array() {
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

    public IntBuffer slice() {
        return new IntBuffer(v, off + position, bytes, remaining(), readOnly);
    }

    private IntBuffer copy(boolean readOnly) {
        IntBuffer b = new IntBuffer(v, off, bytes, capacity, readOnly);
        b.position = position;
        b.limit = limit;
        b.mark = mark;
        return b;
    }

    public IntBuffer duplicate() {
        return copy(readOnly);
    }

    public IntBuffer asReadOnlyBuffer() {
        return copy(true);
    }

    private int read(int i) {
        return bytes == null ? v[off + i] : bytes.getInt((off + i) * 4);
    }

    private void write(int i, int x) {
        if (bytes == null) v[off + i] = x;
        else bytes.putInt((off + i) * 4, x);
    }

    public int get() {
        return read(next(1));
    }

    public int get(int i) {
        return read(at(i, 1));
    }

    public IntBuffer put(int x) {
        write(room(1), x);
        return this;
    }

    public IntBuffer put(int i, int x) {
        if (readOnly) throw new ReadOnlyBufferException();
        write(at(i, 1), x);
        return this;
    }

    public IntBuffer get(int[] to, int at, int n) {
        range(to.length, at, n);
        int p = next(n);
        if (v != null) System.arraycopy(v, off + p, to, at, n);
        else for (int i = 0; i < n; i++) to[at + i] = read(p + i);
        return this;
    }

    public IntBuffer get(int[] to) {
        return get(to, 0, to.length);
    }

    public IntBuffer put(int[] from, int at, int n) {
        range(from.length, at, n);
        int p = room(n);
        if (v != null) System.arraycopy(from, at, v, off + p, n);
        else for (int i = 0; i < n; i++) write(p + i, from[at + i]);
        return this;
    }

    public final IntBuffer put(int[] from) {
        return put(from, 0, from.length);
    }

    public IntBuffer put(IntBuffer b) {
        if (b == this) throw new IllegalArgumentException("source buffer is this buffer");
        int n = b.remaining(), p = room(n);
        for (int i = 0; i < n; i++) write(p + i, b.get());
        return this;
    }

    public IntBuffer compact() {
        if (readOnly) throw new ReadOnlyBufferException();
        int n = remaining();
        for (int i = 0; i < n; i++) write(i, read(position + i));
        position = n;
        limit = capacity;
        mark = -1;
        return this;
    }

    public int compareTo(IntBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            int a = get(position + i), b = o.get(o.position + i);
            if (a != b) return a < b ? -1 : a > b ? 1 : 0;
        }
        return remaining() - o.remaining();
    }

    public boolean equals(Object o) {
        return o instanceof IntBuffer && compareTo((IntBuffer) o) == 0;
    }

    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
}
