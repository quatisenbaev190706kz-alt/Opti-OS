package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;

public class ColorDrawable extends Drawable {
    private final Paint paint = new Paint();

    public ColorDrawable() {}

    public ColorDrawable(int color) {
        paint.setColor(color);
    }

    public int getColor() {
        return paint.getColor();
    }

    public void setColor(int c) {
        paint.setColor(c);
        invalidateSelf();
    }

    public void draw(Canvas c) {
        if (paint.getAlpha() != 0) c.drawRect(getBounds(), paint);
    }

    public void setAlpha(int a) {
        paint.setAlpha(a);
        invalidateSelf();
    }

    public void setColorFilter(ColorFilter f) {}
}
