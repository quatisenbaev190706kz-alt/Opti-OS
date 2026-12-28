package java.io;

public class PushbackReader extends FilterReader {
    private final char[] buf;
    private int pos;

    public PushbackReader(Reader in) {
        this(in, 1);
    }

    public PushbackReader(Reader in, int size) {
        super(in);
        buf = new char[size];
        pos = size;
    }

    public int read() throws IOException {
        return pos < buf.length ? buf[pos++] : in.read();
    }

    public int read(char[] b, int off, int len) throws IOException {
        int n = Math.min(len, buf.length - pos);
        if (n <= 0) return in.read(b, off, len);
        System.arraycopy(buf, pos, b, off, n);
        pos += n;
        return n;
    }

    public void unread(int v) throws IOException {
        if (pos == 0) throw new IOException("Pushback buffer overflow");
        buf[--pos] = (char) v;
    }

    public void unread(char[] b, int off, int len) throws IOException {
        if (len > pos) throw new IOException("Pushback buffer overflow");
        pos -= len;
        System.arraycopy(b, off, buf, pos, len);
    }

    public void unread(char[] b) throws IOException {
        unread(b, 0, b.length);
    }

    public boolean ready() throws IOException {
        return pos < buf.length || in.ready();
    }
}
