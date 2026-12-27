package java.io;

/** System.out and System.err: whole lines go to the system log. */
public class PrintStream {
    private final StringBuilder line = new StringBuilder();

    public void print(String s) {
        line.append(s);
    }

    public void print(Object o) {
        line.append(o);
    }

    public void print(char v) {
        line.append(v);
    }

    public void print(int v) {
        line.append(v);
    }

    public void print(long v) {
        line.append(v);
    }

    public void print(float v) {
        line.append(v);
    }

    public void print(double v) {
        line.append(v);
    }

    public void print(boolean v) {
        line.append(v);
    }

    public void println() {
        opti.Native.log(line.toString());
        line.setLength(0);
    }

    public void println(String s) {
        print(s);
        println();
    }

    public void println(Object o) {
        print(o);
        println();
    }

    public void println(char v) {
        print(v);
        println();
    }

    public void println(int v) {
        print(v);
        println();
    }

    public void println(long v) {
        print(v);
        println();
    }

    public void println(float v) {
        print(v);
        println();
    }

    public void println(double v) {
        print(v);
        println();
    }

    public void println(boolean v) {
        print(v);
        println();
    }

    public PrintStream printf(String f, Object... args) {
        print(String.format(f, args));
        return this;
    }

    public void flush() {}
}
