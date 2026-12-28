package java.util.zip;

import java.io.EOFException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class InflaterInputStream extends FilterInputStream {
    protected Inflater inf;
    protected byte[] buf;
    protected int len;
    private boolean closed;

    public InflaterInputStream(InputStream in) {
        this(in, new Inflater());
    }

    public InflaterInputStream(InputStream in, Inflater inf) {
        this(in, inf, 4096);
    }

    public InflaterInputStream(InputStream in, Inflater inf, int size) {
        super(in);
        this.inf = inf;
        buf = new byte[size];
    }

    protected void fill() throws IOException {
        len = in.read(buf, 0, buf.length);
        if (len < 0) throw new EOFException("Unexpected end of ZLIB input stream");
        inf.setInput(buf, 0, len);
    }

    public int read() throws IOException {
        byte[] b = new byte[1];
        return read(b, 0, 1) < 0 ? -1 : b[0] & 255;
    }

    public int read(byte[] b, int off, int n) throws IOException {
        if (closed) throw new IOException("Stream closed");
        if (n == 0) return 0;
        try {
            while (true) {
                int r = inf.inflate(b, off, n);
                if (r > 0) return r;
                if (inf.finished()) return -1;
                if (inf.needsInput()) fill();
            }
        } catch (DataFormatException e) {
            throw new ZipException(e.getMessage());
        }
    }

    public long skip(long n) throws IOException {
        byte[] b = new byte[(int) Math.min(n, 4096)];
        long left = n;
        while (left > 0) {
            int r = read(b, 0, (int) Math.min(left, b.length));
            if (r < 0) break;
            left -= r;
        }
        return n - left;
    }

    public int available() throws IOException {
        if (closed) throw new IOException("Stream closed");
        return inf.finished() ? 0 : 1;
    }

    public void close() throws IOException {
        if (closed) return;
        closed = true;
        inf.end();
        in.close();
    }

    public boolean markSupported() {
        return false;
    }

    public void mark(int limit) {}

    public void reset() throws IOException {
        throw new IOException("mark/reset not supported");
    }
}
