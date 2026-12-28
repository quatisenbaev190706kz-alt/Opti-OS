package android.widget;

import android.os.Handler;

/** Finds the matching items on a thread and publishes them on the one of the views. */
public abstract class Filter {
    protected static class FilterResults {
        public Object values;
        public int count;
    }

    public interface FilterListener {
        void onFilterComplete(int count);
    }

    private final Handler handler = new Handler();
    private int asked;

    protected abstract FilterResults performFiltering(CharSequence s);
    protected abstract void publishResults(CharSequence s, FilterResults r);

    public final void filter(CharSequence s) {
        filter(s, null);
    }

    public final void filter(final CharSequence s, final FilterListener l) {
        final int mine = ++asked;
        new Thread("Filter") {
            public void run() {
                FilterResults r;
                try {
                    r = performFiltering(s);
                } catch (Exception e) {
                    android.util.Log.w("Filter", "An exception occured during performFiltering()!", e);
                    r = new FilterResults();
                }
                final FilterResults found = r;
                handler.post(new Runnable() {
                    public void run() {
                        // Only the newest question gets an answer.
                        if (mine != asked) return;
                        publishResults(s, found);
                        if (l != null) l.onFilterComplete(found == null ? -1 : found.count);
                    }
                });
            }
        }.start();
    }

    public CharSequence convertResultToString(Object o) {
        return o == null ? "" : o.toString();
    }
}
