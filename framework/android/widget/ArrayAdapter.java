package android.widget;

import android.content.Context;
import android.content.res.Resources;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ArrayAdapter<T> extends BaseAdapter implements Filterable, ThemedSpinnerAdapter {
    private final Context context;
    private final int layout, textId;
    private int dropDown;
    private List<T> items;
    /** Everything, while a filter shows only some of it. */
    private ArrayList<T> all;
    private boolean quiet;
    private Filter filter;
    private Resources.Theme theme;

    public ArrayAdapter(Context c, int layout) {
        this(c, layout, 0, new ArrayList<T>());
    }

    public ArrayAdapter(Context c, int layout, int textId) {
        this(c, layout, textId, new ArrayList<T>());
    }

    public ArrayAdapter(Context c, int layout, T[] items) {
        this(c, layout, 0, Arrays.asList(items));
    }

    public ArrayAdapter(Context c, int layout, int textId, T[] items) {
        this(c, layout, textId, Arrays.asList(items));
    }

    public ArrayAdapter(Context c, int layout, List<T> items) {
        this(c, layout, 0, items);
    }

    public ArrayAdapter(Context c, int layout, int textId, List<T> items) {
        context = c;
        this.layout = dropDown = layout;
        this.textId = textId;
        this.items = items;
    }

    public static ArrayAdapter<CharSequence> createFromResource(Context c, int array, int layout) {
        return new ArrayAdapter<CharSequence>(c, layout, c.getResources().getTextArray(array));
    }

    public Context getContext() {
        return context;
    }

    private List<T> to() {
        return all != null ? all : items;
    }

    private void changed() {
        if (!quiet) notifyDataSetChanged();
    }

    public void setNotifyOnChange(boolean on) {
        quiet = !on;
    }

    public void notifyDataSetChanged() {
        super.notifyDataSetChanged();
        quiet = false;
    }

    public void add(T t) {
        to().add(t);
        changed();
    }

    public void addAll(Collection<? extends T> c) {
        to().addAll(c);
        changed();
    }

    public void addAll(T... l) {
        Collections.addAll(to(), l);
        changed();
    }

    public void insert(T t, int at) {
        to().add(at, t);
        changed();
    }

    public void remove(T t) {
        to().remove(t);
        changed();
    }

    public void clear() {
        to().clear();
        changed();
    }

    public void sort(Comparator<? super T> c) {
        Collections.sort(to(), c);
        changed();
    }

    public int getCount() {
        return items.size();
    }

    public T getItem(int i) {
        return items.get(i);
    }

    public int getPosition(T t) {
        return items.indexOf(t);
    }

    public long getItemId(int i) {
        return i;
    }

    private View view(int i, View old, ViewGroup parent, int layout) {
        View v = old != null ? old : LayoutInflater.from(context).inflate(layout, parent, false);
        TextView t;
        try {
            t = (TextView) (textId == 0 ? v : v.findViewById(textId));
        } catch (ClassCastException e) {
            Log.e("ArrayAdapter", "You must supply a resource ID for a TextView");
            throw new IllegalStateException("ArrayAdapter requires the resource ID to be a TextView", e);
        }
        T item = getItem(i);
        t.setText(item instanceof CharSequence ? (CharSequence) item : String.valueOf(item));
        return v;
    }

    public View getView(int i, View old, ViewGroup parent) {
        return view(i, old, parent, layout);
    }

    public View getDropDownView(int i, View old, ViewGroup parent) {
        return view(i, old, parent, dropDown);
    }

    public void setDropDownViewResource(int id) {
        dropDown = id;
    }

    public void setDropDownViewTheme(Resources.Theme t) {
        theme = t;
    }

    public Resources.Theme getDropDownViewTheme() {
        return theme;
    }

    public Filter getFilter() {
        if (filter == null) filter = new Filter() {
            protected FilterResults performFiltering(CharSequence s) {
                List<T> from = all != null ? new ArrayList<T>(all) : new ArrayList<T>(items);
                FilterResults r = new FilterResults();
                ArrayList<T> hits = new ArrayList<T>();
                String want = s == null ? "" : s.toString().toLowerCase();
                for (T t : from) {
                    String has = t.toString().toLowerCase();
                    // A word of it may begin with that, not only the whole.
                    if (has.startsWith(want) || has.contains(" " + want)) hits.add(t);
                }
                r.values = hits;
                r.count = hits.size();
                return r;
            }

            @SuppressWarnings("unchecked")
            protected void publishResults(CharSequence s, FilterResults r) {
                if (all == null) all = new ArrayList<T>(items);
                items = (List<T>) r.values;
                if (r.count > 0) notifyDataSetChanged();
                else notifyDataSetInvalidated();
            }
        };
        return filter;
    }
}
