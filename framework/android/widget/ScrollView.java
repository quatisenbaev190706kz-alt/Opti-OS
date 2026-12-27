package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import opti.Attrs;
import opti.Drag;

public class ScrollView extends FrameLayout {
    private boolean fill;
    private final Drag drag = new Drag(true) {
        protected boolean move(int d) {
            int from = getScrollY();
            scrollTo(0, from + d);
            return d == 0 || getScrollY() != from;
        }
    };

    public ScrollView(Context c) {
        this(c, null);
    }

    public ScrollView(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public ScrollView(Context c, AttributeSet a, int style) {
        super(c, a, style);
        if (a instanceof Attrs) fill = ((Attrs) a).bool("fillViewport", false);
    }

    public void setFillViewport(boolean on) {
        fill = on;
        requestLayout();
    }

    protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        if (!fill || MeasureSpec.getMode(h) == MeasureSpec.UNSPECIFIED || getChildCount() == 0) return;
        View v = getChildAt(0);
        int room = getMeasuredHeight() - getPaddingTop() - getPaddingBottom();
        if (v.getMeasuredHeight() < room) v.measure(MeasureSpec.makeMeasureSpec(v.getMeasuredWidth(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(room, MeasureSpec.EXACTLY));
    }

    protected void measureChildWithMargins(View v, int w, int usedW, int h, int usedH) {
        MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
        v.measure(getChildMeasureSpec(w, getPaddingLeft() + getPaddingRight() + p.leftMargin + p.rightMargin, p.width), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        scrollTo(0, getScrollY());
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
        scrollTo(x, y);
    }

    public final void smoothScrollBy(int dx, int dy) {
        scrollTo(0, getScrollY() + dy);
    }

    public boolean fullScroll(int direction) {
        scrollTo(0, direction == 130 ? range() : 0);
        return true;
    }

    public boolean onInterceptTouchEvent(MotionEvent e) {
        return drag.intercept(e) && range() > 0;
    }

    public boolean onTouchEvent(MotionEvent e) {
        return drag.touch(e);
    }

    protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
    }
}
