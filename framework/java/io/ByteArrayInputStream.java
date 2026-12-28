package java.io;

public class ByteArrayInputStream extends InputStream {
    protected byte[] buf;
    protected int pos, mark, count;

    public ByteArrayInputStream(byte[] b) {
        this(b, 0, b.length);
    }

    public ByteArrayInputStream(byte[] b, int off, int len) {
        buf = b;
        pos = mark = off;
        count = Math.min(off + len, b.length);
    }

    public synchronized int read() {
        return pos < count ? buf[pos++] & 255 : -1;
    }

    public synchronized int read(byte[] b, int off, int len) {
        opti$check(b.length, off, len);
        if (pos >= count) return -1;
        int n = Math.min(len, count - pos);
        System.arraycopy(buf, pos, b, off, n);
        pos += n;
        return n;
    }

    public synchronized long skip(long n) {
        long k = Math.max(0, Math.min(n, count - pos));
        pos += k;
        return k;
    }

    public synchronized int available() {
        return count - pos;
    }

    public synchronized void mark(int limit) {
        mark = pos;
    }

    public synchronized void reset() {
        pos = mark;
    }

    public boolean markSupported() {
        return true;
    }
}
