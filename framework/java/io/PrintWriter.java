package java.io;

public class PrintWriter extends Writer {
    protected Writer out;
    private final boolean flushLines;
    private boolean failed;

    public PrintWriter(Writer out) {
        this(out, false);
    }

    public PrintWriter(Writer out, boolean autoFlush) {
        super(out);
        this.out = out;
        flushLines = autoFlush;
    }

    public PrintWriter(OutputStream out) {
        this(out, false);
    }

    public PrintWriter(OutputStream out, boolean autoFlush) {
        this(new BufferedWriter(new OutputStreamWriter(out)), autoFlush);
    }

    /** Errors are not thrown but kept for this question. */
    public boolean checkError() {
        if (out != null) flush();
        return failed;
    }

    protected void setError() {
        failed = true;
    }

    public void write(int c) {
        write(new char[] {(char) c}, 0, 1);
    }

    public void write(char[] b) {
        write(b, 0, b.length);
    }

    public void write(char[] b, int off, int len) {
        try {
            if (out == null) throw new IOException("Stream closed");
            out.write(b, off, len);
        } catch (IOException e) {
            failed = true;
        }
    }

    public void write(String s) {
        write(s, 0, s.length());
    }

    public void write(String s, int off, int len) {
        char[] b = new char[len];
        s.getChars(off, off + len, b, 0);
        write(b, 0, len);
    }

    public PrintWriter append(CharSequence s) {
        write(String.valueOf(s));
        return this;
    }

    public PrintWriter append(CharSequence s, int from, int to) {
        write((s == null ? "null" : s).subSequence(from, to).toString());
        return this;
    }

    public PrintWriter append(char c) {
        write(c);
        return this;
    }

    public void print(String s) {
        write(String.valueOf(s));
    }

    public void print(Object v) {
        write(String.valueOf(v));
    }

    public void print(char[] v) {
        write(v);
    }

    public void print(char v) {
        write(v);
    }

    public void print(int v) {
        write(String.valueOf(v));
    }

    public void print(long v) {
        write(String.valueOf(v));
    }

    public void print(float v) {
        write(String.valueOf(v));
    }

    public void print(double v) {
        write(String.valueOf(v));
    }

    public void print(boolean v) {
        write(String.valueOf(v));
    }

    public void println() {
        write("\n");
        if (flushLines) flush();
    }

    public void println(String s) {
        print(s);
        println();
    }

    public void println(Object v) {
        print(v);
        println();
    }

    public void println(char[] v) {
        print(v);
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

    public PrintWriter printf(String f, Object... args) {
        return format(f, args);
    }

    public PrintWriter format(String f, Object... args) {
        write(String.format(f, args));
        if (flushLines) flush();
        return this;
    }

    public void flush() {
        try {
            if (out == null) throw new IOException("Stream closed");
            out.flush();
        } catch (IOException e) {
            failed = true;
        }
    }

    public void close() {
        if (out == null) return;
        try {
            out.close();
        } catch (IOException e) {
            failed = true;
        }
        out = null;
    }
}
