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

public class HorizontalScrollView extends FrameLayout {
    private boolean fill, smooth = true;
    private int saved = -1;
    private final Drag drag = new Drag(false) {
        protected boolean move(int d) {
            int from = getScrollX();
            scrollTo(from + d, getScrollY());
            return d == 0 || getScrollX() != from;
        }
    };

    public HorizontalScrollView(Context c) {
        this(c, null);
    }

    public HorizontalScrollView(Context c, AttributeSet a) {
        this(c, a, android.R.attr.horizontalScrollViewStyle);
    }

    public HorizontalScrollView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public HorizontalScrollView(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (opti$attrs != null) fill = opti$attrs.bool("fillViewport", false);
    }

    public void addView(View v, int at, ViewGroup.LayoutParams p) {
        if (getChildCount() > 0) throw new IllegalStateException("HorizontalScrollView can host only one direct child");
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
        return getWidth() / 2;
    }

    protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        if (!fill || MeasureSpec.getMode(w) == MeasureSpec.UNSPECIFIED || getChildCount() == 0) return;
        View v = getChildAt(0);
        MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
        int room = getMeasuredWidth() - getPaddingLeft() - getPaddingRight() - p.leftMargin - p.rightMargin;
        if (v.getMeasuredWidth() < room) v.measure(MeasureSpec.makeMeasureSpec(room, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(v.getMeasuredHeight(), MeasureSpec.EXACTLY));
    }

    protected void measureChildWithMargins(View v, int w, int usedW, int h, int usedH) {
        MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
        v.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), getChildMeasureSpec(h, getPaddingTop() + getPaddingBottom() + p.topMargin + p.bottomMargin, p.height));
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        int at = saved >= 0 ? saved : getScrollX();
        saved = -1;
        scrollTo(at, getScrollY());
    }

    private int range() {
        if (getChildCount() == 0) return 0;
        View v = getChildAt(0);
        return Math.max(0, v.getRight() + ((MarginLayoutParams) v.getLayoutParams()).rightMargin + getPaddingRight() - getWidth());
    }

    public void scrollTo(int x, int y) {
        super.scrollTo(Math.max(0, Math.min(x, range())), 0);
    }

    public final void smoothScrollTo(int x, int y) {
        smoothScrollBy(x - getScrollX(), y - getScrollY());
    }

    public final void smoothScrollBy(int dx, int dy) {
        drag.glide(Math.max(0, Math.min(getScrollX() + dx, range())) - getScrollX());
    }

    public void fling(int speed) {
        if (range() > 0) drag.fling(speed);
    }

    private boolean by(int d) {
        int to = Math.max(0, Math.min(getScrollX() + d, range()));
        if (to == getScrollX()) return false;
        if (smooth) smoothScrollBy(d, 0);
        else scrollTo(to, 0);
        return true;
    }

    public boolean fullScroll(int direction) {
        return by(direction == FOCUS_RIGHT ? range() - getScrollX() : -getScrollX());
    }

    public boolean pageScroll(int direction) {
        return by(direction == FOCUS_RIGHT ? getWidth() : -getWidth());
    }

    public boolean arrowScroll(int direction) {
        return by(direction == FOCUS_RIGHT ? getMaxScrollAmount() : -getMaxScrollAmount());
    }

    public boolean executeKeyEvent(KeyEvent e) {
        if (range() == 0 || e.getAction() != KeyEvent.ACTION_DOWN) return false;
        if (e.getKeyCode() == KeyEvent.KEYCODE_DPAD_LEFT) return arrowScroll(FOCUS_LEFT);
        return e.getKeyCode() == KeyEvent.KEYCODE_DPAD_RIGHT && arrowScroll(FOCUS_RIGHT);
    }

    public boolean dispatchKeyEvent(KeyEvent e) {
        return super.dispatchKeyEvent(e) || executeKeyEvent(e);
    }

    protected int computeScrollDeltaToGetChildRectOnScreen(Rect r) {
        int left = getScrollX(), right = left + getWidth();
        if (getChildCount() == 0 || r.left >= left && r.right <= right) return 0;
        return r.width() > getWidth() || r.left < left ? r.left - left : r.right - right;
    }

    public boolean requestChildRectangleOnScreen(View v, Rect from, boolean now) {
        Rect r = new Rect(from);
        offsetDescendantRectToMyCoords(v, r);
        int d = computeScrollDeltaToGetChildRectOnScreen(r);
        if (d == 0) return false;
        if (now || !smooth) scrollTo(getScrollX() + d, 0);
        else smoothScrollBy(d, 0);
        return true;
    }

    public void requestChildFocus(View v, View focused) {
        super.requestChildFocus(v, focused);
        if (focused == null || getWidth() == 0) return;
        Rect r = new Rect();
        focused.getFocusedRect(r);
        requestChildRectangleOnScreen(focused, r, true);
    }

    protected int computeHorizontalScrollRange() {
        return getChildCount() == 0 ? getWidth() : range() + getWidth();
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
        return new ScrollView.Place(super.onSaveInstanceState(), getScrollX());
    }

    protected void onRestoreInstanceState(Parcelable p) {
        if (p instanceof ScrollView.Place) saved = ((ScrollView.Place) p).at;
        super.onRestoreInstanceState(p instanceof ScrollView.Place ? ((ScrollView.Place) p).getSuperState() : p);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.HorizontalScrollView";
    }
}
