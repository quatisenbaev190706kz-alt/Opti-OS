package java.util.concurrent.atomic;

/** See AtomicInteger for why there are no locks. */
public class AtomicBoolean implements java.io.Serializable {
    private volatile boolean value;

    public AtomicBoolean() {}

    public AtomicBoolean(boolean v) {
        value = v;
    }

    public final boolean get() {
        return value;
    }

    public final void set(boolean v) {
        value = v;
    }

    public final void lazySet(boolean v) {
        value = v;
    }

    public final boolean getAndSet(boolean v) {
        boolean old = value;
        value = v;
        return old;
    }

    public final boolean compareAndSet(boolean was, boolean v) {
        if (value != was) return false;
        value = v;
        return true;
    }

    public final boolean weakCompareAndSet(boolean was, boolean v) {
        if (value != was) return false;
        value = v;
        return true;
    }

    public String toString() {
        return String.valueOf(value);
    }
}
