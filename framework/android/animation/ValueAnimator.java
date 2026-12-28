package android.animation;

import android.os.Handler;
import android.os.SystemClock;
import android.view.animation.AccelerateDecelerateInterpolator;
import java.util.ArrayList;
import java.util.HashMap;

public class ValueAnimator extends Animator {
    public static final int RESTART = 1, REVERSE = 2, INFINITE = -1;
    private static final int FRAME = 16;
    private static final TimeInterpolator SMOOTH = new AccelerateDecelerateInterpolator();

    public interface AnimatorUpdateListener {
        void onAnimationUpdate(ValueAnimator a);
    }

    private ArrayList<AnimatorUpdateListener> updates = new ArrayList<AnimatorUpdateListener>();
    PropertyValuesHolder[] values = {};
    private HashMap<String, PropertyValuesHolder> byName = new HashMap<String, PropertyValuesHolder>();
    private Handler handler;
    private long duration = 300, delay, startTime, pausedAt;
    private int repeats, repeatMode = RESTART, round;
    private float fraction, sought = -1;
    private boolean running, started, backwards, ready;
    private TimeInterpolator curve = SMOOTH;
    private Tick tick = new Tick();

    private final class Tick implements Runnable {
        public void run() {
            step();
        }
    }

    public ValueAnimator() {}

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
        a.setEvaluator(ArgbEvaluator.ONE);
        return a;
    }

    public static ValueAnimator ofObject(TypeEvaluator e, Object... v) {
        ValueAnimator a = new ValueAnimator();
        a.setObjectValues(v);
        a.setEvaluator(e);
        return a;
    }

    public static ValueAnimator ofPropertyValuesHolder(PropertyValuesHolder... l) {
        ValueAnimator a = new ValueAnimator();
        a.setValues(l);
        return a;
    }

    public void setFloatValues(float... v) {
        if (v == null || v.length == 0) return;
        if (values.length == 0) setValues(PropertyValuesHolder.ofFloat("", v));
        else values[0].setFloatValues(v);
        ready = false;
    }

    public void setIntValues(int... v) {
        if (v == null || v.length == 0) return;
        if (values.length == 0) setValues(PropertyValuesHolder.ofInt("", v));
        else values[0].setIntValues(v);
        ready = false;
    }

    public void setObjectValues(Object... v) {
        if (v == null || v.length == 0) return;
        if (values.length == 0) setValues(PropertyValuesHolder.ofObject("", null, v));
        else values[0].setObjectValues(v);
        ready = false;
    }

    public void setValues(PropertyValuesHolder... l) {
        values = l;
        byName.clear();
        for (PropertyValuesHolder h : l) byName.put(h.getPropertyName(), h);
        ready = false;
    }

    public PropertyValuesHolder[] getValues() {
        return values;
    }

    public void setEvaluator(TypeEvaluator e) {
        if (e != null && values.length > 0) values[0].setEvaluator(e);
    }

    /** Has the values that come from the object. */
    void prepare(Object o) {
        if (ready) return;
        ready = true;
        for (PropertyValuesHolder h : values) h.begin(o);
    }

    /** What the values belong to; null here. */
    Object object() {
        return null;
    }

    public ValueAnimator setDuration(long ms) {
        if (ms < 0) throw new IllegalArgumentException("Animators cannot have negative duration: " + ms);
        duration = ms;
        return this;
    }

    public long getDuration() {
        return duration;
    }

    public long getTotalDuration() {
        return repeats == INFINITE ? DURATION_INFINITE : delay + duration * (repeats + 1);
    }

    public long getStartDelay() {
        return delay;
    }

    public void setStartDelay(long ms) {
        delay = Math.max(0, ms);
    }

    public static long getFrameDelay() {
        return FRAME;
    }

    public static void setFrameDelay(long ms) {}

    public static boolean areAnimatorsEnabled() {
        return true;
    }

    public void setRepeatCount(int n) {
        repeats = n;
    }

    public int getRepeatCount() {
        return repeats;
    }

    public void setRepeatMode(int m) {
        repeatMode = m;
    }

    public int getRepeatMode() {
        return repeatMode;
    }

    public void setInterpolator(TimeInterpolator i) {
        curve = i != null ? i : new android.view.animation.LinearInterpolator();
    }

    public TimeInterpolator getInterpolator() {
        return curve;
    }

    public void addUpdateListener(AnimatorUpdateListener l) {
        updates.add(l);
    }

    public void removeUpdateListener(AnimatorUpdateListener l) {
        updates.remove(l);
    }

    public void removeAllUpdateListeners() {
        updates.clear();
    }

    public float getAnimatedFraction() {
        return fraction;
    }

    public Object getAnimatedValue() {
        if (values.length == 0) return null;
        if (values[0].value() == null) {
            prepare(object());
            values[0].at(fraction);
        }
        return values[0].value();
    }

    public Object getAnimatedValue(String name) {
        PropertyValuesHolder h = byName.get(name);
        return h == null ? null : h.value();
    }

    public boolean isRunning() {
        return running && started;
    }

    public boolean isStarted() {
        return running;
    }

    /** With every value of the new time in place. */
    void update() {
        for (int i = 0; i < updates.size(); i++) updates.get(i).onAnimationUpdate(this);
    }

    private void seek(float t) {
        boolean back = backwards ^ (repeatMode == REVERSE && round % 2 == 1);
        fraction = curve.getInterpolation(back ? 1 - t : t);
        for (PropertyValuesHolder h : values) h.at(fraction);
        update();
    }

    private Handler handler() {
        return handler != null ? handler : (handler = new Handler());
    }

    private void step() {
        if (!running || paused) return;
        long now = SystemClock.uptimeMillis();
        if (!started) {
            started = true;
            startTime = sought > 0 ? now - (long) (duration * sought) : now;
            sought = -1;
            prepare(object());
            tell(0);
            if (!running) return;
        }
        float t = duration <= 0 ? 1 : (now - startTime) / (float) duration;
        if (t >= 1 && (repeats == INFINITE || round < repeats) && duration > 0) {
            int whole = repeats == INFINITE ? (int) t : Math.min((int) t, repeats - round);
            round += whole;
            startTime += whole * duration;
            t -= whole;
            tell(3);
        }
        if (duration <= 0 && repeats > 0) round = repeats;
        seek(Math.min(1, t));
        if (!running || paused) return;
        if (t >= 1) finish();
        else handler().postDelayed(tick, FRAME);
    }

    private void finish() {
        running = false;
        paused = false;
        handler().removeCallbacks(tick);
        tell(1);
    }

    private void begin(boolean back) {
        handler().removeCallbacks(tick);
        backwards = back;
        running = true;
        started = paused = false;
        round = 0;
        if (delay > 0 && sought < 0) handler().postDelayed(tick, delay);
        else step();
    }

    public void start() {
        begin(false);
    }

    public void reverse() {
        if (running && started) {
            // Turns round where it is.
            long now = SystemClock.uptimeMillis(), done = now - startTime;
            startTime = now - (duration - Math.min(duration, done));
            backwards = !backwards;
        } else begin(true);
    }

    public void cancel() {
        if (!running) return;
        running = false;
        if (!started) tell(0);
        tell(2);
        finish();
    }

    public void end() {
        if (!running) {
            running = true;
            started = false;
            round = 0;
        }
        if (!started) {
            started = true;
            prepare(object());
            tell(0);
        }
        if (repeats != INFINITE) round = repeats;
        seek(1);
        finish();
    }

    public void pause() {
        if (!running || paused) return;
        super.pause();
        pausedAt = SystemClock.uptimeMillis();
        handler().removeCallbacks(tick);
    }

    public void resume() {
        if (!paused) return;
        super.resume();
        startTime += SystemClock.uptimeMillis() - pausedAt;
        if (running) handler().post(tick);
    }

    public void setCurrentPlayTime(long ms) {
        setCurrentFraction(duration > 0 ? ms / (float) duration : 1);
    }

    public void setCurrentFraction(float f) {
        prepare(object());
        f = Math.max(0, f);
        round = repeats == INFINITE ? (int) f : Math.min((int) f, repeats);
        float t = Math.min(1, f - round);
        if (running && started) startTime = SystemClock.uptimeMillis() - (long) (t * duration);
        else sought = t;
        seek(t);
    }

    public long getCurrentPlayTime() {
        if (sought >= 0) return (long) (duration * sought);
        if (!running || !started) return 0;
        return (paused ? pausedAt : SystemClock.uptimeMillis()) - startTime + round * duration;
    }

    public ValueAnimator clone() {
        ValueAnimator a = (ValueAnimator) super.clone();
        a.updates = new ArrayList<AnimatorUpdateListener>(updates);
        a.byName = new HashMap<String, PropertyValuesHolder>();
        a.tick = a.new Tick();
        a.handler = null;
        a.running = a.started = a.backwards = false;
        a.round = 0;
        a.sought = -1;
        PropertyValuesHolder[] l = new PropertyValuesHolder[values.length];
        for (int i = 0; i < l.length; i++) l[i] = values[i].clone();
        a.setValues(l);
        return a;
    }

    public String toString() {
        StringBuilder b = new StringBuilder("ValueAnimator@").append(Integer.toHexString(hashCode()));
        for (PropertyValuesHolder h : values) b.append("\n    ").append(h);
        return b.toString();
    }
}
