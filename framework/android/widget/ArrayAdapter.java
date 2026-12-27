package android.widget;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public class ArrayAdapter<T> extends BaseAdapter {
    private final Context context;
    private final int layout, textId;
    private final List<T> items;
    private boolean quiet;

    public ArrayAdapter(Context c, int layout) {
        this(c, layout, 0, new ArrayList<T>());
    }

    public ArrayAdapter(Context c, int layout, T[] items) {
        this(c, layout, 0, Arrays.asList(items));
    }

    public ArrayAdapter(Context c, int layout, List<T> items) {
        this(c, layout, 0, items);
    }

    public ArrayAdapter(Context c, int layout, int textId, T[] items) {
        this(c, layout, textId, Arrays.asList(items));
    }

    public ArrayAdapter(Context c, int layout, int textId, List<T> items) {
        context = c;
        this.layout = layout;
        this.textId = textId;
        this.items = items;
    }

    public Context getContext() {
        return context;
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
        items.add(t);
        changed();
    }

    public void addAll(Collection<? extends T> c) {
        items.addAll(c);
        changed();
    }

    public void insert(T t, int at) {
        items.add(at, t);
        changed();
    }

    public void remove(T t) {
        items.remove(t);
        changed();
    }

    public void clear() {
        items.clear();
        changed();
    }

    public void sort(Comparator<? super T> c) {
        items.sort(c);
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

    public View getView(int i, View old, ViewGroup parent) {
        View v = old != null ? old : LayoutInflater.from(context).inflate(layout, parent, false);
        TextView t = (TextView) (textId == 0 ? v : v.findViewById(textId));
        T item = getItem(i);
        t.setText(item instanceof CharSequence ? (CharSequence) item : String.valueOf(item));
        return v;
    }
}
