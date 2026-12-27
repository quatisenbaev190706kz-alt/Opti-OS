package java.util;

public class Vector<E> extends ArrayList<E> {
    public Vector() {}

    public Vector(int capacity) {
        super(capacity);
    }

    public E elementAt(int i) {
        return get(i);
    }

    public void addElement(E e) {
        add(e);
    }

    public E firstElement() {
        return get(0);
    }

    public E lastElement() {
        return get(size() - 1);
    }
}
