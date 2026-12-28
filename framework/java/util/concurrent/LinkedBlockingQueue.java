package java.util.concurrent;

import java.util.AbstractCollection;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Queue;

public class LinkedBlockingQueue<E> extends AbstractCollection<E> implements BlockingQueue<E> {
    private final Queue<E> items;
    private final int capacity;

    public LinkedBlockingQueue() {
        this(Integer.MAX_VALUE);
    }

    public LinkedBlockingQueue(int capacity) {
        this(new ArrayDeque<E>(), capacity);
    }

    LinkedBlockingQueue(Queue<E> items, int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException();
        this.items = items;
        this.capacity = capacity;
    }

    public synchronized boolean offer(E e) {
        if (e == null) throw new NullPointerException();
        if (items.size() >= capacity) return false;
        items.offer(e);
        notifyAll();
        return true;
    }

    public boolean add(E e) {
        if (!offer(e)) throw new IllegalStateException("Queue full");
        return true;
    }

    public synchronized void put(E e) throws InterruptedException {
        while (!offer(e)) wait();
    }

    public synchronized boolean offer(E e, long time, TimeUnit unit) throws InterruptedException {
        long end = unit.opti$end(time);
        while (!offer(e)) if (!TimeUnit.opti$wait(this, end)) return false;
        return true;
    }

    public synchronized E poll() {
        E e = items.poll();
        if (e != null) notifyAll();
        return e;
    }

    public synchronized E take() throws InterruptedException {
        E e;
        while ((e = poll()) == null) wait();
        return e;
    }

    public synchronized E poll(long time, TimeUnit unit) throws InterruptedException {
        long end = unit.opti$end(time);
        E e;
        while ((e = poll()) == null) if (!TimeUnit.opti$wait(this, end)) return null;
        return e;
    }

    public synchronized E peek() {
        return items.peek();
    }

    public E remove() {
        E e = poll();
        if (e == null) throw new NoSuchElementException();
        return e;
    }

    public E element() {
        E e = peek();
        if (e == null) throw new NoSuchElementException();
        return e;
    }

    public synchronized boolean remove(Object o) {
        boolean r = items.remove(o);
        if (r) notifyAll();
        return r;
    }

    public synchronized void clear() {
        items.clear();
        notifyAll();
    }

    public synchronized int size() {
        return items.size();
    }

    public synchronized int remainingCapacity() {
        return capacity - items.size();
    }

    public synchronized int drainTo(Collection<? super E> to) {
        int n = items.size();
        for (E e = poll(); e != null; e = poll()) to.add(e);
        return n;
    }

    /** Over a copy, so other threads may go on using the queue. */
    public synchronized Iterator<E> iterator() {
        return new ArrayList<E>(items).iterator();
    }
}
