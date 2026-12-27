package java.lang;

public abstract class Enum<E extends Enum<E>> implements Comparable<E>, java.io.Serializable {
    private final String name;
    private final int ordinal;

    protected Enum(String name, int ordinal) {
        this.name = name;
        this.ordinal = ordinal;
    }

    public final String name() {
        return name;
    }

    public final int ordinal() {
        return ordinal;
    }

    public final int compareTo(E o) {
        return ordinal - ((Enum<?>) o).ordinal;
    }

    public final Class<?> getDeclaringClass() {
        return getClass();
    }

    public String toString() {
        return name;
    }

    @SuppressWarnings("unchecked")
    public static <T extends Enum<T>> T valueOf(Class<T> type, String name) {
        for (Object t : opti.Native.enumValues(type)) {
            if (((T) t).name().equals(name)) return (T) t;
        }
        throw new IllegalArgumentException("No enum constant " + type.getName() + "." + name);
    }
}
