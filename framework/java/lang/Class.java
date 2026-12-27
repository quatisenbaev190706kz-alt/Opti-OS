package java.lang;

public final class Class<T> {
    private Class() {}

    public native String getName();
    public native T newInstance() throws InstantiationException, IllegalAccessException;
    public static native Class<?> forName(String name) throws ClassNotFoundException;
    public native boolean isInstance(Object o);
    /** For an array class: a new array of the same type. */
    public native Object[] arrayOf(int length);

    public native Class<?> getComponentType();
    /** A new array of this type. */
    public native Object newArray(int length);
    /** By its letter in type descriptors: "I" is int. */
    static native Class<?> primitive(String letter);

    public String getSimpleName() {
        String n = getName();
        n = n.substring(n.lastIndexOf(".") + 1);
        int i = n.lastIndexOf("$") + 1;
        while (i < n.length() && Character.isDigit(n.charAt(i))) i++;
        return n.substring(i);
    }

    public String getCanonicalName() {
        return getName().replace('$', '.');
    }

    @SuppressWarnings("unchecked")
    public T cast(Object o) {
        if (o != null && !isInstance(o)) {
            throw new ClassCastException(o.getClass().getName() + " cannot be cast to " + getName());
        }
        return (T) o;
    }

    public boolean desiredAssertionStatus() {
        return false;
    }

    public String toString() {
        return "class " + getName();
    }
}
