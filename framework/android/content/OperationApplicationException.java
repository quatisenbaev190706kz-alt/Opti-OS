package android.content;

public class OperationApplicationException extends Exception {
    private final int done;

    public OperationApplicationException() {
        done = 0;
    }

    public OperationApplicationException(String s) {
        super(s);
        done = 0;
    }

    public OperationApplicationException(String s, Throwable cause) {
        super(s, cause);
        done = 0;
    }

    public OperationApplicationException(Throwable cause) {
        super(cause);
        done = 0;
    }

    public OperationApplicationException(int done) {
        this.done = done;
    }

    public OperationApplicationException(String s, int done) {
        super(s);
        this.done = done;
    }

    public int getNumSuccessfulYieldPoints() {
        return done;
    }
}
