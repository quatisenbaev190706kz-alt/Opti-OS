package java.lang;

public final class Float extends Number implements Comparable<Float> {
    @SuppressWarnings("unchecked")
    public static final Class<Float> TYPE = (Class<Float>) Class.primitive("F");
    public static final float MAX_VALUE = 3.4028235e38f;
    public static final float MIN_VALUE = 1.4e-45f;
    public static final float POSITIVE_INFINITY = 1f / 0f;
    public static final float NEGATIVE_INFINITY = -1f / 0f;
    public static final float NaN = 0f / 0f;

    private final float value;

    public Float(float value) {
        this.value = value;
    }

    public static Float valueOf(float v) {
        return new Float(v);
    }

    public static Float valueOf(String s) {
        return valueOf(parseFloat(s));
    }

    public static float parseFloat(String s) {
        return (float) Double.parseDouble(s);
    }

    public static native String toString(float v);
    public static native int floatToRawIntBits(float v);
    public static native float intBitsToFloat(int v);

    public static int floatToIntBits(float v) {
        return v != v ? 0x7fc00000 : floatToRawIntBits(v);
    }

    public static boolean isNaN(float v) {
        return v != v;
    }

    public static boolean isInfinite(float v) {
        return v == POSITIVE_INFINITY || v == NEGATIVE_INFINITY;
    }

    public static int compare(float a, float b) {
        return a < b ? -1 : a > b ? 1 : Integer.compare(floatToIntBits(a), floatToIntBits(b));
    }

    public static float max(float a, float b) {
        return Math.max(a, b);
    }

    public static float min(float a, float b) {
        return Math.min(a, b);
    }

    public static float sum(float a, float b) {
        return a + b;
    }

    public static int hashCode(float v) {
        return floatToIntBits(v);
    }

    public boolean isNaN() {
        return value != value;
    }

    public int intValue() {
        return (int) value;
    }

    public long longValue() {
        return (long) value;
    }

    public float floatValue() {
        return value;
    }

    public double doubleValue() {
        return value;
    }

    public int compareTo(Float o) {
        return compare(value, o.value);
    }

    public int hashCode() {
        return floatToIntBits(value);
    }

    public boolean equals(Object o) {
        return o instanceof Float && floatToIntBits(((Float) o).value) == floatToIntBits(value);
    }

    public String toString() {
        return toString(value);
    }
}
