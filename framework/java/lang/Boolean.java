package java.lang;

public final class Boolean implements Comparable<Boolean>, java.io.Serializable {
    @SuppressWarnings("unchecked")
    public static final Class<Boolean> TYPE = (Class<Boolean>) Class.primitive("Z");
    public static final Boolean TRUE = new Boolean(true);
    public static final Boolean FALSE = new Boolean(false);

    private final boolean value;

    public Boolean(boolean value) {
        this.value = value;
    }

    public static Boolean valueOf(boolean v) {
        return v ? TRUE : FALSE;
    }

    public static Boolean valueOf(String s) {
        return valueOf(parseBoolean(s));
    }

    public static boolean parseBoolean(String s) {
        return "true".equalsIgnoreCase(s);
    }

    public static String toString(boolean v) {
        return v ? "true" : "false";
    }

    public static int compare(boolean a, boolean b) {
        return a == b ? 0 : a ? 1 : -1;
    }

    public static int hashCode(boolean v) {
        return v ? 1231 : 1237;
    }

    public boolean booleanValue() {
        return value;
    }

    public int compareTo(Boolean o) {
        return compare(value, o.value);
    }

    public int hashCode() {
        return hashCode(value);
    }

    public boolean equals(Object o) {
        return o instanceof Boolean && ((Boolean) o).value == value;
    }

    public String toString() {
        return toString(value);
    }
}
