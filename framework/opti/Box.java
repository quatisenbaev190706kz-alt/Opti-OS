package opti;

/** Primitive values as the VM keeps them, by the letter of their type. */
public final class Box {
    private Box() {}

    public static char letter(Class<?> c) {
        return c == int.class ? 'I' : c == boolean.class ? 'Z' : c == long.class ? 'J' : c == float.class ? 'F' : c == double.class ? 'D' : c == char.class ? 'C' : c == byte.class ? 'B' : c == short.class ? 'S' : 'V';
    }

    /** Of the primitive in a box, or 0. */
    public static char of(Object o) {
        return o instanceof Integer ? 'I' : o instanceof Boolean ? 'Z' : o instanceof Long ? 'J' : o instanceof Float ? 'F' : o instanceof Double ? 'D' : o instanceof Character ? 'C' : o instanceof Byte ? 'B' : o instanceof Short ? 'S' : 0;
    }

    public static Object wrap(char k, long v) {
        switch (k) {
            case 'Z':
                return (int) v != 0;
            case 'B':
                return (byte) v;
            case 'S':
                return (short) v;
            case 'C':
                return (char) v;
            case 'I':
                return (int) v;
            case 'J':
                return v;
            case 'F':
                return Float.intBitsToFloat((int) v);
            case 'D':
                return Double.longBitsToDouble(v);
        }
        return null;
    }

    /** As a value of type k, widened if the box has a narrower one. */
    public static long bits(char k, Object o) {
        char from = of(o);
        if (from == k && k == 'Z') return (Boolean) o ? 1 : 0;
        String into = from == 'B' ? "BSIJFD" : from == 'S' ? "SIJFD" : from == 'C' ? "CIJFD" : from == 'I' ? "IJFD" : from == 'J' ? "JFD" : from == 'F' ? "FD" : from == 'D' ? "D" : "";
        if (into.indexOf(k) < 0) throw new IllegalArgumentException((o == null ? "null" : o.getClass().getName()) + " is no value for the primitive type " + k);
        Number n = from == 'C' ? (Number) (int) (Character) o : (Number) o;
        if (k == 'F') return Float.floatToRawIntBits(n.floatValue()) & 0xffffffffL;
        if (k == 'D') return Double.doubleToRawLongBits(n.doubleValue());
        return k == 'J' ? n.longValue() : n.intValue() & 0xffffffffL;
    }
}
