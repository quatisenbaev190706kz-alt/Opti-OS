package java.util.concurrent;

public class FutureTask<V> implements RunnableFuture<V> {
    private final Callable<V> work;
    private Thread runner;
    private boolean done, cancelled;
    private V result;
    private Throwable failure;

    public FutureTask(Callable<V> work) {
        if (work == null) throw new NullPointerException();
        this.work = work;
    }

    public FutureTask(final Runnable r, final V result) {
        this(new Callable<V>() {
            public V call() {
                r.run();
                return result;
            }
        });
    }

    protected void done() {}

    protected void set(V v) {
        end(v, null, false);
    }

    protected void setException(Throwable t) {
        end(null, t, false);
    }

    private boolean end(V v, Throwable t, boolean cancel) {
        synchronized (this) {
            if (done) return false;
            result = v;
            failure = t;
            cancelled = cancel;
            done = true;
            notifyAll();
        }
        done();
        return true;
    }

    private synchronized boolean begin() {
        if (done || runner != null) return false;
        runner = Thread.currentThread();
        return true;
    }

    public void run() {
        if (!begin()) return;
        try {
            set(work.call());
        } catch (Throwable t) {
            setException(t);
        }
    }

    /** Runs the work and leaves the task ready for the next time; false if it failed or was cancelled. */
    protected boolean runAndReset() {
        if (!begin()) return false;
        try {
            work.call();
        } catch (Throwable t) {
            setException(t);
        }
        synchronized (this) {
            runner = null;
            return !done;
        }
    }

    public boolean cancel(boolean interrupt) {
        Thread t;
        synchronized (this) {
            t = runner;
        }
        if (!end(null, null, true)) return false;
        if (interrupt && t != null) t.interrupt();
        return true;
    }

    public synchronized boolean isCancelled() {
        return cancelled;
    }

    public synchronized boolean isDone() {
        return done;
    }

    /** What the work threw, or null. */
    public synchronized Throwable opti$failure() {
        return failure;
    }

    private V answer() throws ExecutionException {
        if (cancelled) throw new CancellationException();
        if (failure != null) throw new ExecutionException(failure);
        return result;
    }

    public synchronized V get() throws InterruptedException, ExecutionException {
        while (!done) wait();
        return answer();
    }

    public synchronized V get(long time, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
        long end = unit.opti$end(time);
        while (!done) if (!TimeUnit.opti$wait(this, end)) throw new TimeoutException();
        return answer();
    }
}
