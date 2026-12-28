package java.io;

import java.nio.charset.Charset;

public class InputStreamReader extends Reader {
    private final InputStream in;
    private final Charset charset;
    private final byte[] bytes = new byte[8192];
    /** bytes waiting for the rest of their character */
    private int left;
    private String text = "";
    private int pos;
    private boolean ended, closed;

    public InputStreamReader(InputStream in) {
        this(in, Charset.defaultCharset());
    }

    public InputStreamReader(InputStream in, String charset) throws UnsupportedEncodingException {
        this(in, Charset.opti$named(charset));
    }

    public InputStreamReader(InputStream in, Charset charset) {
        super(in);
        this.in = in;
        this.charset = charset;
    }

    public String getEncoding() {
        return closed ? null : charset.name();
    }

    private boolean fill() throws IOException {
        while (pos >= text.length()) {
            if (ended) return false;
            int n = in.read(bytes, left, bytes.length - left);
            ended = n < 0;
            int all = left + Math.max(n, 0), whole = ended ? all : charset.opti$whole(bytes, all);
            text = opti.Native.decode(bytes, 0, whole, charset.opti$id);
            pos = 0;
            left = all - whole;
            System.arraycopy(bytes, whole, bytes, 0, left);
        }
        return true;
    }

    public int read() throws IOException {
        synchronized (lock) {
            if (closed) throw new IOException("Stream closed");
            return fill() ? text.charAt(pos++) : -1;
        }
    }

    public int read(char[] b, int off, int len) throws IOException {
        InputStream.opti$check(b.length, off, len);
        synchronized (lock) {
            if (closed) throw new IOException("Stream closed");
            if (len == 0) return 0;
            if (!fill()) return -1;
            int n = Math.min(len, text.length() - pos);
            text.getChars(pos, pos + n, b, off);
            pos += n;
            return n;
        }
    }

    public boolean ready() throws IOException {
        if (closed) throw new IOException("Stream closed");
        return pos < text.length() || in.available() > 0;
    }

    public void close() throws IOException {
        closed = true;
        in.close();
    }
}
