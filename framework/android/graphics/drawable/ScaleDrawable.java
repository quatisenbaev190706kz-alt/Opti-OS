package android.graphics.drawable;

import android.graphics.Rect;
import android.view.Gravity;

/** Grows with the level, up to 10000. */
public class ScaleDrawable extends DrawableWrapper {
    private final int gravity;
    private final float x, y;

    public ScaleDrawable(Drawable d, int gravity, float x, float y) {
        super(d);
        this.gravity = gravity;
        this.x = x;
        this.y = y;
    }

    protected boolean onLevelChange(int l) {
        super.onLevelChange(l);
        onBoundsChange(getBounds());
        invalidateSelf();
        return true;
    }

    protected void onBoundsChange(Rect b) {
        if (inner == null) return;
        Rect r = new Rect();
        float less = (10000 - getLevel()) / 10000f;
        Gravity.apply(gravity, Math.round(b.width() * (x > 0 ? 1 - less * x : 1)), Math.round(b.height() * (y > 0 ? 1 - less * y : 1)), b, r);
        inner.setBounds(r);
    }

    public void draw(android.graphics.Canvas c) {
        if (getLevel() != 0) super.draw(c);
    }
}
