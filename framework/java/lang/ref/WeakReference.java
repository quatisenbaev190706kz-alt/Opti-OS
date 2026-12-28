package java.lang.ref;

public class WeakReference<T> extends Reference<T> {
    public WeakReference(T t) {
        super(t, null);
    }

    public WeakReference(T t, ReferenceQueue<? super T> q) {
        super(t, q);
    }
}
