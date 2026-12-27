package android.widget;

import android.content.Context;
import android.database.DataSetObserver;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import java.util.ArrayList;
import opti.Drag;
import opti.Theme;

/** Holds only the rows in sight and reuses their views. */
public class ListView extends AdapterView<ListAdapter> {
    public static final int CHOICE_MODE_NONE = 0;

    private ListAdapter adapter;
    /** The row at the top and how far it is above the edge (zero or less). */
    private int first, offset;
    private boolean stale;
    private final ArrayList<View> spare = new ArrayList<View>();
    private int pressed = -1;
    private boolean divided = true, longDone;

    private final DataSetObserver observer = new DataSetObserver() {
        public void onChanged() {
            stale = true;
            showEmpty();
            requestLayout();
        }
    };
    private final Drag drag = new Drag(true) {
        protected boolean move(int d) {
            return scrollRows(d);
        }
    };
    private final Runnable longPress = new Runnable() {
        public void run() {
            OnItemLongClickListener l = getOnItemLongClickListener();
            int i = pressed;
            if (i < 0 || l == null) return;
            longDone = l.onItemLongClick(ListView.this, getChildAt(i - first), i, adapter.getItemId(i));
            if (longDone) press(-1);
        }
    };

    public ListView(Context c) {
        this(c, null);
    }

