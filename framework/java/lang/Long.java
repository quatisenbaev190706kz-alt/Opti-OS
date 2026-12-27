package java.lang;

public final class Long extends Number implements Comparable<Long> {
    @SuppressWarnings("unchecked")
    public static final Class<Long> TYPE = (Class<Long>) Class.primitive("J");
    public static final long MIN_VALUE = 0x8000000000000000L;
    public static final long MAX_VALUE = 0x7fffffffffffffffL;
    public static final int SIZE = 64;
    public static final int BYTES = 8;

    private final long value;

    public Long(long value) {
        this.value = value;
    }

    public static Long valueOf(long v) {
        return new Long(v);
    }

    public static Long valueOf(String s) {
        return valueOf(parseLong(s));
    }

    public static native long parseLong(String s);

    public static long parseLong(String s, int radix) {
        if (radix == 10) return parseLong(s);
        int i = 0, n = s == null ? 0 : s.length();
        boolean neg = n > 0 && s.charAt(0) == '-';
        if (neg || n > 0 && s.charAt(0) == '+') i++;
        if (i >= n) throw new NumberFormatException("For input string: \"" + s + "\"");
        // Built up as a negative number: its range is the larger one.
        long v = 0, limit = neg ? MIN_VALUE : -MAX_VALUE;
        for (; i < n; i++) {
            int d = Character.digit(s.charAt(i), radix);
            if (d < 0 || v < limit / radix || v * radix < limit + d) {
                throw new NumberFormatException("For input string: \"" + s + "\"");
            }
            v = v * radix - d;
        }
        return neg ? v : -v;
    }

    public static String toString(long v) {
        return new StringBuilder().append(v).toString();
    }

    public static String toString(long v, int radix) {
        if (radix == 10) return toString(v);
        if (v == 0) return "0";
        StringBuilder b = new StringBuilder();
        boolean neg = v < 0;
        for (; v != 0; v /= radix) b.append(Character.forDigit((int) Math.abs(v % radix), radix));
        if (neg) b.append('-');
        return b.reverse().toString();
    }

    static String unsigned(long v, int shift) {
        if (v == 0) return "0";
        StringBuilder b = new StringBuilder();
        for (; v != 0; v >>>= shift) b.append(Character.forDigit((int) v & (1 << shift) - 1, 16));
        return b.reverse().toString();
    }

    public static String toHexString(long v) {
        return unsigned(v, 4);
    }

    public static String toBinaryString(long v) {
        return unsigned(v, 1);
    }

    public static int compare(long a, long b) {
        return a < b ? -1 : a == b ? 0 : 1;
    }

    public static int signum(long v) {
        return v > 0 ? 1 : v < 0 ? -1 : 0;
    }

    public static long sum(long a, long b) {
        return a + b;
    }

    public static long max(long a, long b) {
        return a > b ? a : b;
    }

    public static long min(long a, long b) {
        return a < b ? a : b;
    }

    public static int bitCount(long v) {
        return Integer.bitCount((int) v) + Integer.bitCount((int) (v >>> 32));
    }

    public static int hashCode(long v) {
        return (int) (v ^ v >>> 32);
    }

    public int intValue() {
        return (int) value;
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

    public int compareTo(Long o) {
        return compare(value, o.value);
    }

    public int hashCode() {
        return hashCode(value);
    }

    public boolean equals(Object o) {
        return o instanceof Long && ((Long) o).value == value;
    }

    public String toString() {
        return toString(value);
    }
}
