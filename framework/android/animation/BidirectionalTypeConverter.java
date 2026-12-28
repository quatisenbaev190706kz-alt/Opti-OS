package android.animation;

public abstract class BidirectionalTypeConverter<T, V> extends TypeConverter<T, V> {
    public BidirectionalTypeConverter(Class<T> from, Class<V> to) {
        super(from, to);
    }

    public abstract T convertBack(V v);

    public BidirectionalTypeConverter<V, T> invert() {
        return new BidirectionalTypeConverter<V, T>(to, from) {
            public T convert(V v) {
                return BidirectionalTypeConverter.this.convertBack(v);
            }

            public V convertBack(T t) {
                return BidirectionalTypeConverter.this.convert(t);
            }
        };
    }
}
