package java.util;

import java.util.function.UnaryOperator;

public interface List<E> extends Collection<E> {
    E get(int i);
    E set(int i, E e);
    void add(int i, E e);
    E remove(int i);
    boolean addAll(int i, Collection<? extends E> c);
    int indexOf(Object o);
    int lastIndexOf(Object o);
    ListIterator<E> listIterator();
    ListIterator<E> listIterator(int i);
    List<E> subList(int from, int to);

    @SuppressWarnings("unchecked")
    default void sort(Comparator<? super E> c) {
        Object[] a = toArray();
        Arrays.sort(a, (Comparator<Object>) c);
        for (int i = 0; i < a.length; i++) set(i, (E) a[i]);
    }

    default void replaceAll(UnaryOperator<E> f) {
        for (int i = 0; i < size(); i++) set(i, f.apply(get(i)));
    }
}
