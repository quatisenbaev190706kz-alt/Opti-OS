package opti;

public final class CalledFromWrongThreadException extends RuntimeException {
    public CalledFromWrongThreadException(String message) {
        super(message);
    }
}
