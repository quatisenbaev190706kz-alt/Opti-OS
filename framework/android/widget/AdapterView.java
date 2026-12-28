package android.widget;

import android.content.Context;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.ContextMenu;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewGroup;

public abstract class AdapterView<T extends Adapter> extends ViewGroup {
    public static final int INVALID_POSITION = -1, ITEM_VIEW_TYPE_IGNORE = -1, ITEM_VIEW_TYPE_HEADER_OR_FOOTER = -2;
    public static final long INVALID_ROW_ID = Long.MIN_VALUE;

    public interface OnItemClickListener {
        void onItemClick(AdapterView<?> parent, View v, int i, long id);
    }

    public interface OnItemLongClickListener {
        boolean onItemLongClick(AdapterView<?> parent, View v, int i, long id);
    }

    public interface OnItemSelectedListener {
        void onItemSelected(AdapterView<?> parent, View v, int i, long id);
        void onNothingSelected(AdapterView<?> parent);
    }

    public static class AdapterContextMenuInfo implements ContextMenu.ContextMenuInfo {
        public View targetView;
        public int position;
        public long id;

        public AdapterContextMenuInfo(View v, int i, long id) {
            targetView = v;
            position = i;
            this.id = id;
        }
    }

    private OnItemClickListener onItem;
    private OnItemLongClickListener onLong;
    private OnItemSelectedListener onSelect;
    private View empty;
    private int selected = -1, told = -1;
    private long toldId = INVALID_ROW_ID;
    private final Runnable tell = new Runnable() {
        public void run() {
            tellSelected();
        }
    };

    public AdapterView(Context c) {
        this(c, null);
    }

    public AdapterView(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public AdapterView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public AdapterView(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
    }

    public abstract T getAdapter();
    public abstract void setAdapter(T a);
    public abstract View getSelectedView();
    public abstract void setSelection(int i);

    // --- what is clicked ---

    public void setOnItemClickListener(OnItemClickListener l) {
        onItem = l;
    }

    public final OnItemClickListener getOnItemClickListener() {
        return onItem;
    }

    public boolean performItemClick(View v, int i, long id) {
        if (onItem == null) return false;
        playSoundEffect(SoundEffectConstants.CLICK);
        onItem.onItemClick(this, v, i, id);
        return true;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener l) {
        setLongClickable(true);
        onLong = l;
    }

    public final OnItemLongClickListener getOnItemLongClickListener() {
        return onLong;
    }

    public void setOnItemSelectedListener(OnItemSelectedListener l) {
        onSelect = l;
    }

    public final OnItemSelectedListener getOnItemSelectedListener() {
        return onSelect;
    }

    public void setOnClickListener(OnClickListener l) {
        throw new RuntimeException("Don't call setOnClickListener for an AdapterView. You probably want setOnItemClickListener instead");
    }

    // --- what is selected ---

    final void select(int i) {
        selected = i;
        if (selected == told && (selected < 0 || getItemIdAtPosition(selected) == toldId)) return;
        removeCallbacks(tell);
        post(tell);
    }

    /** Lets the listener know about the same position again: it has other data now. */
    final void selectAgain() {
        told = -2;
        select(selected);
    }

    private void tellSelected() {
        long id = selected < 0 ? INVALID_ROW_ID : getItemIdAtPosition(selected);
        if (selected == told && id == toldId) return;
        told = selected;
        toldId = id;
        if (onSelect == null) return;
        if (selected >= 0 && selected < getCount()) onSelect.onItemSelected(this, getSelectedView(), selected, id);
        else onSelect.onNothingSelected(this);
    }

    public int getSelectedItemPosition() {
        return selected;
    }

    public long getSelectedItemId() {
        return getItemIdAtPosition(getSelectedItemPosition());
    }

    public Object getSelectedItem() {
        int i = getSelectedItemPosition();
        return i < 0 || i >= getCount() ? null : getItemAtPosition(i);
    }

    // --- items ---

    public int getCount() {
        return getAdapter() == null ? 0 : getAdapter().getCount();
    }

    public Object getItemAtPosition(int i) {
        return getAdapter() == null || i < 0 ? null : getAdapter().getItem(i);
    }

    public long getItemIdAtPosition(int i) {
        return getAdapter() == null || i < 0 || i >= getCount() ? INVALID_ROW_ID : getAdapter().getItemId(i);
    }

    public int getFirstVisiblePosition() {
        return 0;
    }

    public int getLastVisiblePosition() {
        return getFirstVisiblePosition() + getChildCount() - 1;
    }

    public int getPositionForView(View v) {
        while (v != null && v.getParent() != this) v = v.getParent() instanceof View ? (View) v.getParent() : null;
        int i = v == null ? -1 : indexOfChild(v);
        return i < 0 ? INVALID_POSITION : getFirstVisiblePosition() + i;
    }

    public void setEmptyView(View v) {
        empty = v;
        showEmpty();
    }

    public View getEmptyView() {
        return empty;
    }

    final void showEmpty() {
        if (empty == null) return;
        boolean none = getAdapter() == null || getAdapter().isEmpty();
        empty.setVisibility(none ? VISIBLE : GONE);
        setVisibility(none ? GONE : VISIBLE);
    }

    // --- its views come from the adapter alone ---

    private static RuntimeException not(String what) {
        return new UnsupportedOperationException(what + " is not supported in AdapterView");
    }

    public void addView(View v) {
        throw not("addView(View)");
    }

    public void addView(View v, int at) {
        throw not("addView(View, int)");
    }

    public void addView(View v, LayoutParams p) {
        throw not("addView(View, LayoutParams)");
    }

    public void addView(View v, int at, LayoutParams p) {
        throw not("addView(View, int, LayoutParams)");
    }

    public void removeView(View v) {
        throw not("removeView(View)");
    }

    public void removeViewAt(int i) {
        throw not("removeViewAt(int)");
    }

    public void removeAllViews() {
        throw not("removeAllViews()");
    }

    protected void dispatchSaveInstanceState(SparseArray<Parcelable> out) {
        dispatchFreezeSelfOnly(out);
    }

    protected void dispatchRestoreInstanceState(SparseArray<Parcelable> in) {
        dispatchThawSelfOnly(in);
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {}

    protected boolean canAnimate() {
        return getLayoutAnimation() != null && getCount() > 0;
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.AdapterView";
    }
}
