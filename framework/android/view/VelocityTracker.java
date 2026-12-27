package android.view;

/** Speed of the finger over the last tenth of a second. */
public final class VelocityTracker {
    private static final int N = 16;
    private final float[] x = new float[N], y = new float[N];
    private final long[] t = new long[N];
    private int count;
    private float vx, vy;

    public static VelocityTracker obtain() {
        return new VelocityTracker();
    }

    public void addMovement(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) count = 0;
        int i = count++ % N;
        x[i] = e.getRawX();
        y[i] = e.getRawY();
        t[i] = e.getEventTime();
    }

    public void computeCurrentVelocity(int units) {
        computeCurrentVelocity(units, Float.MAX_VALUE);
    }

    public void computeCurrentVelocity(int units, float max) {
        vx = vy = 0;
        if (count < 2) return;
        int last = (count - 1) % N, first = last;
        for (int k = 2; k <= Math.min(count, N); k++) {
            int i = (count - k) % N;
            if (t[last] - t[i] > 100) break;
            first = i;
        }
        long d = t[last] - t[first];
        if (d <= 0) return;
        vx = Math.max(-max, Math.min(max, (x[last] - x[first]) * units / d));
        vy = Math.max(-max, Math.min(max, (y[last] - y[first]) * units / d));
    }

    public float getXVelocity() {
        return vx;
    }

    public float getYVelocity() {
        return vy;
    }

    public void clear() {
        count = 0;
    }

    public void recycle() {}
}
