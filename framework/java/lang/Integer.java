package java.lang;

public final class Integer extends Number implements Comparable<Integer> {
    @SuppressWarnings("unchecked")
    public static final Class<Integer> TYPE = (Class<Integer>) Class.primitive("I");
    public static final int MIN_VALUE = 0x80000000;
    public static final int MAX_VALUE = 0x7fffffff;
    public static final int SIZE = 32;
    public static final int BYTES = 4;

    private static final Integer[] CACHE = new Integer[256];
    private final int value;

    public Integer(int value) {
        this.value = value;
    }

    public static Integer valueOf(int v) {
        if (v < -128 || v > 127) return new Integer(v);
        Integer c = CACHE[v + 128];
        if (c == null) CACHE[v + 128] = c = new Integer(v);
        return c;
    }

    public static Integer valueOf(String s) {
        return valueOf(parseInt(s));
    }

    public static native int parseInt(String s);

    public static int parseInt(String s, int radix) {
        long v = Long.parseLong(s, radix);
        if (v < MIN_VALUE || v > MAX_VALUE) throw new NumberFormatException("For input string: \"" + s + "\"");
        return (int) v;
    }

    public static String toString(int v) {
        return new StringBuilder().append(v).toString();
    }

    public static String toString(int v, int radix) {
        return Long.toString(v, radix);
    }

    public static String toHexString(int v) {
        return Long.unsigned(v & 0xffffffffL, 4);
    }

    public static String toBinaryString(int v) {
        return Long.unsigned(v & 0xffffffffL, 1);
    }

    public static String toOctalString(int v) {
        return Long.unsigned(v & 0xffffffffL, 3);
    }

    public static int compare(int a, int b) {
        return a < b ? -1 : a == b ? 0 : 1;
    }

    public static int signum(int v) {
        return v >> 31 | -v >>> 31;
    }

    public static int sum(int a, int b) {
        return a + b;
    }

    public static int max(int a, int b) {
        return a > b ? a : b;
    }

    public static int min(int a, int b) {
        return a < b ? a : b;
    }

    public static int hashCode(int v) {
        return v;
    }

    public static int bitCount(int v) {
        int n = 0;
        for (; v != 0; v &= v - 1) n++;
        return n;
    }

    public static int numberOfLeadingZeros(int v) {
        if (v == 0) return 32;
        int n = 0;
        for (; v > 0; v <<= 1) n++;
        return n;
    }

    public static int numberOfTrailingZeros(int v) {
        if (v == 0) return 32;
        int n = 0;
        for (; (v & 1) == 0; v >>>= 1) n++;
        return n;
    }

    public static int highestOneBit(int v) {
        return v == 0 ? 0 : MIN_VALUE >>> numberOfLeadingZeros(v);
    }

    public static int rotateLeft(int v, int n) {
        return v << n | v >>> -n;
    }

    public static int rotateRight(int v, int n) {
        return v >>> n | v << -n;
    }

    public int intValue() {
        return value;
    }

    public long longValue() {
        return value;
    }

    public float floatValue() {
        return value;
    }

    public double doubleValue() {
        return value;
    }

    public int compareTo(Integer o) {
        return compare(value, o.value);
    }

    public int hashCode() {
        return value;
    }

    public boolean equals(Object o) {
        return o instanceof Integer && ((Integer) o).value == value;
    }

    public String toString() {
        return toString(value);
    }
}
