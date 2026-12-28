package java.io;

public abstract class InputStream implements Closeable {
    public abstract int read() throws IOException;

    public int read(byte[] b) throws IOException {
        return read(b, 0, b.length);
    }

    public int read(byte[] b, int off, int len) throws IOException {
        opti$check(b.length, off, len);
        int n = 0;
        for (; n < len; n++) {
            int c = read();
            if (c < 0) return n == 0 ? -1 : n;
            b[off + n] = (byte) c;
        }
        return n;
    }

    static void opti$check(int length, int off, int len) {
        if (off < 0 || len < 0 || len > length - off) {
            throw new IndexOutOfBoundsException("length=" + length + "; regionStart=" + off + "; regionLength=" + len);
        }
    }

    public long skip(long n) throws IOException {
        byte[] b = new byte[(int) Math.min(Math.max(n, 0), 4096)];
        long left = n;
        while (left > 0) {
            int r = read(b, 0, (int) Math.min(left, b.length));
            if (r < 0) break;
            left -= r;
        }
        return Math.max(n, 0) - Math.max(left, 0);
    }

    public int available() throws IOException {
        return 0;
    }

    public void close() throws IOException {}

    public void mark(int limit) {}

    public void reset() throws IOException {
        throw new IOException("mark/reset not supported");
    }

    public boolean markSupported() {
        return false;
    }
}
