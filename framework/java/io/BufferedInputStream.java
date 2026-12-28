package java.io;

import java.util.Arrays;

public class BufferedInputStream extends FilterInputStream {
    protected volatile byte[] buf;
    protected int count, pos, markpos = -1, marklimit;

    public BufferedInputStream(InputStream in) {
        this(in, 8192);
    }

    public BufferedInputStream(InputStream in, int size) {
        super(in);
        if (size <= 0) throw new IllegalArgumentException("size <= 0");
        buf = new byte[size];
    }

    /** Reads more; false at the end. Keeps what a mark still needs. */
    private boolean fill() throws IOException {
        if (buf == null) throw new IOException("Stream closed");
        if (markpos >= 0 && pos - markpos >= marklimit) markpos = -1;
        int from = markpos >= 0 ? markpos : pos;
        System.arraycopy(buf, from, buf, 0, count - from);
        count -= from;
        pos -= from;
        if (markpos >= 0) markpos = 0;
        if (count == buf.length) buf = Arrays.copyOf(buf, buf.length * 2);
        int n = in.read(buf, count, buf.length - count);
        if (n <= 0) return false;
        count += n;
        return true;
    }

    public synchronized int read() throws IOException {
        if (pos >= count && !fill()) return -1;
        return buf[pos++] & 255;
    }

    public synchronized int read(byte[] b, int off, int len) throws IOException {
        opti$check(b.length, off, len);
        if (buf == null) throw new IOException("Stream closed");
        if (len == 0) return 0;
        int n = 0;
        while (n < len) {
            if (pos >= count) {
                // What has been read already is enough if more would mean waiting.
                if (n > 0 && in.available() <= 0) break;
                if (markpos < 0 && len - n >= buf.length) {
                    int r = in.read(b, off + n, len - n);
                    if (r <= 0) break;
                    n += r;
                    continue;
                }
                if (!fill()) break;
            }
            int k = Math.min(len - n, count - pos);
            System.arraycopy(buf, pos, b, off + n, k);
            pos += k;
            n += k;
        }
        return n == 0 ? -1 : n;
    }

    public synchronized long skip(long n) throws IOException {
        if (n <= 0) return 0;
        if (pos >= count && !fill()) return 0;
        long k = Math.min(n, count - pos);
        pos += k;
        return k;
    }

    public synchronized int available() throws IOException {
        if (buf == null) throw new IOException("Stream closed");
        return count - pos + in.available();
    }

    public synchronized void mark(int limit) {
        marklimit = limit;
        markpos = pos;
    }

    public synchronized void reset() throws IOException {
        if (buf == null) throw new IOException("Stream closed");
        if (markpos < 0) throw new IOException("Resetting to invalid mark");
        pos = markpos;
    }

    public boolean markSupported() {
        return true;
    }

    public void close() throws IOException {
        buf = null;
        in.close();
    }
}
