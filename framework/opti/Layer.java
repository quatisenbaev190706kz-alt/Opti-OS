package opti;

import android.app.Activity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

/** Something of its own on the screen: the window of an activity or a dialog, a popup. */
public final class Layer {
    /** Who gets the input before the views do. */
    public interface Events {
        boolean touch(MotionEvent e);
        boolean key(KeyEvent e);
        void focus(boolean on);
    }

    public final View view;
    public WindowManager.LayoutParams params;
    final Events events;
    /** Which activity it belongs to; the one on top if null. */
    Activity owner;
    /** Its focus while another one has the input. */
    View focus;
    boolean settled;

    public Layer(View v, WindowManager.LayoutParams p) {
        this(v, p, null);
    }

    public Layer(View v, WindowManager.LayoutParams p, Events e) {
        view = v;
        params = p;
        events = e;
    }

    boolean has(int flag) {
        return (params.flags & flag) != 0;
    }

    boolean focusable() {
        return !has(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) && view.getVisibility() == View.VISIBLE;
    }

    boolean touch(MotionEvent e) {
        return events != null ? events.touch(e) : view.dispatchTouchEvent(e);
    }

    boolean key(KeyEvent e) {
        return events != null ? events.key(e) : view.dispatchKeyEvent(e);
    }
}
