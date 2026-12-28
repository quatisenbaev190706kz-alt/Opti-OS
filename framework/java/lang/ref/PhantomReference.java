package java.lang.ref;

public class PhantomReference<T> extends Reference<T> {
    public PhantomReference(T t, ReferenceQueue<? super T> q) {
        super(t, q);
    }

    public T get() {
        return null;
    }
}
