package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import opti.Attrs;

/** A row whose cells are as wide as the columns of the table. */
public class TableRow extends LinearLayout {
    public static class LayoutParams extends LinearLayout.LayoutParams {
        public int column = -1, span = 1;

        public LayoutParams(Context c, AttributeSet set) {
            super(c, set);
            Attrs a = Attrs.from(set);
            column = a.num("layout_column", -1);
            span = Math.max(1, a.num("layout_span", 1));
        }

        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(int w, int h, float weight) {
            super(w, h, weight);
        }

        public LayoutParams() {
            super(MATCH_PARENT, WRAP_CONTENT);
        }

        public LayoutParams(int column) {
            this();
            this.column = column;
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }

        public LayoutParams(MarginLayoutParams p) {
            super(p);
        }

        protected void setBaseAttributes(android.content.res.TypedArray a, int w, int h) {
            width = a.hasValue(w) ? a.getLayoutDimension(w, "layout_width") : MATCH_PARENT;
            height = a.hasValue(h) ? a.getLayoutDimension(h, "layout_height") : WRAP_CONTENT;
        }
    }

    public TableRow(Context c) {
        this(c, null);
    }

    public TableRow(Context c, AttributeSet a) {
        super(c, a);
    }

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected LinearLayout.LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams();
    }

    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    protected LinearLayout.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof MarginLayoutParams ? new LayoutParams((MarginLayoutParams) p) : new LayoutParams(p);
    }

    public View getVirtualChildAt(int i) {
        return getChildAt(i);
    }

    public int getVirtualChildCount() {
        return getChildCount();
    }

    /** The column each cell starts in. */
    int[] columns() {
        int[] r = new int[getChildCount()];
        for (int i = 0, at = 0; i < r.length; i++) {
            LayoutParams p = (LayoutParams) getChildAt(i).getLayoutParams();
            if (p.column >= 0) at = Math.max(at, p.column);
            r[i] = at;
            if (getChildAt(i).getVisibility() != GONE) at += p.span;
        }
        return r;
    }

    private int[] widths() {
        return getParent() instanceof TableLayout ? ((TableLayout) getParent()).widths : null;
    }

    private static int sum(int[] l, int from, int n) {
        int s = 0;
        for (int i = from; i < from + n && i < l.length; i++) s += l[i];
        return s;
    }

    protected void onMeasure(int w, int h) {
        int[] widths = widths(), at = columns();
        if (widths == null) {
            super.onMeasure(w, h);
            return;
        }
        int high = 0;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < at.length; i++) {
            View v = getChildAt(i);
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            if (v.getVisibility() == GONE || pass == 1 && p.height != LayoutParams.MATCH_PARENT) continue;
            int room = Math.max(0, sum(widths, at[i], p.span) - p.leftMargin - p.rightMargin);
            boolean own = Gravity.horizontal(p.gravity < 0 ? 0 : p.gravity) != 0 && p.gravity >= 0 && p.width != LayoutParams.MATCH_PARENT;
            int tall = pass == 1 && MeasureSpec.getMode(h) != MeasureSpec.EXACTLY ? MeasureSpec.makeMeasureSpec(Math.max(0, high - p.topMargin - p.bottomMargin), MeasureSpec.EXACTLY) : getChildMeasureSpec(h, getPaddingTop() + getPaddingBottom() + p.topMargin + p.bottomMargin, p.height);
            v.measure(MeasureSpec.makeMeasureSpec(room, own ? MeasureSpec.AT_MOST : MeasureSpec.EXACTLY), tall);
            if (pass == 0) high = Math.max(high, v.getMeasuredHeight() + p.topMargin + p.bottomMargin);
        }
        setMeasuredDimension(resolveSize(sum(widths, 0, widths.length) + getPaddingLeft() + getPaddingRight(), w), resolveSize(Math.max(high + getPaddingTop() + getPaddingBottom(), getSuggestedMinimumHeight()), h));
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int[] widths = widths(), at = columns();
        if (widths == null) {
            super.onLayout(changed, l, t, r, b);
            return;
        }
        int base = -1, room = b - t - getPaddingTop() - getPaddingBottom();
        for (int i = 0; i < at.length; i++) {
            View v = getChildAt(i);
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            if (v.getVisibility() != GONE && p.gravity < 0 && p.height != LayoutParams.MATCH_PARENT && v.getBaseline() >= 0) base = Math.max(base, v.getBaseline() + p.topMargin);
        }
        for (int i = 0; i < at.length; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            int g = p.gravity < 0 ? getChildAt(i) instanceof TextView ? Gravity.TOP : opti$gravity() : p.gravity;
            int x = getPaddingLeft() + sum(widths, 0, at[i]) + p.leftMargin, y = getPaddingTop() + p.topMargin, wide = sum(widths, at[i], p.span) - p.leftMargin - p.rightMargin;
            x += Gravity.place(Gravity.horizontal(g), wide, v.getMeasuredWidth());
            if (p.gravity < 0 && base >= 0 && v.getBaseline() >= 0 && p.height != LayoutParams.MATCH_PARENT) y = getPaddingTop() + base - v.getBaseline();
            else y += Gravity.place(Gravity.vertical(g), room - p.topMargin - p.bottomMargin, v.getMeasuredHeight());
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
        }
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.TableRow";
    }
}
