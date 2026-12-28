package java.lang.ref;

import java.util.LinkedList;

public class ReferenceQueue<T> {
    private final LinkedList<Reference<?>> list = new LinkedList<Reference<?>>();

    /** One whose object the collector took, of any queue. */
    private static native Reference<?> cleared();

    void add(Reference<?> r) {
        synchronized (this) {
            list.add(r);
            notifyAll();
        }
    }

    private static void sort() {
        for (Reference<?> r = cleared(); r != null; r = cleared()) r.enqueue();
    }

    @SuppressWarnings("unchecked")
    public Reference<? extends T> poll() {
        sort();
        synchronized (this) {
            return (Reference<? extends T>) list.poll();
        }
    }

    public Reference<? extends T> remove() throws InterruptedException {
        return remove(0);
    }

    public Reference<? extends T> remove(long ms) throws InterruptedException {
        long end = System.nanoTime() / 1000000 + ms;
        while (true) {
            Reference<? extends T> r = poll();
            if (r != null) return r;
            long left = ms == 0 ? 500 : end - System.nanoTime() / 1000000;
            if (left <= 0) return null;
            synchronized (this) {
                // Nobody tells when the collector has run.
                if (list.isEmpty()) wait(Math.min(left, 500));
            }
        }
    }
}
