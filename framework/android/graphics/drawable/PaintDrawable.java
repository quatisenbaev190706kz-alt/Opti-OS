package android.graphics.drawable;

import android.graphics.drawable.shapes.RoundRectShape;

public class PaintDrawable extends ShapeDrawable {
    public PaintDrawable() {}

    public PaintDrawable(int color) {
        getPaint().setColor(color);
    }

    public void setCornerRadius(float r) {
        float[] v = new float[8];
        java.util.Arrays.fill(v, r);
        setCornerRadii(v);
    }

    public void setCornerRadii(float[] v) {
        setShape(v == null ? null : new RoundRectShape(v, null, null));
    }
}
