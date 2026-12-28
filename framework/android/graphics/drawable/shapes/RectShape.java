package android.graphics.drawable.shapes;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

public class RectShape extends Shape {
    private RectF r = new RectF();

    public void draw(Canvas c, Paint p) {
        c.drawRect(r, p);
    }

    protected void onResize(float w, float h) {
        r.set(0, 0, w, h);
    }

    protected final RectF rect() {
        return r;
    }

    public RectShape clone() throws CloneNotSupportedException {
        RectShape s = (RectShape) super.clone();
        s.r = new RectF(r);
        return s;
    }
}
