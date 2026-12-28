package android.util;

import java.util.LinkedHashMap;
import java.util.Map;

public class LruCache<K, V> {
    private final LinkedHashMap<K, V> map = new LinkedHashMap<K, V>(0, 0.75f, true);
    private int size, most, puts, creates, evictions, hits, misses;

    public LruCache(int max) {
        if (max <= 0) throw new IllegalArgumentException("maxSize <= 0");
        most = max;
    }

    public void resize(int max) {
        if (max <= 0) throw new IllegalArgumentException("maxSize <= 0");
        synchronized (this) {
            most = max;
        }
        trimToSize(max);
    }

    private int measure(K k, V v) {
        int n = sizeOf(k, v);
        if (n < 0) throw new IllegalStateException("Negative size: " + k + "=" + v);
        return n;
    }

    public final V get(K k) {
        if (k == null) throw new NullPointerException("key == null");
        V v;
        synchronized (this) {
            v = map.get(k);
            if (v != null) {
                hits++;
                return v;
            }
            misses++;
        }
        V made = create(k);
        if (made == null) return null;
        synchronized (this) {
            creates++;
            v = map.put(k, made);
            // Somebody else was faster.
            if (v != null) map.put(k, v);
            else size += measure(k, made);
        }
        if (v != null) {
            entryRemoved(false, k, made, v);
            return v;
        }
        trimToSize(most);
        return made;
    }

    public final V put(K k, V v) {
        if (k == null || v == null) throw new NullPointerException("key == null || value == null");
        V old;
        synchronized (this) {
            puts++;
            size += measure(k, v);
            old = map.put(k, v);
            if (old != null) size -= measure(k, old);
        }
        if (old != null) entryRemoved(false, k, old, v);
        trimToSize(most);
        return old;
    }

    public void trimToSize(int max) {
        while (true) {
            K k;
            V v;
            synchronized (this) {
                if (size <= max || map.isEmpty()) return;
                Map.Entry<K, V> e = map.entrySet().iterator().next();
                k = e.getKey();
                v = e.getValue();
                map.remove(k);
                size -= measure(k, v);
                evictions++;
            }
            entryRemoved(true, k, v, null);
        }
    }

    public final V remove(K k) {
        V old;
        synchronized (this) {
            old = map.remove(k);
            if (old != null) size -= measure(k, old);
        }
        if (old != null) entryRemoved(false, k, old, null);
        return old;
    }

    protected void entryRemoved(boolean evicted, K k, V old, V now) {}

    protected V create(K k) {
        return null;
    }

    protected int sizeOf(K k, V v) {
        return 1;
    }

    public final void evictAll() {
        trimToSize(-1);
    }

    public final synchronized int size() {
        return size;
    }

    public final synchronized int maxSize() {
        return most;
    }

    public final synchronized int hitCount() {
        return hits;
    }

    public final synchronized int missCount() {
        return misses;
    }

    public final synchronized int createCount() {
        return creates;
    }

    public final synchronized int putCount() {
        return puts;
    }

    public final synchronized int evictionCount() {
        return evictions;
    }

    public final synchronized Map<K, V> snapshot() {
        return new LinkedHashMap<K, V>(map);
    }

    public final synchronized String toString() {
        int n = hits + misses;
        return "LruCache[maxSize=" + most + ",hits=" + hits + ",misses=" + misses + ",hitRate=" + (n == 0 ? 0 : 100 * hits / n) + "%]";
    }
}
