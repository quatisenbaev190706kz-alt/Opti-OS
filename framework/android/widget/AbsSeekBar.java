package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MotionEvent;
import opti.Drawables;
import opti.Theme;

/** A bar that can be dragged. */
public abstract class AbsSeekBar extends ProgressBar {
    private Drawable thumb;
    private int offset, step = 1;
    private boolean split;
    private ColorStateList thumbTint;
    /** Set by a RatingBar that only shows. */
    boolean still;

    public AbsSeekBar(Context c) {
        this(c, null);
    }

    public AbsSeekBar(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public AbsSeekBar(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public AbsSeekBar(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (opti$attrs == null) return;
        thumbTint = opti$attrs.colors("thumbTint");
        if (opti$attrs.has("thumb")) setThumb(Drawables.get(opti$attrs, "thumb"));
        if (opti$attrs.has("thumbOffset")) offset = opti$attrs.px("thumbOffset", 0);
    }

    public void setThumb(Drawable d) {
        if (thumb != null) thumb.setCallback(null);
        thumb = d;
        if (d != null) {
            d.setCallback(this);
            if (d.isStateful()) d.setState(getDrawableState());
            if (thumbTint != null) d.setTintList(thumbTint);
            offset = d.getIntrinsicWidth() / 2;
        }
        requestLayout();
        invalidate();
    }

    public Drawable getThumb() {
        return thumb;
    }

    public void setThumbTintList(ColorStateList c) {
        thumbTint = c;
        if (thumb != null) thumb.setTintList(c);
        invalidate();
    }

    public ColorStateList getThumbTintList() {
        return thumbTint;
    }

    public void setThumbTintMode(PorterDuff.Mode m) {
        if (thumb != null) thumb.setTintMode(m);
    }

    public PorterDuff.Mode getThumbTintMode() {
        return null;
    }

    public int getThumbOffset() {
        return offset;
    }

    public void setThumbOffset(int px) {
        offset = px;
        invalidate();
    }

    public void setSplitTrack(boolean on) {
        split = on;
    }

    public boolean getSplitTrack() {
        return split;
    }

    public void setKeyProgressIncrement(int n) {
        step = Math.abs(n);
    }

    public int getKeyProgressIncrement() {
        return step;
    }

    public void setMax(int m) {
        super.setMax(m);
        if (step == 0 || getMax() / step > 20) step = Math.max(1, Math.round(getMax() / 20f));
    }

    protected boolean verifyDrawable(Drawable d) {
        return d != null && d == thumb || super.verifyDrawable(d);
    }

    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (thumb != null && thumb.isStateful()) thumb.setState(getDrawableState());
    }

    protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        int tall = thumb == null ? this instanceof SeekBar ? Theme.px(32) : 0 : thumb.getIntrinsicHeight();
        setMeasuredDimension(getMeasuredWidth(), resolveSize(Math.max(tall + getPaddingTop() + getPaddingBottom(), getMeasuredHeight()), h));
    }

    void onStart() {}
    void onStop() {}

    public boolean onTouchEvent(MotionEvent e) {
        if (still || !isEnabled()) return false;
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            setPressed(true);
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            onStart();
        }
        float room = getWidth() - getPaddingLeft() - getPaddingRight();
        if (e.getAction() != MotionEvent.ACTION_CANCEL && room > 0) opti$progress(opti$at((e.getX() - getPaddingLeft()) / room), true);
        if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
            setPressed(false);
            onStop();
        }
        return true;
    }

    /** The progress a place on the bar stands for, from 0 to 1. */
    int opti$at(float part) {
        return Math.round(Math.max(0, Math.min(1, part)) * getMax());
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        int d = code == KeyEvent.KEYCODE_DPAD_LEFT ? -step : code == KeyEvent.KEYCODE_DPAD_RIGHT ? step : 0;
        return d != 0 && isEnabled() && !still && opti$progress(getProgress() + d, true) || super.onKeyDown(code, e);
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float room = getWidth() - getPaddingLeft() - getPaddingRight(), x = getPaddingLeft() + (getMax() == 0 ? 0 : room * getProgress() / getMax());
        float y = (getPaddingTop() + getHeight() - getPaddingBottom()) / 2f;
        if (thumb != null) {
            int w = thumb.getIntrinsicWidth(), h = thumb.getIntrinsicHeight();
            int left = Math.round(getPaddingLeft() - offset + (room - w + 2 * offset) * (getMax() == 0 ? 0 : (float) getProgress() / getMax()));
            thumb.setBounds(left, Math.round(y - h / 2f), left + w, Math.round(y - h / 2f) + h);
            thumb.draw(c);
        } else if (this instanceof SeekBar) {
            Theme t = Theme.of(getContext());
            Paint p = new Paint();
            p.setColor(thumbTint != null ? thumbTint.getDefaultColor() : isEnabled() ? t.accent : t.faint);
            c.drawCircle(x, y, Theme.dp(isPressed() ? 12 : 10), p);
        }
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.AbsSeekBar";
    }
}
