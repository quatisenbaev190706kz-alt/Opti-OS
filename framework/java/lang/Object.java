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

    public final native void notify();
    public final native void notifyAll();

    public final void wait() throws InterruptedException {
        opti.Native.wait(this, 0);
    }

    public final void wait(long ms) throws InterruptedException {
        if (ms < 0) throw new IllegalArgumentException("timeout value is negative");
        opti.Native.wait(this, ms == 0 ? 0 : System.nanoTime() / 1000000 + ms);
    }

    public final void wait(long ms, int nanos) throws InterruptedException {
        wait(nanos > 0 ? ms + 1 : ms);
    }
}
