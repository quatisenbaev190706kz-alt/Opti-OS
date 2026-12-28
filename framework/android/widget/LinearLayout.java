package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import opti.Attrs;
import opti.Drawables;

public class LinearLayout extends ViewGroup {
    public static final int HORIZONTAL = 0, VERTICAL = 1;
    public static final int SHOW_DIVIDER_NONE = 0, SHOW_DIVIDER_BEGINNING = 1, SHOW_DIVIDER_MIDDLE = 2, SHOW_DIVIDER_END = 4;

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
        }

        public LayoutParams(MarginLayoutParams p) {
            super(p);
        }

        public LayoutParams(LayoutParams p) {
            super((MarginLayoutParams) p);
            weight = p.weight;
            gravity = p.gravity;
        }

        public LayoutParams(Context c, AttributeSet set) {
            super(c, set);
            Attrs a = Attrs.from(set);
            weight = a.real("layout_weight", 0);
            gravity = a.num("layout_gravity", -1);
        }

        public String debug(String s) {
            return s + "LinearLayout.LayoutParams={width=" + width + ", height=" + height + " weight=" + weight + "}";
        }
    }

    private boolean vertical, aligned, largest;
    private int gravity = Gravity.TOP | Gravity.LEFT, content, show, dividerPad, baseChild = -1;
    private float weightSum;
    private Drawable divider;
    /** How far the lowest first line of a row is from its top. */
    private int base;

    public LinearLayout(Context c) {
        this(c, null);
    }

    public LinearLayout(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public LinearLayout(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public LinearLayout(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        Attrs a = opti$attrs;
        aligned = true;
        if (a == null) return;
        vertical = a.num("orientation", HORIZONTAL) == VERTICAL;
        if (a.has("gravity")) setGravity(a.num("gravity", gravity));
        weightSum = a.real("weightSum", 0);
        aligned = a.bool("baselineAligned", true);
        largest = a.bool("measureWithLargestChild", false);
        baseChild = a.num("baselineAlignedChildIndex", -1);
        show = a.num("showDividers", 0);
        dividerPad = a.px("dividerPadding", 0);
        divider = Drawables.get(a, "divider");
    }

    public void setOrientation(int o) {
        if (vertical == (o == VERTICAL)) return;
        vertical = o == VERTICAL;
        requestLayout();
    }

    public int getOrientation() {
        return vertical ? VERTICAL : HORIZONTAL;
    }

    public void setGravity(int g) {
        if ((g & Gravity.HORIZONTAL_GRAVITY_MASK) == 0) g |= Gravity.LEFT;
        if ((g & Gravity.VERTICAL_GRAVITY_MASK) == 0) g |= Gravity.TOP;
        gravity = g;
        requestLayout();
    }

    final int opti$gravity() {
        return gravity;
    }

    public void setHorizontalGravity(int g) {
        setGravity(gravity & ~Gravity.HORIZONTAL_GRAVITY_MASK | g & Gravity.HORIZONTAL_GRAVITY_MASK);
    }

    public void setVerticalGravity(int g) {
        setGravity(gravity & ~Gravity.VERTICAL_GRAVITY_MASK | g & Gravity.VERTICAL_GRAVITY_MASK);
    }

    public void setWeightSum(float w) {
        weightSum = Math.max(0, w);
    }

    public float getWeightSum() {
        return weightSum;
    }

    public void setBaselineAligned(boolean on) {
        aligned = on;
    }

    public boolean isBaselineAligned() {
        return aligned;
    }

    public void setBaselineAlignedChildIndex(int i) {
        baseChild = i;
    }

    public int getBaselineAlignedChildIndex() {
        return baseChild;
    }

    public void setMeasureWithLargestChildEnabled(boolean on) {
        largest = on;
    }

    public boolean isMeasureWithLargestChildEnabled() {
        return largest;
    }

    public void setShowDividers(int s) {
        if (show != s) requestLayout();
        show = s;
    }

    public int getShowDividers() {
        return show;
    }

    public void setDividerDrawable(Drawable d) {
        divider = d;
        setWillNotDraw(d == null);
        requestLayout();
    }

    public Drawable getDividerDrawable() {
        return divider;
    }

    public void setDividerPadding(int px) {
        dividerPad = px;
    }

    public int getDividerPadding() {
        return dividerPad;
    }

    public boolean shouldDelayChildPressedState() {
        return false;
    }

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams ? new LayoutParams((LayoutParams) p) : p instanceof MarginLayoutParams ? new LayoutParams((MarginLayoutParams) p) : new LayoutParams(p);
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

    private int length(View v) {
        return vertical ? v.getMeasuredHeight() : v.getMeasuredWidth();
    }

    private int wide(View v) {
        return vertical ? v.getMeasuredWidth() : v.getMeasuredHeight();
    }

    private void measure(View v, int along, int across) {
        if (vertical) v.measure(across, along);
        else v.measure(along, across);
    }

    private int thick() {
        return divider == null || show == 0 ? 0 : Math.max(0, vertical ? divider.getIntrinsicHeight() : divider.getIntrinsicWidth());
    }

    /** Whether there is a divider before this child, or after the last one. */
    private boolean divided(int i) {
        if (thick() == 0) return false;
        boolean before = false, after = false;
        for (int k = 0; k < getChildCount(); k++) {
            if (getChildAt(k).getVisibility() == GONE) continue;
            before |= k < i;
            after |= k >= i;
        }
        return after ? (show & (before ? SHOW_DIVIDER_MIDDLE : SHOW_DIVIDER_BEGINNING)) != 0 : before && (show & SHOW_DIVIDER_END) != 0;
    }

    private boolean onLine(LayoutParams p) {
        int g = p.gravity < 0 ? gravity : p.gravity;
        return !vertical && aligned && p.height != LayoutParams.MATCH_PARENT && Gravity.vertical(g) == Gravity.TOP;
    }

    protected void onMeasure(int w, int h) {
        int spec = vertical ? h : w, cross = vertical ? w : h, n = getChildCount();
        int pad = vertical ? getPaddingTop() + getPaddingBottom() : getPaddingLeft() + getPaddingRight();
        int crossPad = vertical ? getPaddingLeft() + getPaddingRight() : getPaddingTop() + getPaddingBottom();
        boolean exact = MeasureSpec.getMode(spec) == MeasureSpec.EXACTLY, stretch = false;
        int used = 0, biggest = 0, lines = 0;
        float weights = 0;
        for (int i = 0; i < n; i++) if (getChildAt(i).getVisibility() != GONE && divided(i)) lines += thick();
        if (divided(n)) lines += thick();
        used += lines;
        for (int i = 0; i < n; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            int size = vertical ? p.height : p.width, across = vertical ? p.width : p.height;
            weights += p.weight;
            used += along(vertical, p);
            stretch |= across == LayoutParams.MATCH_PARENT;
            if (p.weight > 0 && size == 0 && exact) continue;
            // Children with weights share what is left: the ones after them come first.
            measure(v, getChildMeasureSpec(spec, pad + (weights == 0 ? used : along(vertical, p)), size == 0 && p.weight > 0 ? LayoutParams.WRAP_CONTENT : size), getChildMeasureSpec(cross, crossPad + along(!vertical, p), across));
            used += length(v);
            biggest = Math.max(biggest, length(v));
        }
        if (largest && !exact && weights > 0) {
            used = lines;
            for (int i = 0; i < n; i++) {
                View v = getChildAt(i);
                if (v.getVisibility() == GONE) continue;
                LayoutParams p = (LayoutParams) v.getLayoutParams();
                used += along(vertical, p) + (p.weight > 0 ? biggest : length(v));
            }
        }
        int min = vertical ? getSuggestedMinimumHeight() : getSuggestedMinimumWidth();
        int size = resolveSize(Math.max(used + pad, min), spec), spare = size - pad - used;
        if (weights > 0 && (spare != 0 || exact || largest)) {
            float left = weightSum > 0 ? weightSum : weights;
            for (int i = 0; i < n; i++) {
                View v = getChildAt(i);
                LayoutParams p = (LayoutParams) v.getLayoutParams();
                if (v.getVisibility() == GONE || p.weight <= 0) continue;
                boolean fresh = (vertical ? p.height : p.width) == 0 && exact;
                int share = (int) (spare * p.weight / left), was = largest && !exact ? biggest : length(v);
                left -= p.weight;
                spare -= share;
                measure(v, MeasureSpec.makeMeasureSpec(Math.max(0, fresh ? share : was + share), MeasureSpec.EXACTLY), getChildMeasureSpec(cross, crossPad + along(!vertical, p), vertical ? p.width : p.height));
            }
        }
        int most = 0, below = 0;
        boolean all = stretch;
        base = -1;
        for (int i = 0; i < n; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            boolean fills = (vertical ? p.width : p.height) == LayoutParams.MATCH_PARENT;
            all &= fills;
            int line = onLine(p) ? v.getBaseline() : -1;
            if (line >= 0) {
                base = Math.max(base, line + p.topMargin);
                below = Math.max(below, v.getMeasuredHeight() - line + p.bottomMargin);
            }
        }
        for (int i = 0; i < n; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            // One that fills does not make a wrapping parent bigger, unless all of them do.
            boolean fills = (vertical ? p.width : p.height) == LayoutParams.MATCH_PARENT && MeasureSpec.getMode(cross) != MeasureSpec.EXACTLY;
            most = Math.max(most, along(!vertical, p) + (fills && !all ? 0 : wide(v)));
        }
        if (base >= 0) most = Math.max(most, base + below);
        int crossMin = vertical ? getSuggestedMinimumWidth() : getSuggestedMinimumHeight();
        int crossSize = resolveSize(Math.max(most + crossPad, crossMin), cross);
        content = lines;
        for (int i = 0; i < n; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            if (stretch && MeasureSpec.getMode(cross) != MeasureSpec.EXACTLY && (vertical ? p.width : p.height) == LayoutParams.MATCH_PARENT) {
                int now = MeasureSpec.makeMeasureSpec(length(v), MeasureSpec.EXACTLY);
                measure(v, now, MeasureSpec.makeMeasureSpec(Math.max(0, crossSize - crossPad - along(!vertical, p)), MeasureSpec.EXACTLY));
            }
            content += along(vertical, p) + length(v);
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
            int g = p.gravity < 0 ? gravity : p.gravity, vw = v.getMeasuredWidth(), vh = v.getMeasuredHeight();
            if (divided(i)) {
                if (vertical) y += thick();
                else x += thick();
            }
            int cx = x + p.leftMargin, cy = y + p.topMargin;
            if (vertical) cx += Gravity.place(Gravity.horizontal(g), w - p.leftMargin - p.rightMargin, vw);
            else if (base >= 0 && onLine(p) && v.getBaseline() >= 0) cy = y + base - v.getBaseline();
            else cy += Gravity.place(Gravity.vertical(g), h - p.topMargin - p.bottomMargin, vh);
            v.layout(cx, cy, cx + vw, cy + vh);
            if (vertical) y += vh + p.topMargin + p.bottomMargin;
            else x += vw + p.leftMargin + p.rightMargin;
        }
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int d = thick(), at = vertical ? getPaddingTop() : getPaddingLeft();
        if (d == 0) return;
        for (int i = 0; i <= getChildCount(); i++) {
            View v = i < getChildCount() ? getChildAt(i) : null;
            if (v != null && v.getVisibility() == GONE) continue;
            LayoutParams p = v == null ? null : (LayoutParams) v.getLayoutParams();
            if (divided(i)) {
                int from = v == null ? at : vertical ? v.getTop() - p.topMargin - d : v.getLeft() - p.leftMargin - d;
                if (vertical) divider.setBounds(getPaddingLeft() + dividerPad, from, getWidth() - getPaddingRight() - dividerPad, from + d);
                else divider.setBounds(from, getPaddingTop() + dividerPad, from + d, getHeight() - getPaddingBottom() - dividerPad);
                divider.draw(c);
            }
            if (v != null) at = vertical ? v.getBottom() + p.bottomMargin : v.getRight() + p.rightMargin;
        }
    }

    public int getBaseline() {
        if (baseChild >= 0 && baseChild < getChildCount()) {
            View v = getChildAt(baseChild);
            if (v.getBaseline() < 0) return -1;
            int top = getPaddingTop();
            if (vertical) for (int i = 0; i <= baseChild; i++) {
                LayoutParams p = (LayoutParams) getChildAt(i).getLayoutParams();
                if (getChildAt(i).getVisibility() != GONE) top += p.topMargin + (i < baseChild ? getChildAt(i).getMeasuredHeight() + p.bottomMargin : 0);
            }
            return top + v.getBaseline();
        }
        return vertical || base < 0 ? super.getBaseline() : getPaddingTop() + base;
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.LinearLayout";
    }
}
