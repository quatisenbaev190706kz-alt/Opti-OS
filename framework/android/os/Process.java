package android.os;

public class Process {
    public static final int THREAD_PRIORITY_DEFAULT = 0, THREAD_PRIORITY_BACKGROUND = 10, THREAD_PRIORITY_LOWEST = 19;
    public static final int THREAD_PRIORITY_FOREGROUND = -2, THREAD_PRIORITY_DISPLAY = -4, THREAD_PRIORITY_LESS_FAVORABLE = 1;

    /** Every thread gets the same share. */
    public static final void setThreadPriority(int p) {}
    public static final void setThreadPriority(int tid, int p) {}

    public static final native int myPid();
    public static final native int myUid();

    public static final int myTid() {
        return (int) Thread.currentThread().getId();
    }
}
