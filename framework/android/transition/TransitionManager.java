package android.transition;

import android.view.ViewGroup;

public class TransitionManager {
    public void setTransition(Scene s, Transition t) {}
    public void setTransition(Scene from, Scene to, Transition t) {}

    public void transitionTo(Scene s) {
        go(s);
    }

    public static void go(Scene s) {
        go(s, null);
    }

    public static void go(Scene s, Transition t) {
        s.enter();
        if (t != null) t.opti$run();
    }

    public static void beginDelayedTransition(ViewGroup g) {}

    public static void beginDelayedTransition(ViewGroup g, final Transition t) {
        if (t == null) return;
        g.post(new Runnable() {
            public void run() {
                t.opti$run();
            }
        });
    }

    public static void endTransitions(ViewGroup g) {}
}
