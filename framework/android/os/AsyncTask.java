package android.os;

/** doInBackground runs on the main loop: there is one thread. */
public abstract class AsyncTask<Params, Progress, Result> {
    private boolean cancelled;

    protected abstract Result doInBackground(Params... p);
    protected void onPreExecute() {}
    protected void onPostExecute(Result r) {}
    protected void onProgressUpdate(Progress... p) {}
    protected void onCancelled() {}

    public final AsyncTask<Params, Progress, Result> execute(final Params... p) {
        onPreExecute();
        new Handler().post(new Runnable() {
            public void run() {
                Result r = cancelled ? null : doInBackground(p);
                if (cancelled) onCancelled();
                else onPostExecute(r);
            }
        });
        return this;
    }

    protected final void publishProgress(Progress... p) {
        onProgressUpdate(p);
    }

    public final boolean cancel(boolean interrupt) {
        cancelled = true;
        return true;
    }

    public final boolean isCancelled() {
        return cancelled;
    }
}
