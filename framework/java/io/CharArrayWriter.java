package java.io;

public class CharArrayWriter extends Writer {
    private final StringBuilder b = new StringBuilder();

    public CharArrayWriter() {}
    public CharArrayWriter(int size) {}

    public void write(int c) {
        b.append((char) c);
    }

    public void write(char[] v, int off, int len) {
        b.append(new String(v, off, len));
    }

    public void write(String s, int off, int len) {
        b.append(s.substring(off, off + len));
    }

    public void writeTo(Writer w) throws IOException {
        w.write(b.toString());
    }

    public char[] toCharArray() {
        return b.toString().toCharArray();
    }

    public int size() {
        return b.length();
    }

    public void reset() {
        b.setLength(0);
    }

    public String toString() {
        return b.toString();
    }

    public void flush() {}
    public void close() {}
}
