package java.util;

public class PriorityQueue<E> extends AbstractCollection<E> implements Queue<E>, java.io.Serializable {
    private final ArrayList<E> heap = new ArrayList<E>();
    private final Comparator<? super E> order;

    public PriorityQueue() {
        this(null);
    }

    public PriorityQueue(int capacity) {
        this(null);
    }

    public PriorityQueue(int capacity, Comparator<? super E> order) {
        this(order);
    }

    public PriorityQueue(Comparator<? super E> order) {
        this.order = order;
    }

    @SuppressWarnings("unchecked")
    private boolean less(int a, int b) {
        E x = heap.get(a), y = heap.get(b);
        return (order != null ? order.compare(x, y) : ((Comparable<E>) x).compareTo(y)) < 0;
    }

    private void up(int i) {
        for (; i > 0 && less(i, (i - 1) / 2); i = (i - 1) / 2) Collections.swap(heap, i, (i - 1) / 2);
    }

    private void down(int i) {
        while (true) {
            int c = 2 * i + 1;
            if (c >= heap.size()) return;
            if (c + 1 < heap.size() && less(c + 1, c)) c++;
            if (!less(c, i)) return;
            Collections.swap(heap, i, c);
            i = c;
        }
    }

    private E take(int i) {
        E e = heap.get(i), tail = heap.remove(heap.size() - 1);
        if (i < heap.size()) {
            heap.set(i, tail);
            down(i);
            up(i);
        }
        return e;
    }

    public int size() {
        return heap.size();
    }

    public boolean add(E e) {
        return offer(e);
    }

    public boolean offer(E e) {
        if (e == null) throw new NullPointerException();
        heap.add(e);
        up(heap.size() - 1);
        return true;
    }

    public E peek() {
        return heap.isEmpty() ? null : heap.get(0);
    }

    public E poll() {
        return heap.isEmpty() ? null : take(0);
    }

    public E element() {
        if (heap.isEmpty()) throw new NoSuchElementException();
        return heap.get(0);
    }

    public E remove() {
        if (heap.isEmpty()) throw new NoSuchElementException();
        return take(0);
    }

    public boolean remove(Object o) {
        int i = heap.indexOf(o);
        if (i >= 0) take(i);
        return i >= 0;
    }

    public void clear() {
        heap.clear();
    }

    public Iterator<E> iterator() {
        return Collections.unmodifiableList(heap).iterator();
    }
}
