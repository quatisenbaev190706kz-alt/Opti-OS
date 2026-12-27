package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

public abstract class AdapterView<T extends Adapter> extends ViewGroup {
    public static final int INVALID_POSITION = -1;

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

    private OnItemClickListener onItem;
    private OnItemLongClickListener onLong;
    private View empty;

    public AdapterView(Context c, AttributeSet a, int style) {
        super(c, a, style);
    }

    public abstract T getAdapter();
    public abstract void setAdapter(T a);

    public int getCount() {
        return getAdapter() == null ? 0 : getAdapter().getCount();
    }

    public Object getItemAtPosition(int i) {
        return getAdapter() == null || i < 0 ? null : getAdapter().getItem(i);
    }

    public void setOnItemClickListener(OnItemClickListener l) {
        onItem = l;
    }

    public final OnItemClickListener getOnItemClickListener() {
        return onItem;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener l) {
        onLong = l;
    }

    public final OnItemLongClickListener getOnItemLongClickListener() {
        return onLong;
    }

    public void setEmptyView(View v) {
        empty = v;
        showEmpty();
    }

    final void showEmpty() {
        if (empty == null) return;
        boolean none = getCount() == 0;
        empty.setVisibility(none ? VISIBLE : GONE);
        setVisibility(none ? GONE : VISIBLE);
    }
}
