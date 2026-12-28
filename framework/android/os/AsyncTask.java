package android.os;

import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public abstract class AsyncTask<Params, Progress, Result> {
    public enum Status { PENDING, RUNNING, FINISHED }

    public static final Executor THREAD_POOL_EXECUTOR = Executors.newCachedThreadPool();
    /** One task after the other, as on Android. */
    public static final Executor SERIAL_EXECUTOR = Executors.newSingleThreadExecutor();

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    private volatile Status status = Status.PENDING;
    private volatile boolean cancelled;
    private Params[] params;
    private final FutureTask<Result> future = new FutureTask<Result>(new Callable<Result>() {
        public Result call() {
            final Result r = doInBackground(params);
            HANDLER.post(new Runnable() {
                public void run() {
                    finish(r);
                }
            });
            return r;
        }
    });

    protected abstract Result doInBackground(Params... p);
    protected void onPreExecute() {}
    protected void onPostExecute(Result r) {}
    protected void onProgressUpdate(Progress... p) {}
    protected void onCancelled() {}

    protected void onCancelled(Result r) {
        onCancelled();
    }

    private void finish(Result r) {
        if (status == Status.FINISHED) return;
        status = Status.FINISHED;
        if (cancelled) onCancelled(r);
        else onPostExecute(r);
    }

    public final AsyncTask<Params, Progress, Result> execute(Params... p) {
        return executeOnExecutor(SERIAL_EXECUTOR, p);
    }

    public static void execute(Runnable r) {
        SERIAL_EXECUTOR.execute(r);
    }

    public final AsyncTask<Params, Progress, Result> executeOnExecutor(Executor e, Params... p) {
        if (status != Status.PENDING) {
            throw new IllegalStateException(status == Status.RUNNING ? "Cannot execute task: the task is already running."
                : "Cannot execute task: the task has already been executed (a task can be executed only once)");
        }
        status = Status.RUNNING;
        onPreExecute();
        params = p;
        e.execute(new Runnable() {
            public void run() {
                future.run();
                Throwable t = future.opti$failure();
                if (t instanceof RuntimeException) throw (RuntimeException) t;
                if (t instanceof Error) throw (Error) t;
            }
        });
        return this;
    }

    protected final void publishProgress(final Progress... p) {
        if (cancelled) return;
        HANDLER.post(new Runnable() {
            public void run() {
                if (!cancelled) onProgressUpdate(p);
            }
        });
    }

    public final boolean cancel(boolean interrupt) {
        cancelled = true;
        boolean stopped = future.cancel(interrupt);
        if (stopped) {
            HANDLER.post(new Runnable() {
                public void run() {
                    finish(null);
                }
            });
        }
        return stopped;
    }

    public final boolean isCancelled() {
        return cancelled;
    }

    public final Status getStatus() {
        return status;
    }

    public final Result get() throws InterruptedException, ExecutionException {
        return future.get();
    }

    public final Result get(long time, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
        return future.get(time, unit);
    }
}
