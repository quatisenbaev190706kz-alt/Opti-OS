package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.Gravity;

/** Shows as much as the level says, of 10000. */
public class ClipDrawable extends DrawableWrapper {
    public static final int HORIZONTAL = 1, VERTICAL = 2;

    private final int gravity, orientation;

    public ClipDrawable(Drawable d, int gravity, int orientation) {
        super(d);
        this.gravity = gravity;
        this.orientation = orientation;
    }

    protected boolean onLevelChange(int l) {
        super.onLevelChange(l);
        invalidateSelf();
        return true;
    }

    public void draw(Canvas c) {
        if (getLevel() == 0) return;
        Rect b = getBounds(), r = new Rect();
        int w = (orientation & HORIZONTAL) != 0 ? Math.round(b.width() * (getLevel() / 10000f)) : b.width();
        int h = (orientation & VERTICAL) != 0 ? Math.round(b.height() * (getLevel() / 10000f)) : b.height();
        Gravity.apply(gravity, w, h, b, r);
        c.save();
        c.clipRect(r);
        super.draw(c);
        c.restore();
    }
}
