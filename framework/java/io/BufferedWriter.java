package java.io;

public class BufferedWriter extends Writer {
    private Writer out;
    private final char[] buf;
    private int count;

    public BufferedWriter(Writer out) {
        this(out, 8192);
    }

    public BufferedWriter(Writer out, int size) {
        super(out);
        if (size <= 0) throw new IllegalArgumentException("size <= 0");
        this.out = out;
        buf = new char[size];
    }

    private void empty() throws IOException {
        if (out == null) throw new IOException("Stream closed");
        int n = count;
        count = 0;
        if (n > 0) out.write(buf, 0, n);
    }

    public void write(int c) throws IOException {
        synchronized (lock) {
            if (count == buf.length || out == null) empty();
            buf[count++] = (char) c;
        }
    }

    public void write(char[] b, int off, int len) throws IOException {
        InputStream.opti$check(b.length, off, len);
        synchronized (lock) {
            if (len > buf.length - count || out == null) empty();
            if (len >= buf.length) {
                out.write(b, off, len);
                return;
            }
            System.arraycopy(b, off, buf, count, len);
            count += len;
        }
    }

    public void newLine() throws IOException {
        write("\n");
    }

    public void flush() throws IOException {
        synchronized (lock) {
            empty();
            out.flush();
        }
    }

    public void close() throws IOException {
        synchronized (lock) {
            if (out == null) return;
            try {
                empty();
            } finally {
                Writer w = out;
                out = null;
                w.close();
            }
        }
    }
}
