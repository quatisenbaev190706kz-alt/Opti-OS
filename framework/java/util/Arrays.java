package java.util;

public class Arrays {
    private Arrays() {}

    @SafeVarargs
    public static <T> List<T> asList(final T... a) {
        return new AbstractList<T>() {
            public int size() {
                return a.length;
            }

            public T get(int i) {
                return a[i];
            }

            public T set(int i, T v) {
                T old = a[i];
                a[i] = v;
                return old;
            }
        };
    }

    private static void check(int length, int from, int to) {
        if (from > to) throw new IllegalArgumentException("from " + from + " > to " + to);
        if (from < 0 || to > length) throw new ArrayIndexOutOfBoundsException("range " + from + ".." + to + ", length " + length);
    }

    public static void sort(Object[] a) {
        sort(a, 0, a.length, null);
    }

    public static <T> void sort(T[] a, Comparator<? super T> c) {
        sort(a, 0, a.length, c);
    }

    /** Merge sort: equal elements keep their order. */
    @SuppressWarnings("unchecked")
    public static <T> void sort(T[] a, int from, int to, Comparator<? super T> c) {
        check(a.length, from, to);
        Comparator<Object> o = c != null ? (Comparator<Object>) c : new Comparator<Object>() {
            public int compare(Object x, Object y) {
                return ((Comparable<Object>) x).compareTo(y);
            }
        };
        merge(a, new Object[a.length], from, to, o);
    }

    private static void merge(Object[] a, Object[] t, int from, int to, Comparator<Object> c) {
        if (to - from < 8) {
            for (int i = from + 1; i < to; i++) {
                Object v = a[i];
                int j = i;
                for (; j > from && c.compare(a[j - 1], v) > 0; j--) a[j] = a[j - 1];
                a[j] = v;
            }
            return;
        }
        int mid = from + to >>> 1;
        merge(a, t, from, mid, c);
        merge(a, t, mid, to, c);
        if (c.compare(a[mid - 1], a[mid]) <= 0) return;
        System.arraycopy(a, from, t, from, to - from);
        for (int i = from, j = mid, k = from; k < to; k++) {
            a[k] = j >= to || i < mid && c.compare(t[i], t[j]) <= 0 ? t[i++] : t[j++];
        }
    }

