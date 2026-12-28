package java.util.concurrent.atomic;

/** See AtomicInteger for why there are no locks. */
public class AtomicReference<V> implements java.io.Serializable {
    private volatile V value;

    public AtomicReference() {}

    public AtomicReference(V v) {
        value = v;
    }

    public final V get() {
        return value;
    }

    public final void set(V v) {
        value = v;
    }

    public final void lazySet(V v) {
        value = v;
    }

    public final V getAndSet(V v) {
        V old = value;
        value = v;
        return old;
    }

    public final boolean compareAndSet(V was, V v) {
        if (value != was) return false;
        value = v;
        return true;
    }

    public final boolean weakCompareAndSet(V was, V v) {
        if (value != was) return false;
        value = v;
        return true;
    }

    public String toString() {
        return String.valueOf(value);
    }
}
