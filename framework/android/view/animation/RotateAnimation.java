package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

public class RotateAnimation extends Animation {
    private final float from, to;
    private final Description px, py;
    private float cx, cy;

    public RotateAnimation(Context c, AttributeSet set) {
        super(c, set);
        Attrs a = Attrs.of(c, set, 0, 0);
        from = a.real("fromDegrees", 0);
        to = a.real("toDegrees", 0);
        px = Description.parse(a, "pivotX", 0);
        py = Description.parse(a, "pivotY", 0);
    }

    public RotateAnimation(float from, float to) {
        this(from, to, 0, 0);
    }

    public RotateAnimation(float from, float to, float cx, float cy) {
        this(from, to, ABSOLUTE, cx, ABSOLUTE, cy);
    }

    public RotateAnimation(float from, float to, int tx, float cx, int ty, float cy) {
        this.from = from;
        this.to = to;
        px = new Description();
        py = new Description();
        px.type = tx;
        px.value = cx;
        py.type = ty;
        py.value = cy;
    }

    public void initialize(int w, int h, int pw, int ph) {
        super.initialize(w, h, pw, ph);
        cx = resolveSize(px.type, px.value, w, pw);
        cy = resolveSize(py.type, py.value, h, ph);
    }

    protected void applyTransformation(float t, Transformation out) {
        out.getMatrix().setRotate(from + (to - from) * t, cx, cy);
    }
}
