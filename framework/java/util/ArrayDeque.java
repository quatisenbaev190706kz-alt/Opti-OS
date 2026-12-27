package java.util;

/** Ring buffer; the base class adds positions, which LinkedList exposes as a List. */
public class ArrayDeque<E> extends opti.Ring<E> {
    public ArrayDeque() {}
    public ArrayDeque(int capacity) {}

    public ArrayDeque(Collection<? extends E> c) {
        addAll(c);
    }

    public void addFirst(E e) {
        if (e == null) throw new NullPointerException();
        super.addFirst(e);
    }

    public void addLast(E e) {
        if (e == null) throw new NullPointerException();
        super.addLast(e);
    }
}
