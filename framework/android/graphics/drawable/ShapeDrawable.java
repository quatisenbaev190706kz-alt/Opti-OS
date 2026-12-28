package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.shapes.Shape;

public class ShapeDrawable extends Drawable {
    public abstract static class ShaderFactory {
        public abstract Shader resize(int w, int h);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Shape shape;
    private int width, height, alpha = 255;
    private Rect padding;
    private ShaderFactory factory;

    public ShapeDrawable() {}

    public ShapeDrawable(Shape s) {
        shape = s;
    }

    public Shape getShape() {
        return shape;
    }

    public void setShape(Shape s) {
        shape = s;
        resize();
    }

    public void setShaderFactory(ShaderFactory f) {
        factory = f;
    }

    public ShaderFactory getShaderFactory() {
        return factory;
    }

    public Paint getPaint() {
        return paint;
    }

    public void setPadding(int l, int t, int r, int b) {
        padding = new Rect(l, t, r, b);
        invalidateSelf();
    }

    public void setPadding(Rect r) {
        padding = r == null ? null : new Rect(r);
    }

    public boolean getPadding(Rect r) {
        if (padding == null) return super.getPadding(r);
        r.set(padding);
        return true;
    }

    public void setIntrinsicWidth(int w) {
        width = w;
        invalidateSelf();
    }

    public void setIntrinsicHeight(int h) {
        height = h;
        invalidateSelf();
    }

    public int getIntrinsicWidth() {
        return width;
    }

    public int getIntrinsicHeight() {
        return height;
    }

    private void resize() {
        Rect b = getBounds();
        if (shape != null) shape.resize(b.width(), b.height());
        if (factory != null) paint.setShader(factory.resize(b.width(), b.height()));
        invalidateSelf();
    }

    protected void onBoundsChange(Rect b) {
        resize();
    }

    protected void onDraw(Shape s, Canvas c, Paint p) {
        s.draw(c, p);
    }

    public void draw(Canvas c) {
        Rect b = getBounds();
        int was = paint.getAlpha();
        android.graphics.ColorFilter own = paint.getColorFilter(), f = opti$filter();
        paint.setAlpha(was * alpha / 255);
        if (f != null) paint.setColorFilter(f);
        if (shape == null) {
            c.drawRect(b, paint);
        } else {
            c.save();
            c.translate(b.left, b.top);
            onDraw(shape, c, paint);
            c.restore();
        }
        paint.setAlpha(was);
        paint.setColorFilter(own);
    }

    public void setAlpha(int a) {
        alpha = a;
        invalidateSelf();
    }

    public int getAlpha() {
        return alpha;
    }
}
