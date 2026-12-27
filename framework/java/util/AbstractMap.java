package java.util;

public abstract class AbstractMap<K, V> implements Map<K, V> {
    protected AbstractMap() {}

    public abstract Set<Map.Entry<K, V>> entrySet();

    public static class SimpleEntry<K, V> implements Map.Entry<K, V>, java.io.Serializable {
        private final K key;
        private V value;

        public SimpleEntry(K key, V value) {
            this.key = key;
            this.value = value;
        }

        public K getKey() {
            return key;
        }

        public V getValue() {
            return value;
        }

        public V setValue(V v) {
            V old = value;
            value = v;
            return old;
        }

        public boolean equals(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            return Objects.equals(key, e.getKey()) && Objects.equals(getValue(), e.getValue());
        }

        public int hashCode() {
            return Objects.hashCode(key) ^ Objects.hashCode(getValue());
        }

        public String toString() {
            return key + "=" + getValue();
        }
    }

    private Map.Entry<K, V> entry(Object k) {
        for (Map.Entry<K, V> e : entrySet()) if (Objects.equals(k, e.getKey())) return e;
        return null;
    }

    public int size() {
        return entrySet().size();
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    public boolean containsKey(Object k) {
        return entry(k) != null;
    }

    public boolean containsValue(Object v) {
        for (Map.Entry<K, V> e : entrySet()) if (Objects.equals(v, e.getValue())) return true;
        return false;
    }

    public V get(Object k) {
        Map.Entry<K, V> e = entry(k);
        return e == null ? null : e.getValue();
    }

    public V put(K k, V v) {
        throw new UnsupportedOperationException("put");
    }

    public V remove(Object k) {
        for (Iterator<Map.Entry<K, V>> i = entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<K, V> e = i.next();
            if (Objects.equals(k, e.getKey())) {
                V v = e.getValue();
                i.remove();
                return v;
            }
        }
        return null;
    }

    public void putAll(Map<? extends K, ? extends V> m) {
        for (Map.Entry<? extends K, ? extends V> e : m.entrySet()) put(e.getKey(), e.getValue());
    }

    public void clear() {
        entrySet().clear();
    }

    public Set<K> keySet() {
        return new AbstractSet<K>() {
            public int size() {
                return AbstractMap.this.size();
            }

            public boolean contains(Object o) {
                return containsKey(o);
            }

            public Iterator<K> iterator() {
                final Iterator<Map.Entry<K, V>> i = entrySet().iterator();
                return new Iterator<K>() {
                    public boolean hasNext() {
                        return i.hasNext();
                    }

                    public K next() {
                        return i.next().getKey();
                    }

                    public void remove() {
                        i.remove();
                    }
                };
            }
        };
    }

    public Collection<V> values() {
        return new AbstractCollection<V>() {
            public int size() {
                return AbstractMap.this.size();
            }

            public Iterator<V> iterator() {
                final Iterator<Map.Entry<K, V>> i = entrySet().iterator();
                return new Iterator<V>() {
                    public boolean hasNext() {
                        return i.hasNext();
                    }

                    public V next() {
                        return i.next().getValue();
                    }

                    public void remove() {
                        i.remove();
                    }
                };
            }
        };
    }

    public boolean equals(Object o) {
        if (!(o instanceof Map) || ((Map<?, ?>) o).size() != size()) return false;
        Map<?, ?> m = (Map<?, ?>) o;
        for (Map.Entry<K, V> e : entrySet()) {
            if (!m.containsKey(e.getKey()) || !Objects.equals(e.getValue(), m.get(e.getKey()))) return false;
        }
        return true;
    }

    public int hashCode() {
        int h = 0;
        for (Map.Entry<K, V> e : entrySet()) h += e.hashCode();
        return h;
    }

    public String toString() {
        StringBuilder b = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<K, V> e : entrySet()) {
            if (!first) b.append(", ");
            first = false;
            b.append(e.getKey()).append('=').append(e.getValue());
        }
        return b.append('}').toString();
    }
}
