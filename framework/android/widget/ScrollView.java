package android.widget;

import android.content.Context;
import android.graphics.Rect;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import opti.Drag;

public class ScrollView extends FrameLayout {
    private boolean fill, smooth = true;
    private int saved = -1;
    private final Drag drag = new Drag(true) {
        protected boolean move(int d) {
            int from = getScrollY();
            scrollTo(getScrollX(), from + d);
            return d == 0 || getScrollY() != from;
        }
    };

    public ScrollView(Context c) {
        this(c, null);
    }

    public ScrollView(Context c, AttributeSet a) {
        this(c, a, android.R.attr.scrollViewStyle);
    }

    public ScrollView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public ScrollView(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (opti$attrs != null) fill = opti$attrs.bool("fillViewport", false);
    }

    public void addView(View v, int at, ViewGroup.LayoutParams p) {
        if (getChildCount() > 0) throw new IllegalStateException("ScrollView can host only one direct child");
        super.addView(v, at, p);
    }

    public void setFillViewport(boolean on) {
        fill = on;
        requestLayout();
    }

    public boolean isFillViewport() {
        return fill;
    }

    public void setSmoothScrollingEnabled(boolean on) {
        smooth = on;
    }

    public boolean isSmoothScrollingEnabled() {
        return smooth;
    }

    public boolean shouldDelayChildPressedState() {
        return true;
    }

    public int getMaxScrollAmount() {
        return getHeight() / 2;
    }

    protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        if (!fill || MeasureSpec.getMode(h) == MeasureSpec.UNSPECIFIED || getChildCount() == 0) return;
        View v = getChildAt(0);
        MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
        int room = getMeasuredHeight() - getPaddingTop() - getPaddingBottom() - p.topMargin - p.bottomMargin;
        if (v.getMeasuredHeight() < room) v.measure(MeasureSpec.makeMeasureSpec(v.getMeasuredWidth(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(room, MeasureSpec.EXACTLY));
    }

    protected void measureChildWithMargins(View v, int w, int usedW, int h, int usedH) {
        MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
        v.measure(getChildMeasureSpec(w, getPaddingLeft() + getPaddingRight() + p.leftMargin + p.rightMargin, p.width), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        int at = saved >= 0 ? saved : getScrollY();
        saved = -1;
        scrollTo(getScrollX(), at);
        View f = changed ? findFocus() : null;
        if (f != null && f != this) show(f);
    }

    private int range() {
        if (getChildCount() == 0) return 0;
        View v = getChildAt(0);
        return Math.max(0, v.getHeight() + ((MarginLayoutParams) v.getLayoutParams()).bottomMargin + v.getTop() + getPaddingBottom() - getHeight());
    }

    public void scrollTo(int x, int y) {
        super.scrollTo(0, Math.max(0, Math.min(y, range())));
    }

    public final void smoothScrollTo(int x, int y) {
        smoothScrollBy(x - getScrollX(), y - getScrollY());
    }

    public final void smoothScrollBy(int dx, int dy) {
        drag.glide(Math.max(0, Math.min(getScrollY() + dy, range())) - getScrollY());
    }

    public void fling(int speed) {
        if (range() > 0) drag.fling(speed);
    }

    private boolean by(int d) {
        int to = Math.max(0, Math.min(getScrollY() + d, range()));
        if (to == getScrollY()) return false;
        if (smooth) smoothScrollBy(0, d);
        else scrollTo(0, to);
        return true;
    }

    public boolean fullScroll(int direction) {
        return by(direction == FOCUS_DOWN ? range() - getScrollY() : -getScrollY());
    }

    public boolean pageScroll(int direction) {
        return by(direction == FOCUS_DOWN ? getHeight() : -getHeight());
    }

    public boolean arrowScroll(int direction) {
        View f = findFocus(), v = focusSearch(f == null ? this : f, direction);
        if (v != null && v != this && v.getParent() != null && inside(v)) return v.requestFocus(direction);
        return by(direction == FOCUS_DOWN ? getMaxScrollAmount() : -getMaxScrollAmount());
    }

    private boolean inside(View v) {
        for (Object p = v.getParent(); p instanceof View; p = ((View) p).getParent()) if (p == this) return true;
        return false;
    }

    public boolean executeKeyEvent(KeyEvent e) {
        if (range() == 0 || e.getAction() != KeyEvent.ACTION_DOWN) return false;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_UP:
                return e.isAltPressed() ? fullScroll(FOCUS_UP) : arrowScroll(FOCUS_UP);
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return e.isAltPressed() ? fullScroll(FOCUS_DOWN) : arrowScroll(FOCUS_DOWN);
            case KeyEvent.KEYCODE_PAGE_UP:
                return pageScroll(FOCUS_UP);
            case KeyEvent.KEYCODE_PAGE_DOWN:
                return pageScroll(FOCUS_DOWN);
        }
        return false;
    }

    public boolean dispatchKeyEvent(KeyEvent e) {
        return super.dispatchKeyEvent(e) || executeKeyEvent(e);
    }

    protected int computeScrollDeltaToGetChildRectOnScreen(Rect r) {
        int top = getScrollY(), bottom = top + getHeight();
        if (getChildCount() == 0 || r.top >= top && r.bottom <= bottom) return 0;
        return r.height() > getHeight() || r.top < top ? r.top - top : r.bottom - bottom;
    }

    private void show(View v) {
        Rect r = new Rect();
        v.getFocusedRect(r);
        requestChildRectangleOnScreen(v, r, true);
    }

    public boolean requestChildRectangleOnScreen(View v, Rect from, boolean now) {
        Rect r = new Rect(from);
        offsetDescendantRectToMyCoords(v, r);
        int d = computeScrollDeltaToGetChildRectOnScreen(r);
        if (d == 0) return false;
        if (now || !smooth) scrollTo(0, getScrollY() + d);
        else smoothScrollBy(0, d);
        return true;
    }

    public void requestChildFocus(View v, View focused) {
        super.requestChildFocus(v, focused);
        if (focused != null && getHeight() > 0) show(focused);
    }

    protected int computeVerticalScrollRange() {
        return getChildCount() == 0 ? getHeight() : range() + getHeight();
    }

    public boolean onInterceptTouchEvent(MotionEvent e) {
        return drag.intercept(e) && range() > 0;
    }

    public boolean onTouchEvent(MotionEvent e) {
        return isEnabled() && drag.touch(e);
    }

    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        drag.stop();
    }

    protected Parcelable onSaveInstanceState() {
        return new Place(super.onSaveInstanceState(), getScrollY());
    }

    protected void onRestoreInstanceState(Parcelable p) {
        if (p instanceof Place) saved = ((Place) p).at;
        super.onRestoreInstanceState(p instanceof Place ? ((Place) p).getSuperState() : p);
    }

    static final class Place extends BaseSavedState {
        final int at;

        Place(Parcelable above, int at) {
            super(above);
            this.at = at;
        }
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.ScrollView";
    }
}
