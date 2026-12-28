package android.animation;

public class ArgbEvaluator implements TypeEvaluator {
    static final ArgbEvaluator ONE = new ArgbEvaluator();

    static int mix(float f, int a, int b) {
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int x = a >>> s & 255, y = b >>> s & 255;
            r |= Math.max(0, Math.min(255, (int) (x + f * (y - x)))) << s;
        }
        return r;
    }

    public Object evaluate(float f, Object a, Object b) {
        return mix(f, (Integer) a, (Integer) b);
    }
}
