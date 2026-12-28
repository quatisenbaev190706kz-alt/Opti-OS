package android.util;

/** Sorted keys and their values. */
public class SparseBooleanArray implements Cloneable {
    private int[] keys = new int[8];
    private boolean[] values = new boolean[8];
    private int size;

    public SparseBooleanArray() {}

    public SparseBooleanArray(int capacity) {
        keys = new int[capacity];
        values = new boolean[capacity];
    }

    /** Where the key is, or ~ where it belongs. */
    private int find(int key) {
        int lo = 0, hi = size - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (keys[mid] < key) lo = mid + 1;
            else if (keys[mid] > key) hi = mid - 1;
            else return mid;
        }
        return ~lo;
    }

    public boolean get(int key) {
        return get(key, false);
    }

    public boolean get(int key, boolean other) {
        int i = find(key);
        return i < 0 ? other : values[i];
    }

    public void put(int key, boolean v) {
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

    public void append(int key, boolean v) {
        put(key, v);
    }

    public void delete(int key) {
        int i = find(key);
        if (i >= 0) removeAt(i);
    }

    public void removeAt(int i) {
        size--;
        System.arraycopy(keys, i + 1, keys, i, size - i);
        System.arraycopy(values, i + 1, values, i, size - i);
    }

    public int size() {
        return size;
    }

    public int keyAt(int i) {
        return keys[i];
    }

    public boolean valueAt(int i) {
        return values[i];
    }

    public int indexOfKey(int key) {
        return find(key);
    }

    public int indexOfValue(boolean v) {
        for (int i = 0; i < size; i++) if (values[i] == v) return i;
        return -1;
    }

    public void clear() {
        size = 0;
    }

    public SparseBooleanArray clone() {
        try {
            SparseBooleanArray c = (SparseBooleanArray) super.clone();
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
