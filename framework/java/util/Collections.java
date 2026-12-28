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

    public static <T> Enumeration<T> enumeration(Collection<T> c) {
        final Iterator<T> i = c.iterator();
        return new Enumeration<T>() {
            public boolean hasMoreElements() {
                return i.hasNext();
            }

            public T nextElement() {
                return i.next();
            }
        };
    }

    public static <T> Enumeration<T> emptyEnumeration() {
        return enumeration(Collections.<T>emptyList());
    }

    public static <T> Iterator<T> emptyIterator() {
        return Collections.<T>emptyList().iterator();
    }

    public static <T> ArrayList<T> list(Enumeration<T> e) {
        ArrayList<T> l = new ArrayList<T>();
        while (e.hasMoreElements()) l.add(e.nextElement());
        return l;
    }

    @SuppressWarnings("rawtypes")
    public static final List EMPTY_LIST = emptyList();
    @SuppressWarnings("rawtypes")
    public static final Map EMPTY_MAP = emptyMap();
    @SuppressWarnings("rawtypes")
    public static final Set EMPTY_SET = emptySet();

    public static <T> int binarySearch(List<? extends Comparable<? super T>> l, T v) {
        int a = 0, b = l.size() - 1;
        while (a <= b) {
            int m = (a + b) >>> 1, c = l.get(m).compareTo(v);
            if (c == 0) return m;
            if (c < 0) a = m + 1;
            else b = m - 1;
        }
        return -a - 1;
    }

    public static <T> int binarySearch(List<? extends T> l, T v, Comparator<? super T> c) {
        int a = 0, b = l.size() - 1;
        while (a <= b) {
            int m = (a + b) >>> 1, d = c == null ? compare(l.get(m), v) : c.compare(l.get(m), v);
            if (d == 0) return m;
            if (d < 0) a = m + 1;
            else b = m - 1;
        }
        return -a - 1;
    }

    @SuppressWarnings("unchecked")
    private static int compare(Object a, Object b) {
        return ((Comparable<Object>) a).compareTo(b);
    }

    public static void rotate(List<?> l, int by) {
        rotate0(l, by);
    }

    private static <T> void rotate0(List<T> l, int by) {
        int n = l.size();
        if (n == 0) return;
        ArrayList<T> old = new ArrayList<T>(l);
        for (int i = 0; i < n; i++) l.set(((i + by) % n + n) % n, old.get(i));
    }

    public static <T> void copy(List<? super T> to, List<? extends T> from) {
        if (from.size() > to.size()) throw new IndexOutOfBoundsException("Source does not fit in dest");
        for (int i = 0; i < from.size(); i++) to.set(i, from.get(i));
    }

    public static boolean disjoint(Collection<?> a, Collection<?> b) {
        for (Object o : a) if (b.contains(o)) return false;
        return true;
    }

    public static <T> boolean replaceAll(List<T> l, T a, T b) {
        boolean any = false;
        for (int i = 0; i < l.size(); i++) {
            if (!(a == null ? l.get(i) == null : a.equals(l.get(i)))) continue;
            l.set(i, b);
            any = true;
        }
        return any;
    }

    public static int indexOfSubList(List<?> l, List<?> s) {
        for (int i = 0; i + s.size() <= l.size(); i++) if (l.subList(i, i + s.size()).equals(s)) return i;
        return -1;
    }

    public static <T> Set<T> newSetFromMap(final Map<T, Boolean> m) {
        return new AbstractSet<T>() {
            public Iterator<T> iterator() {
                return m.keySet().iterator();
            }

            public int size() {
                return m.size();
            }

            public boolean contains(Object o) {
                return m.containsKey(o);
            }

            public boolean add(T v) {
                return m.put(v, Boolean.TRUE) == null;
            }

            public boolean remove(Object o) {
                return m.remove(o) != null;
            }

            public void clear() {
                m.clear();
            }
        };
    }

    public static <T> Collection<T> synchronizedCollection(Collection<T> c) {
        return c;
    }

    public static <K, V> SortedMap<K, V> synchronizedSortedMap(SortedMap<K, V> m) {
        return m;
    }

    public static <T> SortedSet<T> synchronizedSortedSet(SortedSet<T> s) {
        return s;
    }

    public static <T> SortedSet<T> unmodifiableSortedSet(SortedSet<T> s) {
        return s;
    }

    public static <K, V> SortedMap<K, V> unmodifiableSortedMap(SortedMap<K, ? extends V> m) {
        return new TreeMap<K, V>(m);
    }
}
