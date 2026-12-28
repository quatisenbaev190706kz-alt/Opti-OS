package android.animation;

import android.graphics.Rect;

public class RectEvaluator implements TypeEvaluator<Rect> {
    private final Rect reuse;

    public RectEvaluator() {
        this(null);
    }

    public RectEvaluator(Rect r) {
        reuse = r;
    }

    private static int mix(float f, int a, int b) {
        return a + (int) ((b - a) * f);
    }

    public Rect evaluate(float f, Rect a, Rect b) {
        Rect r = reuse == null ? new Rect() : reuse;
        r.set(mix(f, a.left, b.left), mix(f, a.top, b.top), mix(f, a.right, b.right), mix(f, a.bottom, b.bottom));
        return r;
    }
}
