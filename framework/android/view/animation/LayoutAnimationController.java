package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

/** Lets the children of a container come in one after the other. */
public class LayoutAnimationController {
    public static final int ORDER_NORMAL = 0, ORDER_REVERSE = 1, ORDER_RANDOM = 2;

    public static class AnimationParameters {
        public int count, index;
    }

    protected Animation mAnimation;
    protected Interpolator mInterpolator;
    protected java.util.Random mRandomizer;
    private float delay;
    private int order;
    private boolean done;

    public LayoutAnimationController(Context c, AttributeSet set) {
        Attrs a = Attrs.of(c, set, 0, 0);
        // As a fraction or, like a pivot, in percent.
        delay = a.real("delay", 0);
        order = a.num("animationOrder", ORDER_NORMAL);
        if (a.ref("animation") != 0) setAnimation(c, a.ref("animation"));
        if (a.ref("interpolator") != 0) setInterpolator(c, a.ref("interpolator"));
    }

    public LayoutAnimationController(Animation a) {
        this(a, 0.5f);
    }

    public LayoutAnimationController(Animation a, float delay) {
        this.delay = delay;
        setAnimation(a);
    }

    public int getOrder() {
        return order;
    }

    public void setOrder(int o) {
        order = o;
    }

    public void setAnimation(Context c, int id) {
        setAnimation(AnimationUtils.loadAnimation(c, id));
    }

    public void setAnimation(Animation a) {
        mAnimation = a;
        mAnimation.setFillBefore(true);
    }

    public Animation getAnimation() {
        return mAnimation;
    }

    public void setInterpolator(Context c, int id) {
        setInterpolator(AnimationUtils.loadInterpolator(c, id));
    }

    public void setInterpolator(Interpolator i) {
        mInterpolator = i;
    }

    public Interpolator getInterpolator() {
        return mInterpolator;
    }

    public float getDelay() {
        return delay;
    }

    public void setDelay(float f) {
        delay = f;
    }

    public boolean willOverlap() {
        return delay < 1;
    }

    public void start() {
        done = false;
    }

    public boolean isDone() {
        return done;
    }

    public void opti$done() {
        done = true;
    }

    protected int getTransformedIndex(AnimationParameters p) {
        if (order == ORDER_REVERSE) return p.count - 1 - p.index;
        if (order != ORDER_RANDOM) return p.index;
        if (mRandomizer == null) mRandomizer = new java.util.Random();
        return (int) (p.count * mRandomizer.nextFloat());
    }

    /** The animation of child i of n. */
    public Animation opti$for(int i, int n) {
        AnimationParameters p = new AnimationParameters();
        p.index = i;
        p.count = n;
        float step = delay * mAnimation.getDuration(), total = step * n;
        float at = getTransformedIndex(p) * step;
        if (mInterpolator != null && total > 0) at = mInterpolator.getInterpolation(at / total) * total;
        try {
            Animation a = mAnimation.clone();
            a.setStartOffset((long) at + mAnimation.getStartOffset());
            a.setStartTime(Animation.START_ON_FIRST_FRAME);
            return a;
        } catch (CloneNotSupportedException e) {
            return null;
        }
    }
}
