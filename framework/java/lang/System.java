package java.lang;

import java.io.PrintStream;

public final class System {
    public static final PrintStream out = new PrintStream();
    public static final PrintStream err = out;

    private System() {}

    public static native void arraycopy(Object src, int from, Object dst, int to, int count);
    public static native long currentTimeMillis();
    public static native long nanoTime();
    public static native int identityHashCode(Object o);
    public static native void gc();

    public static String lineSeparator() {
        return "\n";
    }

    public static String getProperty(String key) {
        return null;
    }

    public static String getProperty(String key, String other) {
        return other;
    }

    public static void exit(int code) {
        opti.Native.finish();
    }
}
