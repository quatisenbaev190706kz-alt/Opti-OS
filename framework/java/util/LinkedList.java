package java.util;

/** Kept in a ring buffer: both ends stay O(1) and positions become O(1) too. */
public class LinkedList<E> extends AbstractList<E> implements Deque<E>, Cloneable, java.io.Serializable {
    private Object[] a = new Object[8];
    private int head;
    private int n;

    public LinkedList() {}

    public LinkedList(Collection<? extends E> c) {
        addAll(c);
    }

    private int at(int i) {
        return head + i & a.length - 1;
    }

    private void check(int i, int end) {
        if (i < 0 || i >= end) throw new IndexOutOfBoundsException("Index: " + i + ", Size: " + n);
    }

    private void grow() {
        modCount++;
        if (n < a.length) return;
        Object[] b = new Object[a.length * 2];
        for (int i = 0; i < n; i++) b[i] = a[at(i)];
        a = b;
        head = 0;
    }

    public int size() {
        return n;
    }

    @SuppressWarnings("unchecked")
    public E get(int i) {
        check(i, n);
        return (E) a[at(i)];
    }

    public E set(int i, E e) {
        E old = get(i);
        a[at(i)] = e;
        return old;
    }

    public void add(int i, E e) {
        check(i, n + 1);
        grow();
        if (i == 0) {
            head = head - 1 & a.length - 1;
        } else {
            for (int k = n; k > i; k--) a[at(k)] = a[at(k - 1)];
        }
        n++;
        a[at(i)] = e;
    }

    public E remove(int i) {
        E e = get(i);
        modCount++;
        if (i == 0) {
            a[head] = null;
            head = at(1);
        } else {
            for (int k = i; k < n - 1; k++) a[at(k)] = a[at(k + 1)];
            a[at(n - 1)] = null;
        }
        n--;
        return e;
    }

    public void addFirst(E e) {
        add(0, e);
    }

    public void addLast(E e) {
        add(n, e);
    }

    public boolean offer(E e) {
        return add(e);
    }

    public boolean offerFirst(E e) {
        addFirst(e);
        return true;
    }

    public boolean offerLast(E e) {
        return add(e);
    }

    public E getFirst() {
        if (n == 0) throw new NoSuchElementException();
        return get(0);
    }

    public E getLast() {
        if (n == 0) throw new NoSuchElementException();
        return get(n - 1);
    }

    public E removeFirst() {
        if (n == 0) throw new NoSuchElementException();
        return remove(0);
    }

    public E removeLast() {
        if (n == 0) throw new NoSuchElementException();
        return remove(n - 1);
    }

    public E peekFirst() {
        return n == 0 ? null : get(0);
    }

    public E peekLast() {
        return n == 0 ? null : get(n - 1);
    }

    public E pollFirst() {
        return n == 0 ? null : remove(0);
    }

    public E pollLast() {
        return n == 0 ? null : remove(n - 1);
    }

    public E remove() {
        return removeFirst();
    }

    public E poll() {
        return pollFirst();
    }

    public E element() {
        return getFirst();
    }

    public E peek() {
        return peekFirst();
    }

    public void push(E e) {
        addFirst(e);
    }

    public E pop() {
        return removeFirst();
    }

    public Iterator<E> descendingIterator() {
        final ListIterator<E> i = listIterator(n);
        return new Iterator<E>() {
            public boolean hasNext() {
                return i.hasPrevious();
            }

            public E next() {
                return i.previous();
            }

            public void remove() {
                i.remove();
            }
        };
    }

    public Object clone() {
        return new LinkedList<E>(this);
    }
}
