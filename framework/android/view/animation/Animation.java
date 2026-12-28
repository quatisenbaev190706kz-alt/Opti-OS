package android.view.animation;

import android.content.Context;
import android.graphics.RectF;
import android.util.AttributeSet;
import opti.Attrs;

/** Changes how a view is drawn, not where it is. */
public abstract class Animation implements Cloneable {
    public static final int INFINITE = -1, RESTART = 1, REVERSE = 2, START_ON_FIRST_FRAME = -1;
    public static final int ABSOLUTE = 0, RELATIVE_TO_SELF = 1, RELATIVE_TO_PARENT = 2;
    public static final int ZORDER_NORMAL = 0, ZORDER_TOP = 1, ZORDER_BOTTOM = -1;

    public interface AnimationListener {
        void onAnimationStart(Animation a);
        void onAnimationEnd(Animation a);
        void onAnimationRepeat(Animation a);
    }

    /** A size in pixels, or a part of the view or of its parent. */
    protected static class Description {
        public int type;
        public float value;

        static Description parse(Attrs a, String name, float other) {
            Description d = new Description();
            String s = a.raw(name);
            if (s == null) {
                d.value = other;
                return d;
            }
            d.value = Float.parseFloat(Attrs.body(s));
            if (s.charAt(0) != 'p') return d;
            // A thousand more means of the parent.
            d.type = d.value > 500 ? RELATIVE_TO_PARENT : RELATIVE_TO_SELF;
            if (d.value > 500) d.value -= 1000;
            return d;
        }
    }

    private Interpolator curve;
    private AnimationListener listener;
    private long duration, offset, start = -1;
    private int repeats, repeatMode = RESTART, round, order, background;
    private boolean fillAfter, fillBefore = true, fillEnabled, started, ended, more = true, initialized, detach, backwards;
    private float scale = 1;

    public Animation() {
        curve = new AccelerateDecelerateInterpolator();
    }

    public Animation(Context c, AttributeSet set) {
        this();
        if (set == null) return;
        Attrs a = Attrs.of(c, set, 0, 0);
        duration = a.num("duration", 0);
        offset = a.num("startOffset", 0);
        fillEnabled = a.bool("fillEnabled", false);
        fillBefore = a.bool("fillBefore", true);
        fillAfter = a.bool("fillAfter", false);
        repeats = a.num("repeatCount", 0);
        repeatMode = a.num("repeatMode", RESTART);
        order = a.num("zAdjustment", 0);
        background = a.color("background", 0);
        detach = a.bool("detachWallpaper", false);
        if (a.ref("interpolator") != 0) curve = AnimationUtils.loadInterpolator(c, a.ref("interpolator"));
    }

    protected Animation clone() throws CloneNotSupportedException {
        return (Animation) super.clone();
    }

    public void reset() {
        round = 0;
        backwards = false;
        started = ended = initialized = false;
        more = true;
    }

    public void cancel() {
        if (started && !ended) {
            ended = true;
            if (listener != null) listener.onAnimationEnd(this);
        }
        start = Long.MIN_VALUE;
        more = false;
    }

    /** From View: it no longer shows this. */
    public void opti$detach() {
        if (!started || ended) return;
        ended = true;
        if (listener != null) listener.onAnimationEnd(this);
    }

    public boolean isInitialized() {
        return initialized;
    }

    public void initialize(int w, int h, int parentW, int parentH) {
        reset();
        initialized = true;
    }

    public void setInterpolator(Context c, int id) {
        setInterpolator(AnimationUtils.loadInterpolator(c, id));
    }

    public void setInterpolator(Interpolator i) {
        curve = i;
    }

    public Interpolator getInterpolator() {
        return curve;
    }

    protected void ensureInterpolator() {
        if (curve == null) curve = new AccelerateDecelerateInterpolator();
    }

    public void setStartOffset(long ms) {
        offset = ms;
    }

    public long getStartOffset() {
        return offset;
    }

    public void setDuration(long ms) {
        if (ms < 0) throw new IllegalArgumentException("Animation duration cannot be negative");
        duration = ms;
    }

    public long getDuration() {
        return duration;
    }

