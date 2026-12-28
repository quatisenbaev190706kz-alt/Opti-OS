package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/** Clicks again and again as long as it is held. */
public class ZoomButton extends ImageButton implements View.OnLongClickListener {
    private long speed = 1000;
    private boolean held;
    private final Runnable again = new Runnable() {
        public void run() {
            if (!held || !isEnabled()) return;
            callOnClick();
            postDelayed(this, speed);
        }
    };

    public ZoomButton(Context c) {
        this(c, null);
    }

    public ZoomButton(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public ZoomButton(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public ZoomButton(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        setOnLongClickListener(this);
    }

    public void setZoomSpeed(long ms) {
        speed = ms;
    }

    public boolean onLongClick(View v) {
        held = true;
        post(again);
        return true;
    }

    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) held = false;
        return super.onTouchEvent(e);
    }
}
