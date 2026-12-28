package java.util.concurrent;

import java.util.Comparator;
import java.util.PriorityQueue;

public class PriorityBlockingQueue<E> extends LinkedBlockingQueue<E> {
    public PriorityBlockingQueue() {
        super(new PriorityQueue<E>(), Integer.MAX_VALUE);
    }

    public PriorityBlockingQueue(int initial, Comparator<? super E> c) {
        super(new PriorityQueue<E>(initial, c), Integer.MAX_VALUE);
    }
}
