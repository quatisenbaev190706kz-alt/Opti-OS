package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import opti.Attrs;

public class RelativeLayout extends ViewGroup {
    public static final int TRUE = -1;
    public static final int LEFT_OF = 0, RIGHT_OF = 1, ABOVE = 2, BELOW = 3, ALIGN_BASELINE = 4;
    public static final int ALIGN_LEFT = 5, ALIGN_TOP = 6, ALIGN_RIGHT = 7, ALIGN_BOTTOM = 8;
    public static final int ALIGN_PARENT_LEFT = 9, ALIGN_PARENT_TOP = 10, ALIGN_PARENT_RIGHT = 11, ALIGN_PARENT_BOTTOM = 12;
    public static final int CENTER_IN_PARENT = 13, CENTER_HORIZONTAL = 14, CENTER_VERTICAL = 15;
    public static final int START_OF = 16, END_OF = 17, ALIGN_START = 18, ALIGN_END = 19, ALIGN_PARENT_START = 20, ALIGN_PARENT_END = 21;

    private static final int[] SAME = {LEFT_OF, RIGHT_OF, ALIGN_LEFT, ALIGN_RIGHT, ALIGN_PARENT_LEFT, ALIGN_PARENT_RIGHT};
    private static final String[] NAMES = {
        "layout_toLeftOf", "layout_toRightOf", "layout_above", "layout_below", "layout_alignBaseline",
        "layout_alignLeft", "layout_alignTop", "layout_alignRight", "layout_alignBottom",
        "layout_alignParentLeft", "layout_alignParentTop", "layout_alignParentRight", "layout_alignParentBottom",
        "layout_centerInParent", "layout_centerHorizontal", "layout_centerVertical",
        "layout_toStartOf", "layout_toEndOf", "layout_alignStart", "layout_alignEnd", "layout_alignParentStart", "layout_alignParentEnd"};

    public static class LayoutParams extends MarginLayoutParams {
        final int[] rules = new int[16];
        int l, t, r, b;
        boolean placed;

        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }

        public LayoutParams(Context c, AttributeSet set) {
            super(c, set);
            if (!(set instanceof Attrs)) return;
            Attrs a = (Attrs) set;
            for (int i = 0; i < NAMES.length; i++) {
                if (a.ref(NAMES[i]) != 0) addRule(i, a.ref(NAMES[i]));
                else if (a.bool(NAMES[i], false)) addRule(i, TRUE);
            }
        }

        public void addRule(int rule) {
            addRule(rule, TRUE);
        }

        public void addRule(int rule, int of) {
            rules[rule < 16 ? rule : SAME[rule - 16]] = of;
        }

