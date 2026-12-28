package android.widget;

import android.database.DataSetObserver;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;

/** The items of a list with views before and after them. */
public class HeaderViewListAdapter implements WrapperListAdapter, Filterable {
    private final ArrayList<ListView.FixedViewInfo> before, after;
    private final ListAdapter own;

    public HeaderViewListAdapter(ArrayList<ListView.FixedViewInfo> before, ArrayList<ListView.FixedViewInfo> after, ListAdapter own) {
        this.before = before == null ? new ArrayList<ListView.FixedViewInfo>() : before;
        this.after = after == null ? new ArrayList<ListView.FixedViewInfo>() : after;
        this.own = own;
    }

    private int n() {
        return own == null ? 0 : own.getCount();
    }

    /** The header or footer at a place, or null. */
    private ListView.FixedViewInfo fixed(int i) {
        if (i < before.size()) return before.get(i);
        i -= before.size() + n();
        return i < 0 ? null : after.get(i);
    }

    public int getHeadersCount() {
        return before.size();
    }

    public int getFootersCount() {
        return after.size();
    }

    private static boolean remove(ArrayList<ListView.FixedViewInfo> l, View v) {
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).view != v) continue;
            l.remove(i);
            return true;
        }
        return false;
    }

    public boolean removeHeader(View v) {
        return remove(before, v);
    }

    public boolean removeFooter(View v) {
        return remove(after, v);
    }

    public boolean isEmpty() {
        return own == null || own.isEmpty();
    }

    public int getCount() {
        return before.size() + n() + after.size();
    }

    public boolean areAllItemsEnabled() {
        for (ListView.FixedViewInfo f : before) if (!f.isSelectable) return false;
        for (ListView.FixedViewInfo f : after) if (!f.isSelectable) return false;
        return own == null || own.areAllItemsEnabled();
    }

    public boolean isEnabled(int i) {
        return fixed(i) != null ? fixed(i).isSelectable : own.isEnabled(i - before.size());
    }

    public Object getItem(int i) {
        return fixed(i) != null ? fixed(i).data : own.getItem(i - before.size());
    }

    public long getItemId(int i) {
        return fixed(i) != null ? -1 : own.getItemId(i - before.size());
    }

    public boolean hasStableIds() {
        return own != null && own.hasStableIds();
    }

    public View getView(int i, View old, ViewGroup parent) {
        return fixed(i) != null ? fixed(i).view : own.getView(i - before.size(), old, parent);
    }

    public int getItemViewType(int i) {
        return fixed(i) != null ? AdapterView.ITEM_VIEW_TYPE_HEADER_OR_FOOTER : own.getItemViewType(i - before.size());
    }

    public int getViewTypeCount() {
        return own == null ? 1 : own.getViewTypeCount();
    }

    public void registerDataSetObserver(DataSetObserver o) {
        if (own != null) own.registerDataSetObserver(o);
    }

    public void unregisterDataSetObserver(DataSetObserver o) {
        if (own != null) own.unregisterDataSetObserver(o);
    }

    public Filter getFilter() {
        return own instanceof Filterable ? ((Filterable) own).getFilter() : null;
    }

    public ListAdapter getWrappedAdapter() {
        return own;
    }
}
