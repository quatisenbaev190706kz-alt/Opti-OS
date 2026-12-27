package java.util;

public class ArrayList<E> extends AbstractList<E> implements RandomAccess, Cloneable, java.io.Serializable {
    private Object[] items;
    private int size;

    public ArrayList() {
        items = new Object[10];
    }

    public ArrayList(int capacity) {
        items = new Object[capacity];
    }

    public ArrayList(Collection<? extends E> c) {
        items = c.toArray();
        size = items.length;
    }

    private void check(int i, int end) {
        if (i < 0 || i >= end) throw new IndexOutOfBoundsException("Index: " + i + ", Size: " + size);
    }

    public int size() {
        return size;
    }

    @SuppressWarnings("unchecked")
    public E get(int i) {
        check(i, size);
        return (E) items[i];
    }

    @SuppressWarnings("unchecked")
    public E set(int i, E e) {
        check(i, size);
        E old = (E) items[i];
        items[i] = e;
        return old;
    }

    public void ensureCapacity(int n) {
        if (n > items.length) items = Arrays.copyOf(items, Math.max(n, items.length * 3 / 2 + 1));
    }

    public void trimToSize() {}

    public boolean add(E e) {
        modCount++;
        ensureCapacity(size + 1);
        items[size++] = e;
        return true;
    }

    public void add(int i, E e) {
        check(i, size + 1);
        modCount++;
        ensureCapacity(size + 1);
        System.arraycopy(items, i, items, i + 1, size - i);
        items[i] = e;
        size++;
    }

    public boolean addAll(Collection<? extends E> c) {
        return addAll(size, c);
    }

    public boolean addAll(int i, Collection<? extends E> c) {
        check(i, size + 1);
        Object[] a = c.toArray();
        modCount++;
        ensureCapacity(size + a.length);
        System.arraycopy(items, i, items, i + a.length, size - i);
        System.arraycopy(a, 0, items, i, a.length);
        size += a.length;
        return a.length > 0;
    }

    public E remove(int i) {
        E e = get(i);
        modCount++;
        System.arraycopy(items, i + 1, items, i, --size - i);
        items[size] = null;
        return e;
    }

    public boolean remove(Object o) {
        int i = indexOf(o);
        if (i >= 0) remove(i);
        return i >= 0;
    }

    public void clear() {
        modCount++;
        Arrays.fill(items, 0, size, null);
        size = 0;
    }

    public Object[] toArray() {
        return Arrays.copyOf(items, size);
    }

    public Object clone() {
        return new ArrayList<E>(this);
    }
}
