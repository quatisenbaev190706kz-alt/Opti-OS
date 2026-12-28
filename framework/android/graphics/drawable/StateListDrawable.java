package android.graphics.drawable;

import android.util.StateSet;
import java.util.ArrayList;

public class StateListDrawable extends DrawableContainer {
    private final ArrayList<int[]> states = new ArrayList<int[]>();

    /** A negative state means "not in that state". */
    public void addState(int[] when, Drawable d) {
        if (d == null) return;
        states.add(when);
        add(d);
        onStateChange(getState());
    }

    protected boolean onStateChange(int[] s) {
        int at = -1;
        for (int i = 0; i < states.size() && at < 0; i++) if (StateSet.stateSetMatches(states.get(i), s)) at = i;
        return selectDrawable(at) | super.onStateChange(s);
    }

    public boolean isStateful() {
        return true;
    }

    public int getStateCount() {
        return states.size();
    }

    public int[] getStateSet(int i) {
        return states.get(i);
    }

    public Drawable getStateDrawable(int i) {
        return items.get(i);
    }

    public Drawable mutate() {
        return this;
    }
}
