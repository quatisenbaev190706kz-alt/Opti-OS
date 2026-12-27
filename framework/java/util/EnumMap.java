package java.util;

public class EnumMap<K extends Enum<K>, V> extends TreeMap<K, V> {
    public EnumMap(Class<K> type) {}

    /** Declared here as well: the compiler calls it with K as Enum. */
    public V put(K k, V v) {
        return super.put(k, v);
    }
}
