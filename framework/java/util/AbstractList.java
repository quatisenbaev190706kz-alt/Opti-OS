package java.util;

public abstract class AbstractList<E> extends AbstractCollection<E> implements List<E> {
    protected int modCount;

    protected AbstractList() {}

    public abstract E get(int i);

    public E set(int i, E e) {
        throw new UnsupportedOperationException("set");
    }

    public void add(int i, E e) {
        throw new UnsupportedOperationException("add");
    }

    public E remove(int i) {
        throw new UnsupportedOperationException("remove");
    }

    public boolean add(E e) {
        add(size(), e);
        return true;
    }

    public boolean addAll(int at, Collection<? extends E> c) {
        for (E e : c) add(at++, e);
        return !c.isEmpty();
    }

    public int indexOf(Object o) {
        for (int i = 0, n = size(); i < n; i++) if (Objects.equals(o, get(i))) return i;
        return -1;
    }

    public int lastIndexOf(Object o) {
        for (int i = size() - 1; i >= 0; i--) if (Objects.equals(o, get(i))) return i;
        return -1;
    }

    public boolean contains(Object o) {
        return indexOf(o) >= 0;
    }

    public void clear() {
        for (int i = size() - 1; i >= 0; i--) remove(i);
    }

    public Iterator<E> iterator() {
        return new Iter(0);
    }

    public ListIterator<E> listIterator() {
        return new Iter(0);
    }

    public ListIterator<E> listIterator(int i) {
        return new Iter(i);
    }

    private class Iter implements ListIterator<E> {
        private int next;
        private int last = -1;
        private int expected = modCount;

        Iter(int at) {
            next = at;
        }

        private void check() {
            if (modCount != expected) throw new ConcurrentModificationException();
        }

        public boolean hasNext() {
            return next < size();
        }

        public E next() {
            check();
            if (next >= size()) throw new NoSuchElementException();
            return get(last = next++);
        }

        public boolean hasPrevious() {
            return next > 0;
        }

        public E previous() {
            check();
            if (next <= 0) throw new NoSuchElementException();
            return get(last = --next);
        }

        public int nextIndex() {
            return next;
        }

        public int previousIndex() {
            return next - 1;
        }

        public void remove() {
            if (last < 0) throw new IllegalStateException();
            check();
            AbstractList.this.remove(last);
            if (last < next) next--;
            last = -1;
            expected = modCount;
        }

        public void set(E e) {
            if (last < 0) throw new IllegalStateException();
            AbstractList.this.set(last, e);
        }

        public void add(E e) {
            check();
            AbstractList.this.add(next++, e);
            last = -1;
            expected = modCount;
        }
    }

    /** A live view of a part of this list. */
    public List<E> subList(final int from, final int to) {
        if (from < 0 || to > size() || from > to) throw new IndexOutOfBoundsException("from " + from + " to " + to);
        final AbstractList<E> all = this;
        return new AbstractList<E>() {
            private int n = to - from;

            private int at(int i, int end) {
                if (i < 0 || i >= end) throw new IndexOutOfBoundsException("Index: " + i + ", Size: " + n);
                return from + i;
            }

            public int size() {
                return n;
            }

            public E get(int i) {
                return all.get(at(i, n));
            }

            public E set(int i, E e) {
                return all.set(at(i, n), e);
            }

            public void add(int i, E e) {
                all.add(at(i, n + 1), e);
                n++;
                modCount++;
            }

            public E remove(int i) {
                E e = all.remove(at(i, n));
                n--;
                modCount++;
                return e;
            }
        };
    }

    public boolean equals(Object o) {
        if (!(o instanceof List)) return false;
        List<?> l = (List<?>) o;
        if (l.size() != size()) return false;
        for (int i = 0, n = size(); i < n; i++) if (!Objects.equals(get(i), l.get(i))) return false;
        return true;
    }

    public int hashCode() {
        int h = 1;
        for (E e : this) h = 31 * h + (e == null ? 0 : e.hashCode());
        return h;
    }
}
