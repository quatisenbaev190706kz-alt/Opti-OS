package android.util;

public class PrintStreamPrinter implements Printer {
    private final java.io.PrintStream w;

    public PrintStreamPrinter(java.io.PrintStream w) {
        this.w = w;
    }

    public void println(String s) {
        w.println(s);
    }
}
