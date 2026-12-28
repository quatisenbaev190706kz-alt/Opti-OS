package opti;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** What the standard widgets are drawn with: buttons, the line below a text field, check marks. */
class Face extends Drawable {
    static final int BUTTON = 0, LINE = 1, CHECK = 2, RADIO = 3;

    private final Paint paint = new Paint(), tint = new Paint();
    private final int kind;
    private final Theme theme;
    private int alpha = 255;

    Face(int kind, Theme t) {
        this.kind = kind;
        theme = t;
    }

    public boolean isStateful() {
        return true;
    }

    protected boolean onStateChange(int[] s) {
        invalidateSelf();
        return true;
    }

    private boolean is(int state) {
        for (int s : getState()) if (s == state) return true;
        return false;
    }

    public int getIntrinsicWidth() {
        return kind >= CHECK ? Theme.px(32) : -1;
    }

    public int getIntrinsicHeight() {
        return kind >= CHECK ? Theme.px(32) : -1;
    }

    public boolean getPadding(Rect r) {
        if (kind == BUTTON) r.set(Theme.px(12), Theme.px(8), Theme.px(12), Theme.px(8));
        else if (kind == LINE) r.set(Theme.px(4), Theme.px(10), Theme.px(4), Theme.px(12));
        else return super.getPadding(r);
        return true;
    }

    public void draw(Canvas c) {
        paint.setColorFilter(opti$filter());
        RectF r = new RectF(getBounds());
        boolean on = is(Drawables.ENABLED);
        switch (kind) {
            case BUTTON:
                r.inset(Theme.dp(4), Theme.dp(4));
                float rad = Theme.dp(12);
                fill(on ? theme.button : theme.button & 0xffffff | 0x60000000);
                c.drawRoundRect(r, rad, rad, paint);
                if (!is(Drawables.PRESSED)) return;
                tint.setColor(theme.press);
                c.drawRoundRect(r, rad, rad, tint);
                return;
            case LINE:
                float h = Theme.dp(is(Drawables.FOCUSED) ? 2 : 1), y = r.bottom - Theme.dp(6);
                fill(is(Drawables.FOCUSED) ? theme.accent : theme.line);
                c.drawRect(r.left, y - h, r.right, y, paint);
                return;
        }
        float s = Theme.dp(1), x = r.centerX(), y = r.centerY();
        boolean checked = is(Drawables.CHECKED);
        int k = checked ? theme.accent : theme.faint;
        fill(on ? k : k & 0xffffff | 0x60000000);
        if (kind == RADIO) {
            stroke(2 * s);
            c.drawCircle(x, y, 9 * s, paint);
            paint.setStyle(Paint.Style.FILL);
            if (checked) c.drawCircle(x, y, 5 * s, paint);
            return;
        }
        r.set(x - 9 * s, y - 9 * s, x + 9 * s, y + 9 * s);
        if (!checked) {
            stroke(2 * s);
            r.inset(s, s);
            c.drawRoundRect(r, 3 * s, 3 * s, paint);
            return;
        }
        c.drawRoundRect(r, 4 * s, 4 * s, paint);
        tint.setColor(theme.onAccent);
        tint.setStrokeWidth(2 * s);
        c.drawLine(x - 4.5f * s, y, x - 1.5f * s, y + 3.5f * s, tint);
        c.drawLine(x - 1.5f * s, y + 3.5f * s, x + 5 * s, y - 4 * s, tint);
    }

    private void fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        if (alpha < 255) paint.setAlpha(paint.getAlpha() * alpha / 255);
    }

    private void stroke(float w) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(w);
    }

    public void setAlpha(int a) {
        alpha = a;
        invalidateSelf();
    }
}
