package java.lang;

public class Throwable implements java.io.Serializable {
    // The VM reads and writes these three by name.
    private String message;
    private String trace;
    private Throwable cause;
    private java.util.ArrayList<Throwable> suppressed;

    public Throwable() {
        trace = stack();
    }

    public Throwable(String message) {
        this();
        this.message = message;
    }

    public Throwable(String message, Throwable cause) {
        this(message);
        this.cause = cause;
    }

    public Throwable(Throwable cause) {
        this(cause == null ? null : cause.toString(), cause);
    }

    private native String stack();

    public String getMessage() {
        return message;
    }

    public String getLocalizedMessage() {
        return getMessage();
    }

    public Throwable getCause() {
        return cause;
    }

    public Throwable initCause(Throwable c) {
        cause = c;
        return this;
    }

    public final void addSuppressed(Throwable t) {
        if (suppressed == null) suppressed = new java.util.ArrayList<Throwable>();
        suppressed.add(t);
    }

    public final Throwable[] getSuppressed() {
        return suppressed == null ? new Throwable[0] : suppressed.toArray(new Throwable[0]);
    }

    public Throwable fillInStackTrace() {
        trace = stack();
        return this;
    }

    public void printStackTrace() {
        for (Throwable t = this; t != null; t = t.cause) {
            opti.Native.log((t == this ? "" : "Caused by: ") + t + "\n" + t.trace);
        }
    }

    public void printStackTrace(java.io.PrintWriter w) {
        for (Throwable t = this; t != null; t = t.cause) w.print((t == this ? "" : "Caused by: ") + t + "\n" + t.trace);
    }

    public String toString() {
        String m = getLocalizedMessage();
        return m == null ? getClass().getName() : getClass().getName() + ": " + m;
    }
}
