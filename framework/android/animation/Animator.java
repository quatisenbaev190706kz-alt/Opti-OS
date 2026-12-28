package android.animation;

import java.util.ArrayList;

public abstract class Animator implements Cloneable {
    public static final long DURATION_INFINITE = -1;

    public interface AnimatorListener {
        void onAnimationStart(Animator a);
        void onAnimationEnd(Animator a);
        void onAnimationCancel(Animator a);
        void onAnimationRepeat(Animator a);
    }

    public interface AnimatorPauseListener {
        void onAnimationPause(Animator a);
        void onAnimationResume(Animator a);
    }

    ArrayList<AnimatorListener> listeners = new ArrayList<AnimatorListener>();
    private ArrayList<AnimatorPauseListener> pauses = new ArrayList<AnimatorPauseListener>();
    boolean paused;

    public abstract long getStartDelay();
    public abstract void setStartDelay(long ms);
    public abstract Animator setDuration(long ms);
    public abstract long getDuration();
    public abstract void setInterpolator(TimeInterpolator i);
    public abstract boolean isRunning();

    public TimeInterpolator getInterpolator() {
        return null;
    }

    public long getTotalDuration() {
        return getDuration() == DURATION_INFINITE ? DURATION_INFINITE : getStartDelay() + getDuration();
    }

    public boolean isStarted() {
        return isRunning();
    }

    public void start() {}
    public void cancel() {}
    public void end() {}

    public void pause() {
        if (!isStarted() || paused) return;
        paused = true;
        for (AnimatorPauseListener l : new ArrayList<AnimatorPauseListener>(pauses)) l.onAnimationPause(this);
    }

    public void resume() {
        if (!paused) return;
        paused = false;
        for (AnimatorPauseListener l : new ArrayList<AnimatorPauseListener>(pauses)) l.onAnimationResume(this);
    }

    public boolean isPaused() {
        return paused;
    }

    public void setTarget(Object o) {}
    public void setupStartValues() {}
    public void setupEndValues() {}

    public void addListener(AnimatorListener l) {
        listeners.add(l);
    }

    public void removeListener(AnimatorListener l) {
        listeners.remove(l);
    }

    public ArrayList<AnimatorListener> getListeners() {
        return listeners.isEmpty() ? null : listeners;
    }

    public void addPauseListener(AnimatorPauseListener l) {
        pauses.add(l);
    }

    public void removePauseListener(AnimatorPauseListener l) {
        pauses.remove(l);
    }

    public void removeAllListeners() {
        listeners.clear();
        pauses.clear();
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

    public Animator clone() {
        try {
            Animator a = (Animator) super.clone();
            a.listeners = new ArrayList<AnimatorListener>(listeners);
            a.pauses = new ArrayList<AnimatorPauseListener>(pauses);
            a.paused = false;
            return a;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}
