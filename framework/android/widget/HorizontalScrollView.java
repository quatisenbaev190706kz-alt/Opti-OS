package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import opti.Drag;

public class HorizontalScrollView extends FrameLayout {
    private final Drag drag = new Drag(false) {
        protected boolean move(int d) {
            int from = getScrollX();
            scrollTo(from + d, 0);
            return d == 0 || getScrollX() != from;
        }
    };

    public HorizontalScrollView(Context c) {
        super(c);
    }

    public HorizontalScrollView(Context c, AttributeSet a) {
        super(c, a);
    }

    public HorizontalScrollView(Context c, AttributeSet a, int style) {
        super(c, a, style);
    }

    protected void measureChildWithMargins(View v, int w, int usedW, int h, int usedH) {
        MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
        v.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), getChildMeasureSpec(h, getPaddingTop() + getPaddingBottom() + p.topMargin + p.bottomMargin, p.height));
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        scrollTo(getScrollX(), 0);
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
        scrollTo(x, y);
    }

    public boolean onInterceptTouchEvent(MotionEvent e) {
        return drag.intercept(e) && range() > 0;
    }

    public boolean onTouchEvent(MotionEvent e) {
        return drag.touch(e);
    }
}
