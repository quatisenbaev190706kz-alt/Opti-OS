package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import opti.Theme;

public class SeekBar extends ProgressBar {
    public interface OnSeekBarChangeListener {
        void onProgressChanged(SeekBar b, int progress, boolean fromUser);
        void onStartTrackingTouch(SeekBar b);
        void onStopTrackingTouch(SeekBar b);
    }

    private OnSeekBarChangeListener listener;
    private boolean finger;

    public SeekBar(Context c) {
        this(c, null);
    }

    public SeekBar(Context c, AttributeSet a) {
        super(c, a);
        super.setIndeterminate(false);
        if (getPaddingLeft() + getPaddingRight() == 0) setPadding(Theme.px(16), getPaddingTop(), Theme.px(16), getPaddingBottom());
    }

    public void setOnSeekBarChangeListener(OnSeekBarChangeListener l) {
        listener = l;
    }

    public void setProgress(int p) {
        int old = getProgress();
        super.setProgress(p);
        if (listener != null && getProgress() != old) listener.onProgressChanged(this, getProgress(), finger);
    }

    protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        setMeasuredDimension(getMeasuredWidth(), resolveSize(Theme.px(32) + getPaddingTop() + getPaddingBottom(), h));
    }

    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled()) return false;
        finger = true;
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            if (listener != null) listener.onStartTrackingTouch(this);
        }
        float room = getWidth() - getPaddingLeft() - getPaddingRight();
        if (e.getAction() != MotionEvent.ACTION_CANCEL && room > 0) setProgress(Math.round((e.getX() - getPaddingLeft()) / room * getMax()));
        if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
            if (listener != null) listener.onStopTrackingTouch(this);
        }
        finger = false;
        return true;
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float room = getWidth() - getPaddingLeft() - getPaddingRight();
        Paint p = new Paint();
        p.setColor(Theme.ACCENT);
        c.drawCircle(getPaddingLeft() + (getMax() == 0 ? 0 : room * getProgress() / getMax()), (getPaddingTop() + getHeight() - getPaddingBottom()) / 2f, Theme.dp(10), p);
    }
}