    public ListView(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public ListView(Context c, AttributeSet a, int style) {
        super(c, a, style);
    }

    public ListAdapter getAdapter() {
        return adapter;
    }

    public void setAdapter(ListAdapter a) {
        if (adapter != null) adapter.unregisterDataSetObserver(observer);
        adapter = a;
        if (a != null) a.registerDataSetObserver(observer);
        first = offset = 0;
        spare.clear();
        observer.onChanged();
    }

    public void setDivider(android.graphics.drawable.Drawable d) {
        divided = d != null;
        invalidate();
    }

    public void setDividerHeight(int h) {
        divided = h > 0;
        invalidate();
    }

    public void setSelection(int i) {
        first = Math.max(0, i);
        offset = 0;
        stale = true;
        requestLayout();
    }

    public void smoothScrollToPosition(int i) {
        setSelection(i);
    }

    public int getFirstVisiblePosition() {
        return first;
    }

    public int getLastVisiblePosition() {
        return first + getChildCount() - 1;
    }

    protected ViewGroup.LayoutParams generateDefaultLayoutParams() {
        return new ViewGroup.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
    }

    private View row(int i, int at, int width) {
        int type = adapter.getItemViewType(i);
        View old = null;
        for (int k = spare.size() - 1; k >= 0 && old == null; k--) {
            if (((Integer) spare.get(k).getTag(R_TYPE)) == type) old = spare.remove(k);
        }
        View v = adapter.getView(i, old, this);
        v.setTag(R_TYPE, type);
        addView(v, at);
        measureRow(v, width);
        return v;
    }

    private static final int R_TYPE = 0x7f7f0001;

    private void recycle(int at) {
        spare.add(getChildAt(at));
        removeViewAt(at);
    }

    protected void onMeasure(int w, int h) {
        int width = getDefaultSize(Theme.px(200), w);
        if (MeasureSpec.getMode(h) == MeasureSpec.EXACTLY) {
            setMeasuredDimension(width, MeasureSpec.getSize(h));
            return;
        }
        // Wraps its rows, as many as fit.
        int room = MeasureSpec.getMode(h) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : MeasureSpec.getSize(h), pad = getPaddingTop() + getPaddingBottom();
        int inner = width - getPaddingLeft() - getPaddingRight(), sum = pad;
        if (!stale && getChildCount() > 0) {
            for (int i = 0; i < getChildCount(); i++) sum += measureRow(getChildAt(i), inner);
            if (getChildCount() < getCount()) sum = Math.max(sum, getMeasuredHeight());
        } else {
            while (getChildCount() > 0) recycle(0);
            for (int i = 0; i < getCount() && sum < room && i < 200; i++) {
                sum += row(i, 0, inner).getMeasuredHeight();
                recycle(0);
            }
            stale = true;
        }
        setMeasuredDimension(width, Math.min(room, sum));
    }

    private int measureRow(View v, int width) {
        int h = v.getLayoutParams().height;
        v.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), h >= 0 ? MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY) : MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        return v.getMeasuredHeight();
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        // Rows stay in place unless the data changed: a finger may be on one.
        if (stale) while (getChildCount() > 0) recycle(getChildCount() - 1);
        stale = false;
        for (int i = 0; i < getChildCount(); i++) measureRow(getChildAt(i), getWidth() - getPaddingLeft() - getPaddingRight());
        fill();
    }

    /** Adds and removes rows so that they cover the view exactly. */
    private void fill() {
        int n = getCount(), width = getWidth() - getPaddingLeft() - getPaddingRight(), room = getHeight() - getPaddingTop() - getPaddingBottom();
        if (n == 0 || width <= 0 || room <= 0) return;
        if (first >= n) {
            first = n - 1;
            offset = 0;
        }
        while (offset > 0 && first > 0) offset -= row(--first, 0, width).getMeasuredHeight();
        if (offset > 0) offset = 0;
        while (getChildCount() > 1 && offset + getChildAt(0).getMeasuredHeight() <= 0) {
            offset += getChildAt(0).getMeasuredHeight();
            first++;
            recycle(0);
        }
        int y = offset;
        for (int i = 0; i < getChildCount(); i++) y += getChildAt(i).getMeasuredHeight();
        while (y < room && first + getChildCount() < n) y += row(first + getChildCount(), getChildCount(), width).getMeasuredHeight();
        // Past the end: pull the rows down, adding some at the top.
        if (y < room) {
            offset += room - y;
            while (offset > 0 && first > 0) offset -= row(--first, 0, width).getMeasuredHeight();
            if (offset > 0) offset = 0;
        }
        y = getPaddingTop() + offset;
        int x = getPaddingLeft();
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (y >= getHeight()) {
                while (getChildCount() > i) recycle(getChildCount() - 1);
                break;
            }
            v.layout(x, y, x + width, y + v.getMeasuredHeight());
            y += v.getMeasuredHeight();
        }
    }

    private boolean scrollRows(int d) {
        int f = first, o = offset;
        offset -= d;
        fill();
        invalidate();
        return d == 0 || f != first || o != offset;
    }

    private void press(int i) {
        if (pressed >= first && pressed - first < getChildCount()) getChildAt(pressed - first).setPressed(false);
        pressed = i;
        if (i >= 0) getChildAt(i - first).setPressed(true);
        removeCallbacks(longPress);
        if (i >= 0) postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
        invalidate();
    }

    public boolean onInterceptTouchEvent(MotionEvent e) {
        return drag.intercept(e);
    }

    public boolean onTouchEvent(MotionEvent e) {
        boolean dragging = drag.intercept(e);
        drag.touch(e);
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            longDone = false;
            int hit = -1;
            for (int i = 0; i < getChildCount(); i++) if (e.getY() >= getChildAt(i).getTop() && e.getY() < getChildAt(i).getBottom()) hit = first + i;
            press(!dragging && hit >= 0 && adapter.isEnabled(hit) ? hit : -1);
        } else if (dragging || e.getAction() == MotionEvent.ACTION_CANCEL) {
            if (pressed >= 0) press(-1);
        } else if (e.getAction() == MotionEvent.ACTION_UP && pressed >= 0) {
            int i = pressed;
            View v = getChildAt(i - first);
            press(-1);
            OnItemClickListener l = getOnItemClickListener();
            if (l != null && !longDone) l.onItemClick(this, v, i, adapter.getItemId(i));
        }
        return true;
    }

    protected void dispatchDraw(Canvas c) {
        Paint p = new Paint();
        if (pressed >= first && pressed - first < getChildCount()) {
            View v = getChildAt(pressed - first);
            p.setColor(Theme.PRESS);
            c.drawRect(v.getLeft(), v.getTop(), v.getRight(), v.getBottom(), p);
        }
        super.dispatchDraw(c);
        p.setColor(0x1f000000);
        if (divided) for (int i = 0; i + 1 < getChildCount(); i++) c.drawRect(getPaddingLeft(), getChildAt(i).getBottom() - 1, getWidth() - getPaddingRight(), getChildAt(i).getBottom(), p);
    }
}
