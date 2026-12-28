package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import opti.Attrs;

public class FrameLayout extends ViewGroup {
    public static class LayoutParams extends MarginLayoutParams {
        public int gravity = -1;

        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(int w, int h, int gravity) {
            super(w, h);
            this.gravity = gravity;
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }

        public LayoutParams(MarginLayoutParams p) {
            super(p);
        }

        public LayoutParams(LayoutParams p) {
            super((MarginLayoutParams) p);
            gravity = p.gravity;
        }

        public LayoutParams(Context c, AttributeSet a) {
            super(c, a);
            gravity = Attrs.from(a).num("layout_gravity", -1);
        }
    }

    private boolean all;

    public FrameLayout(Context c) {
        this(c, null);
    }

    public FrameLayout(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public FrameLayout(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public FrameLayout(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (opti$attrs != null) all = opti$attrs.bool("measureAllChildren", false);
    }

    public void setMeasureAllChildren(boolean on) {
        all = on;
    }

    public boolean getMeasureAllChildren() {
        return all;
    }

    @Deprecated
    public boolean getConsiderGoneChildrenWhenMeasuring() {
        return all;
    }

    public boolean shouldDelayChildPressedState() {
        return false;
    }

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams ? new LayoutParams((LayoutParams) p) : p instanceof MarginLayoutParams ? new LayoutParams((MarginLayoutParams) p) : new LayoutParams(p);
    }

    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }

    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    protected void onMeasure(int w, int h) {
        int mw = 0, mh = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE && !all) continue;
            measureChildWithMargins(v, w, 0, h, 0);
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            mw = Math.max(mw, v.getMeasuredWidth() + p.leftMargin + p.rightMargin);
            mh = Math.max(mh, v.getMeasuredHeight() + p.topMargin + p.bottomMargin);
        }
        int ow = resolveSize(Math.max(mw + getPaddingLeft() + getPaddingRight(), getSuggestedMinimumWidth()), w);
        int oh = resolveSize(Math.max(mh + getPaddingTop() + getPaddingBottom(), getSuggestedMinimumHeight()), h);
        setMeasuredDimension(ow, oh);
        // Children that fill a parent which wraps its content: now the size is known.
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            ViewGroup.LayoutParams p = v.getLayoutParams();
            boolean again = p.width == LayoutParams.MATCH_PARENT && MeasureSpec.getMode(w) != MeasureSpec.EXACTLY;
            again |= p.height == LayoutParams.MATCH_PARENT && MeasureSpec.getMode(h) != MeasureSpec.EXACTLY;
            if (v.getVisibility() == GONE && !all || !again) continue;
            measureChildWithMargins(v, MeasureSpec.makeMeasureSpec(ow, MeasureSpec.EXACTLY), 0, MeasureSpec.makeMeasureSpec(oh, MeasureSpec.EXACTLY), 0);
        }
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int x0 = getPaddingLeft(), y0 = getPaddingTop(), w = r - l - x0 - getPaddingRight(), h = b - t - y0 - getPaddingBottom();
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            int g = p.gravity == -1 ? Gravity.TOP | Gravity.LEFT : p.gravity, vw = v.getMeasuredWidth(), vh = v.getMeasuredHeight();
            int x = x0 + p.leftMargin + Gravity.place(Gravity.horizontal(g), w - p.leftMargin - p.rightMargin, vw);
            int y = y0 + p.topMargin + Gravity.place(Gravity.vertical(g), h - p.topMargin - p.bottomMargin, vh);
            v.layout(x, y, x + vw, y + vh);
        }
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.FrameLayout";
    }
}
