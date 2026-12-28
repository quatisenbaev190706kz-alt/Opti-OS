package android.util;

/** Sorted keys and their values. */
public class LongSparseArray<E> implements Cloneable {
    private long[] keys = new long[8];
    private Object[] values = new Object[8];
    private int size;

    public LongSparseArray() {}

    public LongSparseArray(int capacity) {
        keys = new long[capacity];
        values = new Object[capacity];
    }

    /** Where the key is, or ~ where it belongs. */
    private int find(long key) {
        int lo = 0, hi = size - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (keys[mid] < key) lo = mid + 1;
            else if (keys[mid] > key) hi = mid - 1;
            else return mid;
        }
        return ~lo;
    }

    public E get(long key) {
        return get(key, null);
    }

    @SuppressWarnings("unchecked")
    public E get(long key, E other) {
        int i = find(key);
        return i < 0 ? other : (E) values[i];
    }

    public void put(long key, E v) {
        int i = find(key);
        if (i >= 0) {
            values[i] = v;
            return;
        }
        i = ~i;
        if (size == keys.length) {
            keys = java.util.Arrays.copyOf(keys, size * 2 + 4);
            values = java.util.Arrays.copyOf(values, size * 2 + 4);
        }
        System.arraycopy(keys, i, keys, i + 1, size - i);
        System.arraycopy(values, i, values, i + 1, size - i);
        keys[i] = key;
        values[i] = v;
        size++;
    }

    public void append(long key, E v) {
        put(key, v);
    }

    public void delete(long key) {
        int i = find(key);
        if (i >= 0) removeAt(i);
    }

    public void removeAt(int i) {
        size--;
        System.arraycopy(keys, i + 1, keys, i, size - i);
        System.arraycopy(values, i + 1, values, i, size - i);
        values[size] = null;
    }

    public void remove(long key) {
        delete(key);
    }

    public void setValueAt(int i, E v) {
        values[i] = v;
    }

    public int size() {
        return size;
    }

    public long keyAt(int i) {
        return keys[i];
    }

    @SuppressWarnings("unchecked")
    public E valueAt(int i) {
        return (E) values[i];
    }

    public int indexOfKey(long key) {
        return find(key);
    }

    public int indexOfValue(E v) {
        for (int i = 0; i < size; i++) if (values[i] == v) return i;
        return -1;
    }

    public void clear() {
        java.util.Arrays.fill(values, 0, size, null);
        size = 0;
    }

    @SuppressWarnings("unchecked")
    public LongSparseArray<E> clone() {
        try {
            LongSparseArray<E> c = (LongSparseArray<E>) super.clone();
            c.keys = keys.clone();
            c.values = values.clone();
            return c;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public String toString() {
        StringBuilder b = new StringBuilder("{");
        for (int i = 0; i < size; i++) b.append(i > 0 ? ", " : "").append(keys[i]).append('=').append(values[i]);
        return b.append('}').toString();
    }
}
