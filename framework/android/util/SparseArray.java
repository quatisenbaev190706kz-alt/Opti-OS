package android.util;

public class SparseArray<E> {
    private int[] keys = new int[8];
    private Object[] values = new Object[8];
    private int n;

    public SparseArray() {}
    public SparseArray(int capacity) {}

    private int find(int k) {
        int lo = 0, hi = n - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (keys[mid] == k) return mid;
            if (keys[mid] < k) lo = mid + 1;
            else hi = mid - 1;
        }
        return -1 - lo;
    }

    public E get(int k) {
        return get(k, null);
    }

    @SuppressWarnings("unchecked")
    public E get(int k, E other) {
        int i = find(k);
        return i < 0 ? other : (E) values[i];
    }

    public void put(int k, E v) {
        int i = find(k);
        if (i < 0) {
            i = -1 - i;
            if (n == keys.length) {
                keys = java.util.Arrays.copyOf(keys, n * 2);
                values = java.util.Arrays.copyOf(values, n * 2);
            }
            System.arraycopy(keys, i, keys, i + 1, n - i);
            System.arraycopy(values, i, values, i + 1, n - i);
            keys[i] = k;
            n++;
        }
        values[i] = v;
    }

    public void removeAt(int i) {
        System.arraycopy(keys, i + 1, keys, i, --n - i);
        System.arraycopy(values, i + 1, values, i, n - i);
        values[n] = null;
    }

    public void remove(int k) {
        int i = find(k);
        if (i >= 0) removeAt(i);
    }

    public void delete(int k) {
        remove(k);
    }

    public int size() {
        return n;
    }

    public int keyAt(int i) {
        return keys[i];
    }

    @SuppressWarnings("unchecked")
    public E valueAt(int i) {
        return (E) values[i];
    }

    public int indexOfKey(int k) {
        return find(k);
    }

    public void clear() {
        java.util.Arrays.fill(values, null);
        n = 0;
    }
}
