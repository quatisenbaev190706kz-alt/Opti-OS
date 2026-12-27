package android.animation;

import android.graphics.Color;
import android.os.Handler;
import android.os.SystemClock;
import android.view.animation.AccelerateDecelerateInterpolator;
import java.util.ArrayList;

public class ValueAnimator extends Animator {
    public static final int RESTART = 1, REVERSE = 2, INFINITE = -1;
    private static final int FLOAT = 0, INT = 1, ARGB = 2;

    public interface AnimatorUpdateListener {
        void onAnimationUpdate(ValueAnimator a);
    }

    private final ArrayList<AnimatorUpdateListener> updates = new ArrayList<AnimatorUpdateListener>();
    private final Handler handler = new Handler();
    private int kind;
    private float[] floats;
    private int[] ints;
    private long duration = 300, delay, startTime;
    private int repeats, repeatMode = RESTART, round;
    private float fraction;
    private boolean running, started;
    private TimeInterpolator curve = new AccelerateDecelerateInterpolator();

    private final Runnable tick = new Runnable() {
        public void run() {
            step();
        }
    };

    public static ValueAnimator ofFloat(float... v) {
        ValueAnimator a = new ValueAnimator();
        a.setFloatValues(v);
        return a;
    }

    public static ValueAnimator ofInt(int... v) {
        ValueAnimator a = new ValueAnimator();
        a.setIntValues(v);
        return a;
    }

    public static ValueAnimator ofArgb(int... v) {
        ValueAnimator a = ofInt(v);
        a.kind = ARGB;
        return a;
    }

    public void setFloatValues(float... v) {
        kind = FLOAT;
        floats = v;
    }

    public void setIntValues(int... v) {
        kind = INT;
        ints = v;
    }

    public ValueAnimator setDuration(long ms) {
        duration = ms;
        return this;
    }

    public long getDuration() {
        return duration;
    }

    public void setStartDelay(long ms) {
        delay = ms;
    }

    public void setRepeatCount(int n) {
        repeats = n;
    }

    public void setRepeatMode(int m) {
        repeatMode = m;
    }

    public void setInterpolator(TimeInterpolator i) {
        curve = i != null ? i : new android.view.animation.LinearInterpolator();
    }

    public void addUpdateListener(AnimatorUpdateListener l) {
        updates.add(l);
    }

    public void removeAllUpdateListeners() {
        updates.clear();
    }

    public float getAnimatedFraction() {
        return fraction;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isStarted() {
        return running;
    }

    public Object getAnimatedValue() {
        int n = (kind == FLOAT ? floats.length : ints.length) - 1;
        int i = Math.max(0, Math.min(n - 1, (int) (fraction * n)));
        float t = fraction * n - i;
        if (kind == FLOAT) return n == 0 ? floats[0] : floats[i] + (floats[i + 1] - floats[i]) * t;
        if (n == 0) return ints[0];
        int a = ints[i], b = ints[i + 1];
        if (kind == INT) return a + (int) ((b - a) * t);
        return Color.argb(mix(a >>> 24, b >>> 24, t), mix(a >> 16 & 255, b >> 16 & 255, t), mix(a >> 8 & 255, b >> 8 & 255, t), mix(a & 255, b & 255, t));
    }

    private static int mix(int a, int b, float t) {
        return Math.max(0, Math.min(255, Math.round(a + (b - a) * t)));
    }

    void update() {
        for (int i = 0; i < updates.size(); i++) updates.get(i).onAnimationUpdate(this);
    }

    private void seek(float t) {
        fraction = curve.getInterpolation(repeatMode == REVERSE && round % 2 == 1 ? 1 - t : t);
        update();
    }

    private void step() {
        if (!running) return;
        long now = SystemClock.uptimeMillis();
        if (!started) {
            started = true;
            startTime = now;
            tell(0);
        }
        float t = duration <= 0 ? 1 : (now - startTime) / (float) duration;
        if (t >= 1 && (repeats == INFINITE || round < repeats) && duration > 0) {
            int whole = (int) t;
            round += whole;
            startTime += whole * duration;
            t -= whole;
            tell(3);
        }
        seek(Math.min(1, t));
        if (!running) return;
        if (t >= 1) finish();
        else handler.postDelayed(tick, 16);
    }

    private void finish() {
        running = false;
        handler.removeCallbacks(tick);
        tell(1);
    }

    public void start() {
        handler.removeCallbacks(tick);
        running = true;
        started = false;
        round = 0;
        if (delay > 0) handler.postDelayed(tick, delay);
        else step();
    }

    public void cancel() {
        if (!running) return;
        running = false;
        tell(2);
        finish();
    }

    public void end() {
        if (!running) start();
        if (!running) return;
        seek(1);
        finish();
    }
}
