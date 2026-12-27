package android.widget;

import android.database.DataSetObserver;
import java.util.ArrayList;

public abstract class BaseAdapter implements ListAdapter {
    private final ArrayList<DataSetObserver> observers = new ArrayList<DataSetObserver>();

    public void registerDataSetObserver(DataSetObserver o) {
        observers.add(o);
    }

    public void unregisterDataSetObserver(DataSetObserver o) {
        observers.remove(o);
    }

    public void notifyDataSetChanged() {
        for (DataSetObserver o : new ArrayList<DataSetObserver>(observers)) o.onChanged();
    }

    public void notifyDataSetInvalidated() {
        for (DataSetObserver o : new ArrayList<DataSetObserver>(observers)) o.onInvalidated();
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
