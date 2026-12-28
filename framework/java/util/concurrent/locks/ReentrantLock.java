package java.util.concurrent.locks;

import java.util.concurrent.TimeUnit;

public class ReentrantLock implements Lock {
    private Thread owner;
    private int count;

    public ReentrantLock() {}

    public ReentrantLock(boolean fair) {}

    public synchronized boolean tryLock() {
        Thread me = Thread.currentThread();
        if (owner != null && owner != me) return false;
        owner = me;
        count++;
        return true;
    }

    public synchronized void lock() {
        boolean interrupted = false;
        while (!tryLock()) {
            try {
                wait();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) Thread.currentThread().interrupt();
    }

    public synchronized void lockInterruptibly() throws InterruptedException {
        while (!tryLock()) wait();
    }

    public synchronized boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
        long end = System.nanoTime() / 1000000 + unit.toMillis(time);
        while (!tryLock()) {
            long left = end - System.nanoTime() / 1000000;
            if (left <= 0) return false;
            wait(left);
        }
        return true;
    }

    public synchronized void unlock() {
        if (owner != Thread.currentThread()) throw new IllegalMonitorStateException();
        if (--count == 0) {
            owner = null;
            notifyAll();
        }
    }

    public synchronized boolean isLocked() {
        return owner != null;
    }

    public synchronized boolean isHeldByCurrentThread() {
        return owner == Thread.currentThread();
    }

    public synchronized int getHoldCount() {
        return isHeldByCurrentThread() ? count : 0;
    }

    public Condition newCondition() {
        return new Queue();
    }

    private class Queue implements Condition {
        /** Those who wait and those who may go: a signal is not lost if it comes before the wait. */
        private long arrived, released;

        private boolean sleep(long end) throws InterruptedException {
            if (!isHeldByCurrentThread()) throw new IllegalMonitorStateException();
            long mine;
            int held = count;
            boolean signalled = false;
            try {
                synchronized (this) {
                    mine = ++arrived;
                    for (int i = 0; i < held; i++) unlock();
                    try {
                        while (released < mine) {
                            long left = end == 0 ? 0 : end - System.nanoTime() / 1000000;
                            if (end != 0 && left <= 0) break;
                            wait(left);
                        }
                    } finally {
                        signalled = released >= mine;
                        // Leaving early: whoever comes later must not count on this one's place.
                        if (!signalled) released++;
                    }
                }
            } finally {
                for (int i = 0; i < held; i++) lock();
            }
            return signalled;
        }

        public void await() throws InterruptedException {
            sleep(0);
        }

        public boolean await(long time, TimeUnit unit) throws InterruptedException {
            return sleep(System.nanoTime() / 1000000 + Math.max(1, unit.toMillis(time)));
        }

        public long awaitNanos(long nanos) throws InterruptedException {
            long end = System.nanoTime() + nanos;
            if (nanos > 0) sleep((end + 999999) / 1000000);
            return end - System.nanoTime();
        }

        public void awaitUninterruptibly() {
            try {
                sleep(0);
            } catch (InterruptedException e) {
                // A wakeup without a signal is allowed.
                Thread.currentThread().interrupt();
            }
        }

        public void signal() {
            if (!isHeldByCurrentThread()) throw new IllegalMonitorStateException();
            synchronized (this) {
                if (released < arrived) released++;
                notifyAll();
            }
        }

        public void signalAll() {
            if (!isHeldByCurrentThread()) throw new IllegalMonitorStateException();
            synchronized (this) {
                released = arrived;
                notifyAll();
            }
        }
    }
}
