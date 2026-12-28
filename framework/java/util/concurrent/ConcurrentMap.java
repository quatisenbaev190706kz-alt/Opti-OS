package java.util.concurrent;

import java.util.Map;

public interface ConcurrentMap<K, V> extends Map<K, V> {
    V putIfAbsent(K k, V v);
    boolean remove(Object k, Object v);
    boolean replace(K k, V old, V v);
    V replace(K k, V v);
}
