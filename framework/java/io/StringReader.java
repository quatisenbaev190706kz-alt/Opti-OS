package java.io;

public class StringReader extends Reader {
    private String s;
    private int pos, mark;

    public StringReader(String s) {
        if (s == null) throw new NullPointerException();
        this.s = s;
    }

    private void open() throws IOException {
        if (s == null) throw new IOException("Stream closed");
    }

    public int read() throws IOException {
        open();
        return pos < s.length() ? s.charAt(pos++) : -1;
    }

    public int read(char[] b, int off, int len) throws IOException {
        open();
        InputStream.opti$check(b.length, off, len);
        if (len == 0) return 0;
        int n = Math.min(len, s.length() - pos);
        if (n <= 0) return -1;
        s.getChars(pos, pos + n, b, off);
        pos += n;
        return n;
    }

    public boolean ready() throws IOException {
        open();
        return true;
    }

    public boolean markSupported() {
        return true;
    }

    public void mark(int limit) throws IOException {
        open();
        mark = pos;
    }

    public void reset() throws IOException {
        open();
        pos = mark;
    }

    public void close() {
        s = null;
    }
}
