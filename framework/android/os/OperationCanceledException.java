package android.os;

public class OperationCanceledException extends RuntimeException {
    public OperationCanceledException() {
        this(null);
    }

    public OperationCanceledException(String s) {
        super(s != null ? s : "The operation has been canceled.");
    }
}
