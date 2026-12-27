package opti;

import java.util.AbstractCollection;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedList;

/** A Deque that is not a List: what ArrayDeque needs from LinkedList. */
public class Ring<E> extends AbstractCollection<E> implements Deque<E> {
    private final LinkedList<E> l = new LinkedList<E>();

    public int size() {
        return l.size();
    }

    public Iterator<E> iterator() {
        return l.iterator();
    }

    public Iterator<E> descendingIterator() {
        return l.descendingIterator();
    }

    public void clear() {
        l.clear();
    }

    public boolean add(E e) {
        addLast(e);
        return true;
    }

    public void addFirst(E e) {
        l.addFirst(e);
    }

    public void addLast(E e) {
        l.addLast(e);
    }

    public boolean offer(E e) {
        addLast(e);
        return true;
    }

    public boolean offerFirst(E e) {
        addFirst(e);
        return true;
    }

    public boolean offerLast(E e) {
        addLast(e);
        return true;
    }

    public void push(E e) {
        addFirst(e);
    }

    public E pop() {
        return l.removeFirst();
    }

    public E remove() {
        return l.removeFirst();
    }

    public E removeFirst() {
        return l.removeFirst();
    }

    public E removeLast() {
        return l.removeLast();
    }

    public E poll() {
        return l.pollFirst();
    }

    public E pollFirst() {
        return l.pollFirst();
    }

    public E pollLast() {
        return l.pollLast();
    }

    public E element() {
        return l.getFirst();
    }

    public E getFirst() {
        return l.getFirst();
    }

    public E getLast() {
        return l.getLast();
    }

    public E peek() {
        return l.peekFirst();
    }

    public E peekFirst() {
        return l.peekFirst();
    }

    public E peekLast() {
        return l.peekLast();
    }
}
