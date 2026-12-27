package opti;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** The background of a standard button: rounded, darker while pressed. */
public class Face extends Drawable {
    private final Paint paint = new Paint();
    private final int color;

    public Face(int color) {
        this.color = color;
    }

    public boolean isStateful() {
        return true;
    }

    protected boolean onStateChange(int[] s) {
        return true;
    }

    public void draw(Canvas c) {
        boolean on = false, pressed = false;
        for (int s : getState()) {
            on |= s == Drawables.ENABLED;
            pressed |= s == Drawables.PRESSED;
        }
        RectF r = new RectF(getBounds());
        r.inset(Theme.dp(4), Theme.dp(4));
        float rad = Theme.dp(12);
        paint.setColor(on ? color : color & 0xffffff | 0x60000000);
        c.drawRoundRect(r, rad, rad, paint);
        if (!pressed) return;
        paint.setColor(Theme.PRESS);
        c.drawRoundRect(r, rad, rad, paint);
    }

    public void setAlpha(int a) {}
    public void setColorFilter(ColorFilter f) {}
}
