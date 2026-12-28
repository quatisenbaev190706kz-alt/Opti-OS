package android.content;

import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;

public class CursorLoader extends AsyncTaskLoader<Cursor> {
    private final Loader<Cursor>.ForceLoadContentObserver observer = new ForceLoadContentObserver();
    private Uri uri;
    private String[] columns, args;
    private String where, order;
    private Cursor cursor;
    private CancellationSignal cancel;

    public CursorLoader(Context c) {
        super(c);
    }

    public CursorLoader(Context c, Uri u, String[] columns, String where, String[] args, String order) {
        super(c);
        uri = u;
        this.columns = columns;
        this.where = where;
        this.args = args;
        this.order = order;
    }

    public Cursor loadInBackground() {
        synchronized (this) {
            if (isLoadInBackgroundCanceled()) throw new OperationCanceledException();
            cancel = new CancellationSignal();
        }
        try {
            Cursor c = getContext().getContentResolver().query(uri, columns, where, args, order, cancel);
            if (c != null) {
                c.getCount();
                c.registerContentObserver(observer);
            }
            return c;
        } finally {
            synchronized (this) {
                cancel = null;
            }
        }
    }

    public void cancelLoadInBackground() {
        super.cancelLoadInBackground();
        synchronized (this) {
            if (cancel != null) cancel.cancel();
        }
    }

    public void deliverResult(Cursor c) {
        if (isReset()) {
            if (c != null) c.close();
            return;
        }
        Cursor old = cursor;
        cursor = c;
        if (isStarted()) super.deliverResult(c);
        if (old != null && old != c && !old.isClosed()) old.close();
    }

    protected void onStartLoading() {
        if (cursor != null) deliverResult(cursor);
        if (takeContentChanged() || cursor == null) forceLoad();
    }

    protected void onStopLoading() {
        cancelLoad();
    }

    public void onCanceled(Cursor c) {
        if (c != null && !c.isClosed()) c.close();
    }

    protected void onReset() {
        super.onReset();
        onStopLoading();
        if (cursor != null && !cursor.isClosed()) cursor.close();
        cursor = null;
    }

    public Uri getUri() {
        return uri;
    }

    public void setUri(Uri u) {
        uri = u;
    }

    public String[] getProjection() {
        return columns;
    }

    public void setProjection(String[] l) {
        columns = l;
    }

    public String getSelection() {
        return where;
    }

    public void setSelection(String s) {
        where = s;
    }

    public String[] getSelectionArgs() {
        return args;
    }

    public void setSelectionArgs(String[] l) {
        args = l;
    }

    public String getSortOrder() {
        return order;
    }

    public void setSortOrder(String s) {
        order = s;
    }
}
