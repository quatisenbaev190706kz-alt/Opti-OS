package android.content;

import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import java.lang.ref.WeakReference;

/** Asks a provider on another thread and hands over the answers on this one. */
public abstract class AsyncQueryHandler extends Handler {
    private static final int QUERY = 1, INSERT = 2, UPDATE = 3, DELETE = 4;
    private static Looper looper;

    protected static final class WorkerArgs {
        public Uri uri;
        public Handler handler;
        public String[] projection;
        public String selection;
        public String[] selectionArgs;
        public String orderBy;
        public Object result;
        public Object cookie;
        public ContentValues values;
    }

    protected class WorkerHandler extends Handler {
        public WorkerHandler(Looper l) {
            super(l);
        }

        public void handleMessage(Message m) {
            WorkerArgs a = (WorkerArgs) m.obj;
            if (m.arg1 == QUERY) {
                try {
                    a.result = resolver.query(a.uri, a.projection, a.selection, a.selectionArgs, a.orderBy);
                } catch (Exception e) {
                    android.util.Log.w("AsyncQuery", "Exception thrown during handling EVENT_ARG_QUERY", e);
                }
            } else if (m.arg1 == INSERT) a.result = resolver.insert(a.uri, a.values);
            else if (m.arg1 == UPDATE) a.result = resolver.update(a.uri, a.values, a.selection, a.selectionArgs);
            else a.result = resolver.delete(a.uri, a.selection, a.selectionArgs);
            Message r = a.handler.obtainMessage(m.what);
            r.arg1 = m.arg1;
            r.obj = a;
            r.sendToTarget();
        }
    }

    private final ContentResolver resolver;
    private final Handler worker;

    public AsyncQueryHandler(ContentResolver r) {
        resolver = r;
        synchronized (AsyncQueryHandler.class) {
            if (looper == null) {
                HandlerThread t = new HandlerThread("AsyncQueryWorker");
                t.start();
                looper = t.getLooper();
            }
        }
        worker = createHandler(looper);
    }

    protected Handler createHandler(Looper l) {
        return new WorkerHandler(l);
    }

    private void ask(int what, int token, Object cookie, Uri u, String[] columns, String where, String[] args, String order, ContentValues v) {
        WorkerArgs a = new WorkerArgs();
        a.handler = this;
        a.uri = u;
        a.cookie = cookie;
        a.projection = columns;
        a.selection = where;
        a.selectionArgs = args;
        a.orderBy = order;
        a.values = v;
        Message m = worker.obtainMessage(token);
        m.arg1 = what;
        m.obj = a;
        worker.sendMessage(m);
    }

    public void startQuery(int token, Object cookie, Uri u, String[] columns, String where, String[] args, String order) {
        ask(QUERY, token, cookie, u, columns, where, args, order, null);
    }

    public final void cancelOperation(int token) {
        worker.removeMessages(token);
    }

    public final void startInsert(int token, Object cookie, Uri u, ContentValues v) {
        ask(INSERT, token, cookie, u, null, null, null, null, v);
    }

    public final void startUpdate(int token, Object cookie, Uri u, ContentValues v, String where, String[] args) {
        ask(UPDATE, token, cookie, u, null, where, args, null, v);
    }

    public final void startDelete(int token, Object cookie, Uri u, String where, String[] args) {
        ask(DELETE, token, cookie, u, null, where, args, null, null);
    }

    protected void onQueryComplete(int token, Object cookie, Cursor c) {}
    protected void onInsertComplete(int token, Object cookie, Uri u) {}
    protected void onUpdateComplete(int token, Object cookie, int n) {}
    protected void onDeleteComplete(int token, Object cookie, int n) {}

    public void handleMessage(Message m) {
        WorkerArgs a = (WorkerArgs) m.obj;
        if (m.arg1 == QUERY) onQueryComplete(m.what, a.cookie, (Cursor) a.result);
        else if (m.arg1 == INSERT) onInsertComplete(m.what, a.cookie, (Uri) a.result);
        else if (m.arg1 == UPDATE) onUpdateComplete(m.what, a.cookie, (Integer) a.result);
        else if (m.arg1 == DELETE) onDeleteComplete(m.what, a.cookie, (Integer) a.result);
    }
}
