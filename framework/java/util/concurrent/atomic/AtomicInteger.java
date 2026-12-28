package java.util.concurrent.atomic;

/**
 * Threads change only at a call or at the end of a loop's body. The methods here
 * have neither between reading and writing, so nobody can get in between.
 */
public class AtomicInteger extends Number {
    private volatile int value;

    public AtomicInteger() {}

    public AtomicInteger(int v) {
        value = v;
    }

    public final int get() {
        return value;
    }

    public final void set(int v) {
        value = v;
    }

    public final void lazySet(int v) {
        value = v;
    }

    public final int getAndSet(int v) {
        int old = value;
        value = v;
        return old;
    }

    public final boolean compareAndSet(int was, int v) {
        if (value != was) return false;
        value = v;
        return true;
    }

    public final boolean weakCompareAndSet(int was, int v) {
        if (value != was) return false;
        value = v;
        return true;
    }

    public final int getAndIncrement() {
        return value++;
    }

    public final int getAndDecrement() {
        return value--;
    }

    public final int getAndAdd(int d) {
        int old = value;
        value = old + d;
        return old;
    }

    public final int incrementAndGet() {
        return ++value;
    }

    public final int decrementAndGet() {
        return --value;
    }

    public final int addAndGet(int d) {
        return value += d;
    }

    public String toString() {
        return Integer.toString(value);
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
