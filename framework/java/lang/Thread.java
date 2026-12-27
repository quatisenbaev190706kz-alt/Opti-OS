package java.lang;

import android.os.Handler;
import android.os.Looper;

/**
 * Not a real thread: start() puts run() on the main loop, where it runs to
 * its end. Enough for "work in the background, then post the result", not for
 * endless loops.
 */
public class Thread implements Runnable {
    private static final Thread MAIN = new Thread("main");

    private final Runnable target;
    private String name;
    private boolean done;

    public Thread() {
        this(null, "Thread");
    }

    public Thread(Runnable target) {
        this(target, "Thread");
    }

    public Thread(String name) {
        this(null, name);
    }

    public Thread(Runnable target, String name) {
        this.target = target;
        this.name = name;
    }

    public static Thread currentThread() {
        return MAIN;
    }

    public static void sleep(long ms) throws InterruptedException {
        opti.Native.sleep(ms);
    }

    public void run() {
        if (target != null) target.run();
    }

    public void start() {
        final Thread me = this;
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            public void run() {
                if (!done) me.run();
                done = true;
            }
        });
    }

    public void interrupt() {}

    public static boolean interrupted() {
        return false;
    }

    public boolean isInterrupted() {
        return false;
    }

    public boolean isAlive() {
        return !done;
    }

    /** Runs the work now if it has not run yet. */
    public void join() throws InterruptedException {
        if (!done) run();
        done = true;
    }

    public void setDaemon(boolean on) {}
    public void setPriority(int p) {}

    public void setName(String n) {
        name = n;
    }

    public String getName() {
        return name;
    }
}