        public void removeRule(int rule) {
            addRule(rule, 0);
        }
    }

    public RelativeLayout(Context c) {
        super(c);
    }

    public RelativeLayout(Context c, AttributeSet a) {
        super(c, a);
    }

    public RelativeLayout(Context c, AttributeSet a, int style) {
        super(c, a, style);
    }

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return new LayoutParams(p);
    }

    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    private LayoutParams other(int id) {
        if (id == 0) return null;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getId() == id && v.getVisibility() != GONE) return (LayoutParams) v.getLayoutParams();
        }
        return null;
    }

    /** One axis of a child: {from, to}, each -1 if the rules leave it open. */
    private int[] edges(int[] rules, int size, boolean vertical) {
        int before = vertical ? ABOVE : LEFT_OF, after = vertical ? BELOW : RIGHT_OF;
        int first = vertical ? ALIGN_TOP : ALIGN_LEFT, last = vertical ? ALIGN_BOTTOM : ALIGN_RIGHT;
        int[] e = {-1, -1};
        LayoutParams o;
        if ((o = other(rules[before])) != null) e[1] = vertical ? o.t - o.topMargin : o.l - o.leftMargin;
        if ((o = other(rules[after])) != null) e[0] = vertical ? o.b + o.bottomMargin : o.r + o.rightMargin;
        if ((o = other(rules[first])) != null) e[0] = vertical ? o.t : o.l;
        if ((o = other(rules[last])) != null) e[1] = vertical ? o.b : o.r;
        if (rules[vertical ? ALIGN_PARENT_TOP : ALIGN_PARENT_LEFT] != 0) e[0] = 0;
        if (rules[vertical ? ALIGN_PARENT_BOTTOM : ALIGN_PARENT_RIGHT] != 0) e[1] = size;
        return e;
    }

    private void place(View v, int w, int h, boolean exactW, boolean exactH) {
        LayoutParams p = (LayoutParams) v.getLayoutParams();
        if (p.placed || v.getVisibility() == GONE) return;
        p.placed = true;
        for (int rule = 0; rule <= ALIGN_BOTTOM; rule++) {
            if (p.rules[rule] == 0) continue;
            for (int i = 0; i < getChildCount(); i++) if (getChildAt(i).getId() == p.rules[rule]) place(getChildAt(i), w, h, exactW, exactH);
        }
        int[] x = edges(p.rules, w, false), y = edges(p.rules, h, true);
        v.measure(spec(x, w, p.width, p.leftMargin, p.rightMargin, exactW), spec(y, h, p.height, p.topMargin, p.bottomMargin, exactH));
        boolean cx = p.rules[CENTER_IN_PARENT] != 0 || p.rules[CENTER_HORIZONTAL] != 0, cy = p.rules[CENTER_IN_PARENT] != 0 || p.rules[CENTER_VERTICAL] != 0;
        p.l = start(x, w, v.getMeasuredWidth(), p.leftMargin, p.rightMargin, cx);
        p.t = start(y, h, v.getMeasuredHeight(), p.topMargin, p.bottomMargin, cy);
        p.r = p.l + v.getMeasuredWidth();
        p.b = p.t + v.getMeasuredHeight();
    }

    private static int spec(int[] e, int size, int wants, int m0, int m1, boolean exact) {
        int room = Math.max(0, (e[1] < 0 ? size : e[1]) - Math.max(0, e[0]) - m0 - m1);
        if (wants >= 0) return MeasureSpec.makeMeasureSpec(wants, MeasureSpec.EXACTLY);
        boolean pinned = e[0] >= 0 && e[1] >= 0;
        return MeasureSpec.makeMeasureSpec(room, pinned || wants == LayoutParams.MATCH_PARENT && exact ? MeasureSpec.EXACTLY : MeasureSpec.AT_MOST);
    }

    private static int start(int[] e, int size, int len, int m0, int m1, boolean center) {
        if (e[0] >= 0) return e[0] + m0;
        if (e[1] >= 0) return e[1] - m1 - len;
        return center ? (size - len) / 2 : m0;
    }

    private void placeAll(int w, int h, boolean exactW, boolean exactH) {
        for (int i = 0; i < getChildCount(); i++) ((LayoutParams) getChildAt(i).getLayoutParams()).placed = false;
        for (int i = 0; i < getChildCount(); i++) place(getChildAt(i), w, h, exactW, exactH);
    }

    protected void onMeasure(int w, int h) {
        int pw = getPaddingLeft() + getPaddingRight(), ph = getPaddingTop() + getPaddingBottom();
        boolean exactW = MeasureSpec.getMode(w) == MeasureSpec.EXACTLY, exactH = MeasureSpec.getMode(h) == MeasureSpec.EXACTLY;
        int rw = MeasureSpec.getMode(w) == MeasureSpec.UNSPECIFIED ? 1 << 20 : MeasureSpec.getSize(w) - pw;
        int rh = MeasureSpec.getMode(h) == MeasureSpec.UNSPECIFIED ? 1 << 20 : MeasureSpec.getSize(h) - ph;
        placeAll(rw, rh, exactW, exactH);
        if (!exactW || !exactH) {
            // Wraps its content: measure that, then place everything in the final size.
            int cw = 0, ch = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                if (v.getVisibility() == GONE) continue;
                LayoutParams p = (LayoutParams) v.getLayoutParams();
                boolean far = p.rules[ALIGN_PARENT_RIGHT] != 0 || p.rules[CENTER_IN_PARENT] != 0 || p.rules[CENTER_HORIZONTAL] != 0;
                boolean low = p.rules[ALIGN_PARENT_BOTTOM] != 0 || p.rules[CENTER_IN_PARENT] != 0 || p.rules[CENTER_VERTICAL] != 0;
                cw = Math.max(cw, p.rightMargin + (far ? v.getMeasuredWidth() + p.leftMargin : p.r));
                ch = Math.max(ch, p.bottomMargin + (low ? v.getMeasuredHeight() + p.topMargin : p.b));
            }
            if (!exactW) rw = Math.min(rw, Math.max(cw, getSuggestedMinimumWidth() - pw));
            if (!exactH) rh = Math.min(rh, Math.max(ch, getSuggestedMinimumHeight() - ph));
            placeAll(rw, rh, true, true);
        }
        setMeasuredDimension(rw + pw, rh + ph);
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int x = getPaddingLeft(), y = getPaddingTop();
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            if (v.getVisibility() != GONE) v.layout(x + p.l, y + p.t, x + p.r, y + p.b);
        }
    }
}