    public static <T> int binarySearch(T[] a, T key, Comparator<? super T> c) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1, r = c.compare(a[mid], key);
            if (r == 0) return mid;
            if (r < 0) lo = mid + 1;
            else hi = mid - 1;
        }
        return -1 - lo;
    }

    @SuppressWarnings("unchecked")
    public static <T> T[] copyOf(T[] a, int n) {
        return copyOfRange(a, 0, n);
    }

    @SuppressWarnings("unchecked")
    public static <T> T[] copyOfRange(T[] a, int from, int to) {
        check(Integer.MAX_VALUE, from, to);
        T[] b = (T[]) a.getClass().arrayOf(to - from);
        System.arraycopy(a, from, b, 0, Math.min(a.length, to) - from);
        return b;
    }

    public static void fill(Object[] a, Object v) {
        fill(a, 0, a.length, v);
    }

    public static void fill(Object[] a, int from, int to, Object v) {
        check(a.length, from, to);
        for (int i = from; i < to; i++) a[i] = v;
    }

    public static boolean equals(Object[] a, Object[] b) {
        if (a == null || b == null) return a == b;
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (!Objects.equals(a[i], b[i])) return false;
        return true;
    }

    public static boolean deepEquals(Object[] a, Object[] b) {
        return deepToString(a).equals(deepToString(b));
    }

    public static int hashCode(Object[] a) {
        if (a == null) return 0;
        int h = 1;
        for (Object o : a) h = 31 * h + (o == null ? 0 : o.hashCode());
        return h;
    }

    public static String toString(Object[] a) {
        return a == null ? "null" : asList(a).toString();
    }

    private static String deep(Object o) {
        if (o instanceof Object[]) return deepToString((Object[]) o);
        if (o instanceof int[]) return toString((int[]) o);
        if (o instanceof long[]) return toString((long[]) o);
        if (o instanceof float[]) return toString((float[]) o);
        if (o instanceof double[]) return toString((double[]) o);
        if (o instanceof char[]) return toString((char[]) o);
        if (o instanceof byte[]) return toString((byte[]) o);
        if (o instanceof short[]) return toString((short[]) o);
        if (o instanceof boolean[]) return toString((boolean[]) o);
        return String.valueOf(o);
    }

    public static String deepToString(Object[] a) {
        if (a == null) return "null";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ", ").append(deep(a[i]));
        return b.append(']').toString();
    }

    // --- int[] ---

    public static int[] copyOf(int[] a, int n) {
        return copyOfRange(a, 0, n);
    }

    public static int[] copyOfRange(int[] a, int from, int to) {
        check(Integer.MAX_VALUE, from, to);
        int[] b = new int[to - from];
        System.arraycopy(a, from, b, 0, Math.min(a.length, to) - from);
        return b;
    }

    public static void fill(int[] a, int v) {
        fill(a, 0, a.length, v);
    }

    public static void fill(int[] a, int from, int to, int v) {
        check(a.length, from, to);
        for (int i = from; i < to; i++) a[i] = v;
    }

    public static boolean equals(int[] a, int[] b) {
        if (a == null || b == null) return a == b;
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    public static int hashCode(int[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int v : a) h = 31 * h + Integer.hashCode(v);
        return h;
    }

    public static String toString(int[] a) {
        if (a == null) return "null";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ", ").append(a[i]);
        return b.append(']').toString();
    }

    public static void sort(int[] a) {
        sort(a, 0, a.length);
    }

    /** Heap sort: no recursion and no worst case. */
    public static void sort(int[] a, int from, int to) {
        check(a.length, from, to);
        int n = to - from;
        for (int i = n / 2 - 1; i >= 0; i--) sift(a, from, i, n);
        for (int i = n - 1; i > 0; i--) {
            int t = a[from];
            a[from] = a[from + i];
            a[from + i] = t;
            sift(a, from, 0, i);
        }
    }

    private static void sift(int[] a, int from, int i, int n) {
        int v = a[from + i];
        while (true) {
            int c = 2 * i + 1;
            if (c >= n) break;
            if (c + 1 < n && a[from + c] < a[from + c + 1]) c++;
            if (!(v < a[from + c])) break;
            a[from + i] = a[from + c];
            i = c;
        }
        a[from + i] = v;
    }

    public static int binarySearch(int[] a, int key) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (a[mid] < key) lo = mid + 1;
            else if (key < a[mid]) hi = mid - 1;
            else return mid;
        }
        return -1 - lo;
    }

    // --- long[] ---

    public static long[] copyOf(long[] a, int n) {
        return copyOfRange(a, 0, n);
    }

    public static long[] copyOfRange(long[] a, int from, int to) {
        check(Integer.MAX_VALUE, from, to);
        long[] b = new long[to - from];
        System.arraycopy(a, from, b, 0, Math.min(a.length, to) - from);
        return b;
    }

    public static void fill(long[] a, long v) {
        fill(a, 0, a.length, v);
    }

    public static void fill(long[] a, int from, int to, long v) {
        check(a.length, from, to);
        for (int i = from; i < to; i++) a[i] = v;
    }

    public static boolean equals(long[] a, long[] b) {
        if (a == null || b == null) return a == b;
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    public static int hashCode(long[] a) {
        if (a == null) return 0;
        int h = 1;
        for (long v : a) h = 31 * h + Long.hashCode(v);
        return h;
    }

    public static String toString(long[] a) {
        if (a == null) return "null";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ", ").append(a[i]);
        return b.append(']').toString();
    }

    public static void sort(long[] a) {
        sort(a, 0, a.length);
    }

    /** Heap sort: no recursion and no worst case. */
    public static void sort(long[] a, int from, int to) {
        check(a.length, from, to);
        int n = to - from;
        for (int i = n / 2 - 1; i >= 0; i--) sift(a, from, i, n);
        for (int i = n - 1; i > 0; i--) {
            long t = a[from];
            a[from] = a[from + i];
            a[from + i] = t;
            sift(a, from, 0, i);
        }
    }

    private static void sift(long[] a, int from, int i, int n) {
        long v = a[from + i];
        while (true) {
            int c = 2 * i + 1;
            if (c >= n) break;
            if (c + 1 < n && a[from + c] < a[from + c + 1]) c++;
            if (!(v < a[from + c])) break;
            a[from + i] = a[from + c];
            i = c;
        }
        a[from + i] = v;
    }

    public static int binarySearch(long[] a, long key) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (a[mid] < key) lo = mid + 1;
            else if (key < a[mid]) hi = mid - 1;
            else return mid;
        }
        return -1 - lo;
    }

    // --- float[] ---

    public static float[] copyOf(float[] a, int n) {
        return copyOfRange(a, 0, n);
    }

    public static float[] copyOfRange(float[] a, int from, int to) {
        check(Integer.MAX_VALUE, from, to);
        float[] b = new float[to - from];
        System.arraycopy(a, from, b, 0, Math.min(a.length, to) - from);
        return b;
    }

    public static void fill(float[] a, float v) {
        fill(a, 0, a.length, v);
    }

    public static void fill(float[] a, int from, int to, float v) {
        check(a.length, from, to);
        for (int i = from; i < to; i++) a[i] = v;
    }

    public static boolean equals(float[] a, float[] b) {
        if (a == null || b == null) return a == b;
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (Float.compare(a[i], b[i]) != 0) return false;
        return true;
    }

    public static int hashCode(float[] a) {
        if (a == null) return 0;
        int h = 1;
        for (float v : a) h = 31 * h + Float.hashCode(v);
        return h;
    }

    public static String toString(float[] a) {
        if (a == null) return "null";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ", ").append(a[i]);
        return b.append(']').toString();
    }

    public static void sort(float[] a) {
        sort(a, 0, a.length);
    }

    /** Heap sort: no recursion and no worst case. */
    public static void sort(float[] a, int from, int to) {
        check(a.length, from, to);
        int n = to - from;
        for (int i = n / 2 - 1; i >= 0; i--) sift(a, from, i, n);
        for (int i = n - 1; i > 0; i--) {
            float t = a[from];
            a[from] = a[from + i];
            a[from + i] = t;
            sift(a, from, 0, i);
        }
    }

    private static void sift(float[] a, int from, int i, int n) {
        float v = a[from + i];
        while (true) {
            int c = 2 * i + 1;
            if (c >= n) break;
            if (c + 1 < n && Float.compare(a[from + c], a[from + c + 1]) < 0) c++;
            if (!(Float.compare(v, a[from + c]) < 0)) break;
            a[from + i] = a[from + c];
            i = c;
        }
        a[from + i] = v;
    }

    public static int binarySearch(float[] a, float key) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (Float.compare(a[mid], key) < 0) lo = mid + 1;
            else if (Float.compare(key, a[mid]) < 0) hi = mid - 1;
            else return mid;
        }
        return -1 - lo;
    }

    // --- double[] ---

    public static double[] copyOf(double[] a, int n) {
        return copyOfRange(a, 0, n);
    }

    public static double[] copyOfRange(double[] a, int from, int to) {
        check(Integer.MAX_VALUE, from, to);
        double[] b = new double[to - from];
        System.arraycopy(a, from, b, 0, Math.min(a.length, to) - from);
        return b;
    }

    public static void fill(double[] a, double v) {
        fill(a, 0, a.length, v);
    }

    public static void fill(double[] a, int from, int to, double v) {
        check(a.length, from, to);
        for (int i = from; i < to; i++) a[i] = v;
    }

    public static boolean equals(double[] a, double[] b) {
        if (a == null || b == null) return a == b;
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (Double.compare(a[i], b[i]) != 0) return false;
        return true;
    }

    public static int hashCode(double[] a) {
        if (a == null) return 0;
        int h = 1;
        for (double v : a) h = 31 * h + Double.hashCode(v);
        return h;
    }

    public static String toString(double[] a) {
        if (a == null) return "null";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ", ").append(a[i]);
        return b.append(']').toString();
    }

    public static void sort(double[] a) {
        sort(a, 0, a.length);
    }

    /** Heap sort: no recursion and no worst case. */
    public static void sort(double[] a, int from, int to) {
        check(a.length, from, to);
        int n = to - from;
        for (int i = n / 2 - 1; i >= 0; i--) sift(a, from, i, n);
        for (int i = n - 1; i > 0; i--) {
            double t = a[from];
            a[from] = a[from + i];
            a[from + i] = t;
            sift(a, from, 0, i);
        }
    }

    private static void sift(double[] a, int from, int i, int n) {
        double v = a[from + i];
        while (true) {
            int c = 2 * i + 1;
            if (c >= n) break;
            if (c + 1 < n && Double.compare(a[from + c], a[from + c + 1]) < 0) c++;
            if (!(Double.compare(v, a[from + c]) < 0)) break;
            a[from + i] = a[from + c];
            i = c;
        }
        a[from + i] = v;
    }

    public static int binarySearch(double[] a, double key) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (Double.compare(a[mid], key) < 0) lo = mid + 1;
            else if (Double.compare(key, a[mid]) < 0) hi = mid - 1;
            else return mid;
        }
        return -1 - lo;
    }

    // --- char[] ---

    public static char[] copyOf(char[] a, int n) {
        return copyOfRange(a, 0, n);
    }

    public static char[] copyOfRange(char[] a, int from, int to) {
        check(Integer.MAX_VALUE, from, to);
        char[] b = new char[to - from];
        System.arraycopy(a, from, b, 0, Math.min(a.length, to) - from);
        return b;
    }

    public static void fill(char[] a, char v) {
        fill(a, 0, a.length, v);
    }

    public static void fill(char[] a, int from, int to, char v) {
        check(a.length, from, to);
        for (int i = from; i < to; i++) a[i] = v;
    }

    public static boolean equals(char[] a, char[] b) {
        if (a == null || b == null) return a == b;
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    public static int hashCode(char[] a) {
        if (a == null) return 0;
        int h = 1;
        for (char v : a) h = 31 * h + Character.hashCode(v);
        return h;
    }

    public static String toString(char[] a) {
        if (a == null) return "null";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ", ").append(a[i]);
        return b.append(']').toString();
    }

    public static void sort(char[] a) {
        sort(a, 0, a.length);
    }

    /** Heap sort: no recursion and no worst case. */
    public static void sort(char[] a, int from, int to) {
        check(a.length, from, to);
        int n = to - from;
        for (int i = n / 2 - 1; i >= 0; i--) sift(a, from, i, n);
        for (int i = n - 1; i > 0; i--) {
            char t = a[from];
            a[from] = a[from + i];
            a[from + i] = t;
            sift(a, from, 0, i);
        }
    }

    private static void sift(char[] a, int from, int i, int n) {
        char v = a[from + i];
        while (true) {
            int c = 2 * i + 1;
            if (c >= n) break;
            if (c + 1 < n && a[from + c] < a[from + c + 1]) c++;
            if (!(v < a[from + c])) break;
            a[from + i] = a[from + c];
            i = c;
        }
        a[from + i] = v;
    }

    public static int binarySearch(char[] a, char key) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (a[mid] < key) lo = mid + 1;
            else if (key < a[mid]) hi = mid - 1;
            else return mid;
        }
        return -1 - lo;
    }

    // --- byte[] ---

    public static byte[] copyOf(byte[] a, int n) {
        return copyOfRange(a, 0, n);
    }

    public static byte[] copyOfRange(byte[] a, int from, int to) {
        check(Integer.MAX_VALUE, from, to);
        byte[] b = new byte[to - from];
        System.arraycopy(a, from, b, 0, Math.min(a.length, to) - from);
        return b;
    }

    public static void fill(byte[] a, byte v) {
        fill(a, 0, a.length, v);
    }

    public static void fill(byte[] a, int from, int to, byte v) {
        check(a.length, from, to);
        for (int i = from; i < to; i++) a[i] = v;
    }

    public static boolean equals(byte[] a, byte[] b) {
        if (a == null || b == null) return a == b;
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    public static int hashCode(byte[] a) {
        if (a == null) return 0;
        int h = 1;
        for (byte v : a) h = 31 * h + Byte.hashCode(v);
        return h;
    }

    public static String toString(byte[] a) {
        if (a == null) return "null";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ", ").append(a[i]);
        return b.append(']').toString();
    }

    public static void sort(byte[] a) {
        sort(a, 0, a.length);
    }

    /** Heap sort: no recursion and no worst case. */
    public static void sort(byte[] a, int from, int to) {
        check(a.length, from, to);
        int n = to - from;
        for (int i = n / 2 - 1; i >= 0; i--) sift(a, from, i, n);
        for (int i = n - 1; i > 0; i--) {
            byte t = a[from];
            a[from] = a[from + i];
            a[from + i] = t;
            sift(a, from, 0, i);
        }
    }

    private static void sift(byte[] a, int from, int i, int n) {
        byte v = a[from + i];
        while (true) {
            int c = 2 * i + 1;
            if (c >= n) break;
            if (c + 1 < n && a[from + c] < a[from + c + 1]) c++;
            if (!(v < a[from + c])) break;
            a[from + i] = a[from + c];
            i = c;
        }
        a[from + i] = v;
    }

    public static int binarySearch(byte[] a, byte key) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (a[mid] < key) lo = mid + 1;
            else if (key < a[mid]) hi = mid - 1;
            else return mid;
        }
        return -1 - lo;
    }

    // --- short[] ---

    public static short[] copyOf(short[] a, int n) {
        return copyOfRange(a, 0, n);
    }

    public static short[] copyOfRange(short[] a, int from, int to) {
        check(Integer.MAX_VALUE, from, to);
        short[] b = new short[to - from];
        System.arraycopy(a, from, b, 0, Math.min(a.length, to) - from);
        return b;
    }

    public static void fill(short[] a, short v) {
        fill(a, 0, a.length, v);
    }

    public static void fill(short[] a, int from, int to, short v) {
        check(a.length, from, to);
        for (int i = from; i < to; i++) a[i] = v;
    }

    public static boolean equals(short[] a, short[] b) {
        if (a == null || b == null) return a == b;
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    public static int hashCode(short[] a) {
        if (a == null) return 0;
        int h = 1;
        for (short v : a) h = 31 * h + Short.hashCode(v);
        return h;
    }

    public static String toString(short[] a) {
        if (a == null) return "null";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ", ").append(a[i]);
        return b.append(']').toString();
    }

    public static void sort(short[] a) {
        sort(a, 0, a.length);
    }

    /** Heap sort: no recursion and no worst case. */
    public static void sort(short[] a, int from, int to) {
        check(a.length, from, to);
        int n = to - from;
        for (int i = n / 2 - 1; i >= 0; i--) sift(a, from, i, n);
        for (int i = n - 1; i > 0; i--) {
            short t = a[from];
            a[from] = a[from + i];
            a[from + i] = t;
            sift(a, from, 0, i);
        }
    }

    private static void sift(short[] a, int from, int i, int n) {
        short v = a[from + i];
        while (true) {
            int c = 2 * i + 1;
            if (c >= n) break;
            if (c + 1 < n && a[from + c] < a[from + c + 1]) c++;
            if (!(v < a[from + c])) break;
            a[from + i] = a[from + c];
            i = c;
        }
        a[from + i] = v;
    }

    public static int binarySearch(short[] a, short key) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (a[mid] < key) lo = mid + 1;
            else if (key < a[mid]) hi = mid - 1;
            else return mid;
        }
        return -1 - lo;
    }

    // --- boolean[] ---

    public static boolean[] copyOf(boolean[] a, int n) {
        return copyOfRange(a, 0, n);
    }

    public static boolean[] copyOfRange(boolean[] a, int from, int to) {
        check(Integer.MAX_VALUE, from, to);
        boolean[] b = new boolean[to - from];
        System.arraycopy(a, from, b, 0, Math.min(a.length, to) - from);
        return b;
    }

    public static void fill(boolean[] a, boolean v) {
        fill(a, 0, a.length, v);
    }

    public static void fill(boolean[] a, int from, int to, boolean v) {
        check(a.length, from, to);
        for (int i = from; i < to; i++) a[i] = v;
    }

    public static boolean equals(boolean[] a, boolean[] b) {
        if (a == null || b == null) return a == b;
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    public static int hashCode(boolean[] a) {
        if (a == null) return 0;
        int h = 1;
        for (boolean v : a) h = 31 * h + Boolean.hashCode(v);
        return h;
    }

    public static String toString(boolean[] a) {
        if (a == null) return "null";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ", ").append(a[i]);
        return b.append(']').toString();
    }
}
