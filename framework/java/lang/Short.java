package java.lang;

public final class Short extends Number implements Comparable<Short> {
    @SuppressWarnings("unchecked")
    public static final Class<Short> TYPE = (Class<Short>) Class.primitive("S");
    public static final short MIN_VALUE = -32768;
    public static final short MAX_VALUE = 32767;

    private final short value;

    public Short(short value) {
        this.value = value;
    }

    public static Short valueOf(short v) {
        return new Short(v);
    }

    public static short parseShort(String s) {
        int v = Integer.parseInt(s);
        if (v != (short) v) throw new NumberFormatException("Value out of range: " + s);
        return (short) v;
    }

    public static int hashCode(short v) {
        return v;
    }

    public static String toString(short v) {
        return Integer.toString(v);
    }

    public static int compare(short a, short b) {
        return a - b;
    }

    public int intValue() {
        return value;
    }

    public short shortValue() {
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

    public int compareTo(Short o) {
        return value - o.value;
    }

    public int hashCode() {
        return value;
    }

    public boolean equals(Object o) {
        return o instanceof Short && ((Short) o).value == value;
    }

    public String toString() {
        return toString(value);
    }
}
