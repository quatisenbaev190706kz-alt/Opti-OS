package java.lang;

public final class Byte extends Number implements Comparable<Byte> {
    @SuppressWarnings("unchecked")
    public static final Class<Byte> TYPE = (Class<Byte>) Class.primitive("B");
    public static final byte MIN_VALUE = -128;
    public static final byte MAX_VALUE = 127;

    private final byte value;

    public Byte(byte value) {
        this.value = value;
    }

    public static Byte valueOf(byte v) {
        return new Byte(v);
    }

    public static byte parseByte(String s) {
        int v = Integer.parseInt(s);
        if (v != (byte) v) throw new NumberFormatException("Value out of range: " + s);
        return (byte) v;
    }

    public static int hashCode(byte v) {
        return v;
    }

    public static String toString(byte v) {
        return Integer.toString(v);
    }

    public static int toUnsignedInt(byte v) {
        return v & 0xff;
    }

    public static int compare(byte a, byte b) {
        return a - b;
    }

    public int intValue() {
        return value;
    }

    public byte byteValue() {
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

    public int compareTo(Byte o) {
        return value - o.value;
    }

    public int hashCode() {
        return value;
    }

    public boolean equals(Object o) {
        return o instanceof Byte && ((Byte) o).value == value;
    }

    public String toString() {
        return toString(value);
    }
}
