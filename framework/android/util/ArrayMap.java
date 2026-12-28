package android.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** A map that can also be asked by index. */
public final class ArrayMap<K, V> extends LinkedHashMap<K, V> {
    public ArrayMap() {}
    public ArrayMap(int capacity) {}

    public ArrayMap(ArrayMap<K, V> m) {
        if (m != null) putAll(m);
    }

    private Map.Entry<K, V> at(int i) {
        if (i < 0 || i >= size()) throw new ArrayIndexOutOfBoundsException(i);
        for (Map.Entry<K, V> e : entrySet()) if (i-- == 0) return e;
        return null;
    }

    public K keyAt(int i) {
        return at(i).getKey();
    }

    public V valueAt(int i) {
        return at(i).getValue();
    }

    public V setValueAt(int i, V v) {
        return at(i).setValue(v);
    }

    public V removeAt(int i) {
        return remove(keyAt(i));
    }

    public int indexOfKey(Object k) {
        int i = 0;
        for (K x : keySet()) {
            if (x == null ? k == null : x.equals(k)) return i;
            i++;
        }
        return -1;
    }

    public void ensureCapacity(int n) {}

    public void putAll(ArrayMap<? extends K, ? extends V> m) {
        super.putAll(m);
    }

    public boolean containsAll(Collection<?> c) {
        return keySet().containsAll(c);
    }

    public boolean removeAll(Collection<?> c) {
        return keySet().removeAll(c);
    }

    public boolean retainAll(Collection<?> c) {
        return keySet().retainAll(c);
    }
}
