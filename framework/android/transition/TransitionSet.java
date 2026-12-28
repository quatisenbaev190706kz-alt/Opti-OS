package android.transition;

import java.util.ArrayList;

public class TransitionSet extends Transition {
    public static final int ORDERING_TOGETHER = 0, ORDERING_SEQUENTIAL = 1;

    private final ArrayList<Transition> all = new ArrayList<Transition>();

    public TransitionSet addTransition(Transition t) {
        all.add(t);
        return this;
    }

    public TransitionSet setOrdering(int o) {
        return this;
    }

    public void captureStartValues(TransitionValues v) {}
    public void captureEndValues(TransitionValues v) {}

    void opti$run() {
        super.opti$run();
        for (Transition t : all) t.opti$run();
    }
}
