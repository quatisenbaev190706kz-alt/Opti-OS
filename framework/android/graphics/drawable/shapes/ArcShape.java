package android.graphics.drawable.shapes;

import android.graphics.Canvas;
import android.graphics.Paint;

public class ArcShape extends RectShape {
    private final float start, sweep;

    public ArcShape(float start, float sweep) {
        this.start = start;
        this.sweep = sweep;
    }

    public void draw(Canvas c, Paint p) {
        c.drawArc(rect(), start, sweep, true, p);
    }
}
