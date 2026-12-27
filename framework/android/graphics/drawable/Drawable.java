package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;

public abstract class Drawable {
    public interface Callback {
        void invalidateDrawable(Drawable d);
        void scheduleDrawable(Drawable d, Runnable what, long when);
        void unscheduleDrawable(Drawable d, Runnable what);
    }

    private final Rect bounds = new Rect();
    private int[] state = {};
    private Callback callback;

    public abstract void draw(Canvas c);
    public abstract void setAlpha(int a);
    public abstract void setColorFilter(ColorFilter f);

    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    public void setBounds(int l, int t, int r, int b) {
        if (bounds.left == l && bounds.top == t && bounds.right == r && bounds.bottom == b) return;
        bounds.set(l, t, r, b);
        onBoundsChange(bounds);
    }

    public void setBounds(Rect r) {
        setBounds(r.left, r.top, r.right, r.bottom);
    }

    public final Rect getBounds() {
        return bounds;
    }

    public final Rect copyBounds() {
        return new Rect(bounds);
    }

    protected void onBoundsChange(Rect r) {}

    public int getIntrinsicWidth() {
        return -1;
    }

    public int getIntrinsicHeight() {
        return -1;
    }

    public int getMinimumWidth() {
        return Math.max(0, getIntrinsicWidth());
    }

    public int getMinimumHeight() {
        return Math.max(0, getIntrinsicHeight());
    }

    public boolean getPadding(Rect r) {
        r.set(0, 0, 0, 0);
        return false;
    }

    public boolean isStateful() {
        return false;
    }

    public boolean setState(int[] s) {
        if (java.util.Arrays.equals(state, s)) return false;
        state = s;
        return onStateChange(s);
    }

    public int[] getState() {
        return state;
    }

    protected boolean onStateChange(int[] s) {
        return false;
    }

    public final void setCallback(Callback c) {
        callback = c;
    }

    public Callback getCallback() {
        return callback;
    }

    public void invalidateSelf() {
        if (callback != null) callback.invalidateDrawable(this);
    }

    public Drawable mutate() {
        return this;
    }
}
