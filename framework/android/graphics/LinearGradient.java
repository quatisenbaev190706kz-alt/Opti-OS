package android.graphics;

public class LinearGradient extends Shader {
    public LinearGradient(float x0, float y0, float x1, float y1, int[] c, float[] at, TileMode m) {
        kind = 1;
        colors(c, at, m);
        float dx = x1 - x0, dy = y1 - y0;
        if (dx == 0 && dy == 0) dx = 1e-3f;
        unit.setValues(new float[] {dx, -dy, x0, dy, dx, y0, 0, 0, 1});
    }

    public LinearGradient(float x0, float y0, float x1, float y1, int a, int b, TileMode m) {
        this(x0, y0, x1, y1, new int[] {a, b}, null, m);
    }
}
