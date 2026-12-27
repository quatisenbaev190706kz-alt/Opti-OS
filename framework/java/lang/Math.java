package java.lang;

public final class Math {
    public static final double PI = 3.141592653589793;
    public static final double E = 2.718281828459045;

    private static java.util.Random random;

    private Math() {}

    public static native double sin(double v);
    public static native double cos(double v);
    public static native double tan(double v);
    public static native double asin(double v);
    public static native double acos(double v);
    public static native double atan(double v);
    public static native double atan2(double y, double x);
    public static native double pow(double v, double e);
    public static native double sqrt(double v);
    public static native double exp(double v);
    public static native double log(double v);
    public static native double log10(double v);
    public static native double floor(double v);
    public static native double ceil(double v);
    public static native double rint(double v);

    public static double random() {
        if (random == null) random = new java.util.Random();
        return random.nextDouble();
    }

    public static double toRadians(double v) {
        return v / 180.0 * PI;
    }

    public static double toDegrees(double v) {
        return v * 180.0 / PI;
    }

    public static double hypot(double a, double b) {
        return sqrt(a * a + b * b);
    }

    public static double cbrt(double v) {
        return v < 0 ? -pow(-v, 1.0 / 3) : pow(v, 1.0 / 3);
    }

    public static int round(float v) {
        return (int) floor(v + 0.5);
    }

    public static long round(double v) {
        return (long) floor(v + 0.5);
    }

    public static int abs(int v) {
        return v < 0 ? -v : v;
    }

    public static long abs(long v) {
        return v < 0 ? -v : v;
    }

    public static float abs(float v) {
        return v <= 0f ? 0f - v : v;
    }

    public static double abs(double v) {
        return v <= 0.0 ? 0.0 - v : v;
    }

    public static int max(int a, int b) {
        return a >= b ? a : b;
    }

    public static long max(long a, long b) {
        return a >= b ? a : b;
    }

    public static float max(float a, float b) {
        if (a == 0 && b == 0) return a + b;
        return a != a || a >= b ? a : b;
    }

    public static double max(double a, double b) {
        if (a == 0 && b == 0) return a + b;
        return a != a || a >= b ? a : b;
    }

    public static int min(int a, int b) {
        return a <= b ? a : b;
    }

    public static long min(long a, long b) {
        return a <= b ? a : b;
    }

    public static float min(float a, float b) {
        if (a == 0 && b == 0) return -(-a - b);
        return a != a || a <= b ? a : b;
    }

    public static double min(double a, double b) {
        if (a == 0 && b == 0) return -(-a - b);
        return a != a || a <= b ? a : b;
    }

    public static float signum(float v) {
        return v > 0 ? 1 : v < 0 ? -1 : v;
    }

    public static double signum(double v) {
        return v > 0 ? 1 : v < 0 ? -1 : v;
    }

    public static int floorDiv(int a, int b) {
        int q = a / b;
        return (a ^ b) < 0 && q * b != a ? q - 1 : q;
    }

    public static int floorMod(int a, int b) {
        return a - floorDiv(a, b) * b;
    }

    public static long floorDiv(long a, long b) {
        long q = a / b;
        return (a ^ b) < 0 && q * b != a ? q - 1 : q;
    }

    public static long floorMod(long a, long b) {
        return a - floorDiv(a, b) * b;
    }

    public static int addExact(int a, int b) {
        return toIntExact((long) a + b);
    }

    public static int multiplyExact(int a, int b) {
        return toIntExact((long) a * b);
    }

    public static int toIntExact(long v) {
        if (v != (int) v) throw new ArithmeticException("integer overflow");
        return (int) v;
    }
}
