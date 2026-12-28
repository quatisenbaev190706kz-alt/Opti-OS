package java.lang;

import java.util.HashMap;

public class Thread implements Runnable {
    public static final int MIN_PRIORITY = 1, NORM_PRIORITY = 5, MAX_PRIORITY = 10;

    public enum State { NEW, RUNNABLE, BLOCKED, WAITING, TIMED_WAITING, TERMINATED }

    public interface UncaughtExceptionHandler {
        void uncaughtException(Thread t, Throwable e);
    }

    private static int count;
    private static final Thread MAIN = new Thread("main");
    private static UncaughtExceptionHandler defaultHandler;

    private final Runnable target;
    private final long id = ++count;
    private String name;
    private boolean started, done, daemon;
    private int priority = NORM_PRIORITY;
    private UncaughtExceptionHandler handler;
    /** the values of ThreadLocals in this thread */
    HashMap<ThreadLocal<?>, Object> locals;

    public Thread() {
        this(null, null, null);
    }

    public Thread(Runnable target) {
        this(null, target, null);
    }

    public Thread(String name) {
        this(null, null, name);
    }

    public Thread(Runnable target, String name) {
        this(null, target, name);
    }

    public Thread(ThreadGroup group, Runnable target, String name) {
        this.target = target;
        this.name = name != null ? name : "Thread-" + id;
    }

    public Thread(ThreadGroup group, Runnable target, String name, long stackSize) {
        this(group, target, name);
    }

    /** null for the main thread */
    private static native Thread current();
    private static native void begin(Thread t);
    private static native void interrupt(Thread t);
    private static native boolean isInterrupted(Thread t);
    public static native void yield();
    /** Also forgets it. */
    public static native boolean interrupted();

    public static Thread currentThread() {
        Thread t = current();
        return t == null ? MAIN : t;
    }

    public static boolean holdsLock(Object o) {
        return opti.Native.holdsLock(o);
    }

    public static void sleep(long ms) throws InterruptedException {
        if (ms < 0) throw new IllegalArgumentException("millis < 0: " + ms);
        opti.Native.sleepUntil(System.nanoTime() / 1000000 + ms);
    }

    public static void sleep(long ms, int nanos) throws InterruptedException {
        sleep(nanos > 0 ? ms + 1 : ms);
    }

    public void run() {
        if (target != null) target.run();
    }

    public synchronized void start() {
        if (started || this == MAIN) throw new IllegalThreadStateException("Thread already started");
        started = true;
        begin(this);
    }

    /** What a new thread runs; called by the VM. */
    private void run0() {
        try {
            run();
        } catch (Throwable e) {
            opti$uncaught(this, e);
        }
        synchronized (this) {
            done = true;
            locals = null;
            notifyAll();
        }
    }

    /** Nobody caught e: the app ends unless it has a handler of its own. */
    public static void opti$uncaught(Thread t, Throwable e) {
        UncaughtExceptionHandler h = t.handler != null ? t.handler : defaultHandler;
        if (h != null) h.uncaughtException(t, e);
        else opti.Native.crash(e);
    }

    private Thread self() {
        return this == MAIN ? null : this;
    }

    public void interrupt() {
        interrupt(self());
    }

    public boolean isInterrupted() {
        return isInterrupted(self());
    }

    public static Thread opti$main() {
        return MAIN;
    }

    public final boolean isAlive() {
        return this == MAIN || started && !done;
    }

    public final void join() throws InterruptedException {
        join(0);
    }

    public final synchronized void join(long ms) throws InterruptedException {
        long end = System.nanoTime() / 1000000 + ms;
        while (isAlive()) {
            long left = ms == 0 ? 0 : end - System.nanoTime() / 1000000;
            if (ms != 0 && left <= 0) return;
            wait(left);
        }
    }

    public State getState() {
        return done ? State.TERMINATED : started || this == MAIN ? State.RUNNABLE : State.NEW;
    }

    public final void setDaemon(boolean on) {
        daemon = on;
    }

    public final boolean isDaemon() {
        return daemon;
    }

    public final void setPriority(int p) {
        priority = p;
    }

    public final int getPriority() {
        return priority;
    }

    public final void setName(String n) {
        name = n;
    }

    public final String getName() {
        return name;
    }

    public long getId() {
        return id;
    }

    public final ThreadGroup getThreadGroup() {
        return null;
    }

    public ClassLoader getContextClassLoader() {
        return null;
    }

    public void setContextClassLoader(ClassLoader l) {}

    public void setUncaughtExceptionHandler(UncaughtExceptionHandler h) {
        handler = h;
    }

    public UncaughtExceptionHandler getUncaughtExceptionHandler() {
        return handler;
    }

    public static void setDefaultUncaughtExceptionHandler(UncaughtExceptionHandler h) {
        defaultHandler = h;
    }

    public static UncaughtExceptionHandler getDefaultUncaughtExceptionHandler() {
        return defaultHandler;
    }

    public String toString() {
        return "Thread[" + name + "," + priority + ",main]";
    }
}
