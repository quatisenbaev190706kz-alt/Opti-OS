package android.animation;

import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.HashMap;

/** Fades views in and out of a container and moves the others to their new places. */
public class LayoutTransition {
    public static final int CHANGE_APPEARING = 0, CHANGE_DISAPPEARING = 1, APPEARING = 2, DISAPPEARING = 3, CHANGING = 4;

    public interface TransitionListener {
        void startTransition(LayoutTransition t, ViewGroup g, View v, int type);
        void endTransition(LayoutTransition t, ViewGroup g, View v, int type);
    }

    private final Animator[] animators = {move(), move(), ObjectAnimator.ofFloat(null, "alpha", 0f, 1f), ObjectAnimator.ofFloat(null, "alpha", 1f, 0f), move()};
    private final long[] delays = {0, 300, 300, 0, 0}, stagger = new long[5];
    private final boolean[] on = {true, true, true, true, false};
    private final ArrayList<TransitionListener> listeners = new ArrayList<TransitionListener>();
    private final HashMap<View, Animator> running = new HashMap<View, Animator>();
    private boolean parents = true;

    public LayoutTransition() {
        for (Animator a : animators) a.setDuration(300);
    }

    private static Animator move() {
        return ObjectAnimator.ofPropertyValuesHolder((Object) null, PropertyValuesHolder.ofInt("left", 0, 1), PropertyValuesHolder.ofInt("top", 0, 1), PropertyValuesHolder.ofInt("right", 0, 1), PropertyValuesHolder.ofInt("bottom", 0, 1));
    }

    public void setDuration(long ms) {
        for (Animator a : animators) if (a != null) a.setDuration(ms);
    }

    public void setDuration(int type, long ms) {
        if (animators[type] != null) animators[type].setDuration(ms);
    }

    public long getDuration(int type) {
        return animators[type] == null ? 0 : animators[type].getDuration();
    }

    public void setStartDelay(int type, long ms) {
        delays[type] = ms;
    }

    public long getStartDelay(int type) {
        return delays[type];
    }

    public void setStagger(int type, long ms) {
        stagger[type] = ms;
    }

    public long getStagger(int type) {
        return stagger[type];
    }

    public void setInterpolator(int type, TimeInterpolator i) {
        if (animators[type] != null) animators[type].setInterpolator(i);
    }

    public TimeInterpolator getInterpolator(int type) {
        return animators[type] == null ? null : animators[type].getInterpolator();
    }

    public void setAnimator(int type, Animator a) {
        animators[type] = a;
    }

    public Animator getAnimator(int type) {
        return animators[type];
    }

    public void enableTransitionType(int type) {
        on[type] = true;
    }

    public void disableTransitionType(int type) {
        on[type] = false;
    }

    public boolean isTransitionTypeEnabled(int type) {
        return on[type];
    }

    public void setAnimateParentHierarchy(boolean b) {
        parents = b;
    }

    public void addTransitionListener(TransitionListener l) {
        listeners.add(l);
    }

    public void removeTransitionListener(TransitionListener l) {
        listeners.remove(l);
    }

    public java.util.List<TransitionListener> getTransitionListeners() {
        return listeners;
    }

    public boolean isRunning() {
        return !running.isEmpty();
    }

    public boolean isChangingLayout() {
        return false;
    }

    private void begin(final int type, final ViewGroup g, final View v, final Runnable then) {
        Animator old = running.remove(v);
        if (old != null) old.cancel();
        final Animator a = animators[type].clone();
        a.setTarget(v);
        a.setStartDelay(delays[type]);
        running.put(v, a);
        a.addListener(new AnimatorListenerAdapter() {
            public void onAnimationEnd(Animator x) {
                if (running.get(v) == a) running.remove(v);
                if (then != null) then.run();
                for (TransitionListener l : new ArrayList<TransitionListener>(listeners)) l.endTransition(LayoutTransition.this, g, v, type);
            }
        });
        for (TransitionListener l : new ArrayList<TransitionListener>(listeners)) l.startTransition(this, g, v, type);
        a.start();
    }

    /** From ViewGroup: a view came. */
    public void opti$add(ViewGroup g, View v) {
        if (!on[APPEARING] || animators[APPEARING] == null || !g.isAttachedToWindow()) return;
        if (delays[APPEARING] > 0 && animators[APPEARING] instanceof ObjectAnimator && "alpha".equals(((ObjectAnimator) animators[APPEARING]).getPropertyName())) v.setAlpha(0);
        begin(APPEARING, g, v, null);
    }

    /** From ViewGroup: a view is to go; false if it may go at once. */
    public boolean opti$remove(final ViewGroup g, final View v) {
        if (!on[DISAPPEARING] || animators[DISAPPEARING] == null || !g.isAttachedToWindow() || running.containsKey(v)) return false;
        begin(DISAPPEARING, g, v, new Runnable() {
            public void run() {
                g.opti$gone(v);
                v.setAlpha(1);
            }
        });
        return true;
    }

    public void addChild(ViewGroup g, View v) {
        opti$add(g, v);
    }

    public void removeChild(ViewGroup g, View v) {
        opti$remove(g, v);
    }

    @Deprecated
    public void showChild(ViewGroup g, View v) {
        opti$add(g, v);
    }

    public void showChild(ViewGroup g, View v, int old) {
        opti$add(g, v);
    }

    @Deprecated
    public void hideChild(ViewGroup g, View v) {}

    public void hideChild(ViewGroup g, View v, int now) {}
}
