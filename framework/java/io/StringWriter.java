package java.io;

public class StringWriter extends Writer {
    private final StringBuffer buf = new StringBuffer();

    public StringWriter() {}

    public StringWriter(int size) {}

    public void write(int c) {
        buf.append((char) c);
    }

    public void write(char[] b, int off, int len) {
        buf.append(new String(b, off, len));
    }

    public void write(String s) {
        buf.append(s);
    }

    public void write(String s, int off, int len) {
        buf.append(s.substring(off, off + len));
    }

    public StringWriter append(CharSequence s) {
        write(String.valueOf(s));
        return this;
    }

    public StringWriter append(CharSequence s, int from, int to) {
        write((s == null ? "null" : s).subSequence(from, to).toString());
        return this;
    }

    public StringWriter append(char c) {
        write(c);
        return this;
    }

    public StringBuffer getBuffer() {
        return buf;
    }

    public String toString() {
        return buf.toString();
    }

    public void flush() {}
    public void close() throws IOException {}
}
