package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Rect;
import java.util.ArrayList;

/** Shows one of several. */
public class DrawableContainer extends Drawable implements Drawable.Callback {
    public abstract static class DrawableContainerState extends ConstantState {}

    final ArrayList<Drawable> items = new ArrayList<Drawable>();
    private Drawable now;
    private int index = -1, alpha = 255;
    private boolean ownFilter;
    private ColorFilter filter;
    private android.content.res.ColorStateList tint;
    private android.graphics.PorterDuff.Mode mode;
    boolean samePadding, sameSize;

    int add(Drawable d) {
        if (d != null) d.setVisible(false, true);
        items.add(d);
        return items.size() - 1;
    }

    public void opti$same(boolean padding, boolean size) {
        samePadding = padding;
        sameSize = size;
    }

    public boolean selectDrawable(int i) {
        if (i == index) return false;
        if (now != null) {
            now.setVisible(false, false);
            now.setCallback(null);
        }
        index = i;
        now = i >= 0 && i < items.size() ? items.get(i) : null;
        if (now != null) {
            now.setCallback(this);
            if (alpha != 255) now.setAlpha(alpha);
            if (ownFilter) now.setColorFilter(filter);
            if (tint != null) now.setTintList(tint);
            if (mode != null) now.setTintMode(mode);
            now.setState(getState());
            now.setLevel(getLevel());
            now.setBounds(getBounds());
            now.setVisible(isVisible(), true);
        }
        invalidateSelf();
        return true;
    }

    public int opti$index() {
        return index;
    }

    public Drawable getCurrent() {
        return now;
    }

    protected void onBoundsChange(Rect r) {
        if (now != null) now.setBounds(r);
    }

    protected boolean onStateChange(int[] s) {
        return now != null && now.setState(s);
    }

    protected boolean onLevelChange(int l) {
        return now != null && now.setLevel(l);
    }

    public boolean isStateful() {
        for (Drawable d : items) if (d != null && d.isStateful()) return true;
        return super.isStateful();
    }

    public void draw(Canvas c) {
        if (now != null) now.draw(c);
    }

    private int most(boolean width) {
        int m = -1;
        for (Drawable d : items) if (d != null) m = Math.max(m, width ? d.getIntrinsicWidth() : d.getIntrinsicHeight());
        return m;
    }

    public int getIntrinsicWidth() {
        return sameSize ? most(true) : now == null ? -1 : now.getIntrinsicWidth();
    }

    public int getIntrinsicHeight() {
        return sameSize ? most(false) : now == null ? -1 : now.getIntrinsicHeight();
    }

    public boolean getPadding(Rect r) {
        if (!samePadding) return now != null ? now.getPadding(r) : super.getPadding(r);
        r.set(0, 0, 0, 0);
        Rect p = new Rect();
        for (Drawable d : items) if (d != null && d.getPadding(p)) r.set(Math.max(r.left, p.left), Math.max(r.top, p.top), Math.max(r.right, p.right), Math.max(r.bottom, p.bottom));
        return (r.left | r.top | r.right | r.bottom) != 0;
    }

    public void setAlpha(int a) {
        alpha = a;
        if (now != null) now.setAlpha(a);
    }

    public int getAlpha() {
        return alpha;
    }

    public void setColorFilter(ColorFilter f) {
        ownFilter = true;
        filter = f;
        if (now != null) now.setColorFilter(f);
    }

    public ColorFilter getColorFilter() {
        return filter;
    }

    public void setTintList(android.content.res.ColorStateList t) {
        tint = t;
        if (now != null) now.setTintList(t);
    }

    public void setTintMode(android.graphics.PorterDuff.Mode m) {
        mode = m;
        if (now != null) now.setTintMode(m);
    }

    public boolean setVisible(boolean on, boolean restart) {
        boolean changed = super.setVisible(on, restart);
        if (now != null) now.setVisible(on, restart);
        return changed;
    }

    public void setEnterFadeDuration(int ms) {}
    public void setExitFadeDuration(int ms) {}

    public void invalidateDrawable(Drawable d) {
        if (d == now) invalidateSelf();
    }

    public void scheduleDrawable(Drawable d, Runnable what, long when) {
        if (d == now) scheduleSelf(what, when);
    }

    public void unscheduleDrawable(Drawable d, Runnable what) {
        if (d == now) unscheduleSelf(what);
    }
}
