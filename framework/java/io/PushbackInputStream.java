package java.io;

public class PushbackInputStream extends FilterInputStream {
    protected byte[] buf;
    protected int pos;

    public PushbackInputStream(InputStream in) {
        this(in, 1);
    }

    public PushbackInputStream(InputStream in, int size) {
        super(in);
        buf = new byte[size];
        pos = size;
    }

    public int read() throws IOException {
        return pos < buf.length ? buf[pos++] & 255 : in.read();
    }

    public int read(byte[] b, int off, int len) throws IOException {
        int n = Math.min(len, buf.length - pos);
        if (n <= 0) return in.read(b, off, len);
        System.arraycopy(buf, pos, b, off, n);
        pos += n;
        return n;
    }

    public void unread(int v) throws IOException {
        if (pos == 0) throw new IOException("Push back buffer is full");
        buf[--pos] = (byte) v;
    }

    public void unread(byte[] b, int off, int len) throws IOException {
        if (len > pos) throw new IOException("Push back buffer is full");
        pos -= len;
        System.arraycopy(b, off, buf, pos, len);
    }

    public void unread(byte[] b) throws IOException {
        unread(b, 0, b.length);
    }

    public int available() throws IOException {
        return buf.length - pos + in.available();
    }

    public long skip(long n) throws IOException {
        int k = (int) Math.min(n, buf.length - pos);
        pos += k;
        return n > k ? k + in.skip(n - k) : k;
    }

    public boolean markSupported() {
        return false;
    }
}
