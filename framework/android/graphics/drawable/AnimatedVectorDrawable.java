package android.graphics.drawable;

/** Stands still. */
public class AnimatedVectorDrawable extends DrawableWrapper implements Animatable2 {
    public AnimatedVectorDrawable() {
        this(null);
    }

    public AnimatedVectorDrawable(Drawable d) {
        super(d);
    }

    public void start() {}
    public void stop() {}
    public void reset() {}

    public boolean isRunning() {
        return false;
    }

    public void registerAnimationCallback(AnimationCallback c) {}

    public boolean unregisterAnimationCallback(AnimationCallback c) {
        return false;
    }

    public void clearAnimationCallbacks() {}
}
