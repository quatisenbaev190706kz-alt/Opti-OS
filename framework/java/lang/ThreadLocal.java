package java.lang;

import java.util.HashMap;

public class ThreadLocal<T> {
    protected T initialValue() {
        return null;
    }

    @SuppressWarnings("unchecked")
    public T get() {
        HashMap<ThreadLocal<?>, Object> m = Thread.currentThread().locals;
        if (m == null || !m.containsKey(this)) set(initialValue());
        return (T) Thread.currentThread().locals.get(this);
    }

    public void set(T v) {
        Thread t = Thread.currentThread();
        if (t.locals == null) t.locals = new HashMap<ThreadLocal<?>, Object>();
        t.locals.put(this, v);
    }

    public void remove() {
        HashMap<ThreadLocal<?>, Object> m = Thread.currentThread().locals;
        if (m != null) m.remove(this);
    }
}
