package android.widget;

import android.database.DataSetObserver;
import android.view.View;
import android.view.ViewGroup;

public interface Adapter {
    void registerDataSetObserver(DataSetObserver o);
    void unregisterDataSetObserver(DataSetObserver o);
    int getCount();
    Object getItem(int i);
    long getItemId(int i);
    boolean hasStableIds();
    View getView(int i, View old, ViewGroup parent);
    int getItemViewType(int i);
    int getViewTypeCount();
    boolean isEmpty();
}
