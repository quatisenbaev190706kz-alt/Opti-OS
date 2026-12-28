package java.util.concurrent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.PriorityQueue;

/** Tasks wait here until they are due and then go through the queue of the pool. */
public class ScheduledThreadPoolExecutor extends ThreadPoolExecutor implements ScheduledExecutorService {
    private static long count;

    private class Task<V> extends FutureTask<V> implements ScheduledFuture<V> {
        long at;
        final long number = ++count;
        /** Above 0: from start to start. Below: from end to start. 0: once. */
        final long period;

        Task(Callable<V> c, long at, long period) {
            super(c);
            this.at = at;
            this.period = period;
        }

        public void run() {
            if (period == 0) {
                super.run();
            } else if (runAndReset()) {
                at = period > 0 ? at + period : now() - period;
                add(this);
            }
        }

        public boolean cancel(boolean interrupt) {
            boolean r = super.cancel(interrupt);
            synchronized (later) {
                later.remove(this);
            }
            return r;
        }

        public long getDelay(TimeUnit unit) {
            return unit.convert(at - now(), TimeUnit.MILLISECONDS);
        }

        public int compareTo(Delayed d) {
            Task<?> t = (Task<?>) d;
            return at != t.at ? at < t.at ? -1 : 1 : number < t.number ? -1 : number > t.number ? 1 : 0;
        }
    }

    private final PriorityQueue<Task<?>> later = new PriorityQueue<Task<?>>();
    private Thread clock;
    private boolean closing;

    public ScheduledThreadPoolExecutor(int core) {
        this(core, Executors.defaultThreadFactory());
    }

    public ScheduledThreadPoolExecutor(int core, ThreadFactory f) {
        super(Math.max(core, 1), Integer.MAX_VALUE, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(), f);
    }

    private static long now() {
        return System.nanoTime() / 1000000;
    }

    private void add(Task<?> t) {
        synchronized (later) {
            if (closing) return;
            later.add(t);
            if (clock == null) {
                clock = new Thread("scheduler") {
                    public void run() {
                        tick();
                    }
                };
                clock.setDaemon(true);
                clock.start();
            }
            later.notifyAll();
        }
    }

    private void tick() {
        while (true) {
            Task<?> t;
            synchronized (later) {
                t = later.peek();
                if (t == null) {
                    // The next add starts a new one.
                    clock = null;
                    if (closing) super.shutdown();
                    return;
                }
                long wait = t.at - now();
                if (wait > 0) {
                    try {
                        later.wait(wait);
                    } catch (InterruptedException e) {
                        // Look again.
                    }
                    continue;
                }
                later.poll();
            }
            super.execute(t);
        }
    }

    private <V> ScheduledFuture<V> plan(Callable<V> c, long first, long period, TimeUnit unit) {
        if (closing) throw new RejectedExecutionException("the executor has been shut down");
        Task<V> t = new Task<V>(c, now() + unit.toMillis(Math.max(0, first)), period);
        add(t);
        return t;
    }

    private static Callable<Object> call(final Runnable r) {
        if (r == null) throw new NullPointerException();
        return new Callable<Object>() {
            public Object call() {
                r.run();
                return null;
            }
        };
    }

    public ScheduledFuture<?> schedule(Runnable r, long delay, TimeUnit unit) {
        return plan(call(r), delay, 0, unit);
    }

    public <V> ScheduledFuture<V> schedule(Callable<V> c, long delay, TimeUnit unit) {
        return plan(c, delay, 0, unit);
    }

    public ScheduledFuture<?> scheduleAtFixedRate(Runnable r, long first, long period, TimeUnit unit) {
        if (period <= 0) throw new IllegalArgumentException();
        return plan(call(r), first, Math.max(1, unit.toMillis(period)), unit);
    }

    public ScheduledFuture<?> scheduleWithFixedDelay(Runnable r, long first, long delay, TimeUnit unit) {
        if (delay <= 0) throw new IllegalArgumentException();
        return plan(call(r), first, -Math.max(1, unit.toMillis(delay)), unit);
    }

    public void execute(Runnable r) {
        if (closing) reject(r);
        else super.execute(r);
    }

    /** What repeats stops; what was planned once still runs. */
    public void shutdown() {
        synchronized (later) {
            closing = true;
            for (Iterator<Task<?>> i = later.iterator(); i.hasNext(); ) if (i.next().period != 0) i.remove();
            if (clock == null) super.shutdown();
            later.notifyAll();
        }
    }

    public List<Runnable> shutdownNow() {
        synchronized (later) {
            closing = true;
            ArrayList<Runnable> v = new ArrayList<Runnable>(later);
            later.clear();
            later.notifyAll();
            v.addAll(super.shutdownNow());
            return v;
        }
    }

    public boolean isShutdown() {
        return closing;
    }
}
