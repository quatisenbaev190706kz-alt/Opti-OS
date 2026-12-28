package java.lang.reflect;

public class UndeclaredThrowableException extends RuntimeException {
    public UndeclaredThrowableException(Throwable t) {
        super(null, t);
    }

    public UndeclaredThrowableException(Throwable t, String s) {
        super(s, t);
    }

    public Throwable getUndeclaredThrowable() {
        return getCause();
    }
}
