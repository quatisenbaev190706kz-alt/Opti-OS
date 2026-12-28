package java.io;

public abstract class Reader implements Closeable {
    protected Object lock = this;

    protected Reader() {}

    protected Reader(Object lock) {
        this.lock = lock;
    }

    public abstract int read(char[] b, int off, int len) throws IOException;
    public abstract void close() throws IOException;

    public int read() throws IOException {
        char[] c = new char[1];
        return read(c, 0, 1) < 0 ? -1 : c[0];
    }

    public int read(char[] b) throws IOException {
        return read(b, 0, b.length);
    }

    public long skip(long n) throws IOException {
        if (n < 0) throw new IllegalArgumentException("skip value is negative");
        char[] b = new char[(int) Math.min(n, 4096)];
        long left = n;
        while (left > 0) {
            int r = read(b, 0, (int) Math.min(left, b.length));
            if (r < 0) break;
            left -= r;
        }
        return n - left;
    }

    public boolean ready() throws IOException {
        return false;
    }

    public boolean markSupported() {
        return false;
    }

    public void mark(int limit) throws IOException {
        throw new IOException("mark() not supported");
    }

    public void reset() throws IOException {
        throw new IOException("reset() not supported");
    }
}
