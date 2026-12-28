package java.util.concurrent;

/** Hands over from thread to thread: takes an item only while somebody waits for it. */
public class SynchronousQueue<E> extends LinkedBlockingQueue<E> {
    private int takers;

    public SynchronousQueue() {}

    public SynchronousQueue(boolean fair) {}

    public synchronized boolean offer(E e) {
        return super.size() < takers && super.offer(e);
    }

    public synchronized E take() throws InterruptedException {
        takers++;
        notifyAll();
        try {
            return super.take();
        } catch (InterruptedException e) {
            return late(e);
        } finally {
            takers--;
        }
    }

    public synchronized E poll(long time, TimeUnit unit) throws InterruptedException {
        takers++;
        notifyAll();
        try {
            return super.poll(time, unit);
        } catch (InterruptedException e) {
            return late(e);
        } finally {
            takers--;
        }
    }

    /** An item may have come together with the interrupt; it must not get lost. */
    private E late(InterruptedException e) throws InterruptedException {
        E item = poll();
        if (item == null) throw e;
        Thread.currentThread().interrupt();
        return item;
    }

    public int size() {
        return 0;
    }

    public int remainingCapacity() {
        return 0;
    }
}
