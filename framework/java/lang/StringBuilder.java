package java.lang;

/** The characters live in the VM; methods marked native work on them there. */
public final class StringBuilder implements CharSequence, Appendable, java.io.Serializable {
    // The VM has its own code for these constructors.
    public StringBuilder() {}
    public StringBuilder(int capacity) {}
    public StringBuilder(String s) {}

    public StringBuilder(CharSequence s) {
        append(s.toString());
    }

    public native StringBuilder append(String s);
    public native StringBuilder append(char c);
    public native StringBuilder append(int v);
    public native StringBuilder append(long v);
    public native int length();
    public native String toString();
    public native char charAt(int i);
    public native void setCharAt(int i, char c);
    public native StringBuilder replace(int from, int to, String s);
    public native void setLength(int n);
    public native StringBuilder reverse();

    public StringBuilder append(Object o) {
        return append(String.valueOf(o));
    }

    public StringBuilder append(CharSequence s) {
        return append(String.valueOf(s));
    }

    public StringBuilder append(CharSequence s, int from, int to) {
        return append(s.toString().substring(from, to));
    }

    public StringBuilder append(char[] v) {
        return append(new String(v));
    }

    public StringBuilder append(char[] v, int from, int count) {
        return append(new String(v, from, count));
    }

    public StringBuilder append(boolean v) {
        return append(v ? "true" : "false");
    }

    public StringBuilder append(float v) {
        return append(Float.toString(v));
    }

    public StringBuilder append(double v) {
        return append(Double.toString(v));
    }

    public StringBuilder insert(int at, String s) {
        return replace(at, at, String.valueOf(s));
    }

    public StringBuilder insert(int at, Object o) {
        return insert(at, String.valueOf(o));
    }

    public StringBuilder insert(int at, char v) {
        return insert(at, String.valueOf(v));
    }

    public StringBuilder insert(int at, int v) {
        return insert(at, String.valueOf(v));
    }

    public StringBuilder insert(int at, long v) {
        return insert(at, String.valueOf(v));
    }

    public StringBuilder delete(int from, int to) {
        return replace(from, to, "");
    }

    public StringBuilder deleteCharAt(int i) {
        if (i >= length()) throw new StringIndexOutOfBoundsException("index " + i + ",length " + length());
        return replace(i, i + 1, "");
    }

    public int indexOf(String s) {
        return toString().indexOf(s);
    }

    public int indexOf(String s, int from) {
        return toString().indexOf(s, from);
    }

    public int lastIndexOf(String s) {
        return toString().lastIndexOf(s);
    }

    public String substring(int from) {
        return toString().substring(from);
    }

    public String substring(int from, int to) {
        return toString().substring(from, to);
    }

    public CharSequence subSequence(int from, int to) {
        return substring(from, to);
    }

    public int capacity() {
        return length();
    }

    public void ensureCapacity(int n) {}
}
