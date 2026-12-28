package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public abstract class AbstractExecutorService implements ExecutorService {
    protected <T> RunnableFuture<T> newTaskFor(Callable<T> c) {
        return new FutureTask<T>(c);
    }

    protected <T> RunnableFuture<T> newTaskFor(Runnable r, T result) {
        return new FutureTask<T>(r, result);
    }

    private <T> Future<T> start(RunnableFuture<T> f) {
        execute(f);
        return f;
    }

    public <T> Future<T> submit(Callable<T> c) {
        return start(newTaskFor(c));
    }

    public <T> Future<T> submit(Runnable r, T result) {
        return start(newTaskFor(r, result));
    }

    public Future<?> submit(Runnable r) {
        return start(newTaskFor(r, (Void) null));
    }

    public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> all) throws InterruptedException {
        ArrayList<Future<T>> v = new ArrayList<Future<T>>();
        for (Callable<T> c : all) v.add(submit(c));
        for (Future<T> f : v) {
            try {
                f.get();
            } catch (ExecutionException e) {
                // The caller asks the future.
            } catch (CancellationException e) {
                // The same.
            }
        }
        return v;
    }
}
