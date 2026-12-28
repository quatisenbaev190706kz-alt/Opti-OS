package java.lang.reflect;

public class InvocationTargetException extends ReflectiveOperationException {
    private final Throwable target;

    protected InvocationTargetException() {
        target = null;
    }

    public InvocationTargetException(Throwable t) {
        this(t, null);
    }

    public InvocationTargetException(Throwable t, String s) {
        super(s, t);
        target = t;
    }

    public Throwable getTargetException() {
        return target;
    }
}
