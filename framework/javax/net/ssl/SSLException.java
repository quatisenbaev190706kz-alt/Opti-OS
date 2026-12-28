package javax.net.ssl;

public class SSLException extends java.io.IOException {
    public SSLException(String message) {
        super(message);
    }

    public SSLException(String message, Throwable cause) {
        super(message, cause);
    }

    public SSLException(Throwable cause) {
        super(cause);
    }
}
