package java.util.concurrent.locks;

import java.util.concurrent.TimeUnit;

public interface Condition {
    void await() throws InterruptedException;
    /** False if the time has passed. */
    boolean await(long time, TimeUnit unit) throws InterruptedException;
    /** What is left of the time. */
    long awaitNanos(long nanos) throws InterruptedException;
    void awaitUninterruptibly();
    void signal();
    void signalAll();
}
