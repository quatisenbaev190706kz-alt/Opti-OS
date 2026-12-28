package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Rect;

/** Draws another one in its own way. */
public abstract class DrawableWrapper extends Drawable implements Drawable.Callback {
    Drawable inner;

    public DrawableWrapper(Drawable d) {
        setDrawable(d);
    }

    public void setDrawable(Drawable d) {
        inner = d;
        if (d != null) d.setCallback(this);
    }

    public Drawable getDrawable() {
        return inner;
    }

    public void draw(Canvas c) {
        if (inner != null) inner.draw(c);
    }

    protected void onBoundsChange(Rect r) {
        if (inner != null) inner.setBounds(r);
    }

    protected boolean onStateChange(int[] s) {
        return inner != null && inner.isStateful() && inner.setState(s);
    }

    protected boolean onLevelChange(int l) {
        return inner != null && inner.setLevel(l);
    }

    public boolean isStateful() {
        return inner != null && inner.isStateful();
    }

    public int getIntrinsicWidth() {
        return inner == null ? -1 : inner.getIntrinsicWidth();
    }

    public int getIntrinsicHeight() {
        return inner == null ? -1 : inner.getIntrinsicHeight();
    }

    public boolean getPadding(Rect r) {
        return inner == null ? super.getPadding(r) : inner.getPadding(r);
    }

    public void setAlpha(int a) {
        if (inner != null) inner.setAlpha(a);
    }

    public int getAlpha() {
        return inner == null ? 255 : inner.getAlpha();
    }

    public void setColorFilter(ColorFilter f) {
        if (inner != null) inner.setColorFilter(f);
    }

    public void setTintList(android.content.res.ColorStateList t) {
        if (inner != null) inner.setTintList(t);
    }

    public void setTintMode(android.graphics.PorterDuff.Mode m) {
        if (inner != null) inner.setTintMode(m);
    }

    public boolean setVisible(boolean on, boolean restart) {
        if (inner != null) inner.setVisible(on, restart);
        return super.setVisible(on, restart);
    }

    public void invalidateDrawable(Drawable d) {
        invalidateSelf();
    }

    public void scheduleDrawable(Drawable d, Runnable what, long when) {
        scheduleSelf(what, when);
    }

    public void unscheduleDrawable(Drawable d, Runnable what) {
        unscheduleSelf(what);
    }
}
