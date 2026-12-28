package java.io;

public abstract class Writer implements Appendable, Closeable, Flushable {
    protected Object lock = this;

    protected Writer() {}

    protected Writer(Object lock) {
        this.lock = lock;
    }

    public abstract void write(char[] b, int off, int len) throws IOException;
    public abstract void flush() throws IOException;
    public abstract void close() throws IOException;

    public void write(int c) throws IOException {
        write(new char[] {(char) c}, 0, 1);
    }

    public void write(char[] b) throws IOException {
        write(b, 0, b.length);
    }

    public void write(String s) throws IOException {
        write(s, 0, s.length());
    }

    public void write(String s, int off, int len) throws IOException {
        char[] b = new char[len];
        s.getChars(off, off + len, b, 0);
        write(b, 0, len);
    }

    public Writer append(CharSequence s) throws IOException {
        write(String.valueOf(s));
        return this;
    }

    public Writer append(CharSequence s, int from, int to) throws IOException {
        write((s == null ? "null" : s).subSequence(from, to).toString());
        return this;
    }

    public Writer append(char c) throws IOException {
        write(c);
        return this;
    }
}
