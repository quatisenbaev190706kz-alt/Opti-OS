package java.util.concurrent;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;

/** Every change makes a new list, so whoever iterates keeps the old one. */
public class CopyOnWriteArrayList<E> extends AbstractList<E> implements java.util.RandomAccess, java.io.Serializable {
    private volatile ArrayList<E> items;

    public CopyOnWriteArrayList() {
        items = new ArrayList<E>();
    }

    public CopyOnWriteArrayList(Collection<? extends E> c) {
        items = new ArrayList<E>(c);
    }

    public int size() {
        return items.size();
    }

    public E get(int i) {
        return items.get(i);
    }

    public synchronized E set(int i, E e) {
        ArrayList<E> l = new ArrayList<E>(items);
        E old = l.set(i, e);
        items = l;
        return old;
    }

    public synchronized boolean add(E e) {
        add(items.size(), e);
        return true;
    }

    public synchronized void add(int i, E e) {
        ArrayList<E> l = new ArrayList<E>(items);
        l.add(i, e);
        items = l;
    }

    public synchronized boolean addIfAbsent(E e) {
        return !items.contains(e) && add(e);
    }

    public synchronized boolean addAll(Collection<? extends E> c) {
        ArrayList<E> l = new ArrayList<E>(items);
        boolean r = l.addAll(c);
        items = l;
        return r;
    }

    public synchronized E remove(int i) {
        ArrayList<E> l = new ArrayList<E>(items);
        E old = l.remove(i);
        items = l;
        return old;
    }

    public synchronized boolean remove(Object o) {
        int i = items.indexOf(o);
        if (i >= 0) remove(i);
        return i >= 0;
    }

    public synchronized boolean removeAll(Collection<?> c) {
        ArrayList<E> l = new ArrayList<E>(items);
        boolean r = l.removeAll(c);
        items = l;
        return r;
    }

    public synchronized boolean retainAll(Collection<?> c) {
        ArrayList<E> l = new ArrayList<E>(items);
        boolean r = l.retainAll(c);
        items = l;
        return r;
    }

    public synchronized void clear() {
        items = new ArrayList<E>();
    }

    private List<E> now() {
        return Collections.unmodifiableList(items);
    }

    public Iterator<E> iterator() {
        return now().iterator();
    }

    public ListIterator<E> listIterator() {
        return now().listIterator();
    }

    public ListIterator<E> listIterator(int i) {
        return now().listIterator(i);
    }
}
