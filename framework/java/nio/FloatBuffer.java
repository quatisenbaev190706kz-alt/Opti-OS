package java.nio;

public class FloatBuffer extends Buffer implements Comparable<FloatBuffer> {
    /** Either an array or bytes that it looks at. */
    private final float[] v;
    private final int off;
    private final ByteBuffer bytes;
    private final boolean readOnly;

    FloatBuffer(float[] v, int off, ByteBuffer bytes, int n, boolean readOnly) {
        super(n);
        this.v = v;
        this.off = off;
        this.bytes = bytes;
        this.readOnly = readOnly;
    }

    public static FloatBuffer allocate(int n) {
        return new FloatBuffer(new float[n], 0, null, n, false);
    }

    public static FloatBuffer wrap(float[] v) {
        return new FloatBuffer(v, 0, null, v.length, false);
    }

    public static FloatBuffer wrap(float[] v, int off, int n) {
        range(v.length, off, n);
        FloatBuffer b = wrap(v);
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

    public final float[] array() {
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

    public FloatBuffer slice() {
        return new FloatBuffer(v, off + position, bytes, remaining(), readOnly);
    }

    private FloatBuffer copy(boolean readOnly) {
        FloatBuffer b = new FloatBuffer(v, off, bytes, capacity, readOnly);
        b.position = position;
        b.limit = limit;
        b.mark = mark;
        return b;
    }

    public FloatBuffer duplicate() {
        return copy(readOnly);
    }

    public FloatBuffer asReadOnlyBuffer() {
        return copy(true);
    }

    private float read(int i) {
        return bytes == null ? v[off + i] : bytes.getFloat((off + i) * 4);
    }

    private void write(int i, float x) {
        if (bytes == null) v[off + i] = x;
        else bytes.putFloat((off + i) * 4, x);
    }

    public float get() {
        return read(next(1));
    }

    public float get(int i) {
        return read(at(i, 1));
    }

    public FloatBuffer put(float x) {
        write(room(1), x);
        return this;
    }

    public FloatBuffer put(int i, float x) {
        if (readOnly) throw new ReadOnlyBufferException();
        write(at(i, 1), x);
        return this;
    }

    public FloatBuffer get(float[] to, int at, int n) {
        range(to.length, at, n);
        int p = next(n);
        if (v != null) System.arraycopy(v, off + p, to, at, n);
        else for (int i = 0; i < n; i++) to[at + i] = read(p + i);
        return this;
    }

    public FloatBuffer get(float[] to) {
        return get(to, 0, to.length);
    }

    public FloatBuffer put(float[] from, int at, int n) {
        range(from.length, at, n);
        int p = room(n);
        if (v != null) System.arraycopy(from, at, v, off + p, n);
        else for (int i = 0; i < n; i++) write(p + i, from[at + i]);
        return this;
    }

    public final FloatBuffer put(float[] from) {
        return put(from, 0, from.length);
    }

    public FloatBuffer put(FloatBuffer b) {
        if (b == this) throw new IllegalArgumentException("source buffer is this buffer");
        int n = b.remaining(), p = room(n);
        for (int i = 0; i < n; i++) write(p + i, b.get());
        return this;
    }

    public FloatBuffer compact() {
        if (readOnly) throw new ReadOnlyBufferException();
        int n = remaining();
        for (int i = 0; i < n; i++) write(i, read(position + i));
        position = n;
        limit = capacity;
        mark = -1;
        return this;
    }

    public int compareTo(FloatBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            float a = get(position + i), b = o.get(o.position + i);
            if (a != b) return a < b ? -1 : a > b ? 1 : 0;
        }
        return remaining() - o.remaining();
    }

    public boolean equals(Object o) {
        return o instanceof FloatBuffer && compareTo((FloatBuffer) o) == 0;
    }

    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
}
