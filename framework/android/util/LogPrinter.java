package android.util;

public class LogPrinter implements Printer {
    private final int priority;
    private final String tag;

    public LogPrinter(int priority, String tag) {
        this.priority = priority;
        this.tag = tag;
    }

    public void println(String s) {
        Log.println(priority, tag, s);
    }
}
