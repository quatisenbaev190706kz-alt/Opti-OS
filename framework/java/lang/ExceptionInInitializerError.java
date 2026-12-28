package java.lang;

public class ExceptionInInitializerError extends LinkageError {
    private Throwable exception;

    public ExceptionInInitializerError() {}

    public ExceptionInInitializerError(Throwable t) {
        exception = t;
    }

    public ExceptionInInitializerError(String s) {
        super(s);
    }

    public Throwable getException() {
        return exception;
    }

    public Throwable getCause() {
        return exception;
    }
}
