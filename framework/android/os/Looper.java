package android.os;

import java.util.ArrayList;

/** A queue of messages and the thread that handles them. The system runs the main one before each frame. */
public final class Looper {
    private static final Looper MAIN = new Looper(Thread.currentThread());
    private static final ThreadLocal<Looper> LOCAL = new ThreadLocal<Looper>();
    /** taken from the main queue by run(), not started yet */
    private static final ArrayList<Message> due = new ArrayList<Message>();

    /** ordered by time */
    private final ArrayList<Message> queue = new ArrayList<Message>();
    private final Thread thread;
    private boolean quitting;

    private Looper(Thread t) {
        thread = t;
    }

    public static Looper getMainLooper() {
        return MAIN;
    }

    public static Looper myLooper() {
        return MAIN.isCurrentThread() ? MAIN : LOCAL.get();
    }

    public static void prepare() {
        if (myLooper() != null) throw new RuntimeException("Only one Looper may be created per thread");
        LOCAL.set(new Looper(Thread.currentThread()));
    }

    public static void loop() {
        Looper l = myLooper();
        if (l == null) throw new RuntimeException("No Looper; Looper.prepare() wasn't called on this thread.");
        if (l == MAIN) throw new UnsupportedOperationException("the system runs the main loop");
        for (Message m = l.next(); m != null; m = l.next()) m.target.dispatchMessage(m);
    }

    private synchronized Message next() {
        while (true) {
            long wait = 0;
            if (!queue.isEmpty()) {
                wait = queue.get(0).when - SystemClock.uptimeMillis();
                if (wait <= 0) return queue.remove(0);
            }
            if (quitting) return null;
            try {
                wait(wait);
            } catch (InterruptedException e) {
                // Interrupting does not end a loop.
            }
        }
    }

    public Thread getThread() {
        return thread;
    }

    public boolean isCurrentThread() {
        return Thread.currentThread() == thread;
    }

    /** Drops what is waiting. */
    public synchronized void quit() {
        if (this == MAIN) throw new IllegalStateException("Main thread not allowed to quit.");
        queue.clear();
        quitting = true;
        notifyAll();
    }

    /** Handles what is due and drops the rest. */
    public synchronized void quitSafely() {
        if (this == MAIN) throw new IllegalStateException("Main thread not allowed to quit.");
        long now = SystemClock.uptimeMillis();
        for (int i = queue.size() - 1; i >= 0 && queue.get(i).when > now; i--) queue.remove(i);
        quitting = true;
        notifyAll();
    }

    synchronized boolean add(Message m) {
        if (quitting) return false;
        int i = queue.size();
        while (i > 0 && queue.get(i - 1).when > m.when) i--;
        queue.add(i, m);
        if (this != MAIN) notifyAll();
        else if (!isCurrentThread()) opti.Native.wake();
        return true;
    }

    /** Runs what is due. What those messages post waits for the next frame, so a repost cannot hang the app. */
    public static void run() {
        synchronized (MAIN) {
            long now = SystemClock.uptimeMillis();
            ArrayList<Message> q = MAIN.queue;
            while (!q.isEmpty() && q.get(0).when <= now) due.add(q.remove(0));
        }
        while (true) {
            Message m;
            synchronized (MAIN) {
                if (due.isEmpty()) return;
                m = due.remove(0);
            }
            m.target.dispatchMessage(m);
        }
    }

    synchronized void remove(Handler h, Runnable r, int what, Object obj, boolean all) {
        drop(queue, h, r, what, obj, all);
        if (this == MAIN) drop(due, h, r, what, obj, all);
    }

    private static void drop(ArrayList<Message> l, Handler h, Runnable r, int what, Object obj, boolean all) {
        for (int i = l.size() - 1; i >= 0; i--) {
            Message m = l.get(i);
            boolean same = all || (r != null ? m.callback == r : m.callback == null && m.what == what);
            if (same && m.target == h && (obj == null || m.obj == obj)) l.remove(i);
        }
    }

    synchronized boolean has(Handler h, int what) {
        for (Message m : queue) if (m.target == h && m.callback == null && m.what == what) return true;
        return false;
    }

    /** Milliseconds until something is due on the main thread, or -1. */
    public static int idle() {
        synchronized (MAIN) {
            if (MAIN.queue.isEmpty()) return -1;
            long d = MAIN.queue.get(0).when - SystemClock.uptimeMillis();
            return (int) Math.max(0, Math.min(d, 3600000));
        }
    }
}
