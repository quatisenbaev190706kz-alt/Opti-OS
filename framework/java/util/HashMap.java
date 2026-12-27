package java.util;

/** Chained hash table whose entries are also linked in order, so LinkedHashMap needs little more. */
public class HashMap<K, V> extends AbstractMap<K, V> implements Cloneable, java.io.Serializable {
    static final class Node<K, V> extends AbstractMap.SimpleEntry<K, V> {
        final int hash;
        Node<K, V> chain, before, after;

        Node(int hash, K key, V value) {
            super(key, value);
            this.hash = hash;
        }
    }

    private Node<K, V>[] table;
    private int size, changes;
    private Node<K, V> first, last;
    boolean accessOrder;

    public HashMap() {
        this(16);
    }

    @SuppressWarnings("unchecked")
    public HashMap(int capacity) {
        int n = 4;
        while (n < capacity) n <<= 1;
        table = (Node<K, V>[]) new Node[n];
    }

    public HashMap(int capacity, float load) {
        this(capacity);
    }

    public HashMap(Map<? extends K, ? extends V> m) {
        this(m.size() * 2);
        putAll(m);
    }

    private static int hash(Object k) {
        int h = k == null ? 0 : k.hashCode();
        return h ^ h >>> 16;
    }

    private Node<K, V> node(Object k) {
        int h = hash(k);
        for (Node<K, V> n = table[h & table.length - 1]; n != null; n = n.chain) {
            if (n.hash == h && Objects.equals(k, n.getKey())) return n;
        }
        return null;
    }

    private void append(Node<K, V> n) {
        n.before = last;
        n.after = null;
        if (last == null) first = n;
        else last.after = n;
        last = n;
    }

    private void unlink(Node<K, V> n) {
        if (n.before == null) first = n.after;
        else n.before.after = n.after;
        if (n.after == null) last = n.before;
        else n.after.before = n.before;
    }

    private void touch(Node<K, V> n) {
        if (accessOrder && n != last) {
            unlink(n);
            append(n);
            changes++;
        }
    }

    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return false;
    }

    public int size() {
        return size;
    }

    public boolean containsKey(Object k) {
        return node(k) != null;
    }

    public V get(Object k) {
        Node<K, V> n = node(k);
        if (n == null) return null;
        touch(n);
        return n.getValue();
    }

    @SuppressWarnings("unchecked")
    public V put(K k, V v) {
        Node<K, V> n = node(k);
        if (n != null) {
            touch(n);
            return n.setValue(v);
        }
        if (++size > table.length * 3 / 4) {
            table = (Node<K, V>[]) new Node[table.length * 2];
            for (Node<K, V> i = first; i != null; i = i.after) chain(i);
        }
        n = new Node<K, V>(hash(k), k, v);
        chain(n);
        append(n);
        changes++;
        if (removeEldestEntry(first)) remove(first.getKey());
        return null;
    }

    private void chain(Node<K, V> n) {
        int i = n.hash & table.length - 1;
        n.chain = table[i];
        table[i] = n;
    }

    public V remove(Object k) {
        Node<K, V> n = node(k);
        if (n == null) return null;
        int i = n.hash & table.length - 1;
        if (table[i] == n) {
            table[i] = n.chain;
        } else {
            Node<K, V> p = table[i];
            while (p.chain != n) p = p.chain;
            p.chain = n.chain;
        }
        unlink(n);
        size--;
        changes++;
        return n.getValue();
    }

    public void clear() {
        Arrays.fill(table, null);
        first = last = null;
        size = 0;
        changes++;
    }

    public Set<Map.Entry<K, V>> entrySet() {
        return new AbstractSet<Map.Entry<K, V>>() {
            public int size() {
                return size;
            }

            public Iterator<Map.Entry<K, V>> iterator() {
                return new Iterator<Map.Entry<K, V>>() {
                    private Node<K, V> next = first, at;
                    private int expected = changes;

                    public boolean hasNext() {
                        return next != null;
                    }

                    public Map.Entry<K, V> next() {
                        if (changes != expected) throw new ConcurrentModificationException();
                        if (next == null) throw new NoSuchElementException();
                        at = next;
                        next = next.after;
                        return at;
                    }

                    public void remove() {
                        if (at == null) throw new IllegalStateException();
                        HashMap.this.remove(at.getKey());
                        at = null;
                        expected = changes;
                    }
                };
            }
        };
    }

    public Object clone() {
        return new HashMap<K, V>(this);
    }
}
