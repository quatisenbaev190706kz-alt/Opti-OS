package android.graphics.drawable;

import android.graphics.Rect;

public class InsetDrawable extends DrawableWrapper {
    private final Rect in;

    public InsetDrawable(Drawable d, int v) {
        this(d, v, v, v, v);
    }

    public InsetDrawable(Drawable d, int l, int t, int r, int b) {
        super(d);
        in = new Rect(l, t, r, b);
    }

    protected void onBoundsChange(Rect r) {
        if (inner != null && in != null) inner.setBounds(r.left + in.left, r.top + in.top, r.right - in.right, r.bottom - in.bottom);
    }

    public int getIntrinsicWidth() {
        int w = super.getIntrinsicWidth();
        return w < 0 ? w : w + in.left + in.right;
    }

    public int getIntrinsicHeight() {
        int h = super.getIntrinsicHeight();
        return h < 0 ? h : h + in.top + in.bottom;
    }

    public boolean getPadding(Rect r) {
        super.getPadding(r);
        r.set(r.left + in.left, r.top + in.top, r.right + in.right, r.bottom + in.bottom);
        return (r.left | r.top | r.right | r.bottom) != 0;
    }
}
