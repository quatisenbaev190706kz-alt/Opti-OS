package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;

/** What a &lt;shape&gt; resource becomes. */
public class GradientDrawable extends Drawable {
    public static final int RECTANGLE = 0, OVAL = 1, LINE = 2, RING = 3;
    public static final int LINEAR_GRADIENT = 0, RADIAL_GRADIENT = 1, SWEEP_GRADIENT = 2;

    public enum Orientation { TOP_BOTTOM, TR_BL, RIGHT_LEFT, BR_TL, BOTTOM_TOP, BL_TR, LEFT_RIGHT, TL_BR }

    private final Paint paint = new Paint();
    private int shape, width = -1, height = -1, alpha = 255, kind, strokeWidth;
    private ColorStateList fill, stroke;
    private int[] colors;
    private Orientation orientation = Orientation.TOP_BOTTOM;
    private float radius, dash, gap, gradientRadius = 0.5f, centerX = 0.5f, centerY = 0.5f;
    private boolean ownRadius, useLevel;
    private float[] radii;
    private Rect padding;
    // Of a ring: parts of the width, or pixels where those are not negative.
    private float innerPart = 3, thickPart = 9;
    private int inner = -1, thick = -1;

    public GradientDrawable() {}

    public GradientDrawable(Orientation o, int[] colors) {
        orientation = o;
        setColors(colors);
    }

    public void setColor(int c) {
        setColor(ColorStateList.valueOf(c));
    }

    public void setColor(ColorStateList c) {
        fill = c;
        colors = null;
        invalidateSelf();
    }

    public ColorStateList getColor() {
        return fill;
    }

    public void setColors(int[] c) {
        colors = c == null ? null : c.length == 1 ? new int[] {c[0], c[0]} : c.clone();
        invalidateSelf();
    }

    public int[] getColors() {
        return colors == null ? null : colors.clone();
    }

    public void setOrientation(Orientation o) {
        orientation = o;
        invalidateSelf();
    }

    public Orientation getOrientation() {
        return orientation;
    }

    public void setGradientType(int t) {
        kind = t;
        invalidateSelf();
    }

    public int getGradientType() {
        return kind;
    }

    public void setGradientRadius(float r) {
        gradientRadius = r;
        ownRadius = true;
        invalidateSelf();
    }

    /** As a part of the smaller side. */
    public void opti$gradientPart(float p) {
        gradientRadius = p;
        ownRadius = false;
    }

    public void setGradientCenter(float x, float y) {
        centerX = x;
        centerY = y;
        invalidateSelf();
    }

    public void setUseLevel(boolean on) {
        useLevel = on;
        invalidateSelf();
    }

    public void setCornerRadius(float r) {
        radius = r;
        radii = null;
        invalidateSelf();
    }

    public float getCornerRadius() {
        return radius;
    }

    public void setCornerRadii(float[] v) {
        radii = v;
        if (v == null) radius = 0;
        invalidateSelf();
    }

    public float[] getCornerRadii() {
        return radii;
    }

    public void setStroke(int w, int c) {
        setStroke(w, ColorStateList.valueOf(c), 0, 0);
    }

    public void setStroke(int w, ColorStateList c) {
        setStroke(w, c, 0, 0);
    }

    public void setStroke(int w, int c, float dash, float gap) {
        setStroke(w, ColorStateList.valueOf(c), dash, gap);
    }

    public void setStroke(int w, ColorStateList c, float dash, float gap) {
        strokeWidth = w;
        stroke = c;
        this.dash = dash;
        this.gap = gap;
        invalidateSelf();
    }

    public void setShape(int s) {
        shape = s;
        invalidateSelf();
    }

    public int getShape() {
        return shape;
    }

