package android.widget;

import android.content.Context;
import android.database.DataSetObserver;
import android.graphics.Rect;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/** Shows one item of many. */
public abstract class AbsSpinner extends AdapterView<SpinnerAdapter> {
    SpinnerAdapter adapter;
    private int restored = -1;
    private final DataSetObserver observer = new DataSetObserver() {
        public void onChanged() {
            data();
        }

        public void onInvalidated() {
            data();
        }
    };

    public AbsSpinner(Context c) {
        this(c, null);
    }

    public AbsSpinner(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public AbsSpinner(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public AbsSpinner(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        setFocusable(true);
        setWillNotDraw(false);
        if (opti$attrs == null || opti$attrs.ref("entries") == 0) return;
        ArrayAdapter<CharSequence> l = new ArrayAdapter<CharSequence>(c, android.R.layout.simple_spinner_item, getResources().getTextArray(opti$attrs.ref("entries")));
        l.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        setAdapter(l);
    }

    public SpinnerAdapter getAdapter() {
        return adapter;
    }

    public void setAdapter(SpinnerAdapter a) {
        if (adapter != null) adapter.unregisterDataSetObserver(observer);
        adapter = a;
        if (a != null) a.registerDataSetObserver(observer);
        removeAllViewsInLayout();
        int n = getCount();
        select(n == 0 ? -1 : restored >= 0 && restored < n ? restored : 0);
        selectAgain();
        requestLayout();
    }

    void data() {
        int n = getCount(), i = getSelectedItemPosition();
        removeAllViewsInLayout();
        select(n == 0 ? -1 : Math.max(0, Math.min(i, n - 1)));
        showEmpty();
        requestLayout();
        invalidate();
    }

    public void setSelection(int i, boolean animate) {
        setSelection(i);
    }

    public void setSelection(int i) {
        restored = -1;
        if (i == getSelectedItemPosition()) return;
        removeAllViewsInLayout();
        select(i);
        requestLayout();
        invalidate();
    }

    public View getSelectedView() {
        return getChildCount() == 0 ? null : getChildAt(0);
    }

    protected ViewGroup.LayoutParams generateDefaultLayoutParams() {
        return new ViewGroup.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
    }

    /** Has the view of the chosen item as the only child. */
    View one() {
        int i = getSelectedItemPosition();
        if (i < 0 || i >= getCount()) {
            removeAllViewsInLayout();
            return null;
        }
        if (getChildCount() > 0) return getChildAt(0);
        View v = adapter.getView(i, null, this);
        ViewGroup.LayoutParams p = v.getLayoutParams();
        addViewInLayout(v, 0, p == null ? generateDefaultLayoutParams() : p, true);
        v.setSelected(hasFocus());
        v.setEnabled(isEnabled());
        return v;
    }

    protected void onMeasure(int w, int h) {
        View v = one();
        int pw = getPaddingLeft() + getPaddingRight(), ph = getPaddingTop() + getPaddingBottom(), iw = 0, ih = 0;
        if (v != null) {
            ViewGroup.LayoutParams p = v.getLayoutParams();
            v.measure(getChildMeasureSpec(w, pw, p.width), getChildMeasureSpec(h, ph, p.height));
            iw = v.getMeasuredWidth();
            ih = v.getMeasuredHeight();
        }
        setMeasuredDimension(resolveSize(Math.max(iw + pw, getSuggestedMinimumWidth()), w), resolveSize(Math.max(ih + ph, getSuggestedMinimumHeight()), h));
    }

    public int pointToPosition(int x, int y) {
        Rect r = new Rect();
        for (int i = getChildCount() - 1; i >= 0; i--) {
            getChildAt(i).getHitRect(r);
            if (r.contains(x, y)) return getFirstVisiblePosition() + i;
        }
        return INVALID_POSITION;
    }

    static final class Kept extends BaseSavedState {
        final int at;

        Kept(Parcelable above, int at) {
            super(above);
            this.at = at;
        }
    }

    public Parcelable onSaveInstanceState() {
        return new Kept(super.onSaveInstanceState(), getSelectedItemPosition());
    }

    public void onRestoreInstanceState(Parcelable p) {
        super.onRestoreInstanceState(p instanceof Kept ? ((Kept) p).getSuperState() : p);
        if (!(p instanceof Kept) || ((Kept) p).at < 0) return;
        int at = ((Kept) p).at;
        if (at < getCount()) setSelection(at);
        else restored = at;
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.AbsSpinner";
    }
}
