package android.util;

public class StringBuilderPrinter implements Printer {
    private final StringBuilder b;

    public StringBuilderPrinter(StringBuilder b) {
        this.b = b;
    }

    public void println(String s) {
        b.append(s);
        if (!s.endsWith("\n")) b.append('\n');
    }
}
