package java.util;

/** Entries in a sorted array: lookups are O(log n), inserts move the tail. */
public class TreeMap<K, V> extends AbstractMap<K, V> implements SortedMap<K, V>, Cloneable, java.io.Serializable {
    private final Comparator<? super K> order;
    private final ArrayList<Map.Entry<K, V>> list = new ArrayList<Map.Entry<K, V>>();

    public TreeMap() {
        order = null;
    }

    public TreeMap(Comparator<? super K> order) {
        this.order = order;
    }

    public TreeMap(Map<? extends K, ? extends V> m) {
        order = null;
        putAll(m);
    }

    @SuppressWarnings("unchecked")
    private int compare(Object a, Object b) {
        return order != null ? order.compare((K) a, (K) b) : ((Comparable<Object>) a).compareTo(b);
    }

    /** Index of the key, or -1 - (where it would go). */
    private int find(Object k) {
        if (k == null && order == null) throw new NullPointerException();
        int lo = 0, hi = list.size() - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1, c = compare(list.get(mid).getKey(), k);
            if (c == 0) return mid;
            if (c < 0) lo = mid + 1;
            else hi = mid - 1;
        }
        return -1 - lo;
    }

    private Map.Entry<K, V> at(int i) {
        return i < 0 || i >= list.size() ? null : list.get(i);
    }

    private K key(Map.Entry<K, V> e) {
        return e == null ? null : e.getKey();
    }

    public int size() {
        return list.size();
    }

    public boolean containsKey(Object k) {
        return find(k) >= 0;
    }

    public V get(Object k) {
        int i = find(k);
        return i < 0 ? null : list.get(i).getValue();
    }

    public V put(K k, V v) {
        int i = find(k);
        if (i >= 0) return list.get(i).setValue(v);
        list.add(-1 - i, new AbstractMap.SimpleEntry<K, V>(k, v));
        return null;
    }

    public V remove(Object k) {
        int i = find(k);
        return i < 0 ? null : list.remove(i).getValue();
    }

    public void clear() {
        list.clear();
    }

    public Map.Entry<K, V> floorEntry(K k) {
        int i = find(k);
        return at(i >= 0 ? i : -2 - i);
    }

    public Map.Entry<K, V> ceilingEntry(K k) {
        int i = find(k);
        return at(i >= 0 ? i : -1 - i);
    }

    public Map.Entry<K, V> lowerEntry(K k) {
        int i = find(k);
        return at(i >= 0 ? i - 1 : -2 - i);
    }

    public Map.Entry<K, V> higherEntry(K k) {
        int i = find(k);
        return at(i >= 0 ? i + 1 : -1 - i);
    }

    public Map.Entry<K, V> firstEntry() {
        return at(0);
    }

    public Map.Entry<K, V> lastEntry() {
        return at(list.size() - 1);
    }

    public Map.Entry<K, V> pollFirstEntry() {
        return list.isEmpty() ? null : list.remove(0);
    }

    public Map.Entry<K, V> pollLastEntry() {
        return list.isEmpty() ? null : list.remove(list.size() - 1);
    }

    public K floorKey(K k) {
        return key(floorEntry(k));
    }

    public K ceilingKey(K k) {
        return key(ceilingEntry(k));
    }

    public K lowerKey(K k) {
        return key(lowerEntry(k));
    }

    public K higherKey(K k) {
        return key(higherEntry(k));
    }

    public K firstKey() {
        if (list.isEmpty()) throw new NoSuchElementException();
        return list.get(0).getKey();
    }

    public K lastKey() {
        if (list.isEmpty()) throw new NoSuchElementException();
        return list.get(list.size() - 1).getKey();
    }

    public Set<Map.Entry<K, V>> entrySet() {
        return new AbstractSet<Map.Entry<K, V>>() {
            public int size() {
                return list.size();
            }

            public Iterator<Map.Entry<K, V>> iterator() {
                return list.iterator();
            }
        };
    }
}
