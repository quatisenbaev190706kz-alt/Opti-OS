package android.graphics;

public class RadialGradient extends Shader {
    public RadialGradient(float x, float y, float r, int[] c, float[] at, TileMode m) {
        if (r <= 0) throw new IllegalArgumentException("radius must be > 0");
        kind = 2;
        colors(c, at, m);
        unit.setValues(new float[] {r, 0, x, 0, r, y, 0, 0, 1});
    }

    public RadialGradient(float x, float y, float r, int a, int b, TileMode m) {
        this(x, y, r, new int[] {a, b}, null, m);
    }
}
