package java.lang.ref;

public abstract class Reference<T> {
    /** The first field: the collector clears it. */
    T referent;
    final ReferenceQueue<? super T> queue;
    private boolean queued;

    Reference(T t, ReferenceQueue<? super T> q) {
        referent = t;
        queue = q;
    }

    public T get() {
        return referent;
    }

    public void clear() {
        referent = null;
    }

    public boolean isEnqueued() {
        return queued;
    }

    public boolean enqueue() {
        if (queue == null || queued) return false;
        queued = true;
        queue.add(this);
        return true;
    }
}
