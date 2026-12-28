package android.util;

public class PrintWriterPrinter implements Printer {
    private final java.io.PrintWriter w;

    public PrintWriterPrinter(java.io.PrintWriter w) {
        this.w = w;
    }

    public void println(String s) {
        w.println(s);
    }
}
