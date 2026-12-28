package android.util;

public class AndroidException extends Exception {
    public AndroidException() {}

    public AndroidException(String s) {
        super(s);
    }

    public AndroidException(String s, Throwable cause) {
        super(s, cause);
    }

    public AndroidException(Exception cause) {
        super(cause);
    }
}
