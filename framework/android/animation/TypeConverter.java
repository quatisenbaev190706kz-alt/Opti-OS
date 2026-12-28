package android.animation;

public abstract class TypeConverter<T, V> {
    final Class<T> from;
    final Class<V> to;

    public TypeConverter(Class<T> from, Class<V> to) {
        this.from = from;
        this.to = to;
    }

    public abstract V convert(T t);
}
