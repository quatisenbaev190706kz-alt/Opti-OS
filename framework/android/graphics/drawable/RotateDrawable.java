package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.Rect;

/** Turns with the level, up to 10000. */
public class RotateDrawable extends DrawableWrapper {
    private float from, to = 360, x = 0.5f, y = 0.5f;

    public RotateDrawable() {
        super(null);
    }

    public void setFromDegrees(float d) {
        from = d;
        invalidateSelf();
    }

    public float getFromDegrees() {
        return from;
    }

    public void setToDegrees(float d) {
        to = d;
        invalidateSelf();
    }

    public float getToDegrees() {
        return to;
    }

    public void setPivotX(float v) {
        x = v;
    }

    public void setPivotY(float v) {
        y = v;
    }

    protected boolean onLevelChange(int l) {
        super.onLevelChange(l);
        invalidateSelf();
        return true;
    }

    float degrees() {
        return from + (to - from) * getLevel() / 10000;
    }

    public void draw(Canvas c) {
        Rect b = getBounds();
        c.save();
        c.rotate(degrees(), b.left + b.width() * x, b.top + b.height() * y);
        super.draw(c);
        c.restore();
    }
}
