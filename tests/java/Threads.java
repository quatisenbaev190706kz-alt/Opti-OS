import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;

/** Runs on the desktop Java and on opti-dex; the output has to be the same. */
public class Threads {
    static void p(Object o) {
        System.out.println(o);
    }

    static int plain;
    static final Object LOCK = new Object();

    static class Slow {
        static int v;
        static {
            v = 1;
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                p("?");
            }
            v = 2;
        }
    }

    static class Resource {
        synchronized void nested(int n) {
            if (n > 0) nested(n - 1);
        }
    }

    static Thread[] start(int n, Runnable r) {
        Thread[] t = new Thread[n];
        for (int i = 0; i < n; i++) (t[i] = new Thread(r, "t" + i)).start();
        return t;
    }

    static void join(Thread[] t) throws Exception {
        for (Thread x : t) x.join();
    }

    static void basics() throws Exception {
        p(Thread.currentThread().getName() + " " + Thread.currentThread().isAlive());
        Thread t = new Thread(new Runnable() {
            public void run() {
                p("in " + Thread.currentThread().getName());
            }
        }, "worker");
        p(t.getState() + " " + t.isAlive());
        t.start();
        t.join();
        p(t.getState() + " " + t.isAlive());
        try {
            t.start();
        } catch (IllegalThreadStateException e) {
            p("started twice");
        }
        // A tight loop must not keep others from running.
        final AtomicBoolean stop = new AtomicBoolean();
        Thread busy = new Thread(new Runnable() {
            public void run() {
                int n = 0;
                while (!stop.get()) n++;
                p("stopped " + (n > 0));
            }
        });
        busy.start();
        Thread.sleep(20);
        stop.set(true);
        busy.join();
        long a = System.nanoTime();
        Thread.sleep(50);
        long ms = (System.nanoTime() - a) / 1000000;
        p("slept " + (ms >= 49 && ms < 500));
        Thread d = new Thread();
        d.setDaemon(true);
        p(d.isDaemon() + " " + d.getPriority());
    }

    static void monitors() throws Exception {
        final int[] sum = new int[1];
        join(start(8, new Runnable() {
            public void run() {
                for (int i = 0; i < 20000; i++) {
                    synchronized (LOCK) {
                        sum[0]++;
                    }
                }
            }
        }));
        p(sum[0]);
        final Resource r = new Resource();
        r.nested(5);
        join(start(3, new Runnable() {
            public void run() {
                for (int i = 0; i < 500; i++) r.nested(3);
            }
        }));
        try {
            LOCK.notify();
        } catch (IllegalMonitorStateException e) {
            p("not the owner");
        }
        try {
            LOCK.wait();
        } catch (IllegalMonitorStateException e) {
            p("not the owner");
        }
        // An exception leaves the block unlocked.
        try {
            synchronized (LOCK) {
                throw new RuntimeException("x");
            }
        } catch (RuntimeException e) {
            p(Thread.holdsLock(LOCK));
        }
        // ping-pong
        final StringBuffer out = new StringBuffer();
        final boolean[] turn = new boolean[1];
        class Player implements Runnable {
            final boolean me;
            Player(boolean me) { this.me = me; }
            public void run() {
                for (int i = 0; i < 5; i++) {
                    synchronized (turn) {
                        while (turn[0] != me) {
                            try {
                                turn.wait();
                            } catch (InterruptedException e) {
                                p("?");
                            }
                        }
                        out.append(me ? "pong " : "ping ");
                        turn[0] = !me;
                        turn.notifyAll();
                    }
                }
            }
        }
        Thread x = new Thread(new Player(true)), y = new Thread(new Player(false));
        x.start();
        y.start();
        x.join();
        y.join();
        p(out);
        synchronized (LOCK) {
            long a = System.nanoTime();
            LOCK.wait(30);
            p("wait timed out " + ((System.nanoTime() - a) / 1000000 >= 29));
        }
    }

    static void interrupts() throws Exception {
        final CountDownLatch ready = new CountDownLatch(2);
        Thread s = new Thread(new Runnable() {
            public void run() {
                try {
                    ready.countDown();
                    Thread.sleep(10000);
                    p("?");
                } catch (InterruptedException e) {
                    p("sleep: " + e.getMessage() + " " + Thread.currentThread().isInterrupted());
                }
            }
        });
        s.start();
        ready.countDown();
        ready.await();
        s.interrupt();
        s.join();
        Thread w = new Thread(new Runnable() {
            public void run() {
                synchronized (LOCK) {
                    try {
                        LOCK.wait();
                        p("?");
                    } catch (InterruptedException e) {
                        p("wait: " + e.getMessage() + " " + Thread.holdsLock(LOCK));
                    }
                }
            }
        });
        w.start();
        Thread.sleep(20);
        w.interrupt();
        w.join();
        Thread.currentThread().interrupt();
        p(Thread.currentThread().isInterrupted());
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            p("at once " + Thread.interrupted());
        }
    }

    static void locals() throws Exception {
        final ThreadLocal<Integer> l = new ThreadLocal<Integer>() {
            protected Integer initialValue() {
                return 7;
            }
        };
        l.set(1);
        final int[] seen = new int[2];
        Thread t = new Thread(new Runnable() {
            public void run() {
                seen[0] = l.get();
                l.set(2);
                seen[1] = l.get();
            }
        });
        t.start();
        t.join();
        p(l.get() + " " + seen[0] + " " + seen[1]);
        l.remove();
        p(l.get());
        final int[] slow = new int[4];
        final AtomicInteger n = new AtomicInteger();
        join(start(4, new Runnable() {
            public void run() {
                slow[n.getAndIncrement()] = Slow.v;
            }
        }));
        p(Arrays.toString(slow));
    }

    static void failures() throws Exception {
        Thread t = new Thread(new Runnable() {
            public void run() {
                throw new IllegalStateException("boom");
            }
        }, "bad");
        t.setUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable e) {
                p(t.getName() + ": " + e);
            }
        });
        t.start();
        t.join();
        Thread deep = new Thread(new Runnable() {
            int f(int n) {
                return f(n + 1) + 1;
            }
            public void run() {
                try {
                    f(0);
                } catch (StackOverflowError e) {
                    p("deep " + e.getMessage());
                }
            }
        });
        deep.start();
        deep.join();
    }

    static void pools() throws Exception {
        ExecutorService e = Executors.newFixedThreadPool(3);
        List<Future<Integer>> f = new ArrayList<Future<Integer>>();
        for (int i = 0; i < 10; i++) {
            final int n = i;
            f.add(e.submit(new Callable<Integer>() {
                public Integer call() throws Exception {
                    if (n == 4) throw new java.io.IOException("four");
                    Thread.sleep(3);
                    return n * n;
                }
            }));
        }
        for (Future<Integer> x : f) {
            try {
                p(x.get());
            } catch (ExecutionException x4) {
                p(x4.getMessage() + " | " + x4.getCause().getMessage());
            }
        }
        final CountDownLatch cancelled = new CountDownLatch(1);
        Future<?> slow = e.submit(new Runnable() {
            public void run() {
                try {
                    Thread.sleep(10000);
                } catch (InterruptedException x) {
                    cancelled.countDown();
                }
            }
        });
        try {
            slow.get(20, TimeUnit.MILLISECONDS);
        } catch (TimeoutException x) {
            p("timeout");
        }
        p(slow.cancel(true) + " " + slow.isDone() + " " + slow.isCancelled());
        try {
            slow.get();
        } catch (CancellationException x) {
            p("no result " + cancelled.await(5, TimeUnit.SECONDS));
        }
        e.shutdown();
        p(e.awaitTermination(5, TimeUnit.SECONDS) + " " + e.isTerminated());
        try {
            e.execute(new Runnable() { public void run() {} });
        } catch (RejectedExecutionException x) {
            p("rejected");
        }

        // Shut down while one works and others are idle.
        for (int round = 0; round < 20; round++) {
            ExecutorService q = Executors.newFixedThreadPool(4);
            final AtomicInteger done = new AtomicInteger();
            for (int i = 0; i < 6; i++) {
                final int n = i;
                q.execute(new Runnable() {
                    public void run() {
                        try {
                            Thread.sleep(n);
                        } catch (InterruptedException x) {
                            p("?");
                        }
                        done.incrementAndGet();
                    }
                });
            }
            Thread.sleep(round % 7);
            q.shutdown();
            if (!q.awaitTermination(5, TimeUnit.SECONDS) || done.get() != 6) p("lost: " + done.get());
        }

        ExecutorService c = Executors.newCachedThreadPool();
        final CountDownLatch all = new CountDownLatch(20);
        for (int i = 0; i < 20; i++) {
            c.execute(new Runnable() {
                public void run() {
                    // Only ends if all twenty run at the same time.
                    all.countDown();
                    try {
                        all.await();
                    } catch (InterruptedException x) {
                        p("?");
                    }
                }
            });
        }
        p(all.await(5, TimeUnit.SECONDS));
        c.shutdown();
        p(c.awaitTermination(5, TimeUnit.SECONDS));

        ScheduledExecutorService s = Executors.newScheduledThreadPool(1);
        final StringBuffer order = new StringBuffer();
        class Add implements Runnable {
            final String t;
            Add(String t) { this.t = t; }
            public void run() { order.append(t); }
        }
        s.schedule(new Add("c"), 60, TimeUnit.MILLISECONDS);
        s.schedule(new Add("a"), 10, TimeUnit.MILLISECONDS);
        s.schedule(new Add("b"), 30, TimeUnit.MILLISECONDS);
        final CountDownLatch five = new CountDownLatch(5);
        ScheduledFuture<?> rep = s.scheduleAtFixedRate(new Runnable() {
            public void run() { five.countDown(); }
        }, 1, 5, TimeUnit.MILLISECONDS);
        p(five.await(5, TimeUnit.SECONDS));
        p(rep.cancel(false));
        s.shutdown();
        p(s.awaitTermination(5, TimeUnit.SECONDS) + " " + order);
    }

    static void sync() throws Exception {
        final BlockingQueue<Integer> q = new LinkedBlockingQueue<Integer>(3);
        final int[] sum = new int[1];
        Thread eat = new Thread(new Runnable() {
            public void run() {
                try {
                    for (int v = q.take(); v >= 0; v = q.take()) sum[0] += v;
                } catch (InterruptedException e) {
                    p("?");
                }
            }
        });
        eat.start();
        for (int i = 0; i <= 1000; i++) q.put(i);
        q.put(-1);
        eat.join();
        p(sum[0] + " " + q.poll(5, TimeUnit.MILLISECONDS) + " " + q.offer(1) + q.offer(2) + q.offer(3) + q.offer(4) + " " + q);

        final Semaphore sem = new Semaphore(2);
        final AtomicInteger in = new AtomicInteger(), most = new AtomicInteger();
        join(start(6, new Runnable() {
            public void run() {
                try {
                    sem.acquire();
                    int n = in.incrementAndGet();
                    synchronized (most) {
                        if (n > most.get()) most.set(n);
                    }
                    Thread.sleep(3);
                    in.decrementAndGet();
                    sem.release();
                } catch (InterruptedException e) {
                    p("?");
                }
            }
        }));
        p(most + " " + sem.availablePermits());

        final ReentrantLock l = new ReentrantLock();
        final Condition c = l.newCondition();
        final int[] box = new int[1];
        Thread t = new Thread(new Runnable() {
            public void run() {
                l.lock();
                try {
                    while (box[0] == 0) c.await();
                    p("got " + box[0] + " " + l.isHeldByCurrentThread());
                } catch (InterruptedException e) {
                    p("?");
                } finally {
                    l.unlock();
                }
            }
        });
        t.start();
        Thread.sleep(10);
        l.lock();
        l.lock();
        box[0] = 5;
        c.signalAll();
        p(l.getHoldCount());
        l.unlock();
        l.unlock();
        t.join();
        l.lock();
        p(c.await(10, TimeUnit.MILLISECONDS) + " " + l.isHeldByCurrentThread());
        l.unlock();
        try {
            l.unlock();
        } catch (IllegalMonitorStateException e) {
            p("not locked");
        }

        final ConcurrentHashMap<String, Integer> m = new ConcurrentHashMap<String, Integer>();
        join(start(4, new Runnable() {
            public void run() {
                for (int i = 0; i < 200; i++) {
                    String k = "k" + i % 10;
                    m.putIfAbsent(k, 0);
                    for (int v = m.get(k); !m.replace(k, v, v + 1); v = m.get(k)) {}
                }
            }
        }));
        p(new TreeMap<String, Integer>(m));
        for (String k : ((Map<String, Integer>) m).keySet()) if (k.compareTo("k3") > 0) m.remove(k);
        p(new TreeMap<String, Integer>(m) + " " + m.replace("k1", 5) + " " + m.replace("zz", 5));
        try {
            m.put("x", null);
        } catch (NullPointerException e) {
            p("no nulls");
        }
        CopyOnWriteArrayList<Integer> a = new CopyOnWriteArrayList<Integer>(Arrays.asList(1, 2, 3));
        for (int v : a) a.add(v * 10);
        a.remove((Object) 2);
        p(a + " " + a.addIfAbsent(3) + a.addIfAbsent(4));
    }

    static void misc() {
        AtomicInteger i = new AtomicInteger(5);
        p(i.getAndIncrement() + " " + i.incrementAndGet() + " " + i.compareAndSet(7, 1) + " " + i.compareAndSet(7, 2) + " " + i + " " + i.addAndGet(-3) + " " + i.getAndSet(9));
        AtomicLong l = new AtomicLong(1L << 40);
        p(l.incrementAndGet() + " " + l.getAndAdd(5) + " " + l);
        AtomicReference<String> r = new AtomicReference<String>("a");
        p(r.compareAndSet("a", "b") + " " + r);
        p(TimeUnit.SECONDS.toMillis(3) + " " + TimeUnit.MILLISECONDS.toSeconds(-1999) + " " + TimeUnit.DAYS.toNanos(1000000) + " " + TimeUnit.HOURS.convert(150, TimeUnit.MINUTES) + " " + TimeUnit.MINUTES.toHours(59));
    }

    /** Threads that allocate while others wait with references only on their stacks. */
    static void garbage() throws Exception {
        final AtomicInteger good = new AtomicInteger();
        join(start(6, new Runnable() {
            public void run() {
                List<String> mine = new ArrayList<String>();
                for (int i = 0; i < 300; i++) {
                    mine.add(Thread.currentThread().getName() + ":" + i);
                    int[] junk = new int[2000];
                    junk[i] = i;
                    if (i % 50 == 0) Thread.yield();
                }
                for (int i = 0; i < 300; i++) if (!mine.get(i).equals(Thread.currentThread().getName() + ":" + i)) return;
                good.incrementAndGet();
            }
        }));
        p(good);
    }

    static void test() throws Exception {
        basics();
        monitors();
        interrupts();
        locals();
        failures();
        pools();
        sync();
        misc();
        garbage();
    }

    public static void main(String[] a) throws Exception {
        test();
    }
}
