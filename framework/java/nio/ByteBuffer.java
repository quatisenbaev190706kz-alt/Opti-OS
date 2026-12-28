package java.nio;

/** Bytes in an array, direct ones too: there is no native code to share them with. */
public class ByteBuffer extends Buffer implements Comparable<ByteBuffer> {
    private final byte[] v;
    private final int off;
    final boolean readOnly, direct;
    boolean little;

    ByteBuffer(byte[] v, int off, int n, boolean readOnly, boolean direct) {
        super(n);
        this.v = v;
        this.off = off;
        this.readOnly = readOnly;
        this.direct = direct;
    }

    public static ByteBuffer allocate(int n) {
        return new ByteBuffer(new byte[n], 0, n, false, false);
    }

    public static ByteBuffer allocateDirect(int n) {
        return new ByteBuffer(new byte[n], 0, n, false, true);
    }

    public static ByteBuffer wrap(byte[] v) {
        return new ByteBuffer(v, 0, v.length, false, false);
    }

    public static ByteBuffer wrap(byte[] v, int off, int n) {
        range(v.length, off, n);
        ByteBuffer b = wrap(v);
        b.position = off;
        b.limit = off + n;
        return b;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public boolean isDirect() {
        return direct;
    }

    public final boolean hasArray() {
        return !readOnly;
    }

    public final byte[] array() {
        writable();
        return v;
    }

    public final int arrayOffset() {
        writable();
        return off;
    }

    private void writable() {
        if (readOnly) throw new ReadOnlyBufferException();
    }

    public final ByteOrder order() {
        return little ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN;
    }

    public final ByteBuffer order(ByteOrder o) {
        little = o == ByteOrder.LITTLE_ENDIAN;
        return this;
    }

    public ByteBuffer slice() {
        return new ByteBuffer(v, off + position, remaining(), readOnly, direct);
    }

    private ByteBuffer copy(boolean readOnly) {
        ByteBuffer b = new ByteBuffer(v, off, capacity, readOnly, direct);
        b.position = position;
        b.limit = limit;
        b.mark = mark;
        return b;
    }

    public ByteBuffer duplicate() {
        return copy(readOnly);
    }

    public ByteBuffer asReadOnlyBuffer() {
        return copy(true);
    }

    public ByteBuffer compact() {
        writable();
        System.arraycopy(v, off + position, v, off, remaining());
        position = remaining();
        limit = capacity;
        mark = -1;
        return this;
    }

    public byte get() {
        return v[off + next(1)];
    }

    public byte get(int i) {
        return v[off + at(i, 1)];
    }

    public ByteBuffer put(byte b) {
        v[off + room(1)] = b;
        return this;
    }

    public ByteBuffer put(int i, byte b) {
        writable();
        v[off + at(i, 1)] = b;
        return this;
    }

    public ByteBuffer get(byte[] to, int at, int n) {
        range(to.length, at, n);
        System.arraycopy(v, off + next(n), to, at, n);
        return this;
    }

    public ByteBuffer get(byte[] to) {
        return get(to, 0, to.length);
    }

    public ByteBuffer put(byte[] from, int at, int n) {
        range(from.length, at, n);
        System.arraycopy(from, at, v, off + room(n), n);
        return this;
    }

    public final ByteBuffer put(byte[] from) {
        return put(from, 0, from.length);
    }

    public ByteBuffer put(ByteBuffer b) {
        if (b == this) throw new IllegalArgumentException("source buffer is this buffer");
        int n = b.remaining();
        System.arraycopy(b.v, b.off + b.position, v, off + room(n), n);
        b.position += n;
        return this;
    }

    private long bits(int i, int n) {
        long r = 0;
        for (int k = 0; k < n; k++) r = r << 8 | v[off + i + (little ? n - 1 - k : k)] & 255;
        return r;
    }

    private void bits(int i, int n, long x) {
        for (int k = 0; k < n; k++, x >>= 8) v[off + i + (little ? k : n - 1 - k)] = (byte) x;
    }

    public short getShort() {
        return (short) bits(next(2), 2);
    }

    public short getShort(int i) {
        return (short) bits(at(i, 2), 2);
    }

    public ByteBuffer putShort(short v) {
        bits(room(2), 2, v);
        return this;
    }

    public ByteBuffer putShort(int i, short v) {
        writable();
        bits(at(i, 2), 2, v);
        return this;
    }

    public ShortBuffer asShortBuffer() {
        ByteBuffer b = slice();
        b.little = little;
        return new ShortBuffer(null, 0, b, remaining() / 2, readOnly);
    }

    public int getInt() {
        return (int) bits(next(4), 4);
    }

    public int getInt(int i) {
        return (int) bits(at(i, 4), 4);
    }

    public ByteBuffer putInt(int v) {
        bits(room(4), 4, v);
        return this;
    }

    public ByteBuffer putInt(int i, int v) {
        writable();
        bits(at(i, 4), 4, v);
        return this;
    }

    public IntBuffer asIntBuffer() {
        ByteBuffer b = slice();
        b.little = little;
        return new IntBuffer(null, 0, b, remaining() / 4, readOnly);
    }

    public long getLong() {
        return (long) bits(next(8), 8);
    }

    public long getLong(int i) {
        return (long) bits(at(i, 8), 8);
    }

    public ByteBuffer putLong(long v) {
        bits(room(8), 8, v);
        return this;
    }

    public ByteBuffer putLong(int i, long v) {
        writable();
        bits(at(i, 8), 8, v);
        return this;
    }

    public LongBuffer asLongBuffer() {
        ByteBuffer b = slice();
        b.little = little;
        return new LongBuffer(null, 0, b, remaining() / 8, readOnly);
    }

    public float getFloat() {
        return Float.intBitsToFloat((int) bits(next(4), 4));
    }

    public float getFloat(int i) {
        return Float.intBitsToFloat((int) bits(at(i, 4), 4));
    }

    public ByteBuffer putFloat(float v) {
        bits(room(4), 4, Float.floatToRawIntBits(v));
        return this;
    }

    public ByteBuffer putFloat(int i, float v) {
        writable();
        bits(at(i, 4), 4, Float.floatToRawIntBits(v));
        return this;
    }

    public FloatBuffer asFloatBuffer() {
        ByteBuffer b = slice();
        b.little = little;
        return new FloatBuffer(null, 0, b, remaining() / 4, readOnly);
    }

    public double getDouble() {
        return Double.longBitsToDouble(bits(next(8), 8));
    }

    public double getDouble(int i) {
        return Double.longBitsToDouble(bits(at(i, 8), 8));
    }

    public ByteBuffer putDouble(double v) {
        bits(room(8), 8, Double.doubleToRawLongBits(v));
        return this;
    }

    public ByteBuffer putDouble(int i, double v) {
        writable();
        bits(at(i, 8), 8, Double.doubleToRawLongBits(v));
        return this;
    }

    public DoubleBuffer asDoubleBuffer() {
        ByteBuffer b = slice();
        b.little = little;
        return new DoubleBuffer(null, 0, b, remaining() / 8, readOnly);
    }

    public char getChar() {
        return (char) bits(next(2), 2);
    }

    public char getChar(int i) {
        return (char) bits(at(i, 2), 2);
    }

    public ByteBuffer putChar(char v) {
        bits(room(2), 2, v);
        return this;
    }

    public ByteBuffer putChar(int i, char v) {
        writable();
        bits(at(i, 2), 2, v);
        return this;
    }

    public CharBuffer asCharBuffer() {
        ByteBuffer b = slice();
        b.little = little;
        return new CharBuffer(null, 0, b, remaining() / 2, readOnly);
    }

    public int compareTo(ByteBuffer b) {
        int n = Math.min(remaining(), b.remaining());
        for (int i = 0; i < n; i++) if (get(position + i) != b.get(b.position + i)) return get(position + i) - b.get(b.position + i);
        return remaining() - b.remaining();
    }

    public boolean equals(Object o) {
        return o instanceof ByteBuffer && compareTo((ByteBuffer) o) == 0;
    }

    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + get(i);
        return h;
    }
}
