package opti;

import android.os.Handler;
import android.view.MotionEvent;
import android.view.VelocityTracker;

/** Scrolling along one axis: follows the finger, then coasts. */
public abstract class Drag implements Runnable {
    private final boolean vertical;
    private final Handler handler = new Handler();
    private final VelocityTracker tracker = VelocityTracker.obtain();
    private float last, speed;
    private boolean dragging;
    private long at;

    public Drag(boolean vertical) {
        this.vertical = vertical;
    }

    /** Moves the content by d pixels; false if it is at its end. */
    protected abstract boolean move(int d);

    private float along(MotionEvent e) {
        return vertical ? e.getRawY() : e.getRawX();
    }

    /** For onInterceptTouchEvent: true once the finger is clearly scrolling. */
    public boolean intercept(MotionEvent e) {
        tracker.addMovement(e);
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            dragging = speed != 0;
            stop();
            last = along(e);
        } else if (e.getAction() == MotionEvent.ACTION_MOVE && !dragging) {
            dragging = Math.abs(along(e) - last) > Theme.dp(8);
            if (dragging) last = along(e);
        }
        return dragging;
    }

    /** For onTouchEvent, after intercept() has seen the event or not. */
    public boolean touch(MotionEvent e) {
        intercept(e);
        if (e.getAction() == MotionEvent.ACTION_MOVE && dragging) {
            int d = Math.round(last - along(e));
            last -= d;
            if (d != 0) move(d);
        }
        if (e.getAction() == MotionEvent.ACTION_UP && dragging) {
            tracker.computeCurrentVelocity(1000);
            speed = -(vertical ? tracker.getYVelocity() : tracker.getXVelocity());
            at = System.nanoTime();
            handler.postDelayed(this, 16);
        }
        return true;
    }

    public void stop() {
        speed = 0;
        handler.removeCallbacks(this);
    }

    public void run() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - at) / 1e9f);
        at = now;
        boolean more = move(Math.round(speed * dt));
        speed *= (float) Math.exp(-2.2f * dt);
        if (more && Math.abs(speed) > Theme.dp(25)) handler.postDelayed(this, 16);
        else speed = 0;
    }
}
