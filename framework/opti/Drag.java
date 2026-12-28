package opti;

import android.os.Handler;
import android.view.MotionEvent;
import android.view.VelocityTracker;

/** Scrolling along one axis: follows the finger, then coasts. */
public abstract class Drag implements Runnable {
    public static final int IDLE = 0, FINGER = 1, COASTS = 2;

    private final boolean vertical;
    private final Handler handler = new Handler();
    private final VelocityTracker tracker = VelocityTracker.obtain();
    private float last, speed, goal;
    private boolean dragging;
    private int state;
    private long at;

    public Drag(boolean vertical) {
        this.vertical = vertical;
    }

    /** Moves the content by d pixels; false if it is at its end. */
    protected abstract boolean move(int d);

    /** Tells when it starts to follow the finger, to coast, or stops. */
    protected void onState(int s) {}

    private void state(int s) {
        if (s == state) return;
        state = s;
        onState(s);
    }

    private float along(MotionEvent e) {
        return vertical ? e.getRawY() : e.getRawX();
    }

    /** For onInterceptTouchEvent: true once the finger is clearly scrolling. */
    public boolean intercept(MotionEvent e) {
        tracker.addMovement(e);
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            dragging = speed != 0 || goal != 0;
            stop();
            last = along(e);
            if (dragging) state(FINGER);
        } else if (e.getAction() == MotionEvent.ACTION_MOVE && !dragging) {
            dragging = Math.abs(along(e) - last) > Theme.dp(8);
            if (dragging) {
                last = along(e);
                state(FINGER);
            }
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
            fling(-(vertical ? tracker.getYVelocity() : tracker.getXVelocity()));
        } else if (e.getAction() == MotionEvent.ACTION_CANCEL) {
            stop();
        }
        return true;
    }

    /** Coasts from a speed in pixels per second. */
    public void fling(float v) {
        stop();
        speed = v;
        if (v == 0) return;
        at = System.nanoTime();
        state(COASTS);
        handler.postDelayed(this, 16);
    }

    /** Glides a distance. */
    public void glide(float d) {
        stop();
        goal = d;
        if (d == 0) return;
        at = System.nanoTime();
        state(COASTS);
        handler.postDelayed(this, 16);
    }

    public void stop() {
        speed = goal = 0;
        handler.removeCallbacks(this);
        state(IDLE);
    }

    public void run() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - at) / 1e9f);
        at = now;
        boolean more;
        if (goal != 0) {
            int d = Math.round(goal * (1 - (float) Math.exp(-14 * dt)));
            if (d == 0) d = goal > 0 ? 1 : -1;
            if (Math.abs(d) > Math.abs(goal)) d = (int) goal;
            goal -= d;
            more = move(d) && Math.abs(goal) >= 1;
        } else {
            more = move(Math.round(speed * dt)) && Math.abs(speed) > Theme.dp(25);
            speed *= (float) Math.exp(-2.2f * dt);
        }
        if (more) handler.postDelayed(this, 16);
        else stop();
    }
}
