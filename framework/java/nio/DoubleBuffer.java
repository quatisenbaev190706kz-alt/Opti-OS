package java.nio;

public class DoubleBuffer extends Buffer implements Comparable<DoubleBuffer> {
    /** Either an array or bytes that it looks at. */
    private final double[] v;
    private final int off;
    private final ByteBuffer bytes;
    private final boolean readOnly;

    DoubleBuffer(double[] v, int off, ByteBuffer bytes, int n, boolean readOnly) {
        super(n);
        this.v = v;
        this.off = off;
        this.bytes = bytes;
        this.readOnly = readOnly;
    }

    public static DoubleBuffer allocate(int n) {
        return new DoubleBuffer(new double[n], 0, null, n, false);
    }

    public static DoubleBuffer wrap(double[] v) {
        return new DoubleBuffer(v, 0, null, v.length, false);
    }

    public static DoubleBuffer wrap(double[] v, int off, int n) {
        range(v.length, off, n);
        DoubleBuffer b = wrap(v);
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

    public final double[] array() {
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

    public DoubleBuffer slice() {
        return new DoubleBuffer(v, off + position, bytes, remaining(), readOnly);
    }

    private DoubleBuffer copy(boolean readOnly) {
        DoubleBuffer b = new DoubleBuffer(v, off, bytes, capacity, readOnly);
        b.position = position;
        b.limit = limit;
        b.mark = mark;
        return b;
    }

    public DoubleBuffer duplicate() {
        return copy(readOnly);
    }

    public DoubleBuffer asReadOnlyBuffer() {
        return copy(true);
    }

    private double read(int i) {
        return bytes == null ? v[off + i] : bytes.getDouble((off + i) * 8);
    }

    private void write(int i, double x) {
        if (bytes == null) v[off + i] = x;
        else bytes.putDouble((off + i) * 8, x);
    }

    public double get() {
        return read(next(1));
    }

    public double get(int i) {
        return read(at(i, 1));
    }

    public DoubleBuffer put(double x) {
        write(room(1), x);
        return this;
    }

    public DoubleBuffer put(int i, double x) {
        if (readOnly) throw new ReadOnlyBufferException();
        write(at(i, 1), x);
        return this;
    }

    public DoubleBuffer get(double[] to, int at, int n) {
        range(to.length, at, n);
        int p = next(n);
        if (v != null) System.arraycopy(v, off + p, to, at, n);
        else for (int i = 0; i < n; i++) to[at + i] = read(p + i);
        return this;
    }

    public DoubleBuffer get(double[] to) {
        return get(to, 0, to.length);
    }

    public DoubleBuffer put(double[] from, int at, int n) {
        range(from.length, at, n);
        int p = room(n);
        if (v != null) System.arraycopy(from, at, v, off + p, n);
        else for (int i = 0; i < n; i++) write(p + i, from[at + i]);
        return this;
    }

    public final DoubleBuffer put(double[] from) {
        return put(from, 0, from.length);
    }

    public DoubleBuffer put(DoubleBuffer b) {
        if (b == this) throw new IllegalArgumentException("source buffer is this buffer");
        int n = b.remaining(), p = room(n);
        for (int i = 0; i < n; i++) write(p + i, b.get());
        return this;
    }

    public DoubleBuffer compact() {
        if (readOnly) throw new ReadOnlyBufferException();
        int n = remaining();
        for (int i = 0; i < n; i++) write(i, read(position + i));
        position = n;
        limit = capacity;
        mark = -1;
        return this;
    }

    public int compareTo(DoubleBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            double a = get(position + i), b = o.get(o.position + i);
            if (a != b) return a < b ? -1 : a > b ? 1 : 0;
        }
        return remaining() - o.remaining();
    }

    public boolean equals(Object o) {
        return o instanceof DoubleBuffer && compareTo((DoubleBuffer) o) == 0;
    }

    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
}
