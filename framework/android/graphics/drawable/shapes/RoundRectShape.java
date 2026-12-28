package android.graphics.drawable.shapes;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

public class RoundRectShape extends RectShape {
    private final float[] outer, inner;
    private final RectF inset;
    private final Path path = new Path();

    /** With an inset there is a hole of that distance from the edges. */
    public RoundRectShape(float[] outer, RectF inset, float[] inner) {
        this.outer = outer;
        this.inset = inset;
        this.inner = inner;
    }

    protected void onResize(float w, float h) {
        super.onResize(w, h);
        path.reset();
        RectF r = rect();
        if (outer != null) path.addRoundRect(r, outer, Path.Direction.CW);
        else path.addRect(r, Path.Direction.CW);
        if (inset == null) return;
        RectF i = new RectF(r.left + inset.left, r.top + inset.top, r.right - inset.right, r.bottom - inset.bottom);
        if (i.width() >= w || i.height() >= h) return;
        if (inner != null) path.addRoundRect(i, inner, Path.Direction.CCW);
        else path.addRect(i.left, i.top, i.right, i.bottom, Path.Direction.CCW);
    }

    public void draw(Canvas c, Paint p) {
        c.drawPath(path, p);
    }
}
