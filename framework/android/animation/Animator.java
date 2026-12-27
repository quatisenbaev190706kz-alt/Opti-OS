package android.animation;

import java.util.ArrayList;

public abstract class Animator {
    public interface AnimatorListener {
        void onAnimationStart(Animator a);
        void onAnimationEnd(Animator a);
        void onAnimationCancel(Animator a);
        void onAnimationRepeat(Animator a);
    }

    private final ArrayList<AnimatorListener> listeners = new ArrayList<AnimatorListener>();

    public abstract long getDuration();
    public abstract Animator setDuration(long ms);
    public abstract void setStartDelay(long ms);
    public abstract void setInterpolator(TimeInterpolator i);
    public abstract boolean isRunning();

    public void start() {}
    public void cancel() {}
    public void end() {}

    public void addListener(AnimatorListener l) {
        listeners.add(l);
    }

    public void removeListener(AnimatorListener l) {
        listeners.remove(l);
    }

    public void removeAllListeners() {
        listeners.clear();
    }

    /** 0 start, 1 end, 2 cancel, 3 repeat */
    void tell(int what) {
        for (AnimatorListener l : new ArrayList<AnimatorListener>(listeners)) {
            if (what == 0) l.onAnimationStart(this);
            else if (what == 1) l.onAnimationEnd(this);
            else if (what == 2) l.onAnimationCancel(this);
            else l.onAnimationRepeat(this);
        }
    }
}
