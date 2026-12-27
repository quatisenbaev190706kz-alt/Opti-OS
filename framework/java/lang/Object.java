package java.lang;

public class Object {
    public Object() {}

    public final native Class<?> getClass();
    public native int hashCode();
    protected native Object clone() throws CloneNotSupportedException;

    public boolean equals(Object o) {
        return this == o;
    }

    public String toString() {
        return getClass().getName() + "@" + Integer.toHexString(hashCode());
    }

    protected void finalize() throws Throwable {}

    // Apps run on one thread here, so there is never anybody to wake.
    public final void notify() {}
    public final void notifyAll() {}
}
