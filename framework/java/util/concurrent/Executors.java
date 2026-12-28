package java.util.concurrent;

public class Executors {
    private static int pools;

    private Executors() {}

    public static ThreadFactory defaultThreadFactory() {
        final int pool = ++pools;
        return new ThreadFactory() {
            private int n;

            public Thread newThread(Runnable r) {
                return new Thread(r, "pool-" + pool + "-thread-" + ++n);
            }
        };
    }

    public static ExecutorService newFixedThreadPool(int n) {
        return newFixedThreadPool(n, defaultThreadFactory());
    }

    public static ExecutorService newFixedThreadPool(int n, ThreadFactory f) {
        return new ThreadPoolExecutor(n, n, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(), f);
    }

    public static ExecutorService newSingleThreadExecutor() {
        return newFixedThreadPool(1);
    }

    public static ExecutorService newSingleThreadExecutor(ThreadFactory f) {
        return newFixedThreadPool(1, f);
    }

    public static ExecutorService newCachedThreadPool() {
        return newCachedThreadPool(defaultThreadFactory());
    }

    public static ExecutorService newCachedThreadPool(ThreadFactory f) {
        return new ThreadPoolExecutor(0, Integer.MAX_VALUE, 60, TimeUnit.SECONDS, new SynchronousQueue<Runnable>(), f);
    }

    public static ScheduledExecutorService newScheduledThreadPool(int n) {
        return new ScheduledThreadPoolExecutor(n);
    }

    public static ScheduledExecutorService newScheduledThreadPool(int n, ThreadFactory f) {
        return new ScheduledThreadPoolExecutor(n, f);
    }

    public static ScheduledExecutorService newSingleThreadScheduledExecutor() {
        return new ScheduledThreadPoolExecutor(1);
    }

    public static ScheduledExecutorService newSingleThreadScheduledExecutor(ThreadFactory f) {
        return new ScheduledThreadPoolExecutor(1, f);
    }

    public static <T> Callable<T> callable(final Runnable r, final T result) {
        return new Callable<T>() {
            public T call() {
                r.run();
                return result;
            }
        };
    }
}
