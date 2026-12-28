package java.lang.ref;

/** Never cleared: an app that runs out of memory here ends. */
public class SoftReference<T> extends Reference<T> {
    public SoftReference(T t) {
        super(t, null);
    }

    public SoftReference(T t, ReferenceQueue<? super T> q) {
        super(t, q);
    }
}
