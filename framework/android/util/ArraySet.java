package android.util;

import java.util.Collection;
import java.util.LinkedHashSet;

public final class ArraySet<E> extends LinkedHashSet<E> {
    public ArraySet() {}
    public ArraySet(int capacity) {}

    public ArraySet(ArraySet<E> s) {
        if (s != null) addAll(s);
    }

    public E valueAt(int i) {
        for (E e : this) if (i-- == 0) return e;
        throw new ArrayIndexOutOfBoundsException(i);
    }

    public E removeAt(int i) {
        E e = valueAt(i);
        remove(e);
        return e;
    }

    public int indexOf(Object o) {
        int i = 0;
        for (E e : this) {
            if (e == null ? o == null : e.equals(o)) return i;
            i++;
        }
        return -1;
    }

    public void ensureCapacity(int n) {}
}
