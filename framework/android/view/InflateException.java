package android.view;

public class InflateException extends RuntimeException {
    public InflateException() {}

    public InflateException(String s) {
        super(s);
    }

    public InflateException(String s, Throwable t) {
        super(s, t);
    }
}
