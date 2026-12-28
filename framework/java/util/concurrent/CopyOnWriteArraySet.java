package java.util.concurrent;

import java.util.AbstractSet;
import java.util.Collection;
import java.util.Iterator;

public class CopyOnWriteArraySet<E> extends AbstractSet<E> implements java.io.Serializable {
    private final CopyOnWriteArrayList<E> items = new CopyOnWriteArrayList<E>();

    public CopyOnWriteArraySet() {}

    public CopyOnWriteArraySet(Collection<? extends E> c) {
        addAll(c);
    }

    public int size() {
        return items.size();
    }

    public boolean contains(Object o) {
        return items.contains(o);
    }

    public boolean add(E e) {
        return items.addIfAbsent(e);
    }

    public boolean remove(Object o) {
        return items.remove(o);
    }

    public void clear() {
        items.clear();
    }

    public Iterator<E> iterator() {
        return items.iterator();
    }
}
