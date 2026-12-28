package android.transition;

/** Views change at once here, without a transition. */
public abstract class Transition implements Cloneable {
    public interface TransitionListener {
        void onTransitionStart(Transition t);
        void onTransitionEnd(Transition t);
        void onTransitionCancel(Transition t);
        void onTransitionPause(Transition t);
        void onTransitionResume(Transition t);
    }

    private long duration = -1;
    private final java.util.ArrayList<TransitionListener> listeners = new java.util.ArrayList<TransitionListener>();

    public abstract void captureStartValues(TransitionValues v);
    public abstract void captureEndValues(TransitionValues v);

    public Transition setDuration(long ms) {
        duration = ms;
        return this;
    }

    public long getDuration() {
        return duration;
    }

    public Transition setStartDelay(long ms) {
        return this;
    }

    public Transition setInterpolator(android.animation.TimeInterpolator i) {
        return this;
    }

    public Transition addTarget(int id) {
        return this;
    }

    public Transition addTarget(android.view.View v) {
        return this;
    }

    public Transition addTarget(String name) {
        return this;
    }

    public Transition addListener(TransitionListener l) {
        listeners.add(l);
        return this;
    }

    public Transition removeListener(TransitionListener l) {
        listeners.remove(l);
        return this;
    }

    /** It takes no time. */
    void opti$run() {
        for (TransitionListener l : new java.util.ArrayList<TransitionListener>(listeners)) {
            l.onTransitionStart(this);
            l.onTransitionEnd(this);
        }
    }
}
