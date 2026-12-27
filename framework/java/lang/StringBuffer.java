package java.lang;

public final class StringBuffer implements CharSequence, java.io.Serializable {
    private final StringBuilder b = new StringBuilder();

    public StringBuffer() {}
    public StringBuffer(int capacity) {}

    public StringBuffer(String s) {
        b.append(s);
    }

    public StringBuffer append(String s) {
        b.append(s);
        return this;
    }

    public StringBuffer append(Object o) {
        b.append(o);
        return this;
    }

    public StringBuffer append(char v) {
        b.append(v);
        return this;
    }

    public StringBuffer append(int v) {
        b.append(v);
        return this;
    }

    public StringBuffer append(long v) {
        b.append(v);
        return this;
    }

    public StringBuffer append(float v) {
        b.append(v);
        return this;
    }

    public StringBuffer append(double v) {
        b.append(v);
        return this;
    }

    public StringBuffer append(boolean v) {
        b.append(v);
        return this;
    }

    public StringBuffer insert(int at, String s) {
        b.insert(at, s);
        return this;
    }

    public StringBuffer insert(int at, char v) {
        b.insert(at, v);
        return this;
    }

    public StringBuffer delete(int from, int to) {
        b.delete(from, to);
        return this;
    }

    public StringBuffer deleteCharAt(int i) {
        b.deleteCharAt(i);
        return this;
    }

    public StringBuffer reverse() {
        b.reverse();
        return this;
    }

    public void setLength(int n) {
        b.setLength(n);
    }

    public int length() {
        return b.length();
    }

    public char charAt(int i) {
        return b.charAt(i);
    }

    public CharSequence subSequence(int from, int to) {
        return b.substring(from, to);
    }

    public String toString() {
        return b.toString();
    }
}
