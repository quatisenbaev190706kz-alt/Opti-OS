package java.util.concurrent;

public class CountDownLatch {
    private long count;

    public CountDownLatch(int n) {
        if (n < 0) throw new IllegalArgumentException("count < 0");
        count = n;
    }

    public synchronized void countDown() {
        if (count > 0 && --count == 0) notifyAll();
    }

    public synchronized long getCount() {
        return count;
    }

    public synchronized void await() throws InterruptedException {
        while (count > 0) wait();
    }

    public synchronized boolean await(long time, TimeUnit unit) throws InterruptedException {
        long end = unit.opti$end(time);
        while (count > 0) if (!TimeUnit.opti$wait(this, end)) return false;
        return true;
    }
}
