package android.widget;

import android.database.DataSetObservable;
import android.database.DataSetObserver;
import android.view.View;
import android.view.ViewGroup;

public abstract class BaseAdapter implements ListAdapter, SpinnerAdapter {
    private final DataSetObservable observers = new DataSetObservable();

    public void registerDataSetObserver(DataSetObserver o) {
        observers.registerObserver(o);
    }

    public void unregisterDataSetObserver(DataSetObserver o) {
        observers.unregisterObserver(o);
    }

    public void notifyDataSetChanged() {
        observers.notifyChanged();
    }

    public void notifyDataSetInvalidated() {
        observers.notifyInvalidated();
    }

    public View getDropDownView(int i, View old, ViewGroup parent) {
        return getView(i, old, parent);
    }

    public boolean hasStableIds() {
        return false;
    }

    public int getItemViewType(int i) {
        return 0;
    }

    public int getViewTypeCount() {
        return 1;
    }

    public boolean isEmpty() {
        return getCount() == 0;
    }

    public boolean areAllItemsEnabled() {
        return true;
    }

    public boolean isEnabled(int i) {
        return true;
    }
}