    public void opti$ring(int inner, int thick, float innerPart, float thickPart) {
        this.inner = inner;
        this.thick = thick;
        this.innerPart = innerPart;
        this.thickPart = thickPart;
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

    public boolean isStateful() {
        return super.isStateful() || fill != null && fill.isStateful() || stroke != null && stroke.isStateful();
    }

    protected boolean onStateChange(int[] s) {
        return isStateful();
    }

    protected boolean onLevelChange(int l) {
        invalidateSelf();
        return true;
    }

    private Shader gradient(RectF r) {
        float level = useLevel ? getLevel() / 10000f : 1;
        if (kind != LINEAR_GRADIENT) {
            float x = r.left + r.width() * centerX, y = r.top + r.height() * centerY;
            if (kind == SWEEP_GRADIENT) return new SweepGradient(x, y, colors, null);
            float rad = (ownRadius ? gradientRadius : gradientRadius * Math.min(r.width(), r.height())) * level;
            return new RadialGradient(x, y, Math.max(rad, 0.01f), colors, null, Shader.TileMode.CLAMP);
        }
        float l = r.left, t = r.top, x = r.left + r.width() * level, y = r.top + r.height() * level;
        float[] at = colors.length == 3 && centerX != 0.5f ? new float[] {0, centerX, 1} : colors.length == 3 && centerY != 0.5f ? new float[] {0, centerY, 1} : null;
        switch (orientation) {
            case TOP_BOTTOM: return new LinearGradient(l, t, l, y, colors, at, Shader.TileMode.CLAMP);
            case BOTTOM_TOP: return new LinearGradient(l, y, l, t, colors, at, Shader.TileMode.CLAMP);
            case LEFT_RIGHT: return new LinearGradient(l, t, x, t, colors, at, Shader.TileMode.CLAMP);
            case RIGHT_LEFT: return new LinearGradient(x, t, l, t, colors, at, Shader.TileMode.CLAMP);
            case TL_BR: return new LinearGradient(l, t, x, y, colors, at, Shader.TileMode.CLAMP);
            case BR_TL: return new LinearGradient(x, y, l, t, colors, at, Shader.TileMode.CLAMP);
            case TR_BL: return new LinearGradient(x, t, l, y, colors, at, Shader.TileMode.CLAMP);
            default: return new LinearGradient(l, y, x, t, colors, at, Shader.TileMode.CLAMP);
        }
    }

    private void shape(Canvas c, RectF r) {
        if (shape == OVAL) {
            c.drawOval(r, paint);
        } else if (shape == LINE) {
            if (paint.getStyle() == Paint.Style.STROKE) c.drawLine(r.left, r.centerY(), r.right, r.centerY(), paint);
        } else if (shape == RING) {
            float t = thick >= 0 ? thick : r.width() / thickPart, i = inner >= 0 ? inner : r.width() / innerPart;
            RectF o = new RectF(r.centerX() - i - t / 2, r.centerY() - i - t / 2, r.centerX() + i + t / 2, r.centerY() + i + t / 2);
            float sweep = useLevel ? 360f * getLevel() / 10000 : 360;
            if (paint.getStyle() == Paint.Style.STROKE) return;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(t);
            // A sweep gradient starts where the ring does.
            c.drawArc(o, 0, sweep, false, paint);
        } else if (radii != null) {
            Path p = new Path();
            float[] v = radii.clone();
            float most = Math.min(r.width(), r.height()) / 2;
            for (int k = 0; k < 8; k++) v[k] = Math.min(v[k], most);
            p.addRoundRect(r, v, Path.Direction.CW);
            c.drawPath(p, paint);
        } else {
            c.drawRoundRect(r, radius, radius, paint);
        }
    }

    private int color(ColorStateList l) {
        int c = l == null ? 0 : l.getColorForState(getState(), l.getDefaultColor());
        return c & 0xffffff | (c >>> 24) * alpha / 255 << 24;
    }

    public void draw(Canvas c) {
        RectF r = new RectF(getBounds());
        int line = color(stroke);
        float h = strokeWidth / 2f;
        if (line >>> 24 != 0 && strokeWidth > 0) r.inset(h, h);
        paint.setColorFilter(opti$filter());
        paint.setStyle(Paint.Style.FILL);
        if (colors != null) {
            paint.setColor(alpha << 24);
            paint.setShader(gradient(r));
        } else {
            paint.setColor(color(fill));
        }
        if (paint.getAlpha() != 0) shape(c, r);
        paint.setShader(null);
        if (line >>> 24 == 0 || strokeWidth <= 0) return;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(strokeWidth);
        paint.setColor(line);
        if (dash > 0) paint.setPathEffect(new DashPathEffect(new float[] {dash, gap}, 0));
        shape(c, r);
        paint.setPathEffect(null);
    }

    public void setAlpha(int a) {
        alpha = a;
        invalidateSelf();
    }

    public int getAlpha() {
        return alpha;
    }
}
