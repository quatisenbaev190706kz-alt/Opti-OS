package java.util.concurrent;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Iterators go over the entries of the moment they were made and never fail. */
public class ConcurrentHashMap<K, V> extends AbstractMap<K, V> implements ConcurrentMap<K, V>, java.io.Serializable {
    private final HashMap<K, V> map;

    public ConcurrentHashMap() {
        this(16);
    }

    public ConcurrentHashMap(int capacity) {
        map = new HashMap<K, V>(capacity);
    }

    public ConcurrentHashMap(int capacity, float load) {
        this(capacity);
    }

    public ConcurrentHashMap(int capacity, float load, int threads) {
        this(capacity);
    }

    public ConcurrentHashMap(Map<? extends K, ? extends V> m) {
        this(m.size() * 2);
        putAll(m);
    }

    private static <T> T check(T o) {
        if (o == null) throw new NullPointerException();
        return o;
    }

    public synchronized int size() {
        return map.size();
    }

    public synchronized V get(Object k) {
        return map.get(check(k));
    }

    public synchronized boolean containsKey(Object k) {
        return map.containsKey(check(k));
    }

    public synchronized boolean containsValue(Object v) {
        return map.containsValue(check(v));
    }

    public boolean contains(Object v) {
        return containsValue(v);
    }

    public synchronized V put(K k, V v) {
        return map.put(check(k), check(v));
    }

    public synchronized V remove(Object k) {
        return map.remove(check(k));
    }

    public synchronized void clear() {
        map.clear();
    }

    public synchronized V putIfAbsent(K k, V v) {
        V old = map.get(check(k));
        if (old == null) map.put(k, check(v));
        return old;
    }

    public synchronized boolean remove(Object k, Object v) {
        V old = map.get(check(k));
        if (old == null || !old.equals(v)) return false;
        map.remove(k);
        return true;
    }

    public synchronized boolean replace(K k, V was, V v) {
        V old = map.get(check(k));
        if (old == null || !old.equals(check(was))) return false;
        map.put(k, check(v));
        return true;
    }

    public synchronized V replace(K k, V v) {
        V old = map.get(check(k));
        if (old != null) map.put(k, check(v));
        return old;
    }

    public synchronized V computeIfAbsent(K k, Function<? super K, ? extends V> f) {
        V v = map.get(check(k));
        if (v == null && (v = f.apply(k)) != null) map.put(k, v);
        return v;
    }

    public synchronized V merge(K k, V v, BiFunction<? super V, ? super V, ? extends V> f) {
        V old = map.get(check(k));
        V now = old == null ? check(v) : f.apply(old, v);
        if (now == null) map.remove(k);
        else map.put(k, now);
        return now;
    }

    public Set<Map.Entry<K, V>> entrySet() {
        return new AbstractSet<Map.Entry<K, V>>() {
            public int size() {
                return ConcurrentHashMap.this.size();
            }

            public Iterator<Map.Entry<K, V>> iterator() {
                return new Entries();
            }
        };
    }

    private class Entries implements Iterator<Map.Entry<K, V>> {
        private final Iterator<Map.Entry<K, V>> all;
        private Map.Entry<K, V> last;

        Entries() {
            synchronized (ConcurrentHashMap.this) {
                all = new ArrayList<Map.Entry<K, V>>(map.entrySet()).iterator();
            }
        }

        public boolean hasNext() {
            return all.hasNext();
        }

        public Map.Entry<K, V> next() {
            return last = all.next();
        }

        public void remove() {
            if (last == null) throw new IllegalStateException();
            ConcurrentHashMap.this.remove(last.getKey());
            last = null;
        }
    }
}
