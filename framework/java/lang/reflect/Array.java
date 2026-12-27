package java.lang.reflect;

public final class Array {
    private Array() {}

    public static Object newInstance(Class<?> type, int length) {
        return type.newArray(length);
    }

    /** The compiler turns new int[a][b] into this. */
    public static Object newInstance(Class<?> type, int... sizes) {
        for (int i = 1; i < sizes.length; i++) type = type.newArray(0).getClass();
        return nested(type, sizes, 0);
    }

    private static Object nested(Class<?> type, int[] sizes, int at) {
        Object a = type.newArray(sizes[at]);
        if (at + 1 == sizes.length) return a;
        Object[] o = (Object[]) a;
        // type is T[]..[]; one level down it loses a pair of brackets.
        Class<?> inner = type.getComponentType();
        for (int i = 0; i < o.length; i++) o[i] = nested(inner, sizes, at + 1);
        return a;
    }
}
