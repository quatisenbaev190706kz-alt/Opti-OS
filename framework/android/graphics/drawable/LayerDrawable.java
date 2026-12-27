package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Rect;

public class LayerDrawable extends Drawable {
    private final Drawable[] layers;
    private final Rect[] insets;

    public LayerDrawable(Drawable[] layers) {
        this.layers = layers;
        insets = new Rect[layers.length];
    }

    public void setLayerInset(int i, int l, int t, int r, int b) {
        insets[i] = new Rect(l, t, r, b);
        onBoundsChange(getBounds());
    }

    public int getNumberOfLayers() {
        return layers.length;
    }

    public Drawable getDrawable(int i) {
        return layers[i];
    }

    protected void onBoundsChange(Rect b) {
        for (int i = 0; i < layers.length; i++) {
            Rect n = insets[i] == null ? new Rect() : insets[i];
            layers[i].setBounds(b.left + n.left, b.top + n.top, b.right - n.right, b.bottom - n.bottom);
        }
    }

    protected boolean onStateChange(int[] s) {
        boolean any = false;
        for (Drawable d : layers) any |= d.setState(s);
        return any;
    }

    public boolean isStateful() {
        for (Drawable d : layers) if (d.isStateful()) return true;
        return false;
    }

    public void draw(Canvas c) {
        for (Drawable d : layers) d.draw(c);
    }

    public int getIntrinsicWidth() {
        int w = -1;
        for (Drawable d : layers) w = Math.max(w, d.getIntrinsicWidth());
        return w;
    }

    public int getIntrinsicHeight() {
        int h = -1;
        for (Drawable d : layers) h = Math.max(h, d.getIntrinsicHeight());
        return h;
    }

    public void setAlpha(int a) {
        for (Drawable d : layers) d.setAlpha(a);
    }

    public void setColorFilter(ColorFilter f) {}
}
