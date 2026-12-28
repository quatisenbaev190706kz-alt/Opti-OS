package java.io;

import java.nio.charset.Charset;

public class OutputStreamWriter extends Writer {
    private final OutputStream out;
    private final Charset charset;
    private final StringBuilder text = new StringBuilder();
    private boolean closed;

    public OutputStreamWriter(OutputStream out) {
        this(out, Charset.defaultCharset());
    }

    public OutputStreamWriter(OutputStream out, String charset) throws UnsupportedEncodingException {
        this(out, Charset.opti$named(charset));
    }

    public OutputStreamWriter(OutputStream out, Charset charset) {
        super(out);
        this.out = out;
        this.charset = charset;
    }

    public String getEncoding() {
        return closed ? null : charset.name();
    }

    /** Encodes what has been collected. Half of a pair waits for the other half unless this is the end. */
    private void push(boolean all) throws IOException {
        int n = text.length();
        if (n > 0 && !all && Character.isHighSurrogate(text.charAt(n - 1))) n--;
        if (n == 0) return;
        String s = text.substring(0, n);
        text.delete(0, n);
        out.write(charset.opti$encode(s));
    }

    private void added() throws IOException {
        if (closed) throw new IOException("Stream closed");
        if (text.length() >= 8192) push(false);
    }

    public void write(int c) throws IOException {
        synchronized (lock) {
            text.append((char) c);
            added();
        }
    }

    public void write(char[] b, int off, int len) throws IOException {
        InputStream.opti$check(b.length, off, len);
        synchronized (lock) {
            text.append(new String(b, off, len));
            added();
        }
    }

    public void write(String s, int off, int len) throws IOException {
        synchronized (lock) {
            text.append(s.substring(off, off + len));
            added();
        }
    }

    public void flush() throws IOException {
        synchronized (lock) {
            if (closed) throw new IOException("Stream closed");
            push(false);
            out.flush();
        }
    }

    public void close() throws IOException {
        synchronized (lock) {
            if (closed) return;
            push(true);
            closed = true;
            try {
                out.flush();
            } finally {
                out.close();
            }
        }
    }
}
