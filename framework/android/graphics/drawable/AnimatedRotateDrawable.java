package android.graphics.drawable;

import android.graphics.Canvas;
import android.os.SystemClock;

/** Keeps turning while it is shown. */
public class AnimatedRotateDrawable extends RotateDrawable implements Animatable {
    float degrees() {
        invalidateSelf();
        return SystemClock.uptimeMillis() % 1200 * 0.3f;
    }

    public void draw(Canvas c) {
        super.draw(c);
    }

    public void start() {}
    public void stop() {}

    public boolean isRunning() {
        return true;
    }
}
