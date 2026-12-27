package java.util;

public abstract class AbstractCollection<E> implements Collection<E> {
    protected AbstractCollection() {}

    public abstract Iterator<E> iterator();
    public abstract int size();

    public boolean isEmpty() {
        return size() == 0;
    }

    public boolean contains(Object o) {
        for (E e : this) if (Objects.equals(o, e)) return true;
        return false;
    }

    public Object[] toArray() {
        return toArray(new Object[size()]);
    }

    @SuppressWarnings("unchecked")
    public <T> T[] toArray(T[] a) {
        int n = size(), i = 0;
        if (a.length < n) a = (T[]) a.getClass().arrayOf(n);
        for (E e : this) a[i++] = (T) e;
        if (i < a.length) a[i] = null;
        return a;
    }

    public boolean add(E e) {
        throw new UnsupportedOperationException("add");
    }

    public boolean remove(Object o) {
        for (Iterator<E> i = iterator(); i.hasNext(); ) {
            if (Objects.equals(o, i.next())) {
                i.remove();
                return true;
            }
        }
        return false;
    }

    public boolean containsAll(Collection<?> c) {
        for (Object o : c) if (!contains(o)) return false;
        return true;
    }

    public boolean addAll(Collection<? extends E> c) {
        boolean any = false;
        for (E e : c) any |= add(e);
        return any;
    }

    public boolean removeAll(Collection<?> c) {
        return keep(c, false);
    }

    public boolean retainAll(Collection<?> c) {
        return keep(c, true);
    }

    private boolean keep(Collection<?> c, boolean in) {
        boolean any = false;
        for (Iterator<E> i = iterator(); i.hasNext(); ) {
            if (c.contains(i.next()) != in) {
                i.remove();
                any = true;
            }
        }
        return any;
    }

    public void clear() {
        for (Iterator<E> i = iterator(); i.hasNext(); ) {
            i.next();
            i.remove();
        }
    }

    public String toString() {
        StringBuilder b = new StringBuilder("[");
        boolean first = true;
        for (E e : this) {
            if (!first) b.append(", ");
            first = false;
            b.append(e == this ? "(this Collection)" : String.valueOf(e));
        }
        return b.append(']').toString();
    }
}
