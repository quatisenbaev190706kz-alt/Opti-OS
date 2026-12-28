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

    public static native String getenv(String name);

    public static String getProperty(String key) {
        switch (key) {
            case "http.agent": return "Dalvik/2.1.0 (Linux; U; Android 6.0; Opti-OS)";
            case "line.separator": return "\n";
            case "file.separator": return "/";
            case "file.encoding": return "UTF-8";
            case "os.name": return "Linux";
            case "java.vm.name": return "Dalvik";
            case "java.vm.version": return "2.1.0";
            default: return null;
        }
    }

    public static String getProperty(String key, String other) {
        String v = getProperty(key);
        return v == null ? other : v;
    }

    public static void exit(int code) {
        opti.Native.finish();
    }
}
