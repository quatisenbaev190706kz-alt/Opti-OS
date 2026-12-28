package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import opti.Attrs;

public class GridView extends AbsListView {
    public static final int AUTO_FIT = -1, NO_STRETCH = 0, STRETCH_SPACING = 1, STRETCH_COLUMN_WIDTH = 2, STRETCH_SPACING_UNIFORM = 3;

    private int wanted = 1, askedWidth, askedGapX, gapY, stretch = STRETCH_COLUMN_WIDTH, gravity = Gravity.LEFT;
    // What came of it.
    private int columns = 1, width, gapX, left;

    public GridView(Context c) {
        this(c, null);
    }

    public GridView(Context c, AttributeSet a) {
        this(c, a, android.R.attr.gridViewStyle);
    }

    public GridView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public GridView(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        Attrs a = opti$attrs;
        if (a == null) return;
        wanted = a.num("numColumns", 1);
        askedWidth = a.px("columnWidth", 0);
        askedGapX = a.px("horizontalSpacing", 0);
        gapY = a.px("verticalSpacing", 0);
        stretch = a.num("stretchMode", STRETCH_COLUMN_WIDTH);
        gravity = a.num("gravity", Gravity.LEFT);
    }

    int columns() {
        return columns;
    }

    int gap() {
        return gapY;
    }

    /** Divides the width into columns. */
    private void divide(int room) {
        int w = askedWidth, before = columns;
        columns = Math.max(1, wanted == AUTO_FIT ? w > 0 ? (room + askedGapX) / (w + askedGapX) : 2 : wanted);
        if (columns != before) stale = true;
        width = w > 0 ? w : Math.max(0, (room - (columns - 1) * askedGapX) / columns);
        gapX = askedGapX;
        left = 0;
        int spare = room - columns * width - (columns - 1) * gapX;
        if (stretch == STRETCH_COLUMN_WIDTH) {
            width += spare / columns;
        } else if (stretch == STRETCH_SPACING) {
            if (columns > 1) gapX += spare / (columns - 1);
        } else if (stretch == STRETCH_SPACING_UNIFORM) {
            left = spare / (columns + 1);
            gapX += left;
        }
    }

    void measureItem(View v) {
        int h = v.getLayoutParams().height;
        v.measure(getChildMeasureSpec(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), 0, v.getLayoutParams().width), h >= 0 ? MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY) : MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    void place(View v, int column, int y, int h) {
        int x = getPaddingLeft() + left + column * (width + gapX) + Gravity.place(Gravity.horizontal(gravity), width, v.getMeasuredWidth());
        v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
    }

    protected void onMeasure(int w, int h) {
        int size = MeasureSpec.getSize(w), pw = getPaddingLeft() + getPaddingRight(), pad = getPaddingTop() + getPaddingBottom();
        if (MeasureSpec.getMode(w) == MeasureSpec.UNSPECIFIED) size = (askedWidth > 0 ? askedWidth : opti.Theme.px(100)) * Math.max(1, wanted) + pw;
        divide(size - pw);
        if (MeasureSpec.getMode(h) == MeasureSpec.EXACTLY) {
            setMeasuredDimension(size, MeasureSpec.getSize(h));
            return;
        }
        int room = MeasureSpec.getMode(h) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : MeasureSpec.getSize(h);
        setMeasuredDimension(size, Math.min(room, !stale && getChildCount() > 0 ? getMeasuredHeight() : wrapped(room) + pad));
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        divide(r - l - getPaddingLeft() - getPaddingRight());
        super.onLayout(changed, l, t, r, b);
    }

    public void smoothScrollByOffset(int d) {
        smoothScrollToPosition(d < 0 ? first + d : getLastVisiblePosition() + d);
    }

    private void again() {
        stale = true;
        requestLayout();
    }

    public void setGravity(int g) {
        gravity = g;
        again();
    }

    public int getGravity() {
        return gravity;
    }

    public void setHorizontalSpacing(int px) {
        askedGapX = px;
        again();
    }

    public int getHorizontalSpacing() {
        return gapX;
    }

    public int getRequestedHorizontalSpacing() {
        return askedGapX;
    }

    public void setVerticalSpacing(int px) {
        gapY = px;
        again();
    }

    public int getVerticalSpacing() {
        return gapY;
    }

    public void setStretchMode(int m) {
        stretch = m;
        again();
    }

    public int getStretchMode() {
        return stretch;
    }

    public void setColumnWidth(int px) {
        askedWidth = px;
        again();
    }

    public int getColumnWidth() {
        return width;
    }

    public int getRequestedColumnWidth() {
        return askedWidth;
    }

    public void setNumColumns(int n) {
        wanted = n;
        again();
    }

    public int getNumColumns() {
        return columns;
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.GridView";
    }
}
