package android.os;

import java.util.ArrayList;

/** The only message queue of the app. The system calls run() before each frame. */
public final class Looper {
    private static final Looper MAIN = new Looper();
    /** ordered by time */
    final ArrayList<Message> queue = new ArrayList<Message>();

    private Looper() {}

    public static Looper getMainLooper() {
        return MAIN;
    }

    public static Looper myLooper() {
        return MAIN;
    }

    public static void prepare() {}

    public static void loop() {
        throw new UnsupportedOperationException("Looper.loop: apps have one thread here");
    }

    public Thread getThread() {
        return Thread.currentThread();
    }

    void add(Message m) {
        int i = queue.size();
        while (i > 0 && queue.get(i - 1).when > m.when) i--;
        queue.add(i, m);
    }

    /** taken from the queue by run(), not started yet */
    private static final ArrayList<Message> due = new ArrayList<Message>();

    /** Runs what is due. What those messages post waits for the next frame, so a repost cannot hang the app. */
    public static void run() {
        long now = SystemClock.uptimeMillis();
        ArrayList<Message> q = MAIN.queue;
        while (!q.isEmpty() && q.get(0).when <= now) due.add(q.remove(0));
        while (!due.isEmpty()) {
            Message m = due.remove(0);
            m.target.dispatchMessage(m);
        }
    }

    void remove(Handler h, Runnable r, int what, Object obj, boolean all) {
        drop(queue, h, r, what, obj, all);
        drop(due, h, r, what, obj, all);
    }

    private static void drop(ArrayList<Message> l, Handler h, Runnable r, int what, Object obj, boolean all) {
        for (int i = l.size() - 1; i >= 0; i--) {
            Message m = l.get(i);
            boolean same = all || (r != null ? m.callback == r : m.callback == null && m.what == what);
            if (same && m.target == h && (obj == null || m.obj == obj)) l.remove(i);
        }
    }

    /** Milliseconds until something is due, or -1. */
    public static int idle() {
        if (MAIN.queue.isEmpty()) return -1;
        long d = MAIN.queue.get(0).when - SystemClock.uptimeMillis();
        return (int) Math.max(0, Math.min(d, 3600000));
    }
}
