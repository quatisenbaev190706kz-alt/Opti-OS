package android.util;

public class AndroidRuntimeException extends RuntimeException {
    public AndroidRuntimeException() {}

    public AndroidRuntimeException(String s) {
        super(s);
    }

    public AndroidRuntimeException(String s, Throwable cause) {
        super(s, cause);
    }

    public AndroidRuntimeException(Exception cause) {
        super(cause);
    }
}
