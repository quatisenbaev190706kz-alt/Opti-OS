package java.lang;

import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;
import java.util.Comparator;

/** The characters live in the VM; methods marked native work on them there. */
public final class String implements CharSequence, Comparable<String>, java.io.Serializable {
    public static final Comparator<String> CASE_INSENSITIVE_ORDER = new Comparator<String>() {
        public int compare(String a, String b) {
            return a.compareToIgnoreCase(b);
        }
    };

    // The VM has its own code for these constructors.
    public String() {}
    public String(String s) {}
    public String(char[] v) {}
    public String(char[] v, int from, int count) {}

    public String(byte[] b) {
        this(opti.Native.decode(b, 0, b.length, 0));
    }

    public String(byte[] b, int off, int len) {
        this(opti.Native.decode(b, off, len, 0));
    }

    public String(byte[] b, Charset c) {
        this(c.opti$decode(b, 0, b.length));
    }

    public String(byte[] b, int off, int len, Charset c) {
        this(c.opti$decode(b, off, len));
    }

    public String(byte[] b, String charset) throws UnsupportedEncodingException {
        this(Charset.opti$named(charset).opti$decode(b, 0, b.length));
    }

    public String(byte[] b, int off, int len, String charset) throws UnsupportedEncodingException {
        this(Charset.opti$named(charset).opti$decode(b, off, len));
    }

    public native int length();
    public native char charAt(int i);
    public native boolean equals(Object o);
    public native int hashCode();
    public native int compareTo(String o);
    public native int indexOf(int c, int from);
    public native int indexOf(String s, int from);
    public native int lastIndexOf(String s);
    public native boolean startsWith(String s, int from);
    public native String substring(int from, int to);
    public native String replace(char a, char b);
    public native String toLowerCase();
    public native String toUpperCase();
    public native char[] toCharArray();
    public native String intern();
    public native void getChars(int from, int to, char[] dst, int at);

    public byte[] getBytes() {
        return opti.Native.encode(this, 0);
    }

    public byte[] getBytes(Charset c) {
        return c.opti$encode(this);
    }

    public byte[] getBytes(String charset) throws UnsupportedEncodingException {
        return Charset.opti$named(charset).opti$encode(this);
    }

    public static String valueOf(Object o) {
        return o == null ? "null" : o.toString();
    }

    public static String valueOf(char[] v) {
        return new String(v);
    }

    public static String valueOf(char v) {
        return Character.toString(v);
    }

    public static String valueOf(boolean v) {
        return v ? "true" : "false";
    }

    public static String valueOf(int v) {
        return Integer.toString(v);
    }

    public static String valueOf(long v) {
        return Long.toString(v);
    }

    public static String valueOf(float v) {
        return Float.toString(v);
    }

    public static String valueOf(double v) {
        return Double.toString(v);
    }

    public static String format(String f, Object... args) {
        return opti.Format.format(f, args);
    }

    public static String format(java.util.Locale l, String f, Object... args) {
        return opti.Format.format(f, args);
    }

    public static String join(CharSequence sep, CharSequence... parts) {
        return join(sep, java.util.Arrays.asList(parts));
    }

    public static String join(CharSequence sep, Iterable<? extends CharSequence> parts) {
        StringBuilder b = new StringBuilder();
        boolean first = true;
        for (CharSequence p : parts) {
            if (!first) b.append(sep);
            first = false;
            b.append(p);
        }
        return b.toString();
    }

    public String toLowerCase(java.util.Locale l) {
        return toLowerCase();
    }

    public String toUpperCase(java.util.Locale l) {
        return toUpperCase();
    }

    public boolean isEmpty() {
        return length() == 0;
    }

    public int indexOf(int c) {
        return indexOf(c, 0);
    }

    public int indexOf(String s) {
        return indexOf(s, 0);
    }

    public int lastIndexOf(int c) {
        return lastIndexOf(Character.toString((char) c));
    }

    public boolean contains(CharSequence s) {
        return indexOf(s.toString(), 0) >= 0;
    }

    public boolean startsWith(String s) {
        return startsWith(s, 0);
    }

    public boolean endsWith(String s) {
        int from = length() - s.length();
        return from >= 0 && startsWith(s, from);
    }

    public String substring(int from) {
        return substring(from, length());
    }

    public CharSequence subSequence(int from, int to) {
        return substring(from, to);
    }

    public String concat(String s) {
        return this + s;
    }

    public boolean regionMatches(int at, String s, int from, int n) {
        return regionMatches(false, at, s, from, n);
    }

    public boolean regionMatches(boolean ignoreCase, int at, String s, int from, int n) {
        if (at < 0 || from < 0 || at > length() - n || from > s.length() - n) return false;
        if (n <= 0) return true;
        String a = substring(at, at + n), b = s.substring(from, from + n);
        return ignoreCase ? a.equalsIgnoreCase(b) : a.equals(b);
    }

    public boolean equalsIgnoreCase(String s) {
        return s != null && s.length() == length() && s.toLowerCase().equals(toLowerCase());
    }

    public int compareToIgnoreCase(String s) {
        return toLowerCase().compareTo(s.toLowerCase());
    }

    public boolean contentEquals(CharSequence s) {
        return equals(s.toString());
    }

    public String trim() {
        int a = 0, b = length();
        while (a < b && charAt(a) <= ' ') a++;
        while (b > a && charAt(b - 1) <= ' ') b--;
        return substring(a, b);
    }

    public String replace(CharSequence what, CharSequence with) {
        String w = what.toString();
        StringBuilder b = new StringBuilder();
        int from = 0, step = Math.max(1, w.length());
        while (true) {
            int i = indexOf(w, from);
            if (i < 0 || i >= length() && w.length() > 0) break;
            b.append(substring(from, i)).append(with);
            if (w.length() == 0) {
                if (i >= length()) return b.toString();
                b.append(charAt(i));
            }
            from = i + step;
        }
        return b.append(substring(from)).toString();
    }

    public String[] split(String regex) {
        return split(regex, 0);
    }

    /** Knows plain separators, escaped ones and \s, not regular expressions in general. */
    public String[] split(String regex, int limit) {
        return opti.Format.split(this, regex, limit);
    }

    public String toString() {
        return this;
    }
}
