package android.content;

import android.os.AsyncTask;
import android.os.OperationCanceledException;

public abstract class AsyncTaskLoader<D> extends Loader<D> {
    private final class Task extends AsyncTask<Void, Void, D> {
        protected D doInBackground(Void... none) {
            try {
                return onLoadInBackground();
            } catch (OperationCanceledException e) {
                if (!isCancelled()) throw e;
                return null;
            }
        }

        protected void onPostExecute(D d) {
            if (task != this) {
                onCanceled(d);
            } else {
                task = null;
                if (isAbandoned()) onCanceled(d);
                else deliverResult(d);
            }
        }

        protected void onCancelled(D d) {
            onCanceled(d);
            if (task == this) task = null;
            deliverCancellation();
        }
    }

    private Task task;

    public AsyncTaskLoader(Context c) {
        super(c);
    }

    public void setUpdateThrottle(long ms) {}

    protected void onForceLoad() {
        super.onForceLoad();
        cancelLoad();
        task = new Task();
        task.execute();
    }

    protected boolean onCancelLoad() {
        if (task == null) return false;
        boolean r = task.cancel(false);
        if (r) cancelLoadInBackground();
        task = null;
        return r;
    }

    public void onCanceled(D d) {}

    public abstract D loadInBackground();

    protected D onLoadInBackground() {
        return loadInBackground();
    }

    public void cancelLoadInBackground() {}

    public boolean isLoadInBackgroundCanceled() {
        return task != null && task.isCancelled();
    }
}
