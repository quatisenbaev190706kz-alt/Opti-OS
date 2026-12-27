package java.util;

public class Stack<E> extends Vector<E> {
    public E push(E e) {
        add(e);
        return e;
    }

    public E pop() {
        E e = peek();
        remove(size() - 1);
        return e;
    }

    public E peek() {
        if (isEmpty()) throw new EmptyStackException();
        return get(size() - 1);
    }

    public boolean empty() {
        return isEmpty();
    }

    public int search(Object o) {
        int i = lastIndexOf(o);
        return i < 0 ? -1 : size() - i;
    }
}