    public void restrictDuration(long ms) {
        if (offset > ms) {
            offset = ms;
            duration = 0;
            repeats = 0;
        } else if (offset + duration > ms) duration = ms - offset;
        if (duration <= 0) {
            duration = 0;
            repeats = 0;
        } else if (repeats < 0 || repeats * duration > ms) repeats = (int) (ms / duration) - 1;
        if (repeats < 0) repeats = 0;
    }

    public void scaleCurrentDuration(float f) {
        duration = (long) (duration * f);
        offset = (long) (offset * f);
    }

    public long computeDurationHint() {
        return (offset + duration) * (repeats + 1);
    }

    public void setStartTime(long ms) {
        start = ms;
        started = ended = backwards = false;
        round = 0;
        more = true;
    }

    public long getStartTime() {
        return start;
    }

    public void start() {
        setStartTime(START_ON_FIRST_FRAME);
    }

    public void startNow() {
        setStartTime(AnimationUtils.currentAnimationTimeMillis());
    }

    public void setRepeatMode(int m) {
        repeatMode = m;
    }

    public int getRepeatMode() {
        return repeatMode;
    }

    public void setRepeatCount(int n) {
        repeats = n < 0 ? INFINITE : n;
    }

    public int getRepeatCount() {
        return repeats;
    }

    public boolean isFillEnabled() {
        return fillEnabled;
    }

    public void setFillEnabled(boolean on) {
        fillEnabled = on;
    }

    public void setFillBefore(boolean on) {
        fillBefore = on;
    }

    public boolean getFillBefore() {
        return fillBefore;
    }

    public void setFillAfter(boolean on) {
        fillAfter = on;
    }

    public boolean getFillAfter() {
        return fillAfter;
    }

    public void setZAdjustment(int z) {
        order = z;
    }

    public int getZAdjustment() {
        return order;
    }

    public void setBackgroundColor(int c) {
        background = c;
    }

    public int getBackgroundColor() {
        return background;
    }

    public void setDetachWallpaper(boolean on) {
        detach = on;
    }

    public boolean getDetachWallpaper() {
        return detach;
    }

    protected float getScaleFactor() {
        return scale;
    }

    public boolean willChangeTransformationMatrix() {
        return true;
    }

    public boolean willChangeBounds() {
        return true;
    }

    public void setAnimationListener(AnimationListener l) {
        listener = l;
    }

    public boolean hasStarted() {
        return started;
    }

    public boolean hasEnded() {
        return ended;
    }

    /** Whether it goes on after this. */
    public boolean getTransformation(long now, Transformation out) {
        if (start == -1) start = now;
        long from = offset;
        float t = duration != 0 ? (now - (start + from)) / (float) duration : now < start ? 0 : 1;
        boolean over = t >= 1 || start == Long.MIN_VALUE;
        more = !over;
        if (!fillEnabled) t = Math.max(0, Math.min(1, t));
        if ((t >= 0 || fillBefore) && (t <= 1 || fillAfter)) {
            if (!started) {
                started = true;
                if (listener != null) listener.onAnimationStart(this);
            }
            t = Math.max(0, Math.min(1, t));
            ensureInterpolator();
            applyTransformation(curve.getInterpolation(backwards ? 1 - t : t), out);
        }
        if (over && start != Long.MIN_VALUE) {
            if (repeats == round) {
                if (!ended) {
                    ended = true;
                    final AnimationListener l = listener;
                    // After the frame: what it does may change the views being drawn.
                    if (l != null) new android.os.Handler().post(new Runnable() {
                        public void run() {
                            l.onAnimationEnd(Animation.this);
                        }
                    });
                }
            } else {
                if (repeats > 0) round++;
                if (repeatMode == REVERSE) backwards = !backwards;
                start = -1;
                more = true;
                if (listener != null) listener.onAnimationRepeat(this);
            }
        }
        return more;
    }

    public boolean getTransformation(long now, Transformation out, float scale) {
        this.scale = scale;
        return getTransformation(now, out);
    }

    protected void applyTransformation(float t, Transformation out) {}

    protected float resolveSize(int type, float v, int size, int parent) {
        return type == RELATIVE_TO_SELF ? size * v : type == RELATIVE_TO_PARENT ? parent * v : v;
    }
}
