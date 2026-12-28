package android.animation;

import android.graphics.PointF;

public class PointFEvaluator implements TypeEvaluator<PointF> {
    private final PointF reuse;

    public PointFEvaluator() {
        this(null);
    }

    public PointFEvaluator(PointF p) {
        reuse = p;
    }

    public PointF evaluate(float f, PointF a, PointF b) {
        float x = a.x + f * (b.x - a.x), y = a.y + f * (b.y - a.y);
        if (reuse == null) return new PointF(x, y);
        reuse.set(x, y);
        return reuse;
    }
}
