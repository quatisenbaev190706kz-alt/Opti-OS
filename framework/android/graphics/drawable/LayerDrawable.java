package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Rect;
import android.view.Gravity;
import java.util.ArrayList;

public class LayerDrawable extends Drawable implements Drawable.Callback {
    public static final int PADDING_MODE_NEST = 0, PADDING_MODE_STACK = 1;

    private static class Layer {
        Drawable d;
        int id = -1, l, t, r, b, w = -1, h = -1, gravity;
    }

    private final ArrayList<Layer> layers = new ArrayList<Layer>();
    private int mode, alpha = 255;

    public LayerDrawable(Drawable[] v) {
        for (Drawable d : v) addLayer(d);
    }

    public int addLayer(Drawable d) {
        Layer l = new Layer();
        l.d = d;
        if (d != null) d.setCallback(this);
        layers.add(l);
        onBoundsChange(getBounds());
        return layers.size() - 1;
    }

    public void setPaddingMode(int m) {
        mode = m;
    }

    public int getPaddingMode() {
        return mode;
    }

    public void setLayerInset(int i, int l, int t, int r, int b) {
        Layer x = layers.get(i);
        x.l = l;
        x.t = t;
        x.r = r;
        x.b = b;
        onBoundsChange(getBounds());
    }

    public void setLayerSize(int i, int w, int h) {
        layers.get(i).w = w;
        layers.get(i).h = h;
        onBoundsChange(getBounds());
    }

    public void setLayerWidth(int i, int w) {
        setLayerSize(i, w, layers.get(i).h);
    }

    public void setLayerHeight(int i, int h) {
        setLayerSize(i, layers.get(i).w, h);
    }

    public void setLayerGravity(int i, int g) {
        layers.get(i).gravity = g;
        onBoundsChange(getBounds());
    }

    public int getNumberOfLayers() {
        return layers.size();
    }

    public Drawable getDrawable(int i) {
        return layers.get(i).d;
    }

    public void setDrawable(int i, Drawable d) {
        layers.get(i).d = d;
        if (d != null) {
            d.setCallback(this);
            d.setState(getState());
        }
        onBoundsChange(getBounds());
        invalidateSelf();
    }

    public int getId(int i) {
        return layers.get(i).id;
    }

    public void setId(int i, int id) {
        layers.get(i).id = id;
    }

    public int findIndexByLayerId(int id) {
        for (int i = 0; i < layers.size(); i++) if (layers.get(i).id == id) return i;
        return -1;
    }

    public Drawable findDrawableByLayerId(int id) {
        int i = findIndexByLayerId(id);
        return i < 0 ? null : getDrawable(i);
    }

    public boolean setDrawableByLayerId(int id, Drawable d) {
        int i = findIndexByLayerId(id);
        if (i >= 0) setDrawable(i, d);
        return i >= 0;
    }

    protected void onBoundsChange(Rect b) {
        Rect pad = new Rect(), p = new Rect(), out = new Rect();
        for (Layer l : layers) {
            if (l.d == null) continue;
            Rect in = new Rect(b.left + l.l + pad.left, b.top + l.t + pad.top, b.right - l.r - pad.right, b.bottom - l.b - pad.bottom);
            int w = l.w >= 0 ? l.w : l.gravity == 0 ? -1 : l.d.getIntrinsicWidth(), h = l.h >= 0 ? l.h : l.gravity == 0 ? -1 : l.d.getIntrinsicHeight();
            int g = l.gravity != 0 ? l.gravity : (l.w >= 0 ? Gravity.LEFT : Gravity.FILL_HORIZONTAL) | (l.h >= 0 ? Gravity.TOP : Gravity.FILL_VERTICAL);
            Gravity.apply(g, w < 0 ? in.width() : w, h < 0 ? in.height() : h, in, out);
            l.d.setBounds(out);
            // Each layer lies in the padding of those below it.
            if (mode == PADDING_MODE_NEST && l.d.getPadding(p)) pad.set(pad.left + p.left, pad.top + p.top, pad.right + p.right, pad.bottom + p.bottom);
        }
    }

    protected boolean onStateChange(int[] s) {
        boolean any = false;
        for (Layer l : layers) if (l.d != null && l.d.isStateful()) any |= l.d.setState(s);
        if (any) onBoundsChange(getBounds());
        return any;
    }

    protected boolean onLevelChange(int v) {
        boolean any = false;
        for (Layer l : layers) if (l.d != null) any |= l.d.setLevel(v);
        if (any) onBoundsChange(getBounds());
        return any;
    }

    public boolean isStateful() {
        for (Layer l : layers) if (l.d != null && l.d.isStateful()) return true;
        return super.isStateful();
    }

    public boolean getPadding(Rect r) {
        r.set(0, 0, 0, 0);
        Rect p = new Rect();
        for (Layer l : layers) {
            if (l.d == null || !l.d.getPadding(p)) continue;
            if (mode == PADDING_MODE_NEST) r.set(r.left + p.left, r.top + p.top, r.right + p.right, r.bottom + p.bottom);
            else r.set(Math.max(r.left, p.left), Math.max(r.top, p.top), Math.max(r.right, p.right), Math.max(r.bottom, p.bottom));
        }
        return (r.left | r.top | r.right | r.bottom) != 0;
    }

    public void draw(Canvas c) {
        for (Layer l : layers) if (l.d != null) l.d.draw(c);
    }

    public int getIntrinsicWidth() {
        int w = -1;
        for (Layer l : layers) {
            int i = l.d == null ? -1 : l.w >= 0 ? l.w : l.d.getIntrinsicWidth();
            if (i >= 0) w = Math.max(w, i + l.l + l.r);
        }
        return w;
    }

    public int getIntrinsicHeight() {
        int h = -1;
        for (Layer l : layers) {
            int i = l.d == null ? -1 : l.h >= 0 ? l.h : l.d.getIntrinsicHeight();
            if (i >= 0) h = Math.max(h, i + l.t + l.b);
        }
        return h;
    }

    public void setAlpha(int a) {
        alpha = a;
        for (Layer l : layers) if (l.d != null) l.d.setAlpha(a);
    }

    public int getAlpha() {
        return alpha;
    }

    public void setColorFilter(ColorFilter f) {
        for (Layer l : layers) if (l.d != null) l.d.setColorFilter(f);
    }

    public void setTintList(android.content.res.ColorStateList t) {
        for (Layer l : layers) if (l.d != null) l.d.setTintList(t);
    }

    public void setTintMode(android.graphics.PorterDuff.Mode m) {
        for (Layer l : layers) if (l.d != null) l.d.setTintMode(m);
    }

    public boolean setVisible(boolean on, boolean restart) {
        for (Layer l : layers) if (l.d != null) l.d.setVisible(on, restart);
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
