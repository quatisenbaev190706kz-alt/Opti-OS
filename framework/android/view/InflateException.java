package android.view;

public class InflateException extends RuntimeException {
    public InflateException() {}

    public InflateException(String s) {
        super(s);
    }

    public InflateException(String s, Throwable cause) {
        super(s, cause);
    }

    public InflateException(Throwable cause) {
        super(cause);
    }
}
