package java.util;

public class Collections {
    private Collections() {}

    public static <T extends Comparable<? super T>> void sort(List<T> l) {
        l.sort(null);
    }

    public static <T> void sort(List<T> l, Comparator<? super T> c) {
        l.sort(c);
    }

    public static <T> void swap(List<T> l, int a, int b) {
        l.set(a, l.set(b, l.get(a)));
    }

    public static <T> void reverse(List<T> l) {
        for (int i = 0, j = l.size() - 1; i < j; i++, j--) swap(l, i, j);
    }

    public static void shuffle(List<?> l) {
        shuffle(l, new Random());
    }

    public static void shuffle(List<?> l, Random r) {
        for (int i = l.size(); i > 1; i--) swap(l, i - 1, r.nextInt(i));
    }

    public static <T> void fill(List<? super T> l, T v) {
        for (int i = 0; i < l.size(); i++) l.set(i, v);
    }

    public static <T> boolean addAll(Collection<? super T> c, T... v) {
        boolean any = false;
        for (T t : v) any |= c.add(t);
        return any;
    }

    public static int frequency(Collection<?> c, Object o) {
        int n = 0;
        for (Object e : c) if (Objects.equals(o, e)) n++;
        return n;
    }

    public static <T extends Object & Comparable<? super T>> T max(Collection<? extends T> c) {
        return max(c, null);
    }

    public static <T extends Object & Comparable<? super T>> T min(Collection<? extends T> c) {
        return min(c, null);
    }

    public static <T> T max(Collection<? extends T> c, Comparator<? super T> o) {
        return best(c, o, 1);
    }

    public static <T> T min(Collection<? extends T> c, Comparator<? super T> o) {
        return best(c, o, -1);
    }

    @SuppressWarnings("unchecked")
    private static <T> T best(Collection<? extends T> c, Comparator<? super T> o, int sign) {
        Iterator<? extends T> i = c.iterator();
        T b = i.next();
        while (i.hasNext()) {
            T t = i.next();
            int r = o != null ? o.compare(t, b) : ((Comparable<T>) t).compareTo(b);
            if (r * sign > 0) b = t;
        }
        return b;
    }

    public static <T> Comparator<T> reverseOrder() {
        return reverseOrder(null);
    }

    public static <T> Comparator<T> reverseOrder(final Comparator<T> c) {
        return new Comparator<T>() {
            @SuppressWarnings("unchecked")
            public int compare(T a, T b) {
                return c != null ? c.compare(b, a) : ((Comparable<T>) b).compareTo(a);
            }
        };
    }

    public static <T> List<T> emptyList() {
        return unmodifiableList(new ArrayList<T>(0));
    }

    public static <K, V> Map<K, V> emptyMap() {
        return unmodifiableMap(new HashMap<K, V>(0));
    }

    public static <T> Set<T> emptySet() {
        return unmodifiableSet(new HashSet<T>(0));
    }

    public static <K, V> Map<K, V> singletonMap(K k, V v) {
        HashMap<K, V> m = new HashMap<K, V>(1);
        m.put(k, v);
        return unmodifiableMap(m);
    }

    public static <T> List<T> singletonList(T v) {
        return nCopies(1, v);
    }

    public static <T> Set<T> singleton(T v) {
        Set<T> s = new HashSet<T>(1);
        s.add(v);
        return unmodifiableSet(s);
    }

    public static <T> List<T> nCopies(final int n, final T v) {
        return new AbstractList<T>() {
            public int size() {
                return n;
            }

            public T get(int i) {
                if (i < 0 || i >= n) throw new IndexOutOfBoundsException("Index: " + i + ", Size: " + n);
                return v;
            }
        };
    }

    public static <T> List<T> unmodifiableList(final List<? extends T> l) {
        return new AbstractList<T>() {
            public int size() {
                return l.size();
            }

            public T get(int i) {
                return l.get(i);
            }
        };
    }

    public static <T> Collection<T> unmodifiableCollection(final Collection<? extends T> c) {
        return new AbstractCollection<T>() {
            public int size() {
                return c.size();
            }

            public Iterator<T> iterator() {
                return readOnly(c.iterator());
            }
        };
    }

    public static <T> Set<T> unmodifiableSet(final Set<? extends T> c) {
        return new AbstractSet<T>() {
            public int size() {
                return c.size();
            }

            public boolean contains(Object o) {
                return c.contains(o);
            }

            public Iterator<T> iterator() {
                return readOnly(c.iterator());
            }
        };
    }

    private static <T> Iterator<T> readOnly(final Iterator<? extends T> i) {
        return new Iterator<T>() {
            public boolean hasNext() {
                return i.hasNext();
            }

            public T next() {
                return i.next();
            }
        };
    }

    public static <K, V> Map<K, V> unmodifiableMap(final Map<? extends K, ? extends V> m) {
        return new AbstractMap<K, V>() {
            public int size() {
                return m.size();
            }

            public boolean containsKey(Object k) {
                return m.containsKey(k);
            }

            public V get(Object k) {
                return m.get(k);
            }

            @SuppressWarnings("unchecked")
            public Set<Map.Entry<K, V>> entrySet() {
                return unmodifiableSet((Set<Map.Entry<K, V>>) (Object) m.entrySet());
            }
        };
    }

    // One thread per app: these are already as synchronized as it gets.
    public static <T> List<T> synchronizedList(List<T> l) {
        return l;
    }

    public static <K, V> Map<K, V> synchronizedMap(Map<K, V> m) {
        return m;
    }

    public static <T> Set<T> synchronizedSet(Set<T> s) {
        return s;
    }
}
