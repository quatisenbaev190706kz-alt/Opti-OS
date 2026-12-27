package android.view;

/** One finger. */
public final class MotionEvent {
    public static final int ACTION_DOWN = 0, ACTION_UP = 1, ACTION_MOVE = 2, ACTION_CANCEL = 3, ACTION_OUTSIDE = 4;
    public static final int ACTION_POINTER_DOWN = 5, ACTION_POINTER_UP = 6;
    public static final int ACTION_MASK = 0xff;

    private int action;
    private float x, y, rawX, rawY;
    private long downTime, eventTime;

    public static MotionEvent obtain(long down, long time, int action, float x, float y, int meta) {
        MotionEvent e = new MotionEvent();
        e.downTime = down;
        e.eventTime = time;
        e.action = action;
        e.x = e.rawX = x;
        e.y = e.rawY = y;
        return e;
    }

    public static MotionEvent obtain(MotionEvent o) {
        MotionEvent e = obtain(o.downTime, o.eventTime, o.action, o.x, o.y, 0);
        e.rawX = o.rawX;
        e.rawY = o.rawY;
        return e;
    }

    public int getAction() {
        return action;
    }

    public int getActionMasked() {
        return action;
    }

    public int getActionIndex() {
        return 0;
    }

    public void setAction(int a) {
        action = a;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getX(int pointer) {
        return x;
    }

    public float getY(int pointer) {
        return y;
    }

    public float getRawX() {
        return rawX;
    }

    public float getRawY() {
        return rawY;
    }

    public int getPointerCount() {
        return 1;
    }

    public int getPointerId(int i) {
        return 0;
    }

    public int findPointerIndex(int id) {
        return id == 0 ? 0 : -1;
    }

    public float getPressure() {
        return 1;
    }

    public int getHistorySize() {
        return 0;
    }

    public long getEventTime() {
        return eventTime;
    }

    public long getDownTime() {
        return downTime;
    }

    public void offsetLocation(float dx, float dy) {
        x += dx;
        y += dy;
    }

    public void setLocation(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void recycle() {}

    public String toString() {
        return "MotionEvent { action=" + action + ", x=" + x + ", y=" + y + " }";
    }
}
