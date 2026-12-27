package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import opti.Attrs;

public class LinearLayout extends ViewGroup {
    public static final int HORIZONTAL = 0, VERTICAL = 1;

    public static class LayoutParams extends MarginLayoutParams {
        public float weight;
        public int gravity = -1;

        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(int w, int h, float weight) {
            super(w, h);
            this.weight = weight;
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
            if (p instanceof LayoutParams) {
                weight = ((LayoutParams) p).weight;
                gravity = ((LayoutParams) p).gravity;
            }
        }

        public LayoutParams(Context c, AttributeSet set) {
            super(c, set);
            if (!(set instanceof Attrs)) return;
            weight = ((Attrs) set).real("layout_weight", 0);
            gravity = ((Attrs) set).num("layout_gravity", -1);
        }
    }

    private boolean vertical;
    private int gravity = Gravity.TOP | Gravity.LEFT;
    private float weightSum;
    private int content;

    public LinearLayout(Context c) {
        this(c, null);
    }

    public LinearLayout(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public LinearLayout(Context c, AttributeSet set, int style) {
        super(c, set, style);
        if (!(set instanceof Attrs)) return;
        Attrs a = (Attrs) set;
        vertical = a.num("orientation", HORIZONTAL) == VERTICAL;
        gravity = a.num("gravity", gravity);
        weightSum = a.real("weightSum", 0);
    }

    public void setOrientation(int o) {
        vertical = o == VERTICAL;
        requestLayout();
    }

    public int getOrientation() {
        return vertical ? VERTICAL : HORIZONTAL;
    }

    public void setGravity(int g) {
        gravity = g;
        requestLayout();
    }

    public void setWeightSum(float w) {
        weightSum = w;
        requestLayout();
    }

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return new LayoutParams(p);
    }

    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(vertical ? LayoutParams.MATCH_PARENT : LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    // "Along" is the direction children follow each other in, "across" the other one.

    private static int along(boolean vertical, LayoutParams p) {
        return vertical ? p.topMargin + p.bottomMargin : p.leftMargin + p.rightMargin;
    }

    private void measure(View v, int along, int across) {
        if (vertical) v.measure(across, along);
        else v.measure(along, across);
    }

    protected void onMeasure(int w, int h) {
        int spec = vertical ? h : w, cross = vertical ? w : h;
        int pad = vertical ? getPaddingTop() + getPaddingBottom() : getPaddingLeft() + getPaddingRight();
        int crossPad = vertical ? getPaddingLeft() + getPaddingRight() : getPaddingTop() + getPaddingBottom();
        boolean exact = MeasureSpec.getMode(spec) == MeasureSpec.EXACTLY;
        int used = 0, most = 0;
        float weights = 0;
        boolean stretch = false;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            int size = vertical ? p.height : p.width, across = vertical ? p.width : p.height;
            int m = along(vertical, p), cm = along(!vertical, p);
            weights += p.weight;
            used += m;
            stretch |= across == LayoutParams.MATCH_PARENT;
            if (p.weight > 0 && size == 0 && exact) continue;
            measure(v, getChildMeasureSpec(spec, pad + used, size == 0 && p.weight > 0 ? LayoutParams.WRAP_CONTENT : size), getChildMeasureSpec(cross, crossPad + cm, across));
            used += vertical ? v.getMeasuredHeight() : v.getMeasuredWidth();
            most = Math.max(most, cm + (vertical ? v.getMeasuredWidth() : v.getMeasuredHeight()));
        }
        int min = vertical ? getSuggestedMinimumHeight() : getSuggestedMinimumWidth();
        int size = resolveSize(Math.max(used + pad, min), spec), spare = size - pad - used;
        if (weights > 0 && (spare != 0 || exact)) {
            float left = weightSum > 0 ? weightSum : weights;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                LayoutParams p = (LayoutParams) v.getLayoutParams();
                if (v.getVisibility() == GONE || p.weight <= 0) continue;
                boolean fresh = (vertical ? p.height : p.width) == 0 && exact;
                int share = (int) (spare * p.weight / left), was = vertical ? v.getMeasuredHeight() : v.getMeasuredWidth();
                left -= p.weight;
                spare -= share;
                int now = Math.max(0, fresh ? share : was + share), cm = along(!vertical, p);
                measure(v, MeasureSpec.makeMeasureSpec(now, MeasureSpec.EXACTLY), getChildMeasureSpec(cross, crossPad + cm, vertical ? p.width : p.height));
                most = Math.max(most, cm + (vertical ? v.getMeasuredWidth() : v.getMeasuredHeight()));
            }
        }
        int crossMin = vertical ? getSuggestedMinimumWidth() : getSuggestedMinimumHeight();
        int crossSize = resolveSize(Math.max(most + crossPad, crossMin), cross);
        content = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            if (stretch && MeasureSpec.getMode(cross) != MeasureSpec.EXACTLY && (vertical ? p.width : p.height) == LayoutParams.MATCH_PARENT) {
                int now = MeasureSpec.makeMeasureSpec(vertical ? v.getMeasuredHeight() : v.getMeasuredWidth(), MeasureSpec.EXACTLY);
                measure(v, now, MeasureSpec.makeMeasureSpec(Math.max(0, crossSize - crossPad - along(!vertical, p)), MeasureSpec.EXACTLY));
            }
            content += along(vertical, p) + (vertical ? v.getMeasuredHeight() : v.getMeasuredWidth());
        }
        setMeasuredDimension(vertical ? crossSize : size, vertical ? size : crossSize);
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l - getPaddingLeft() - getPaddingRight(), h = b - t - getPaddingTop() - getPaddingBottom();
        int x = getPaddingLeft() + (vertical ? 0 : Gravity.place(Gravity.horizontal(gravity), w, content));
        int y = getPaddingTop() + (vertical ? Gravity.place(Gravity.vertical(gravity), h, content) : 0);
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            int g = p.gravity == -1 ? gravity : p.gravity, vw = v.getMeasuredWidth(), vh = v.getMeasuredHeight();
            int cx = x + p.leftMargin, cy = y + p.topMargin;
            if (vertical) cx += Gravity.place(Gravity.horizontal(g), w - p.leftMargin - p.rightMargin, vw);
            else cy += Gravity.place(Gravity.vertical(g), h - p.topMargin - p.bottomMargin, vh);
            v.layout(cx, cy, cx + vw, cy + vh);
            if (vertical) y += vh + p.topMargin + p.bottomMargin;
            else x += vw + p.leftMargin + p.rightMargin;
        }
    }
}
