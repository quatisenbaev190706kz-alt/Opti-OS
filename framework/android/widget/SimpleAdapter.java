package android.widget;

import android.content.Context;
import android.content.res.Resources;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Items that are maps; each key belongs to a view of the layout. */
public class SimpleAdapter extends BaseAdapter implements Filterable, ThemedSpinnerAdapter {
    public interface ViewBinder {
        boolean setViewValue(View v, Object data, String text);
    }

    private final Context context;
    private List<? extends Map<String, ?>> data;
    private ArrayList<Map<String, ?>> all;
    private final int layout;
    private int dropDown;
    private final String[] from;
    private final int[] to;
    private ViewBinder binder;
    private Filter filter;
    private Resources.Theme theme;

    public SimpleAdapter(Context c, List<? extends Map<String, ?>> data, int layout, String[] from, int[] to) {
        context = c;
        this.data = data;
        this.layout = dropDown = layout;
        this.from = from;
        this.to = to;
    }

    public int getCount() {
        return data.size();
    }

    public Object getItem(int i) {
        return data.get(i);
    }

    public long getItemId(int i) {
        return i;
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

    private View view(int i, View old, ViewGroup parent, int layout) {
        View all = old != null ? old : LayoutInflater.from(context).inflate(layout, parent, false);
        Map<String, ?> m = data.get(i);
        if (m == null) return all;
        for (int k = 0; k < to.length; k++) {
            View v = all.findViewById(to[k]);
            if (v == null) continue;
            Object o = m.get(from[k]);
            String s = o == null ? "" : o.toString();
            if (binder != null && binder.setViewValue(v, o, s)) continue;
            if (v instanceof Checkable && o instanceof Boolean) ((Checkable) v).setChecked((Boolean) o);
            else if (v instanceof TextView) setViewText((TextView) v, s);
            else if (v instanceof ImageView && o instanceof Integer) setViewImage((ImageView) v, (Integer) o);
            else if (v instanceof ImageView) setViewImage((ImageView) v, s);
            else throw new IllegalStateException(v.getClass().getName() + " is not a view that can be bounds by this SimpleAdapter");
        }
        return all;
    }

    public ViewBinder getViewBinder() {
        return binder;
    }

    public void setViewBinder(ViewBinder b) {
        binder = b;
    }

    public void setViewImage(ImageView v, int id) {
        v.setImageResource(id);
    }

    public void setViewImage(ImageView v, String s) {
        try {
            v.setImageResource(Integer.parseInt(s));
        } catch (NumberFormatException e) {
            v.setImageURI(Uri.parse(s));
        }
    }

    public void setViewText(TextView v, String s) {
        v.setText(s);
    }

    public Filter getFilter() {
        if (filter == null) filter = new Filter() {
            protected FilterResults performFiltering(CharSequence s) {
                if (all == null) all = new ArrayList<Map<String, ?>>(data);
                String want = s == null ? "" : s.toString().toLowerCase();
                ArrayList<Map<String, ?>> hits = new ArrayList<Map<String, ?>>();
                for (Map<String, ?> m : all) {
                    boolean hit = want.isEmpty();
                    for (int k = 0; !hit && m != null && k < to.length; k++) for (String word : String.valueOf(m.get(from[k])).split(" ")) hit |= word.toLowerCase().startsWith(want);
                    if (hit) hits.add(m);
                }
                FilterResults r = new FilterResults();
                r.values = hits;
                r.count = hits.size();
                return r;
            }

            @SuppressWarnings("unchecked")
            protected void publishResults(CharSequence s, FilterResults r) {
                data = (List<Map<String, ?>>) r.values;
                if (r.count > 0) notifyDataSetChanged();
                else notifyDataSetInvalidated();
            }
        };
        return filter;
    }
}
