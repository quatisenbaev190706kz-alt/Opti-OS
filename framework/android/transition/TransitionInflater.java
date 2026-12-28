package android.transition;

import android.content.Context;
import android.view.ViewGroup;

public class TransitionInflater {
    private final Context context;

    private TransitionInflater(Context c) {
        context = c;
    }

    public static TransitionInflater from(Context c) {
        return new TransitionInflater(c);
    }

    public Transition inflateTransition(int id) {
        return new AutoTransition();
    }

    public TransitionManager inflateTransitionManager(int id, ViewGroup root) {
        return new TransitionManager();
    }
}
