package android.graphics;

public class ColorMatrixColorFilter extends ColorFilter {
    private final float[] m;

    public ColorMatrixColorFilter(ColorMatrix c) {
        this(c.getArray());
    }

    public ColorMatrixColorFilter(float[] v) {
        m = java.util.Arrays.copyOf(v, 20);
    }

    float[] opti$matrix() {
        return m;
    }
}
