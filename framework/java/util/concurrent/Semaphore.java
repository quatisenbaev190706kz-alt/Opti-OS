package java.util.concurrent;

public class Semaphore {
    private int permits;

    public Semaphore(int n) {
        permits = n;
    }

    public Semaphore(int n, boolean fair) {
        permits = n;
    }

    public void acquire() throws InterruptedException {
        acquire(1);
    }

    public synchronized void acquire(int n) throws InterruptedException {
        while (!tryAcquire(n)) wait();
    }

    public synchronized void acquireUninterruptibly() {
        boolean interrupted = false;
        while (!tryAcquire(1)) {
            try {
                wait();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) Thread.currentThread().interrupt();
    }

    public boolean tryAcquire() {
        return tryAcquire(1);
    }

    public synchronized boolean tryAcquire(int n) {
        if (permits < n) return false;
        permits -= n;
        return true;
    }

    public synchronized boolean tryAcquire(long time, TimeUnit unit) throws InterruptedException {
        long end = unit.opti$end(time);
        while (!tryAcquire(1)) if (!TimeUnit.opti$wait(this, end)) return false;
        return true;
    }

    public void release() {
        release(1);
    }

    public synchronized void release(int n) {
        permits += n;
        notifyAll();
    }

    public synchronized int availablePermits() {
        return permits;
    }
}
