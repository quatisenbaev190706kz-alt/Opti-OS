package android.view;

/** One finger. */
public final class MotionEvent extends InputEvent {
    public static final int ACTION_DOWN = 0, ACTION_UP = 1, ACTION_MOVE = 2, ACTION_CANCEL = 3, ACTION_OUTSIDE = 4;
    public static final int ACTION_POINTER_DOWN = 5, ACTION_POINTER_UP = 6, ACTION_HOVER_MOVE = 7, ACTION_SCROLL = 8, ACTION_HOVER_ENTER = 9, ACTION_HOVER_EXIT = 10;
    public static final int ACTION_MASK = 0xff, ACTION_POINTER_INDEX_MASK = 0xff00, ACTION_POINTER_INDEX_SHIFT = 8;
    public static final int TOOL_TYPE_UNKNOWN = 0, TOOL_TYPE_FINGER = 1, TOOL_TYPE_STYLUS = 2, TOOL_TYPE_MOUSE = 3, TOOL_TYPE_ERASER = 4;
    public static final int BUTTON_PRIMARY = 1, BUTTON_SECONDARY = 2, BUTTON_TERTIARY = 4, INVALID_POINTER_ID = -1;
    public static final int AXIS_X = 0, AXIS_Y = 1, AXIS_PRESSURE = 2, AXIS_SIZE = 3;

    public static final class PointerCoords {
        public float x, y, pressure, size, orientation, toolMajor, toolMinor, touchMajor, touchMinor;

        public PointerCoords() {}

        public PointerCoords(PointerCoords o) {
            copyFrom(o);
        }

        public void copyFrom(PointerCoords o) {
            x = o.x;
            y = o.y;
            pressure = o.pressure;
            size = o.size;
        }

        public void clear() {
            x = y = pressure = size = 0;
        }
    }

    public static final class PointerProperties {
        public int id, toolType;
    }

    private int action, meta;
    private float x, y, rawX, rawY;
    private long downTime, eventTime;

    public static MotionEvent obtain(long down, long time, int action, float x, float y, int meta) {
        MotionEvent e = new MotionEvent();
        e.downTime = down;
        e.eventTime = time;
        e.action = action;
        e.x = e.rawX = x;
        e.y = e.rawY = y;
        e.meta = meta;
        return e;
    }

    public static MotionEvent obtain(long down, long time, int action, float x, float y, float pressure, float size, int meta, float px, float py, int device, int edges) {
        return obtain(down, time, action, x, y, meta);
    }

    public static MotionEvent obtain(long down, long time, int action, int n, PointerProperties[] p, PointerCoords[] c, int meta, int buttons, float px, float py, int device, int edges, int source, int flags) {
        return obtain(down, time, action, c[0].x, c[0].y, meta);
    }

    public static MotionEvent obtain(MotionEvent o) {
        MotionEvent e = obtain(o.downTime, o.eventTime, o.action, o.x, o.y, o.meta);
        e.rawX = o.rawX;
        e.rawY = o.rawY;
        return e;
    }

    public static MotionEvent obtainNoHistory(MotionEvent o) {
        return obtain(o);
    }

    public int getDeviceId() {
        return 0;
    }

    public int getSource() {
        return InputDevice.SOURCE_TOUCHSCREEN;
    }

    public void setSource(int s) {}

    public int getAction() {
        return action;
    }

    public int getActionMasked() {
        return action & ACTION_MASK;
    }

    public int getActionIndex() {
        return (action & ACTION_POINTER_INDEX_MASK) >> ACTION_POINTER_INDEX_SHIFT;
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

    private static void one(int pointer) {
        if (pointer != 0) throw new IllegalArgumentException("pointerIndex out of range");
    }

    public float getX(int pointer) {
        one(pointer);
        return x;
    }

    public float getY(int pointer) {
        one(pointer);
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

    public int getToolType(int pointer) {
        return TOOL_TYPE_FINGER;
    }

    public float getPressure() {
        return 1;
    }

    public float getPressure(int pointer) {
        return 1;
    }

    public float getSize() {
        return 0.1f;
    }

    public float getSize(int pointer) {
        return 0.1f;
    }

    public float getTouchMajor() {
        return opti.Theme.dp(20);
    }

    public float getTouchMajor(int pointer) {
        return getTouchMajor();
    }

    public float getTouchMinor() {
        return getTouchMajor();
    }

    public float getTouchMinor(int pointer) {
        return getTouchMajor();
    }

    public float getOrientation() {
        return 0;
    }

    public float getOrientation(int pointer) {
        return 0;
    }

    public float getXPrecision() {
        return 1;
    }

    public float getYPrecision() {
        return 1;
    }

    public float getAxisValue(int axis) {
        return axis == AXIS_X ? x : axis == AXIS_Y ? y : axis == AXIS_PRESSURE ? 1 : 0;
    }

    public float getAxisValue(int axis, int pointer) {
        return getAxisValue(axis);
    }

    public void getPointerCoords(int i, PointerCoords out) {
        out.x = x;
        out.y = y;
        out.pressure = 1;
    }

    public void getPointerProperties(int i, PointerProperties out) {
        out.id = 0;
        out.toolType = TOOL_TYPE_FINGER;
    }

    public int getHistorySize() {
        return 0;
    }

    public float getHistoricalX(int at) {
        return x;
    }

    public float getHistoricalY(int at) {
        return y;
    }

    public float getHistoricalX(int pointer, int at) {
        return x;
    }

    public float getHistoricalY(int pointer, int at) {
        return y;
    }

    public long getHistoricalEventTime(int at) {
        return eventTime;
    }

    public float getHistoricalPressure(int at) {
        return 1;
    }

    public float getHistoricalPressure(int pointer, int at) {
        return 1;
    }

    public float getHistoricalSize(int at) {
        return getSize();
    }

    public float getHistoricalSize(int pointer, int at) {
        return getSize();
    }

    public float getHistoricalTouchMajor(int pointer, int at) {
        return getTouchMajor();
    }

    public float getHistoricalTouchMinor(int pointer, int at) {
        return getTouchMajor();
    }

    public float getHistoricalOrientation(int pointer, int at) {
        return 0;
    }

    public float getHistoricalAxisValue(int axis, int pointer, int at) {
        return getAxisValue(axis);
    }

    public long getEventTime() {
        return eventTime;
    }

    public long getDownTime() {
        return downTime;
    }

    public int getMetaState() {
        return meta;
    }

    public int getButtonState() {
        return 0;
    }

    public int getActionButton() {
        return 0;
    }

    public boolean isButtonPressed(int b) {
        return false;
    }

    public int getEdgeFlags() {
        return 0;
    }

    public int getFlags() {
        return 0;
    }

    public void offsetLocation(float dx, float dy) {
        x += dx;
        y += dy;
    }

    public void setLocation(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void transform(android.graphics.Matrix m) {
        float[] p = {x, y};
        m.mapPoints(p);
        setLocation(p[0], p[1]);
    }

    public void recycle() {}

    public static String actionToString(int a) {
        String[] n = {"ACTION_DOWN", "ACTION_UP", "ACTION_MOVE", "ACTION_CANCEL", "ACTION_OUTSIDE"};
        return a >= 0 && a < n.length ? n[a] : String.valueOf(a);
    }

    public String toString() {
        return "MotionEvent { action=" + actionToString(action) + ", x=" + x + ", y=" + y + " }";
    }
}
