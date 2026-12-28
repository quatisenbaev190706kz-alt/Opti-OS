package android.view;

import android.graphics.Rect;

/** Lets a view be touched in a wider area than its own. */
public class TouchDelegate {
    public static final int ABOVE = 1, BELOW = 2, TO_LEFT = 4, TO_RIGHT = 8;

    private final Rect area;
    private final View view;
    private boolean on;

    public TouchDelegate(Rect area, View v) {
        this.area = area;
        view = v;
    }

    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) on = area.contains((int) e.getX(), (int) e.getY());
        if (!on) return false;
        boolean in = area.contains((int) e.getX(), (int) e.getY());
        MotionEvent m = MotionEvent.obtain(e);
        // Inside is the middle of the view, outside far away from it.
        if (in) m.setLocation(view.getWidth() / 2f, view.getHeight() / 2f);
        else m.setLocation(-1e4f, -1e4f);
        return view.dispatchTouchEvent(m);
    }
}
