package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.util.SparseBooleanArray;
import android.view.View;
import android.view.ViewGroup;

public class TableLayout extends LinearLayout {
    public static class LayoutParams extends LinearLayout.LayoutParams {
        public LayoutParams(Context c, AttributeSet a) {
            super(c, a);
            width = MATCH_PARENT;
        }

        public LayoutParams(int w, int h) {
            super(MATCH_PARENT, h);
        }

        public LayoutParams(int w, int h, float weight) {
            super(MATCH_PARENT, h, weight);
        }

        public LayoutParams() {
            super(MATCH_PARENT, WRAP_CONTENT);
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
            width = MATCH_PARENT;
        }

        public LayoutParams(MarginLayoutParams p) {
            super(p);
            width = MATCH_PARENT;
        }

        protected void setBaseAttributes(android.content.res.TypedArray a, int w, int h) {
            width = MATCH_PARENT;
            height = a.hasValue(h) ? a.getLayoutDimension(h, "layout_height") : WRAP_CONTENT;
        }
    }

    int[] widths;
    private final SparseBooleanArray gone = new SparseBooleanArray(), stretch = new SparseBooleanArray(), shrink = new SparseBooleanArray();
    private boolean stretchAll, shrinkAll;

    public TableLayout(Context c) {
        this(c, null);
    }

    public TableLayout(Context c, AttributeSet a) {
        super(c, a);
        setOrientation(VERTICAL);
        if (opti$attrs == null) return;
        stretchAll = columns(opti$attrs.str("stretchColumns"), stretch);
        shrinkAll = columns(opti$attrs.str("shrinkColumns"), shrink);
        columns(opti$attrs.str("collapseColumns"), gone);
    }

    /** Reads "0,2" into the set; a star stands for all. */
    private static boolean columns(String s, SparseBooleanArray into) {
        if (s == null) return false;
        if (s.trim().equals("*")) return true;
        for (String i : s.split(",")) {
            try {
                into.put(Integer.parseInt(i.trim()), true);
            } catch (NumberFormatException e) {}
        }
        return false;
    }

    public boolean isStretchAllColumns() {
        return stretchAll;
    }

    public void setStretchAllColumns(boolean on) {
        stretchAll = on;
        requestLayout();
    }

    public boolean isShrinkAllColumns() {
        return shrinkAll;
    }

    public void setShrinkAllColumns(boolean on) {
        shrinkAll = on;
        requestLayout();
    }

    public void setColumnCollapsed(int i, boolean on) {
        gone.put(i, on);
        requestLayout();
    }

    public boolean isColumnCollapsed(int i) {
        return gone.get(i);
    }

    public void setColumnStretchable(int i, boolean on) {
        stretch.put(i, on);
        requestLayout();
    }

    public boolean isColumnStretchable(int i) {
        return stretchAll || stretch.get(i);
    }

    public void setColumnShrinkable(int i, boolean on) {
        shrink.put(i, on);
        requestLayout();
    }

    public boolean isColumnShrinkable(int i) {
        return shrinkAll || shrink.get(i);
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

    protected void onMeasure(int w, int h) {
        int n = 0;
        for (int i = 0; i < getChildCount(); i++) {
            if (!(getChildAt(i) instanceof TableRow)) continue;
            TableRow r = (TableRow) getChildAt(i);
            int[] at = r.columns();
            for (int k = 0; k < at.length; k++) n = Math.max(n, at[k] + ((TableRow.LayoutParams) r.getChildAt(k).getLayoutParams()).span);
        }
        int[] all = new int[n];
        // Those over several columns come after all others: they only add what is missing.
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < getChildCount(); i++) {
            if (!(getChildAt(i) instanceof TableRow) || getChildAt(i).getVisibility() == GONE) continue;
            TableRow r = (TableRow) getChildAt(i);
            int[] at = r.columns();
            for (int k = 0; k < at.length; k++) {
                View v = r.getChildAt(k);
                TableRow.LayoutParams p = (TableRow.LayoutParams) v.getLayoutParams();
                if (v.getVisibility() == GONE || (p.span > 1) != (pass == 1)) continue;
                int none = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
                int size = p.width;
                if (size < 0) {
                    v.measure(none, none);
                    size = v.getMeasuredWidth();
                }
                size += p.leftMargin + p.rightMargin;
                if (pass == 0) {
                    all[at[k]] = Math.max(all[at[k]], size);
                    continue;
                }
                for (int c = at[k]; c < at[k] + p.span; c++) size -= all[c];
                for (int c = at[k]; size > 0 && c < at[k] + p.span; c++) {
                    int part = size / (at[k] + p.span - c);
                    all[c] += part;
                    size -= part;
                }
            }
        }
        int sum = 0, room = MeasureSpec.getMode(w) == MeasureSpec.UNSPECIFIED ? -1 : MeasureSpec.getSize(w) - getPaddingLeft() - getPaddingRight();
        for (int i = 0; i < n; i++) {
            if (gone.get(i)) all[i] = 0;
            sum += all[i];
        }
        if (room >= 0 && sum != room) {
            boolean more = sum < room;
            int left = 0, spare = room - sum;
            for (int i = 0; i < n; i++) if (!gone.get(i) && (more ? isColumnStretchable(i) : isColumnShrinkable(i))) left++;
            for (int i = 0; i < n; i++) {
                if (gone.get(i) || !(more ? isColumnStretchable(i) : isColumnShrinkable(i))) continue;
                int part = Math.max(-all[i], spare / left--);
                all[i] += part;
                spare -= part;
            }
        }
        widths = all;
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).forceLayout();
        super.onMeasure(w, h);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.TableLayout";
    }
}
