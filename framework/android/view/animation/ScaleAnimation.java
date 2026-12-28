package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

public class ScaleAnimation extends Animation {
    private final float x0, x1, y0, y1;
    private final Description px, py;
    private float cx, cy;

    public ScaleAnimation(Context c, AttributeSet set) {
        super(c, set);
        Attrs a = Attrs.of(c, set, 0, 0);
        x0 = a.real("fromXScale", 0);
        x1 = a.real("toXScale", 0);
        y0 = a.real("fromYScale", 0);
        y1 = a.real("toYScale", 0);
        px = Description.parse(a, "pivotX", 0);
        py = Description.parse(a, "pivotY", 0);
    }

    public ScaleAnimation(float x0, float x1, float y0, float y1) {
        this(x0, x1, y0, y1, 0, 0);
    }

    public ScaleAnimation(float x0, float x1, float y0, float y1, float cx, float cy) {
        this(x0, x1, y0, y1, ABSOLUTE, cx, ABSOLUTE, cy);
    }

    public ScaleAnimation(float x0, float x1, float y0, float y1, int tx, float cx, int ty, float cy) {
        this.x0 = x0;
        this.x1 = x1;
        this.y0 = y0;
        this.y1 = y1;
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
        out.getMatrix().setScale(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, cx, cy);
    }
}
