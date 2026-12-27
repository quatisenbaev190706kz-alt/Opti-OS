package java.util;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

public interface Map<K, V> {
    int size();
    boolean isEmpty();
    boolean containsKey(Object k);
    boolean containsValue(Object v);
    V get(Object k);
    V put(K k, V v);
    V remove(Object k);
    void putAll(Map<? extends K, ? extends V> m);
    void clear();
    Set<K> keySet();
    Collection<V> values();
    Set<Map.Entry<K, V>> entrySet();

    interface Entry<K, V> {
        K getKey();
        V getValue();
        V setValue(V v);
    }

    default V getOrDefault(Object k, V other) {
        V v = get(k);
        return v != null || containsKey(k) ? v : other;
    }

    default V putIfAbsent(K k, V v) {
        V old = get(k);
        if (old == null) put(k, v);
        return old;
    }

    default V computeIfAbsent(K k, Function<? super K, ? extends V> f) {
        V v = get(k);
        if (v == null && (v = f.apply(k)) != null) put(k, v);
        return v;
    }

    default V merge(K k, V v, BiFunction<? super V, ? super V, ? extends V> f) {
        V old = get(k);
        V now = old == null ? v : f.apply(old, v);
        if (now == null) remove(k);
        else put(k, now);
        return now;
    }

    default void forEach(BiConsumer<? super K, ? super V> f) {
        for (Entry<K, V> e : entrySet()) f.accept(e.getKey(), e.getValue());
    }
}
