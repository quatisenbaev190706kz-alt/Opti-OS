package android.util;

public final class Log {
    public static final int VERBOSE = 2, DEBUG = 3, INFO = 4, WARN = 5, ERROR = 6, ASSERT = 7;

    private Log() {}

    private static int put(char level, String tag, String s, Throwable t) {
        opti.Native.log(level + "/" + tag + ": " + s);
        if (t != null) t.printStackTrace();
        return 0;
    }

    public static int v(String tag, String s) {
        return put('V', tag, s, null);
    }

    public static int d(String tag, String s) {
        return put('D', tag, s, null);
    }

    public static int i(String tag, String s) {
        return put('I', tag, s, null);
    }

    public static int w(String tag, String s) {
        return put('W', tag, s, null);
    }

    public static int e(String tag, String s) {
        return put('E', tag, s, null);
    }

    public static int d(String tag, String s, Throwable t) {
        return put('D', tag, s, t);
    }

    public static int w(String tag, String s, Throwable t) {
        return put('W', tag, s, t);
    }

    public static int e(String tag, String s, Throwable t) {
        return put('E', tag, s, t);
    }

    public static String getStackTraceString(Throwable t) {
        return t == null ? "" : t.toString();
    }
}
