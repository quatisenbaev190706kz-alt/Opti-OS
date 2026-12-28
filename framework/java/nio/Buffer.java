package java.nio;

public abstract class Buffer {
    int capacity, limit, position, mark = -1;

    Buffer(int n) {
        if (n < 0) throw new IllegalArgumentException("capacity < 0: " + n);
        capacity = limit = n;
    }

    public final int capacity() {
        return capacity;
    }

    public final int position() {
        return position;
    }

    public final int limit() {
        return limit;
    }

    public Buffer position(int p) {
        if (p < 0 || p > limit) throw new IllegalArgumentException("Bad position " + p + "/" + limit);
        position = p;
        if (mark > p) mark = -1;
        return this;
    }

    public Buffer limit(int n) {
        if (n < 0 || n > capacity) throw new IllegalArgumentException("Bad limit " + n + "/" + capacity);
        limit = n;
        if (position > n) position = n;
        if (mark > n) mark = -1;
        return this;
    }

    public Buffer mark() {
        mark = position;
        return this;
    }

    public Buffer reset() {
        if (mark < 0) throw new InvalidMarkException();
        position = mark;
        return this;
    }

    public Buffer clear() {
        position = 0;
        limit = capacity;
        mark = -1;
        return this;
    }

    public Buffer flip() {
        limit = position;
        position = 0;
        mark = -1;
        return this;
    }

    public Buffer rewind() {
        position = 0;
        mark = -1;
        return this;
    }

    public final int remaining() {
        return limit - position;
    }

    public final boolean hasRemaining() {
        return position < limit;
    }

    public abstract boolean isReadOnly();
    public abstract boolean isDirect();
    public abstract boolean hasArray();
    public abstract Object array();
    public abstract int arrayOffset();

    /** Moves on by n and tells where it was. */
    final int next(int n) {
        if (limit - position < n) throw new BufferUnderflowException();
        position += n;
        return position - n;
    }

    final int room(int n) {
        if (isReadOnly()) throw new ReadOnlyBufferException();
        if (limit - position < n) throw new BufferOverflowException();
        position += n;
        return position - n;
    }

    final int at(int i, int n) {
        if (i < 0 || n > limit - i) throw new IndexOutOfBoundsException("index=" + i + ", limit=" + limit);
        return i;
    }

    static void range(int length, int off, int n) {
        if ((off | n) < 0 || n > length - off) throw new IndexOutOfBoundsException();
    }

    public String toString() {
        return getClass().getName() + "[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
