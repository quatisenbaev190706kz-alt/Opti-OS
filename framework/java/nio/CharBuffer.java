package java.nio;

public class CharBuffer extends Buffer implements Comparable<CharBuffer>, CharSequence, Appendable {
    /** Either an array or bytes that it looks at. */
    private final char[] v;
    private final int off;
    private final ByteBuffer bytes;
    private final boolean readOnly;

    CharBuffer(char[] v, int off, ByteBuffer bytes, int n, boolean readOnly) {
        super(n);
        this.v = v;
        this.off = off;
        this.bytes = bytes;
        this.readOnly = readOnly;
    }

    public static CharBuffer allocate(int n) {
        return new CharBuffer(new char[n], 0, null, n, false);
    }

    public static CharBuffer wrap(char[] v) {
        return new CharBuffer(v, 0, null, v.length, false);
    }

    public static CharBuffer wrap(char[] v, int off, int n) {
        range(v.length, off, n);
        CharBuffer b = wrap(v);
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

    public final char[] array() {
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

    public CharBuffer slice() {
        return new CharBuffer(v, off + position, bytes, remaining(), readOnly);
    }

    private CharBuffer copy(boolean readOnly) {
        CharBuffer b = new CharBuffer(v, off, bytes, capacity, readOnly);
        b.position = position;
        b.limit = limit;
        b.mark = mark;
        return b;
    }

    public CharBuffer duplicate() {
        return copy(readOnly);
    }

    public CharBuffer asReadOnlyBuffer() {
        return copy(true);
    }

    private char read(int i) {
        return bytes == null ? v[off + i] : bytes.getChar((off + i) * 2);
    }

    private void write(int i, char x) {
        if (bytes == null) v[off + i] = x;
        else bytes.putChar((off + i) * 2, x);
    }

    public char get() {
        return read(next(1));
    }

    public char get(int i) {
        return read(at(i, 1));
    }

    public CharBuffer put(char x) {
        write(room(1), x);
        return this;
    }

    public CharBuffer put(int i, char x) {
        if (readOnly) throw new ReadOnlyBufferException();
        write(at(i, 1), x);
        return this;
    }

    public CharBuffer get(char[] to, int at, int n) {
        range(to.length, at, n);
        int p = next(n);
        if (v != null) System.arraycopy(v, off + p, to, at, n);
        else for (int i = 0; i < n; i++) to[at + i] = read(p + i);
        return this;
    }

    public CharBuffer get(char[] to) {
        return get(to, 0, to.length);
    }

    public CharBuffer put(char[] from, int at, int n) {
        range(from.length, at, n);
        int p = room(n);
        if (v != null) System.arraycopy(from, at, v, off + p, n);
        else for (int i = 0; i < n; i++) write(p + i, from[at + i]);
        return this;
    }

    public final CharBuffer put(char[] from) {
        return put(from, 0, from.length);
    }

    public CharBuffer put(CharBuffer b) {
        if (b == this) throw new IllegalArgumentException("source buffer is this buffer");
        int n = b.remaining(), p = room(n);
        for (int i = 0; i < n; i++) write(p + i, b.get());
        return this;
    }

    public CharBuffer compact() {
        if (readOnly) throw new ReadOnlyBufferException();
        int n = remaining();
        for (int i = 0; i < n; i++) write(i, read(position + i));
        position = n;
        limit = capacity;
        mark = -1;
        return this;
    }

    public static CharBuffer wrap(CharSequence s) {
        return wrap(s.toString().toCharArray()).asReadOnlyBuffer();
    }

    public final int length() {
        return remaining();
    }

    public final char charAt(int i) {
        return get(position + i);
    }

    public CharBuffer subSequence(int from, int to) {
        CharBuffer b = duplicate();
        b.position(position + from);
        b.limit(position + to);
        return b;
    }

    public CharBuffer put(String s) {
        return put(s.toCharArray());
    }

    public CharBuffer append(char c) {
        return put(c);
    }

    public CharBuffer append(CharSequence s) {
        return put(String.valueOf(s));
    }

    public CharBuffer append(CharSequence s, int from, int to) {
        return put(String.valueOf(s).substring(from, to));
    }

    public String toString() {
        StringBuilder b = new StringBuilder();
        for (int i = position; i < limit; i++) b.append(get(i));
        return b.toString();
    }

    public int compareTo(CharBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            char a = get(position + i), b = o.get(o.position + i);
            if (a != b) return a < b ? -1 : a > b ? 1 : 0;
        }
        return remaining() - o.remaining();
    }

    public boolean equals(Object o) {
        return o instanceof CharBuffer && compareTo((CharBuffer) o) == 0;
    }

    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
}
