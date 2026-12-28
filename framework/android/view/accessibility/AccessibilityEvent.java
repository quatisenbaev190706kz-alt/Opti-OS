package android.view.accessibility;

public final class AccessibilityEvent extends AccessibilityRecord implements android.os.Parcelable {
    public static final int TYPE_VIEW_CLICKED = 1, TYPE_VIEW_LONG_CLICKED = 2, TYPE_VIEW_SELECTED = 4, TYPE_VIEW_FOCUSED = 8, TYPE_VIEW_TEXT_CHANGED = 16, TYPE_WINDOW_STATE_CHANGED = 32, TYPE_ANNOUNCEMENT = 0x4000, TYPE_WINDOW_CONTENT_CHANGED = 0x800, TYPE_VIEW_SCROLLED = 0x1000;

    private int type;
    private CharSequence pkg;
    private long time;

    private AccessibilityEvent() {}

    public static AccessibilityEvent obtain() {
        return new AccessibilityEvent();
    }

    public static AccessibilityEvent obtain(int type) {
        AccessibilityEvent e = new AccessibilityEvent();
        e.type = type;
        return e;
    }

    public int getEventType() {
        return type;
    }

    public void setEventType(int t) {
        type = t;
    }

    public CharSequence getPackageName() {
        return pkg;
    }

    public void setPackageName(CharSequence s) {
        pkg = s;
    }

    public long getEventTime() {
        return time;
    }

    public void setEventTime(long ms) {
        time = ms;
    }

    public void setContentChangeTypes(int t) {}
    public void setAction(int a) {}
    public void setMovementGranularity(int g) {}
}
