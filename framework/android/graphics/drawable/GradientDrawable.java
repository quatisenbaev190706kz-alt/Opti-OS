package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;

/** A shape with one colour; of a gradient, it shows the middle colour. */
public class GradientDrawable extends Drawable {
    public static final int RECTANGLE = 0, OVAL = 1, LINE = 2, RING = 3;

    public enum Orientation { TOP_BOTTOM, TR_BL, RIGHT_LEFT, BR_TL, BOTTOM_TOP, BL_TR, LEFT_RIGHT, TL_BR }

    private final Paint fill = new Paint(), stroke = new Paint();
    private int shape, width = -1, height = -1;
    private float radius;
    private Rect padding;

    public GradientDrawable() {
        fill.setColor(0);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setColor(0);
    }

    public GradientDrawable(Orientation o, int[] colors) {
        this();
        setColors(colors);
    }

    public void setColor(int c) {
        fill.setColor(c);
        invalidateSelf();
    }

    public void setColors(int[] c) {
        int x = c[0], y = c[c.length - 1];
        setColor(c.length % 2 == 1 ? c[c.length / 2] : Color.argb((Color.alpha(x) + Color.alpha(y)) / 2, (Color.red(x) + Color.red(y)) / 2, (Color.green(x) + Color.green(y)) / 2, (Color.blue(x) + Color.blue(y)) / 2));
    }

    public void setCornerRadius(float r) {
        radius = r;
        invalidateSelf();
    }

    /** One radius for all corners: the largest. */
    public void setCornerRadii(float[] v) {
        radius = 0;
        if (v != null) for (float r : v) radius = Math.max(radius, r);
        invalidateSelf();
    }

    public void setStroke(int w, int c) {
        stroke.setStrokeWidth(w);
        stroke.setColor(w > 0 ? c : 0);
        invalidateSelf();
    }

    public void setShape(int s) {
        shape = s;
        invalidateSelf();
    }

    public void setSize(int w, int h) {
        width = w;
        height = h;
    }

    public void setPadding(int l, int t, int r, int b) {
        padding = new Rect(l, t, r, b);
    }

    public boolean getPadding(Rect r) {
        if (padding == null) return super.getPadding(r);
        r.set(padding);
        return true;
    }

    public int getIntrinsicWidth() {
        return width;
    }

    public int getIntrinsicHeight() {
        return height;
    }

    public void draw(Canvas c) {
        RectF r = new RectF(getBounds());
        float h = stroke.getStrokeWidth() / 2;
        if (stroke.getAlpha() != 0) r.inset(h, h);
        for (int i = 0; i < 2; i++) {
            Paint p = i == 0 ? fill : stroke;
            if (p.getAlpha() == 0) continue;
            if (shape == OVAL) c.drawOval(r, p);
            else if (shape == LINE) c.drawLine(r.left, r.centerY(), r.right, r.centerY(), p);
            else c.drawRoundRect(r, radius, radius, p);
        }
    }

    public void setAlpha(int a) {
        fill.setAlpha(a);
        invalidateSelf();
    }

    public void setColorFilter(ColorFilter f) {}
}
