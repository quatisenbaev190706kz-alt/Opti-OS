package java.util.concurrent;

public enum TimeUnit {
    NANOSECONDS(1L), MICROSECONDS(1000L), MILLISECONDS(1000000L), SECONDS(1000000000L),
    MINUTES(60000000000L), HOURS(3600000000000L), DAYS(86400000000000L);

    private final long nanos;

    TimeUnit(long nanos) {
        this.nanos = nanos;
    }

    /** d of the given unit in this one; stops at the ends of long. */
    public long convert(long d, TimeUnit from) {
        if (from.nanos <= nanos) return d / (nanos / from.nanos);
        long k = from.nanos / nanos;
        if (d > Long.MAX_VALUE / k) return Long.MAX_VALUE;
        if (d < Long.MIN_VALUE / k) return Long.MIN_VALUE;
        return d * k;
    }

    public long toNanos(long d) {
        return NANOSECONDS.convert(d, this);
    }

    public long toMicros(long d) {
        return MICROSECONDS.convert(d, this);
    }

    public long toMillis(long d) {
        return MILLISECONDS.convert(d, this);
    }

    public long toSeconds(long d) {
        return SECONDS.convert(d, this);
    }

    public long toMinutes(long d) {
        return MINUTES.convert(d, this);
    }

    public long toHours(long d) {
        return HOURS.convert(d, this);
    }

    public long toDays(long d) {
        return DAYS.convert(d, this);
    }

    public void sleep(long d) throws InterruptedException {
        if (d > 0) Thread.sleep(opti$ms(d));
    }

    /** Milliseconds, rounded up: waiting too little would be wrong. */
    long opti$ms(long d) {
        return d <= 0 ? 0 : nanos >= 1000000 ? toMillis(d) : (toNanos(d) + 999999) / 1000000;
    }

    /** When a wait of d that starts now ends, in uptime milliseconds. */
    long opti$end(long d) {
        long now = System.nanoTime() / 1000000, ms = opti$ms(d);
        return ms > Long.MAX_VALUE / 2 ? Long.MAX_VALUE : now + ms;
    }

    /** Waits on o, whose monitor is held, until end; false if that has passed. */
    static boolean opti$wait(Object o, long end) throws InterruptedException {
        long left = end - System.nanoTime() / 1000000;
        if (left <= 0) return false;
        o.wait(left);
        return true;
    }
}
