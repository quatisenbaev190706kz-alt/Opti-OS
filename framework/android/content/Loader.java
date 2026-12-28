package android.content;

import android.database.ContentObserver;
import android.os.Handler;

public class Loader<D> {
    public interface OnLoadCompleteListener<D> {
        void onLoadComplete(Loader<D> l, D data);
    }

    public interface OnLoadCanceledListener<D> {
        void onLoadCanceled(Loader<D> l);
    }

    public final class ForceLoadContentObserver extends ContentObserver {
        public ForceLoadContentObserver() {
            super(new Handler());
        }

        public boolean deliverSelfNotifications() {
            return true;
        }

        public void onChange(boolean self) {
            onContentChanged();
        }
    }

    private final Context context;
    private int id;
    private OnLoadCompleteListener<D> listener;
    private OnLoadCanceledListener<D> onCancel;
    private boolean started, abandoned, reset = true, changed;

    public Loader(Context c) {
        context = c.getApplicationContext();
    }

    public Context getContext() {
        return context;
    }

    public int getId() {
        return id;
    }

    public void deliverResult(D data) {
        if (listener != null) listener.onLoadComplete(this, data);
    }

    public void deliverCancellation() {
        if (onCancel != null) onCancel.onLoadCanceled(this);
    }

    public void registerListener(int id, OnLoadCompleteListener<D> l) {
        this.id = id;
        listener = l;
    }

    public void unregisterListener(OnLoadCompleteListener<D> l) {
        if (listener == l) listener = null;
    }

    public void registerOnLoadCanceledListener(OnLoadCanceledListener<D> l) {
        onCancel = l;
    }

    public void unregisterOnLoadCanceledListener(OnLoadCanceledListener<D> l) {
        onCancel = null;
    }

    public boolean isStarted() {
        return started;
    }

    public boolean isAbandoned() {
        return abandoned;
    }

    public boolean isReset() {
        return reset;
    }

    public final void startLoading() {
        started = true;
        reset = abandoned = false;
        onStartLoading();
    }

    protected void onStartLoading() {}

    public boolean cancelLoad() {
        return onCancelLoad();
    }

    protected boolean onCancelLoad() {
        return false;
    }

    public void forceLoad() {
        onForceLoad();
    }

    protected void onForceLoad() {}

    public void stopLoading() {
        started = false;
        onStopLoading();
    }

    protected void onStopLoading() {}

    public void abandon() {
        abandoned = true;
        onAbandon();
    }

    protected void onAbandon() {}

    public void reset() {
        onReset();
        reset = true;
        started = abandoned = changed = false;
    }

    protected void onReset() {}

    public boolean takeContentChanged() {
        boolean r = changed;
        changed = false;
        return r;
    }

    public void commitContentChanged() {}

    public void rollbackContentChanged() {
        onContentChanged();
    }

    public void onContentChanged() {
        if (started) forceLoad();
        else changed = true;
    }

    public String dataToString(D d) {
        return String.valueOf(d);
    }
}
