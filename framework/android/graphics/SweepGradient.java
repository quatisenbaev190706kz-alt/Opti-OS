package android.graphics;

public class SweepGradient extends Shader {
    public SweepGradient(float x, float y, int[] c, float[] at) {
        kind = 3;
        colors(c, at, TileMode.CLAMP);
        unit.setTranslate(x, y);
    }

    public SweepGradient(float x, float y, int a, int b) {
        this(x, y, new int[] {a, b}, null);
    }
}
