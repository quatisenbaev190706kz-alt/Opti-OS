package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import opti.Attrs;
import opti.Theme;

/** A bar if there is a progress to show, a turning ring if not. */
public class ProgressBar extends View {
    private int max = 100, progress;
    private boolean bar, endless;
    private final Paint paint = new Paint();

    public ProgressBar(Context c) {
        this(c, null);
    }

    public ProgressBar(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public ProgressBar(Context c, AttributeSet set, int style) {
        super(c, set, style);
        endless = style == 0;
        if (!(set instanceof Attrs)) return;
        Attrs a = (Attrs) set;
        max = a.num("max", 100);
        progress = a.num("progress", 0);
        // The style that makes it a bar is not visible here; these give it away.
        endless = a.bool("indeterminate", !a.has("max") && !a.has("progress"));
    }

    public int getMax() {
        return max;
    }

    public void setMax(int m) {
        max = Math.max(0, m);
        endless = false;
        requestLayout();
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int p) {
        p = Math.max(0, Math.min(max, p));
        if (endless) requestLayout();
        endless = false;
        if (p == progress) return;
        progress = p;
        invalidate();
    }

    public final void incrementProgressBy(int d) {
        setProgress(progress + d);
    }

    public boolean isIndeterminate() {
        return endless;
    }

    public void setIndeterminate(boolean on) {
        endless = on;
        requestLayout();
    }

    protected void onMeasure(int w, int h) {
        int pw = getPaddingLeft() + getPaddingRight(), ph = getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(Theme.px(endless ? 48 : 160) + pw, w), resolveSize(Theme.px(endless ? 48 : 16) + ph, h));
    }

    protected void onDraw(Canvas c) {
        float d = Theme.dp(1), y = (getPaddingTop() + getHeight() - getPaddingBottom()) / 2f;
        if (endless) {
            float x = (getPaddingLeft() + getWidth() - getPaddingRight()) / 2f, r = Math.min(getWidth() - getPaddingLeft() - getPaddingRight(), getHeight() - getPaddingTop() - getPaddingBottom()) / 2f - 4 * d;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4 * d);
            paint.setColor(Theme.ACCENT);
            c.drawArc(x - r, y - r, x + r, y + r, SystemClock.uptimeMillis() % 1000 * 0.36f, 270, false, paint);
            postInvalidateDelayed(32);
            return;
        }
        float l = getPaddingLeft(), r = getWidth() - getPaddingRight();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Theme.LINE);
        c.drawRoundRect(l, y - 2 * d, r, y + 2 * d, 2 * d, 2 * d, paint);
        paint.setColor(Theme.ACCENT);
        if (max > 0 && progress > 0) c.drawRoundRect(l, y - 2 * d, l + (r - l) * progress / max, y + 2 * d, 2 * d, 2 * d, paint);
    }
}
