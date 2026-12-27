package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Rect;
import java.util.ArrayList;

public class StateListDrawable extends Drawable {
    private final ArrayList<int[]> states = new ArrayList<int[]>();
    private final ArrayList<Drawable> items = new ArrayList<Drawable>();
    private Drawable now;

    /** A negative state means "not in that state". */
    public void addState(int[] when, Drawable d) {
        states.add(when);
        items.add(d);
        onStateChange(getState());
    }

    private static boolean matches(int[] when, int[] s) {
        for (int w : when) {
            boolean on = false;
            for (int x : s) on |= x == Math.abs(w);
            if (on != w > 0) return false;
        }
        return true;
    }

    protected boolean onStateChange(int[] s) {
        Drawable old = now;
        now = null;
        for (int i = 0; i < items.size() && now == null; i++) if (matches(states.get(i), s)) now = items.get(i);
        if (now != null) now.setBounds(getBounds());
        return old != now;
    }

    public Drawable getCurrent() {
        return now;
    }

    public boolean isStateful() {
        return true;
    }

    protected void onBoundsChange(Rect r) {
        if (now != null) now.setBounds(r);
    }

    public void draw(Canvas c) {
        if (now != null) now.draw(c);
    }

    public int getIntrinsicWidth() {
        return items.isEmpty() ? -1 : items.get(0).getIntrinsicWidth();
    }

    public int getIntrinsicHeight() {
        return items.isEmpty() ? -1 : items.get(0).getIntrinsicHeight();
    }

    public boolean getPadding(Rect r) {
        return now != null ? now.getPadding(r) : super.getPadding(r);
    }

    public void setAlpha(int a) {
        for (Drawable d : items) d.setAlpha(a);
    }

    public void setColorFilter(ColorFilter f) {}
}
