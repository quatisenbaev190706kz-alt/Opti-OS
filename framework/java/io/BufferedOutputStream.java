package java.io;

public class BufferedOutputStream extends FilterOutputStream {
    protected byte[] buf;
    protected int count;

    public BufferedOutputStream(OutputStream out) {
        this(out, 8192);
    }

    public BufferedOutputStream(OutputStream out, int size) {
        super(out);
        if (size <= 0) throw new IllegalArgumentException("size <= 0");
        buf = new byte[size];
    }

    private void empty() throws IOException {
        int n = count;
        count = 0;
        if (n > 0) out.write(buf, 0, n);
    }

    public synchronized void write(int b) throws IOException {
        if (count == buf.length) empty();
        buf[count++] = (byte) b;
    }

    public synchronized void write(byte[] b, int off, int len) throws IOException {
        InputStream.opti$check(b.length, off, len);
        if (len > buf.length - count) empty();
        if (len >= buf.length) {
            out.write(b, off, len);
            return;
        }
        System.arraycopy(b, off, buf, count, len);
        count += len;
    }

    public synchronized void flush() throws IOException {
        empty();
        out.flush();
    }
}
