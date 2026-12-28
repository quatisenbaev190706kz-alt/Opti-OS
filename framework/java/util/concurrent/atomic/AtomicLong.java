package java.util.concurrent.atomic;

/**
 * Threads change only at a call or at the end of a loop's body. The methods here
 * have neither between reading and writing, so nobody can get in between.
 */
public class AtomicLong extends Number {
    private volatile long value;

    public AtomicLong() {}

    public AtomicLong(long v) {
        value = v;
    }

    public final long get() {
        return value;
    }

    public final void set(long v) {
        value = v;
    }

    public final void lazySet(long v) {
        value = v;
    }

    public final long getAndSet(long v) {
        long old = value;
        value = v;
        return old;
    }

    public final boolean compareAndSet(long was, long v) {
        if (value != was) return false;
        value = v;
        return true;
    }

    public final boolean weakCompareAndSet(long was, long v) {
        if (value != was) return false;
        value = v;
        return true;
    }

    public final long getAndIncrement() {
        return value++;
    }

    public final long getAndDecrement() {
        return value--;
    }

    public final long getAndAdd(long d) {
        long old = value;
        value = old + d;
        return old;
    }

    public final long incrementAndGet() {
        return ++value;
    }

    public final long decrementAndGet() {
        return --value;
    }

    public final long addAndGet(long d) {
        return value += d;
    }

    public String toString() {
        return Long.toString(value);
    }

    public int intValue() {
        return (int) value;
    }

    public long longValue() {
        return (long) value;
    }

    public float floatValue() {
        return (float) value;
    }

    public double doubleValue() {
        return (double) value;
    }
}
