package android.widget;

import android.content.Context;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.database.Cursor;
import android.database.DataSetObserver;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;

public abstract class CursorAdapter extends BaseAdapter implements Filterable, ThemedSpinnerAdapter {
    public static final int FLAG_AUTO_REQUERY = 1, FLAG_REGISTER_CONTENT_OBSERVER = 2;

    protected boolean mDataValid, mAutoRequery;
    protected Cursor mCursor;
    protected Context mContext;
    protected int mRowIDColumn = -1;
    protected FilterQueryProvider mFilterQueryProvider;
    private ContentObserver change;
    private DataSetObserver data;
    private Filter filter;
    private Resources.Theme theme;

    @Deprecated
    public CursorAdapter(Context c, Cursor cursor) {
        init(c, cursor, FLAG_AUTO_REQUERY);
    }

    public CursorAdapter(Context c, Cursor cursor, boolean auto) {
        init(c, cursor, auto ? FLAG_AUTO_REQUERY : FLAG_REGISTER_CONTENT_OBSERVER);
    }

    public CursorAdapter(Context c, Cursor cursor, int flags) {
        init(c, cursor, flags);
    }

    protected void init(Context c, Cursor cursor, boolean auto) {
        init(c, cursor, auto ? FLAG_AUTO_REQUERY : FLAG_REGISTER_CONTENT_OBSERVER);
    }

    private void init(Context c, Cursor cursor, int flags) {
        mAutoRequery = (flags & FLAG_AUTO_REQUERY) != 0;
        mContext = c;
        if ((flags & (FLAG_AUTO_REQUERY | FLAG_REGISTER_CONTENT_OBSERVER)) != 0) {
            change = new ContentObserver(new Handler()) {
                public void onChange(boolean self) {
                    onContentChanged();
                }
            };
            data = new DataSetObserver() {
                public void onChanged() {
                    mDataValid = true;
                    notifyDataSetChanged();
                }

                public void onInvalidated() {
                    mDataValid = false;
                    notifyDataSetInvalidated();
                }
            };
        }
        hold(cursor);
    }

    private void hold(Cursor c) {
        mCursor = c;
        mDataValid = c != null;
        mRowIDColumn = c == null ? -1 : c.getColumnIndexOrThrow("_id");
        if (c == null) return;
        if (change != null) c.registerContentObserver(change);
        if (data != null) c.registerDataSetObserver(data);
    }

    public Cursor getCursor() {
        return mCursor;
    }

    public int getCount() {
        return mDataValid && mCursor != null ? mCursor.getCount() : 0;
    }

    public Object getItem(int i) {
        if (!mDataValid || mCursor == null) return null;
        mCursor.moveToPosition(i);
        return mCursor;
    }

    public long getItemId(int i) {
        return mDataValid && mCursor != null && mCursor.moveToPosition(i) ? mCursor.getLong(mRowIDColumn) : 0;
    }

    public boolean hasStableIds() {
        return true;
    }

    public View getView(int i, View old, ViewGroup parent) {
        if (!mDataValid) throw new IllegalStateException("this should only be called when the cursor is valid");
        if (!mCursor.moveToPosition(i)) throw new IllegalStateException("couldn't move cursor to position " + i);
        View v = old == null ? newView(mContext, mCursor, parent) : old;
        bindView(v, mContext, mCursor);
        return v;
    }

    public View getDropDownView(int i, View old, ViewGroup parent) {
        if (!mDataValid) return null;
        mCursor.moveToPosition(i);
        View v = old == null ? newDropDownView(mContext, mCursor, parent) : old;
        bindView(v, mContext, mCursor);
        return v;
    }

    public abstract View newView(Context c, Cursor cursor, ViewGroup parent);
    public abstract void bindView(View v, Context c, Cursor cursor);

    public View newDropDownView(Context c, Cursor cursor, ViewGroup parent) {
        return newView(c, cursor, parent);
    }

    public void changeCursor(Cursor c) {
        Cursor old = swapCursor(c);
        if (old != null) old.close();
    }

    public Cursor swapCursor(Cursor c) {
        if (c == mCursor) return null;
        Cursor old = mCursor;
        if (old != null) {
            if (change != null) old.unregisterContentObserver(change);
            if (data != null) old.unregisterDataSetObserver(data);
        }
        hold(c);
        if (c != null) notifyDataSetChanged();
        else notifyDataSetInvalidated();
        return old;
    }

    public CharSequence convertToString(Cursor c) {
        return c == null ? "" : c.toString();
    }

    public Cursor runQueryOnBackgroundThread(CharSequence s) {
        return mFilterQueryProvider != null ? mFilterQueryProvider.runQuery(s) : mCursor;
    }

    public Filter getFilter() {
        if (filter == null) filter = new Filter() {
            public CharSequence convertResultToString(Object o) {
                return convertToString((Cursor) o);
            }

            protected FilterResults performFiltering(CharSequence s) {
                Cursor c = runQueryOnBackgroundThread(s);
                FilterResults r = new FilterResults();
                r.values = c;
                r.count = c == null ? 0 : c.getCount();
                return r;
            }

            protected void publishResults(CharSequence s, FilterResults r) {
                if (r.values != null && r.values != mCursor) changeCursor((Cursor) r.values);
            }
        };
        return filter;
    }

    public FilterQueryProvider getFilterQueryProvider() {
        return mFilterQueryProvider;
    }

    public void setFilterQueryProvider(FilterQueryProvider p) {
        mFilterQueryProvider = p;
    }

    protected void onContentChanged() {
        if (mAutoRequery && mCursor != null && !mCursor.isClosed()) mDataValid = mCursor.requery();
    }

    public void setDropDownViewTheme(Resources.Theme t) {
        theme = t;
    }

    public Resources.Theme getDropDownViewTheme() {
        return theme;
    }
}
