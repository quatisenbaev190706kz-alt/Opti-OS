package java.util.concurrent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class ThreadPoolExecutor extends AbstractExecutorService {
    public static class AbortPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {
            throw new RejectedExecutionException("Task " + r + " rejected from " + e);
        }
    }

    public static class CallerRunsPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {
            if (!e.isShutdown()) r.run();
        }
    }

    public static class DiscardPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {}
    }

    public static class DiscardOldestPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {
            if (e.isShutdown()) return;
            e.getQueue().poll();
            e.execute(r);
        }
    }

    private final BlockingQueue<Runnable> queue;
    private final HashSet<Thread> workers = new HashSet<Thread>();
    /** the workers that wait for a task: a shutdown interrupts only them */
    private final HashSet<Thread> waiting = new HashSet<Thread>();
    private final ThreadFactory factory;
    private final RejectedExecutionHandler rejected;
    private int core, max, busy;
    private long idle, completed;
    private boolean coreMayEnd, shutdown, stopped;

    public ThreadPoolExecutor(int core, int max, long idle, TimeUnit unit, BlockingQueue<Runnable> queue) {
        this(core, max, idle, unit, queue, Executors.defaultThreadFactory(), new AbortPolicy());
    }

    public ThreadPoolExecutor(int core, int max, long idle, TimeUnit unit, BlockingQueue<Runnable> queue, ThreadFactory f) {
        this(core, max, idle, unit, queue, f, new AbortPolicy());
    }

    public ThreadPoolExecutor(int core, int max, long idle, TimeUnit unit, BlockingQueue<Runnable> queue, RejectedExecutionHandler h) {
        this(core, max, idle, unit, queue, Executors.defaultThreadFactory(), h);
    }

    public ThreadPoolExecutor(int core, int max, long idle, TimeUnit unit, BlockingQueue<Runnable> queue, ThreadFactory f, RejectedExecutionHandler h) {
        if (core < 0 || max <= 0 || max < core || idle < 0) throw new IllegalArgumentException();
        this.core = core;
        this.max = max;
        this.idle = unit.toMillis(idle);
        this.queue = queue;
        factory = f;
        rejected = h;
    }

    protected void beforeExecute(Thread t, Runnable r) {}
    protected void afterExecute(Runnable r, Throwable t) {}
    protected void terminated() {}

    public void execute(Runnable r) {
        if (r == null) throw new NullPointerException();
        boolean taken;
        synchronized (this) {
            taken = !shutdown;
            if (taken) {
                if (workers.size() < core) hire(r);
                else if (!queue.offer(r)) {
                    if (workers.size() < max) hire(r);
                    else taken = false;
                } else if (workers.isEmpty()) hire(null);
            }
        }
        if (!taken) reject(r);
    }

    final void reject(Runnable r) {
        rejected.rejectedExecution(r, this);
    }

    private void hire(final Runnable first) {
        Thread t = factory.newThread(new Runnable() {
            public void run() {
                work(first);
            }
        });
        workers.add(t);
        t.start();
    }

    private void work(Runnable r) {
        Thread me = Thread.currentThread();
        try {
            for (r = r != null ? r : next(); r != null; r = next()) {
                synchronized (this) {
                    busy++;
                }
                Throwable failure = null;
                try {
                    beforeExecute(me, r);
                    r.run();
                } catch (RuntimeException e) {
                    failure = e;
                    throw e;
                } catch (Error e) {
                    failure = e;
                    throw e;
                } finally {
                    synchronized (this) {
                        busy--;
                        completed++;
                    }
                    afterExecute(r, failure);
                }
            }
        } finally {
            boolean last;
            synchronized (this) {
                workers.remove(me);
                last = shutdown && workers.isEmpty() && queue.isEmpty();
                // An exception took this worker; the queue still needs one.
                if (workers.isEmpty() && !queue.isEmpty()) hire(null);
                notifyAll();
            }
            if (last) terminated();
        }
    }

    /** The next task, or null if the worker is to go. */
    private Runnable next() {
        Thread me = Thread.currentThread();
        while (true) {
            boolean mayEnd;
            synchronized (this) {
                if (shutdown && queue.isEmpty()) return null;
                mayEnd = coreMayEnd || workers.size() > core;
                waiting.add(me);
            }
            try {
                Runnable r = mayEnd ? queue.poll(idle, TimeUnit.MILLISECONDS) : queue.take();
                if (r != null || mayEnd) return r;
            } catch (InterruptedException e) {
                // Either a leftover from a cancelled task or a shutdown.
            } finally {
                synchronized (this) {
                    waiting.remove(me);
                    // The interrupt was meant for the waiting, not for the next task.
                    if (!stopped) Thread.interrupted();
                }
            }
        }
    }

    public synchronized void shutdown() {
        shutdown = true;
        for (Thread t : waiting) t.interrupt();
        notifyAll();
    }

    public synchronized List<Runnable> shutdownNow() {
        shutdown = stopped = true;
        ArrayList<Runnable> v = new ArrayList<Runnable>();
        queue.drainTo(v);
        for (Thread t : workers) t.interrupt();
        notifyAll();
        return v;
    }

    public synchronized boolean isShutdown() {
        return shutdown;
    }

    public synchronized boolean isTerminated() {
        return shutdown && workers.isEmpty();
    }

    public synchronized boolean awaitTermination(long time, TimeUnit unit) throws InterruptedException {
        long end = unit.opti$end(time);
        while (!isTerminated()) if (!TimeUnit.opti$wait(this, end)) return false;
        return true;
    }

    public BlockingQueue<Runnable> getQueue() {
        return queue;
    }

    public synchronized int getPoolSize() {
        return workers.size();
    }

    public synchronized int getActiveCount() {
        return busy;
    }

    public synchronized long getCompletedTaskCount() {
        return completed;
    }

    public synchronized int getCorePoolSize() {
        return core;
    }

    public synchronized int getMaximumPoolSize() {
        return max;
    }

    public synchronized void setCorePoolSize(int n) {
        core = n;
    }

    public synchronized void setMaximumPoolSize(int n) {
        max = n;
    }

    public synchronized void setKeepAliveTime(long t, TimeUnit unit) {
        idle = unit.toMillis(t);
    }

    public synchronized void allowCoreThreadTimeOut(boolean on) {
        coreMayEnd = on;
    }
}
