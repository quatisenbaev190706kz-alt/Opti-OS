package android.view;

import java.util.ArrayList;

public final class ViewTreeObserver {
    public interface OnGlobalLayoutListener {
        void onGlobalLayout();
    }

    private final ArrayList<OnGlobalLayoutListener> layout = new ArrayList<OnGlobalLayoutListener>();

    public void addOnGlobalLayoutListener(OnGlobalLayoutListener l) {
        layout.add(l);
    }

    public void removeOnGlobalLayoutListener(OnGlobalLayoutListener l) {
        layout.remove(l);
    }

    public void removeGlobalOnLayoutListener(OnGlobalLayoutListener l) {
        layout.remove(l);
    }

    public boolean isAlive() {
        return true;
    }

    public void dispatchOnGlobalLayout() {
        for (OnGlobalLayoutListener l : new ArrayList<OnGlobalLayoutListener>(layout)) l.onGlobalLayout();
    }
}
