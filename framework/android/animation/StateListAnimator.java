package android.animation;

import android.util.StateSet;
import android.view.View;
import java.util.ArrayList;

public class StateListAnimator implements Cloneable {
    private ArrayList<int[]> states = new ArrayList<int[]>();
    private ArrayList<Animator> animators = new ArrayList<Animator>();
    private int now = -1;
    private View view;

    public void addState(int[] l, Animator a) {
        states.add(l);
        animators.add(a);
    }

    /** From View: whose it is, and that its state is another. */
    public void opti$target(View v) {
        if (view == v) return;
        if (now >= 0) animators.get(now).cancel();
        view = v;
        now = -1;
        for (Animator a : animators) a.setTarget(v);
    }

    public void opti$state(int[] l) {
        int to = -1;
        for (int i = 0; to < 0 && i < states.size(); i++) if (StateSet.stateSetMatches(states.get(i), l)) to = i;
        if (to == now) return;
        if (now >= 0) animators.get(now).cancel();
        now = to;
        if (now >= 0) animators.get(now).start();
    }

    public void jumpToCurrentState() {
        if (now >= 0 && animators.get(now).isStarted()) animators.get(now).end();
    }

    public StateListAnimator clone() {
        StateListAnimator s = new StateListAnimator();
        for (int i = 0; i < states.size(); i++) s.addState(states.get(i), animators.get(i).clone());
        return s;
    }
}
