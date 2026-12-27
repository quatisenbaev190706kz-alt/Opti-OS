package android.view;

import android.content.Context;
import android.os.Handler;

public class GestureDetector {
    public interface OnGestureListener {
        boolean onDown(MotionEvent e);
        void onShowPress(MotionEvent e);
        boolean onSingleTapUp(MotionEvent e);
        boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy);
        void onLongPress(MotionEvent e);
        boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy);
    }

    public interface OnDoubleTapListener {
        boolean onSingleTapConfirmed(MotionEvent e);
        boolean onDoubleTap(MotionEvent e);
        boolean onDoubleTapEvent(MotionEvent e);
    }

    public static class SimpleOnGestureListener implements OnGestureListener, OnDoubleTapListener {
        public boolean onDown(MotionEvent e) {
            return false;
        }

        public void onShowPress(MotionEvent e) {}

        public boolean onSingleTapUp(MotionEvent e) {
            return false;
        }

        public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
            return false;
        }

        public void onLongPress(MotionEvent e) {}

        public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
            return false;
        }

        public boolean onSingleTapConfirmed(MotionEvent e) {
            return false;
        }

        public boolean onDoubleTap(MotionEvent e) {
            return false;
        }

        public boolean onDoubleTapEvent(MotionEvent e) {
            return false;
        }
    }

    private final OnGestureListener listener;
    private OnDoubleTapListener taps;
    private final Handler handler = new Handler();
    private final VelocityTracker speed = VelocityTracker.obtain();
    private MotionEvent down, lastTap;
    private float x, y;
    private boolean moved, longPressed, second;

    private final Runnable longPress = new Runnable() {
        public void run() {
            longPressed = true;
            listener.onLongPress(down);
        }
    };
    private final Runnable single = new Runnable() {
        public void run() {
            taps.onSingleTapConfirmed(lastTap);
            lastTap = null;
        }
    };

    public GestureDetector(Context c, OnGestureListener l) {
        listener = l;
        if (l instanceof OnDoubleTapListener) taps = (OnDoubleTapListener) l;
    }

    public GestureDetector(Context c, OnGestureListener l, Handler h) {
        this(c, l);
    }

    public void setOnDoubleTapListener(OnDoubleTapListener l) {
        taps = l;
    }

    public void setIsLongpressEnabled(boolean on) {}

    public boolean onTouchEvent(MotionEvent e) {
        speed.addMovement(e);
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN: {
                x = e.getX();
                y = e.getY();
                moved = longPressed = second = false;
                boolean r = false;
                if (taps != null && lastTap != null && e.getEventTime() - lastTap.getEventTime() < ViewConfiguration.getDoubleTapTimeout()) {
                    handler.removeCallbacks(single);
                    second = true;
                    r = taps.onDoubleTap(lastTap);
                    lastTap = null;
                }
                down = MotionEvent.obtain(e);
                handler.postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
                return r | listener.onDown(e);
            }
            case MotionEvent.ACTION_MOVE: {
                if (down == null || longPressed) return false;
                float dx = x - e.getX(), dy = y - e.getY();
                if (!moved && Math.hypot(dx, dy) < ViewConfiguration.get(null).getScaledTouchSlop()) return false;
                moved = true;
                handler.removeCallbacks(longPress);
                x = e.getX();
                y = e.getY();
                return listener.onScroll(down, e, dx, dy);
            }
            case MotionEvent.ACTION_UP: {
                handler.removeCallbacks(longPress);
                if (down == null || longPressed) return false;
                if (!moved) {
                    boolean r = listener.onSingleTapUp(e);
                    if (taps != null && !second) {
                        lastTap = MotionEvent.obtain(e);
                        handler.postDelayed(single, ViewConfiguration.getDoubleTapTimeout());
                    }
                    return r;
                }
                speed.computeCurrentVelocity(1000);
                float vx = speed.getXVelocity(), vy = speed.getYVelocity();
                return Math.max(Math.abs(vx), Math.abs(vy)) > ViewConfiguration.get(null).getScaledMinimumFlingVelocity() && listener.onFling(down, e, vx, vy);
            }
            default:
                handler.removeCallbacks(longPress);
                down = null;
                return false;
        }
    }
}
