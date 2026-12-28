package java.util.concurrent.atomic;

/** See AtomicInteger for why there are no locks. */
public class AtomicIntegerArray implements java.io.Serializable {
    private final int[] values;

    public AtomicIntegerArray(int n) {
        values = new int[n];
    }

    public AtomicIntegerArray(int[] v) {
        values = v.clone();
    }

    public final int length() {
        return values.length;
    }

    public final int get(int i) {
        return values[i];
    }

    public final void set(int i, int v) {
        values[i] = v;
    }

    public final int getAndSet(int i, int v) {
        int old = values[i];
        values[i] = v;
        return old;
    }

    public final boolean compareAndSet(int i, int was, int v) {
        if (values[i] != was) return false;
        values[i] = v;
        return true;
    }

    public final int getAndIncrement(int i) {
        return values[i]++;
    }

    public final int getAndDecrement(int i) {
        return values[i]--;
    }

    public final int getAndAdd(int i, int d) {
        int old = values[i];
        values[i] = old + d;
        return old;
    }

    public final int incrementAndGet(int i) {
        return ++values[i];
    }

    public final int decrementAndGet(int i) {
        return --values[i];
    }

    public final int addAndGet(int i, int d) {
        return values[i] += d;
    }

    public String toString() {
        return java.util.Arrays.toString(values);
    }
}
