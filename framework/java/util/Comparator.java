package java.util;

import java.util.function.Function;

public interface Comparator<T> {
    int compare(T a, T b);

    default Comparator<T> reversed() {
        return Collections.reverseOrder(this);
    }

    default Comparator<T> thenComparing(final Comparator<? super T> next) {
        final Comparator<T> first = this;
        return new Comparator<T>() {
            public int compare(T a, T b) {
                int r = first.compare(a, b);
                return r != 0 ? r : next.compare(a, b);
            }
        };
    }

    static <T, U extends Comparable<? super U>> Comparator<T> comparing(final Function<? super T, ? extends U> key) {
        return new Comparator<T>() {
            public int compare(T a, T b) {
                return key.apply(a).compareTo(key.apply(b));
            }
        };
    }

    static <T extends Comparable<? super T>> Comparator<T> naturalOrder() {
        return new Comparator<T>() {
            public int compare(T a, T b) {
                return a.compareTo(b);
            }
        };
    }
}
