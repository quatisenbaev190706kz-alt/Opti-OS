package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;

public class ColorDrawable extends Drawable {
    private final Paint paint = new Paint();
    private int color, alpha = 255;

    public ColorDrawable() {
        this(0);
    }

    public ColorDrawable(int color) {
        this.color = color;
    }

    /** With the alpha that was set. */
    public int getColor() {
        return color & 0xffffff | (color >>> 24) * alpha / 255 << 24;
    }

    public void setColor(int c) {
        color = c;
        invalidateSelf();
    }

    public void draw(Canvas c) {
        paint.setColor(getColor());
        paint.setColorFilter(opti$filter());
        if (paint.getAlpha() != 0) c.drawRect(getBounds(), paint);
    }

    public void setAlpha(int a) {
        alpha = a;
        invalidateSelf();
    }

    public int getAlpha() {
        return getColor() >>> 24;
    }

    public int getOpacity() {
        int a = getAlpha();
        return a == 255 ? PixelFormat.OPAQUE : a == 0 ? PixelFormat.TRANSPARENT : PixelFormat.TRANSLUCENT;
    }

    public ConstantState getConstantState() {
        return new ConstantState() {
            public Drawable newDrawable() {
                return new ColorDrawable(color);
            }
        };
    }
}
