package android.graphics.drawable;

import android.graphics.Canvas;
import android.os.SystemClock;

/** Fades from the first of its layers to the second. */
public class TransitionDrawable extends LayerDrawable {
    private long start;
    private int time;
    private float from, to;
    private boolean cross;

    public TransitionDrawable(Drawable[] v) {
        super(v);
    }

    private float now() {
        if (time <= 0) return to;
        float t = Math.min(1, (float) (SystemClock.uptimeMillis() - start) / time);
        return from + (to - from) * t;
    }

    public void startTransition(int ms) {
        go(0, 1, ms);
    }

    public void reverseTransition(int ms) {
        go(now(), to == 1 ? 0 : 1, ms);
    }

    public void resetTransition() {
        go(0, 0, 0);
    }

    private void go(float a, float b, int ms) {
        from = a;
        to = b;
        time = ms;
        start = SystemClock.uptimeMillis();
        invalidateSelf();
    }

    public void setCrossFadeEnabled(boolean on) {
        cross = on;
    }

    public boolean isCrossFadeEnabled() {
        return cross;
    }

    public void draw(Canvas c) {
        float t = now();
        int a = Math.round(255 * t);
        if (a < 255 || !cross) {
            getDrawable(0).setAlpha(cross ? 255 - a : 255);
            getDrawable(0).draw(c);
        }
        if (a > 0) {
            getDrawable(1).setAlpha(a);
            getDrawable(1).draw(c);
        }
        if (t != to) invalidateSelf();
    }
}
