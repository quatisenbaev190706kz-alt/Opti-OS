package java.util.concurrent.locks;

import java.util.concurrent.TimeUnit;

/** Readers exclude each other too: an app has one processor, so they would not get faster. */
public class ReentrantReadWriteLock implements ReadWriteLock {
    private static class Side implements Lock {
        final ReentrantLock lock;

        Side(ReentrantLock l) {
            lock = l;
        }

        public void lock() {
            lock.lock();
        }

        public void lockInterruptibly() throws InterruptedException {
            lock.lockInterruptibly();
        }

        public boolean tryLock() {
            return lock.tryLock();
        }

        public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
            return lock.tryLock(time, unit);
        }

        public void unlock() {
            lock.unlock();
        }

        public Condition newCondition() {
            return lock.newCondition();
        }
    }

    public static class ReadLock extends Side {
        ReadLock(ReentrantLock l) {
            super(l);
        }
    }

    public static class WriteLock extends Side {
        WriteLock(ReentrantLock l) {
            super(l);
        }

        public boolean isHeldByCurrentThread() {
            return lock.isHeldByCurrentThread();
        }
    }

    private final ReentrantLock lock = new ReentrantLock();
    private final ReadLock read = new ReadLock(lock);
    private final WriteLock write = new WriteLock(lock);

    public ReentrantReadWriteLock() {}

    public ReentrantReadWriteLock(boolean fair) {}

    public ReadLock readLock() {
        return read;
    }

    public WriteLock writeLock() {
        return write;
    }
}
