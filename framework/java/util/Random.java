package java.util;

/** The same sequence as any other Java for the same seed. */
public class Random implements java.io.Serializable {
    private static long unique = 8682522807148012L;

    private long seed;
    private double spare;
    private boolean hasSpare;

    public Random() {
        this(++unique ^ System.nanoTime());
    }

    public Random(long seed) {
        setSeed(seed);
    }

    public void setSeed(long s) {
        seed = (s ^ 0x5DEECE66DL) & (1L << 48) - 1;
        hasSpare = false;
    }

    protected int next(int bits) {
        seed = seed * 0x5DEECE66DL + 0xBL & (1L << 48) - 1;
        return (int) (seed >>> 48 - bits);
    }

    public int nextInt() {
        return next(32);
    }

    public int nextInt(int n) {
        if (n <= 0) throw new IllegalArgumentException("bound must be positive");
        if ((n & -n) == n) return (int) (n * (long) next(31) >> 31);
        int bits, v;
        do {
            bits = next(31);
            v = bits % n;
        } while (bits - v + (n - 1) < 0);
        return v;
    }

    public long nextLong() {
        return ((long) next(32) << 32) + next(32);
    }

    public boolean nextBoolean() {
        return next(1) != 0;
    }

    public float nextFloat() {
        return next(24) / (float) (1 << 24);
    }

    public double nextDouble() {
        return (((long) next(26) << 27) + next(27)) / (double) (1L << 53);
    }

    public double nextGaussian() {
        if (hasSpare) {
            hasSpare = false;
            return spare;
        }
        double a, b, s;
        do {
            a = 2 * nextDouble() - 1;
            b = 2 * nextDouble() - 1;
            s = a * a + b * b;
        } while (s >= 1 || s == 0);
        double m = Math.sqrt(-2 * Math.log(s) / s);
        spare = b * m;
        hasSpare = true;
        return a * m;
    }
}
